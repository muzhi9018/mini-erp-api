package com.muzhi.minierp.service.finance;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.muzhi.minierp.entity.finance.AgentPayout;
import com.muzhi.minierp.entity.finance.AgentPayoutItem;
import com.muzhi.minierp.entity.finance.PaymentOrder;
import com.muzhi.minierp.entity.finance.PersonnelPayoutChange;
import com.muzhi.minierp.entity.finance.SalesPayroll;
import com.muzhi.minierp.entity.finance.SalesPayrollItem;
import com.muzhi.minierp.enums.PaymentEnum;
import com.muzhi.minierp.enums.PersonnelEnum;
import com.muzhi.minierp.enums.PurchaseEnum;
import com.muzhi.minierp.mapper.finance.AgentPayoutItemMapper;
import com.muzhi.minierp.mapper.finance.AgentPayoutMapper;
import com.muzhi.minierp.mapper.finance.PaymentOrderMapper;
import com.muzhi.minierp.mapper.finance.PersonnelPayoutChangeMapper;
import com.muzhi.minierp.mapper.finance.SalesPayrollItemMapper;
import com.muzhi.minierp.mapper.finance.SalesPayrollMapper;
import com.muzhi.minierp.model.finance.PersonnelPayoutItemSnapshot;
import com.muzhi.minierp.model.finance.PersonnelPayoutSnapshot;
import com.muzhi.minierp.model.finance.PersonnelPayoutSource;
import com.muzhi.minierp.util.Assert;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * <p>
 * 人员发放单与付款单之间的共享读取、锁定和快照组装组件：仅供工资、佣金发放服务及统一付款服务调用，
 * 不承载独立审批或记账规则。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Component
@RequiredArgsConstructor
public class PersonnelPayoutSupport {

    private final SalesPayrollMapper salesPayrollMapper;

    private final AgentPayoutMapper agentPayoutMapper;

    private final SalesPayrollItemMapper salesPayrollItemMapper;

    private final AgentPayoutItemMapper agentPayoutItemMapper;

    private final PaymentOrderMapper paymentOrderMapper;

    private final PersonnelPayoutChangeMapper personnelPayoutChangeMapper;

    private final ICommissionQueryService commissionQueryService;

    private final IPersonnelPayoutChangeService changeService;

    /**
     * 当前业务时区（Asia/Taipei）下的发放月份。
     */
    public YearMonth currentPayoutMonth() {
        return YearMonth.now(ZoneId.of("Asia/Taipei"));
    }

    /**
     * 校验发放月可生成：非未来月份、归属完结月已结束且无待入账或入账失败记录；
     * 工资手动补缺还要求该月存在系统自动任务失败记录。
     */
    public void validateGenerationMonth(YearMonth payoutMonth, boolean requirePayrollTaskFailure) {
        Assert.isNull(payoutMonth, "finance.payout.month-required", "请指定发放月份");
        YearMonth current = this.currentPayoutMonth();
        Assert.isTrue(payoutMonth.isAfter(current), "finance.payout.future-month",
                "发放月 {0} 尚未到达，不能提前生成发放单", payoutMonth.toString());
        YearMonth completionMonth = payoutMonth.minusMonths(1);
        Assert.isTrue(!completionMonth.isBefore(current), "finance.payout.completion-month-not-ended",
                "归属完结月 {0} 尚未结束，不能生成发放单", completionMonth.toString());
        boolean pending = commissionQueryService.hasPendingPosting(completionMonth);
        Assert.isTrue(pending, "finance.payout.pending-posting",
                "归属完结月 {0} 仍有未入账或入账失败记录，请先处理后再生成", completionMonth.toString());
        if (requirePayrollTaskFailure) {
            boolean taskFailed = changeService.hasSystemGenerationFailure(
                    PersonnelEnum.PayoutType.PAYROLL.getCode(), payoutMonth.atDay(1));
            Assert.isTrue(!taskFailed, "finance.payout.manual-generate-not-allowed",
                    "发放月 {0} 没有自动任务失败记录，工资应由月度任务自动生成，不能手动新建",
                    payoutMonth.toString());
        }
    }

    /**
     * 按业务类型读取发放单来源快照，不存在返回 null。
     */
    public PersonnelPayoutSource load(String payoutType, Long payoutId) {
        if (payoutId == null) {
            return null;
        }
        if (PersonnelEnum.PayoutType.PAYROLL.getCode().equals(payoutType)) {
            SalesPayroll payroll = salesPayrollMapper.selectById(payoutId);
            return payroll == null ? null : this.fromPayroll(payroll);
        }
        if (PersonnelEnum.PayoutType.COMMISSION.getCode().equals(payoutType)) {
            AgentPayout payout = agentPayoutMapper.selectById(payoutId);
            return payout == null ? null : this.fromPayout(payout);
        }
        return null;
    }

    /**
     * 按业务类型锁定发放单并返回来源快照，付款与复核共用稳定锁顺序。
     */
    public PersonnelPayoutSource lock(String payoutType, Long payoutId) {
        if (payoutId == null) {
            return null;
        }
        if (PersonnelEnum.PayoutType.PAYROLL.getCode().equals(payoutType)) {
            SalesPayroll payroll = salesPayrollMapper.selectForUpdate(payoutId);
            return payroll == null ? null : this.fromPayroll(payroll);
        }
        if (PersonnelEnum.PayoutType.COMMISSION.getCode().equals(payoutType)) {
            AgentPayout payout = agentPayoutMapper.selectForUpdate(payoutId);
            return payout == null ? null : this.fromPayout(payout);
        }
        return null;
    }

    /**
     * 递增发放单版本并返回更新后的来源快照，使用数据库乐观锁条件校验影响行数。
     */
    public PersonnelPayoutSource bumpVersion(String payoutType, PersonnelPayoutSource source) {
        if (PersonnelEnum.PayoutType.PAYROLL.getCode().equals(payoutType)) {
            SalesPayroll payroll = new SalesPayroll();
            payroll.setId(source.getPayoutId());
            payroll.setVersion(source.getVersion());
            payroll.setStatus(source.getStatus());
            int updated = salesPayrollMapper.updateById(payroll);
            com.muzhi.minierp.util.Assert.isTrue(updated != 1, "finance.payout.version-conflict",
                    "发放单已更新，请重新读取后确认");
            return this.fromPayroll(salesPayrollMapper.selectById(source.getPayoutId()));
        }
        AgentPayout payout = new AgentPayout();
        payout.setId(source.getPayoutId());
        payout.setVersion(source.getVersion());
        payout.setStatus(source.getStatus());
        int updated = agentPayoutMapper.updateById(payout);
        com.muzhi.minierp.util.Assert.isTrue(updated != 1, "finance.payout.version-conflict",
                "发放单已更新，请重新读取后确认");
        return this.fromPayout(agentPayoutMapper.selectById(source.getPayoutId()));
    }

    /**
     * 读取发放单当前有效的统一付款单，不存在返回 null。
     */
    public PaymentOrder loadActivePayment(String payoutType, Long payoutId) {
        LambdaQueryWrapper<PaymentOrder> query = Wrappers.lambdaQuery();
        query.eq(PaymentOrder::getSourceType, payoutType);
        query.eq(PaymentOrder::getSourceId, payoutId);
        query.eq(PaymentOrder::getStatus, PurchaseEnum.PaymentStatus.ACTIVE.getCode());
        query.orderByDesc(PaymentOrder::getId);
        query.last("LIMIT 1");
        return paymentOrderMapper.selectOne(query);
    }

    /**
     * 是否已有成功实付历史（遵守唯一 PAID 历史，退款/更正不重新开放付款）。
     */
    public boolean existsPaid(String payoutType, Long payoutId) {
        return personnelPayoutChangeMapper.countPaid(payoutType, payoutId) > 0;
    }

    /**
     * 读取发放单操作历史。
     */
    public List<PersonnelPayoutChange> listChanges(String payoutType, Long payoutId) {
        return personnelPayoutChangeMapper.selectByPayout(payoutType, payoutId);
    }

    /**
     * 构建发放单及明细的历史快照。
     */
    public PersonnelPayoutSnapshot snapshot(PersonnelPayoutSource source, List<PersonnelPayoutItemSnapshot> items) {
        PersonnelPayoutSnapshot snapshot = new PersonnelPayoutSnapshot();
        if (source == null) {
            return snapshot;
        }
        snapshot.setPayoutType(source.getPayoutType());
        snapshot.setPayoutMonth(source.getPayoutMonth());
        snapshot.setPayoutId(source.getPayoutId());
        snapshot.setPayoutVersion(source.getVersion());
        snapshot.setStatus(source.getStatus());
        snapshot.setPayeeId(source.getPayeeId());
        snapshot.setPayeeName(source.getPayeeName());
        snapshot.setAmount(source.getAmount());
        snapshot.setBaseSalary(source.getBaseSalary());
        snapshot.setCommissionAmount(source.getCommissionAmount());
        snapshot.setDocumentNumber(source.getDocumentNumber());
        snapshot.setOriginalPayoutId(source.getOriginalId());
        snapshot.setSupplementReason(source.getSupplementReason());
        snapshot.setAccountName(source.getAccountName());
        snapshot.setBankName(source.getBankName());
        snapshot.setAccountNo(source.getAccountNo());
        snapshot.setSubmittedAt(source.getSubmittedAt());
        snapshot.setReviewedBy(source.getReviewedBy());
        snapshot.setReviewRoleCode(source.getReviewRoleCode());
        snapshot.setReviewedAt(source.getReviewedAt());
        snapshot.setRejectReason(source.getRejectReason());
        snapshot.setItems(items == null ? List.of() : items);
        return snapshot;
    }

    /**
     * 读取工资发放单逐单来源快照。
     */
    public List<PersonnelPayoutItemSnapshot> payrollItems(Long payrollId) {
        List<SalesPayrollItem> items = this.payrollItemEntities(payrollId);
        List<PersonnelPayoutItemSnapshot> result = new ArrayList<>();
        for (SalesPayrollItem item : items) {
            PersonnelPayoutItemSnapshot snapshot = new PersonnelPayoutItemSnapshot();
            snapshot.setCompletionId(item.getCompletionId());
            snapshot.setOriginalItemId(item.getOriginalItemId());
            snapshot.setAmount(item.getAmount());
            result.add(snapshot);
        }
        return result;
    }

    /**
     * 读取佣金发放单逐单来源快照。
     */
    public List<PersonnelPayoutItemSnapshot> commissionItems(Long payoutId) {
        List<AgentPayoutItem> items = this.commissionItemEntities(payoutId);
        List<PersonnelPayoutItemSnapshot> result = new ArrayList<>();
        for (AgentPayoutItem item : items) {
            PersonnelPayoutItemSnapshot snapshot = new PersonnelPayoutItemSnapshot();
            snapshot.setCompletionId(item.getCompletionId());
            snapshot.setOriginalItemId(item.getOriginalItemId());
            snapshot.setAmount(item.getAmount());
            result.add(snapshot);
        }
        return result;
    }

    /**
     * 读取工资发放单全部明细实体。
     */
    public List<SalesPayrollItem> payrollItemEntities(Long payrollId) {
        LambdaQueryWrapper<SalesPayrollItem> query = Wrappers.lambdaQuery();
        query.eq(SalesPayrollItem::getPayrollId, payrollId);
        query.orderByAsc(SalesPayrollItem::getId);
        return salesPayrollItemMapper.selectList(query);
    }

    /**
     * 读取佣金发放单全部明细实体。
     */
    public List<AgentPayoutItem> commissionItemEntities(Long payoutId) {
        LambdaQueryWrapper<AgentPayoutItem> query = Wrappers.lambdaQuery();
        query.eq(AgentPayoutItem::getPayoutId, payoutId);
        query.orderByAsc(AgentPayoutItem::getId);
        return agentPayoutItemMapper.selectList(query);
    }

    /**
     * 生成快照时附带订单号与冻结应得，明细仅用于历史留痕。
     */
    public List<PersonnelPayoutItemSnapshot> payrollItemSnapshots(Long payrollId) {
        return this.payrollItems(payrollId);
    }

    private PersonnelPayoutSource fromPayroll(SalesPayroll payroll) {
        PersonnelPayoutSource source = new PersonnelPayoutSource();
        source.setPayoutType(PersonnelEnum.PayoutType.PAYROLL.getCode());
        source.setPayoutId(payroll.getId());
        source.setDocumentNumber(payroll.getPayrollNumber());
        source.setPayoutMonth(payroll.getPayoutMonth());
        source.setStatus(payroll.getStatus());
        source.setPayeeId(payroll.getSalespersonId());
        source.setPayeeName(payroll.getSalespersonName());
        source.setAmount(payroll.getAmount());
        source.setBaseSalary(payroll.getBaseSalary());
        source.setCommissionAmount(payroll.getCommissionAmount());
        source.setAccountName(payroll.getAccountName());
        source.setBankName(payroll.getBankName());
        source.setAccountNo(payroll.getAccountNo());
        source.setVersion(payroll.getVersion());
        source.setOriginalId(payroll.getOriginalPayrollId());
        source.setSupplementReason(payroll.getSupplementReason());
        source.setSubmittedAt(payroll.getSubmittedAt());
        source.setReviewedBy(payroll.getReviewedBy());
        source.setReviewRoleCode(payroll.getReviewRoleCode());
        source.setReviewedAt(payroll.getReviewedAt());
        source.setRejectReason(payroll.getRejectReason());
        return source;
    }

    private PersonnelPayoutSource fromPayout(AgentPayout payout) {
        PersonnelPayoutSource source = new PersonnelPayoutSource();
        source.setPayoutType(PersonnelEnum.PayoutType.COMMISSION.getCode());
        source.setPayoutId(payout.getId());
        source.setDocumentNumber(payout.getPayoutNumber());
        source.setPayoutMonth(payout.getPayoutMonth());
        source.setStatus(payout.getStatus());
        source.setPayeeId(payout.getAgentId());
        source.setPayeeName(payout.getAgentName());
        source.setAmount(payout.getAmount());
        source.setCommissionAmount(payout.getAmount());
        source.setAccountName(payout.getAccountName());
        source.setBankName(payout.getBankName());
        source.setAccountNo(payout.getAccountNo());
        source.setVersion(payout.getVersion());
        source.setOriginalId(payout.getOriginalPayoutId());
        source.setSupplementReason(payout.getSupplementReason());
        source.setSubmittedAt(payout.getSubmittedAt());
        source.setReviewedBy(payout.getReviewedBy());
        source.setReviewRoleCode(payout.getReviewRoleCode());
        source.setReviewedAt(payout.getReviewedAt());
        source.setRejectReason(payout.getRejectReason());
        return source;
    }
}
