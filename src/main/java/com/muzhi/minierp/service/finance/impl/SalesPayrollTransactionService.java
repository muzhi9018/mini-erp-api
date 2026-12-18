package com.muzhi.minierp.service.finance.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.muzhi.minierp.entity.finance.PersonnelPayoutChange;
import com.muzhi.minierp.entity.finance.SalesPayroll;
import com.muzhi.minierp.entity.finance.SalesPayrollItem;
import com.muzhi.minierp.entity.team.Salesperson;
import com.muzhi.minierp.enums.PersonnelEnum;
import com.muzhi.minierp.exception.BusinessException;
import com.muzhi.minierp.mapper.finance.FundTransactionMapper;
import com.muzhi.minierp.mapper.finance.SalesPayrollItemMapper;
import com.muzhi.minierp.mapper.finance.SalesPayrollMapper;
import com.muzhi.minierp.mapper.team.SalespersonMapper;
import com.muzhi.minierp.model.finance.PersonnelPayoutItemSnapshot;
import com.muzhi.minierp.model.finance.PersonnelPayoutSnapshot;
import com.muzhi.minierp.model.finance.PersonnelPayoutSource;
import com.muzhi.minierp.service.finance.ICommissionQueryService;
import com.muzhi.minierp.service.finance.IPersonnelPayoutChangeService;
import com.muzhi.minierp.service.finance.PersonnelPayoutSupport;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.vo.finance.SalesCommissionVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * <p>
 * 销售月度工资单个人生成事务内核：按请求键、档案、个人月份及完结来源顺序加锁，
 * 主单、逐单明细与历史日志在同一事务提交，失败整体回滚。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Service
@RequiredArgsConstructor
public class SalesPayrollTransactionService {

    private final SalesPayrollMapper salesPayrollMapper;

    private final SalesPayrollItemMapper salesPayrollItemMapper;

    private final SalespersonMapper salespersonMapper;

    private final FundTransactionMapper fundTransactionMapper;

    private final ICommissionQueryService commissionQueryService;

    private final IPersonnelPayoutChangeService changeService;

    private final PersonnelPayoutSupport payoutSupport;

    /**
     * 生成单个销售员的正常月度工资单；已存在正常单时返回原单，同请求键重放原结果。
     */
    @Transactional(rollbackFor = Exception.class)
    public SalesPayroll generateOne(LocalDate payoutMonth, Long salespersonId, UUID requestId,
            String requestHash, boolean requireTaskFailure) {
        PersonnelPayoutChange existingChange = changeService.lockAndCheckRequest(requestId, requestHash);
        if (existingChange != null) {
            if (existingChange.getFailureReason() != null) {
                throw this.replayFailure(existingChange);
            }
            SalesPayroll replay = salesPayrollMapper.selectById(existingChange.getPayoutId());
            Assert.isNull(replay, "finance.payout.not-found", "工资发放单不存在或已删除");
            return replay;
        }
        salesPayrollMapper.lockPersonMonth(salespersonId, payoutMonth);
        SalesPayroll existing = salesPayrollMapper.selectNormal(salespersonId, payoutMonth);
        if (existing != null) {
            return existing;
        }
        YearMonth completionMonth = YearMonth.from(payoutMonth).minusMonths(1);
        payoutSupport.validateGenerationMonth(YearMonth.from(payoutMonth), requireTaskFailure);
        Salesperson salesperson = salespersonMapper.selectForUpdate(salespersonId);
        Assert.isNull(salesperson, "finance.payout.payee-not-found", "销售员档案不存在或已删除");
        Assert.isNull(salesperson.getBaseSalary(), "finance.payout.base-salary-missing",
                "销售员 {0} 尚未配置基本工资，请先维护后再生成", salesperson.getName());
        List<SalesCommissionVO> formal = commissionQueryService.listFormalSales(completionMonth);
        List<SalesCommissionVO> matched = new ArrayList<>();
        for (SalesCommissionVO record : formal) {
            if (Objects.equals(record.getSalespersonId(), salespersonId)) {
                matched.add(record);
            }
        }
        matched.sort(Comparator.comparing(SalesCommissionVO::getCompletionId));
        List<SalesPayrollItem> newItems = new ArrayList<>();
        List<PersonnelPayoutItemSnapshot> itemSnapshots = new ArrayList<>();
        BigDecimal commission = BigDecimal.ZERO;
        for (SalesCommissionVO record : matched) {
            fundTransactionMapper.lockSource("SALES_PAYROLL_ITEM", record.getCompletionId());
            if (this.firstItemExists(record.getCompletionId())) {
                continue;
            }
            BigDecimal amount = this.two(record.getSalespersonAmount());
            if (amount == null) {
                throw new BusinessException("finance.payout.commission-missing", "订单正式计提金额缺失，无法生成工资");
            }
            SalesPayrollItem item = new SalesPayrollItem();
            item.setId(IdWorker.getId());
            item.setCompletionId(record.getCompletionId());
            item.setOriginalItemId(null);
            item.setAmount(amount);
            item.setIsDeleted(false);
            newItems.add(item);
            commission = commission.add(amount);
            PersonnelPayoutItemSnapshot itemSnapshot = new PersonnelPayoutItemSnapshot();
            itemSnapshot.setCompletionId(record.getCompletionId());
            itemSnapshot.setOriginalItemId(null);
            itemSnapshot.setAmount(amount);
            itemSnapshot.setOrderNumber(record.getOrderNumber());
            itemSnapshot.setEntitledAmount(amount);
            itemSnapshots.add(itemSnapshot);
        }
        BigDecimal baseSalary = this.two(salesperson.getBaseSalary());
        BigDecimal total = baseSalary.add(commission);
        SalesPayroll payroll = new SalesPayroll();
        payroll.setId(IdWorker.getId());
        payroll.setPayrollNumber("PAY-" + payroll.getId());
        payroll.setPayoutMonth(payoutMonth);
        payroll.setSalespersonId(salespersonId);
        payroll.setSalespersonName(salesperson.getName());
        payroll.setOriginalPayrollId(null);
        payroll.setSupplementReason(null);
        payroll.setSalespersonVersion(salesperson.getVersion());
        payroll.setBaseSalary(baseSalary);
        payroll.setCommissionAmount(commission);
        payroll.setAmount(total);
        payroll.setStatus(PersonnelEnum.Status.DRAFT.getCode());
        payroll.setVersion(0);
        payroll.setIsDeleted(false);
        int inserted = salesPayrollMapper.insert(payroll);
        Assert.isTrue(inserted != 1, "finance.payout.save-failed", "保存工资发放单失败，请重试");
        BigDecimal itemSum = BigDecimal.ZERO;
        for (SalesPayrollItem item : newItems) {
            item.setPayrollId(payroll.getId());
            int itemInserted = salesPayrollItemMapper.insert(item);
            Assert.isTrue(itemInserted != 1, "finance.payout.save-failed", "保存工资明细失败，请重试");
            itemSum = itemSum.add(item.getAmount());
        }
        boolean amountMismatch = itemSum.compareTo(payroll.getCommissionAmount()) != 0
                || payroll.getBaseSalary().add(payroll.getCommissionAmount()).compareTo(payroll.getAmount()) != 0;
        Assert.isTrue(amountMismatch, "finance.payout.amount-mismatch", "工资单主从金额合计不一致");

        PersonnelPayoutSource source = payoutSupport.load(PersonnelEnum.PayoutType.PAYROLL.getCode(),
                payroll.getId());
        PersonnelPayoutSnapshot after = payoutSupport.snapshot(source, itemSnapshots);
        after.setPaymentState(total.signum() == 0
                ? PersonnelEnum.PaymentState.NO_PAYMENT.getCode() : PersonnelEnum.PaymentState.PENDING.getCode());
        changeService.append(PersonnelEnum.PayoutType.PAYROLL.getCode(), payoutMonth, salespersonId,
                payroll.getId(), payroll.getVersion(), PersonnelEnum.Action.GENERATE.getCode(),
                null, after, requestId, requestHash);
        return salesPayrollMapper.selectById(payroll.getId());
    }

    private boolean firstItemExists(Long completionId) {
        LambdaQueryWrapper<SalesPayrollItem> query = Wrappers.lambdaQuery();
        query.eq(SalesPayrollItem::getCompletionId, completionId);
        query.isNull(SalesPayrollItem::getOriginalItemId);
        return salesPayrollItemMapper.exists(query);
    }

    private BusinessException replayFailure(PersonnelPayoutChange change) {
        PersonnelPayoutSnapshot snapshot = change.getAfterData();
        String code = snapshot != null && snapshot.getFailureCode() != null
                ? snapshot.getFailureCode() : "finance.payout.generate-failed";
        String message = snapshot != null && snapshot.getFailureMessage() != null
                ? snapshot.getFailureMessage() : change.getFailureReason();
        return new BusinessException(code, message);
    }

    private BigDecimal two(BigDecimal value) {
        return value == null ? null : value.setScale(2, RoundingMode.HALF_UP);
    }
}
