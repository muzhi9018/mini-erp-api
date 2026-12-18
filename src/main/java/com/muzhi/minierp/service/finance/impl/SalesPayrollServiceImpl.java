package com.muzhi.minierp.service.finance.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.muzhi.minierp.entity.finance.FundTransaction;
import com.muzhi.minierp.entity.finance.PaymentOrder;
import com.muzhi.minierp.entity.finance.PersonnelPayoutChange;
import com.muzhi.minierp.entity.finance.SalesOrderCompletion;
import com.muzhi.minierp.entity.finance.SalesPayroll;
import com.muzhi.minierp.entity.finance.SalesPayrollItem;
import com.muzhi.minierp.entity.sales.SalesOrder;
import com.muzhi.minierp.entity.system.SysUser;
import com.muzhi.minierp.entity.team.Salesperson;
import com.muzhi.minierp.enums.DefaultRoleEnum;
import com.muzhi.minierp.enums.FinanceEnum;
import com.muzhi.minierp.enums.PersonnelEnum;
import com.muzhi.minierp.enums.TeamEnum;
import com.muzhi.minierp.exception.BusinessException;
import com.muzhi.minierp.i18n.I18nContext;
import com.muzhi.minierp.i18n.I18nHelper;
import com.muzhi.minierp.mapper.finance.FundTransactionMapper;
import com.muzhi.minierp.mapper.finance.PaymentOrderMapper;
import com.muzhi.minierp.mapper.finance.PersonnelPayoutChangeMapper;
import com.muzhi.minierp.mapper.finance.SalesOrderCompletionMapper;
import com.muzhi.minierp.mapper.finance.SalesPayrollItemMapper;
import com.muzhi.minierp.mapper.finance.SalesPayrollMapper;
import com.muzhi.minierp.mapper.sales.SalesOrderMapper;
import com.muzhi.minierp.mapper.system.SysUserMapper;
import com.muzhi.minierp.mapper.team.SalespersonMapper;
import com.muzhi.minierp.model.UserPrincipal;
import com.muzhi.minierp.model.finance.PaymentNetStats;
import com.muzhi.minierp.model.finance.PersonnelPayoutItemSnapshot;
import com.muzhi.minierp.model.finance.PersonnelPayoutSnapshot;
import com.muzhi.minierp.model.finance.PersonnelPayoutSource;
import com.muzhi.minierp.security.SecurityUtils;
import com.muzhi.minierp.service.finance.ICommissionQueryService;
import com.muzhi.minierp.service.finance.IFundTransactionAttachmentService;
import com.muzhi.minierp.service.finance.IPersonnelPayoutChangeService;
import com.muzhi.minierp.service.finance.ISalesPayrollService;
import com.muzhi.minierp.service.finance.PersonnelPayoutSupport;
import com.muzhi.minierp.service.finance.PersonnelSubmissionHash;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.finance.FundTransactionVO;
import com.muzhi.minierp.vo.finance.PersonnelPayoutActionVO;
import com.muzhi.minierp.vo.finance.PersonnelPayoutChangeVO;
import com.muzhi.minierp.vo.finance.PersonnelPayoutGenerateVO;
import com.muzhi.minierp.vo.finance.PersonnelPayoutMissingVO;
import com.muzhi.minierp.vo.finance.PersonnelPayoutStatVO;
import com.muzhi.minierp.vo.finance.PersonnelPayoutSupplementItemVO;
import com.muzhi.minierp.vo.finance.PersonnelPayoutSupplementVO;
import com.muzhi.minierp.vo.finance.SalesPayrollItemVO;
import com.muzhi.minierp.vo.finance.SalesPayrollMonthVO;
import com.muzhi.minierp.vo.finance.SalesPayrollQueryVO;
import com.muzhi.minierp.vo.finance.SalesPayrollVO;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * <p>
 * 销售工资发放单业务实现：按 Asia/Taipei 发放月生成，核对、复核、唯一付款单建立及回执查询。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Service
@RequiredArgsConstructor
public class SalesPayrollServiceImpl extends ServiceImpl<SalesPayrollMapper, SalesPayroll>
        implements ISalesPayrollService {

    private static final String QUERY_AUTHORITY = "finance-manager:sales-payroll:query";

    private static final String GENERATE_AUTHORITY = "finance-manager:sales-payroll:generate";

    private static final String UPDATE_ACCOUNT_AUTHORITY = "finance-manager:sales-payroll:update-account";

    private static final String SUBMIT_AUTHORITY = "finance-manager:sales-payroll:submit";

    private static final String REVIEW_AUTHORITY = "finance-manager:sales-payroll:review";

    private static final String SUPPLEMENT_AUTHORITY = "finance-manager:sales-payroll:supplement";

    private static final String PAY_EXECUTE_AUTHORITY = "finance-manager:payment-order:execute";

    private final SalesPayrollItemMapper salesPayrollItemMapper;

    private final SalespersonMapper salespersonMapper;

    private final SysUserMapper sysUserMapper;

    private final PaymentOrderMapper paymentOrderMapper;

    private final PersonnelPayoutChangeMapper personnelPayoutChangeMapper;

    private final SalesOrderCompletionMapper salesOrderCompletionMapper;

    private final SalesOrderMapper salesOrderMapper;

    private final FundTransactionMapper fundTransactionMapper;

    private final ICommissionQueryService commissionQueryService;

    private final IPersonnelPayoutChangeService changeService;

    private final PersonnelPayoutSupport payoutSupport;

    private final IFundTransactionAttachmentService fundTransactionAttachmentService;

    private final SalesPayrollTransactionService payrollTransactionService;

    private final I18nHelper i18nHelper;

    @Override
    public IPage<SalesPayrollVO> list(SalesPayrollQueryVO query, Integer pageNum, Integer pageSize) {
        Long scope = this.queryScope();
        SalesPayrollQueryVO criteria = this.normalizeQuery(query);
        LocalDate month = this.parseMonthDate(criteria);
        Page<SalesPayrollVO> page = new Page<>(pageNum, pageSize);
        IPage<SalesPayrollVO> result = super.baseMapper.selectPayrollPage(page, criteria, month, scope);
        for (SalesPayrollVO view : result.getRecords()) {
            this.applyReceiptSummary(view);
            this.applyActions(view, scope == null);
        }
        return result;
    }

    @Override
    public PersonnelPayoutStatVO stat(SalesPayrollQueryVO query) {
        Long scope = this.queryScope();
        SalesPayrollQueryVO criteria = this.normalizeQuery(query);
        LocalDate month = this.parseMonthDate(criteria);
        PersonnelPayoutStatVO stat = super.baseMapper.selectPayrollStat(criteria, month, scope);
        if (stat == null) {
            stat = new PersonnelPayoutStatVO();
            stat.setTotalCount(0L);
            stat.setPendingReviewCount(0L);
            stat.setApprovedCount(0L);
            stat.setRejectedCount(0L);
            stat.setPaidCount(0L);
            stat.setUnknownCount(0L);
            stat.setNoPaymentCount(0L);
            stat.setTotalAmount(BigDecimal.ZERO);
            stat.setPaidAmount(BigDecimal.ZERO);
            stat.setRemainingAmount(BigDecimal.ZERO);
        }
        stat.setTotalAmount(SalesPayrollServiceImpl.two(stat.getTotalAmount()));
        stat.setPaidAmount(SalesPayrollServiceImpl.two(stat.getPaidAmount()));
        stat.setRemainingAmount(SalesPayrollServiceImpl.two(stat.getRemainingAmount()));
        return stat;
    }

    @Override
    public SalesPayrollVO detail(Long id) {
        Long scope = this.queryScope();
        SalesPayroll payroll = super.baseMapper.selectById(id);
        boolean denied = payroll == null || (scope != null && !Objects.equals(scope, payroll.getSalespersonId()));
        Assert.isTrue(denied, "finance.payout.not-found", "工资发放单不存在或无权查看");
        return this.toView(payroll, true, scope == null);
    }

    @Override
    public SalesPayrollMonthVO month(String payoutMonth) {
        this.requireFinance(QUERY_AUTHORITY, "无权查看月度工资生成结果");
        YearMonth month = this.parseMonth(payoutMonth);
        LocalDate monthDate = month.atDay(1);
        YearMonth completionMonth = month.minusMonths(1);
        YearMonth currentMonth = payoutSupport.currentPayoutMonth();
        boolean pending = commissionQueryService.hasPendingPosting(completionMonth);
        String monthBlockCode = null;
        String monthBlockMessage = null;
        if (month.isAfter(currentMonth)) {
            monthBlockCode = "FUTURE_MONTH";
            monthBlockMessage = "发放月 " + month + " 尚未到达，不能提前生成工资";
        } else if (!completionMonth.isBefore(currentMonth)) {
            monthBlockCode = "COMPLETION_MONTH_NOT_ENDED";
            monthBlockMessage = "归属完结月 " + completionMonth + " 尚未结束，不能生成工资";
        } else if (pending) {
            monthBlockCode = "PENDING_POSTING";
            monthBlockMessage = "归属完结月 " + completionMonth + " 仍有待入账或入账失败记录，不能生成或补缺工资";
        } else if (!changeService.hasSystemGenerationFailure(PersonnelEnum.PayoutType.PAYROLL.getCode(),
                monthDate)) {
            monthBlockCode = "MANUAL_GENERATE_NOT_ALLOWED";
            monthBlockMessage = "发放月 " + month + " 没有自动任务失败记录，工资应由月度任务自动生成，不能手动新建";
        }
        SalesPayrollMonthVO out = new SalesPayrollMonthVO();
        out.setPayoutMonth(month.toString());
        out.setCompletionMonth(completionMonth.toString());
        out.setPlannedPaymentDate(month.atDay(15).toString());
        out.setPendingPosting(pending);
        out.setPendingPostingMessage(pending
                ? "归属完结月 " + completionMonth + " 仍有待入账或入账失败记录，不能生成或补缺工资" : null);
        List<SalesPayroll> existing = super.baseMapper.selectNormalByMonth(monthDate);
        Set<Long> generatedIds = new HashSet<>();
        List<SalesPayrollVO> generatedViews = new ArrayList<>();
        for (SalesPayroll payroll : existing) {
            generatedIds.add(payroll.getSalespersonId());
            generatedViews.add(this.toView(payroll, false, true));
        }
        out.setGenerated(generatedViews);
        List<PersonnelPayoutChangeVO> failures = this.clistFailures(monthDate);
        out.setFailures(failures);
        Map<Long, PersonnelPayoutChangeVO> latestFailure = new HashMap<>();
        for (PersonnelPayoutChangeVO failure : failures) {
            if (failure.getPayeeId() != null && !latestFailure.containsKey(failure.getPayeeId())) {
                latestFailure.put(failure.getPayeeId(), failure);
            }
        }
        LambdaQueryWrapper<Salesperson> profileQuery = Wrappers.lambdaQuery();
        profileQuery.orderByAsc(Salesperson::getId);
        List<Salesperson> profiles = salespersonMapper.selectList(profileQuery);
        List<PersonnelPayoutMissingVO> missing = new ArrayList<>();
        for (Salesperson profile : profiles) {
            if (generatedIds.contains(profile.getId())) {
                continue;
            }
            PersonnelPayoutMissingVO item = new PersonnelPayoutMissingVO();
            item.setPayeeId(profile.getId());
            item.setPayeeName(profile.getName());
            item.setProfileStatus(profile.getStatus());
            item.setBaseSalary(profile.getBaseSalary());
            if (monthBlockCode != null) {
                item.setReasonCode(monthBlockCode);
                item.setReasonMessage(monthBlockMessage);
            } else if (profile.getBaseSalary() == null) {
                item.setReasonCode("BASE_SALARY_MISSING");
                item.setReasonMessage("基本工资未配置，请先补齐销售档案工资");
            } else {
                item.setReasonCode("NOT_GENERATED");
                item.setReasonMessage("尚未生成，可由财务手动补缺或等待任务重试");
            }
            PersonnelPayoutChangeVO failure = latestFailure.get(profile.getId());
            if (failure != null) {
                item.setLastFailureAt(failure.getGmtCreate());
                item.setLastFailureReason(failure.getFailureReason());
                item.setLastOperatorRoleCode(failure.getOperatorRoleCode());
                item.setLastOperatorName(failure.getOperatorName());
            }
            missing.add(item);
        }
        out.setMissing(missing);
        boolean hasEligibleMissing = missing.stream()
                .anyMatch(item -> "NOT_GENERATED".equals(item.getReasonCode()));
        if (monthBlockCode == null && !missing.isEmpty() && !hasEligibleMissing) {
            out.setBlockCode("BASE_SALARY_MISSING");
            out.setBlockMessage("待生成的销售员均未配置基本工资，请先补齐销售档案工资");
        } else {
            out.setBlockCode(monthBlockCode);
            out.setBlockMessage(monthBlockMessage);
        }
        out.setCanGenerate(SecurityUtils.hasAuthority(GENERATE_AUTHORITY)
                && monthBlockCode == null && hasEligibleMissing);
        return out;
    }

    @Override
    public SalesPayrollVO generate(PersonnelPayoutGenerateVO form) {
        UserPrincipal user = this.requireFinance(GENERATE_AUTHORITY, "无权生成销售工资单");
        YearMonth month = this.parseMonth(form.getPayoutMonth());
        LocalDate monthDate = month.atDay(1);
        Long salespersonId = form.getPayeeId();
        String hash = PersonnelSubmissionHash.hash(java.util.Arrays.asList("PAYROLL_GENERATE", month.toString(),
                salespersonId, PersonnelSubmissionHash.amount(null)));
        try {
            SalesPayroll payroll = payrollTransactionService.generateOne(monthDate, salespersonId,
                    form.getRequestId(), hash, true);
            return this.toView(payroll, true, true);
        } catch (RuntimeException e) {
            boolean newRequest = form.getRequestId() == null
                    || personnelPayoutChangeMapper.selectByRequest(user.getId(), form.getRequestId()) == null;
            if (newRequest) {
                this.logGenerationFailure(monthDate, salespersonId, e, form.getRequestId(), hash, false);
            }
            throw e;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalesPayrollVO updateAccount(SalesPayrollVO form) {
        UserPrincipal user = this.requireFinance(UPDATE_ACCOUNT_AUTHORITY, "无权维护工资收款资料");
        String accountName = StringUtils.trimToNull(form.getAccountName());
        String bankName = StringUtils.trimToNull(form.getBankName());
        String accountNo = StringUtils.trimToNull(form.getAccountNo());
        Assert.isNull(accountName, "finance.payout.account-name-required", "请填写收款户名");
        Assert.isNull(bankName, "finance.payout.bank-name-required", "请填写开户银行");
        Assert.isNull(accountNo, "finance.payout.account-no-required", "请填写收款账号");
        String hash = PersonnelSubmissionHash.hash(java.util.Arrays.asList("PAYROLL_UPDATE_ACCOUNT", form.getId(),
                form.getVersion(), accountName, bankName, accountNo));
        PersonnelPayoutChange existing = changeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null) {
            return this.replayChange(existing);
        }
        SalesPayroll payroll = this.lockPayroll(form.getId());
        Assert.isTrue(!Objects.equals(payroll.getVersion(), form.getVersion()),
                "finance.payout.version-conflict", "工资发放单已更新，请重新读取后确认");
        boolean editable = PersonnelEnum.Status.DRAFT.getCode().equals(payroll.getStatus())
                || PersonnelEnum.Status.REJECTED.getCode().equals(payroll.getStatus());
        Assert.isTrue(!editable, "finance.payout.status-invalid", "只有待核对或已退回的工资单可以维护收款资料");
        Assert.isTrue(payroll.getAmount().signum() <= 0, "finance.payout.zero-no-payment",
                "零应发工资单无需维护收款资料或发放");
        PersonnelPayoutSource beforeSource = payoutSupport.load(PersonnelEnum.PayoutType.PAYROLL.getCode(),
                payroll.getId());
        List<PersonnelPayoutItemSnapshot> items = payoutSupport.payrollItemSnapshots(payroll.getId());
        this.updatePayroll(payroll, user, update -> {
            update.set(SalesPayroll::getAccountName, accountName);
            update.set(SalesPayroll::getBankName, bankName);
            update.set(SalesPayroll::getAccountNo, accountNo);
        });
        SalesPayroll refreshed = super.baseMapper.selectById(payroll.getId());
        PersonnelPayoutSource afterSource = payoutSupport.load(PersonnelEnum.PayoutType.PAYROLL.getCode(),
                refreshed.getId());
        PersonnelPayoutSnapshot before = payoutSupport.snapshot(beforeSource, items);
        PersonnelPayoutSnapshot after = payoutSupport.snapshot(afterSource, items);
        changeService.append(PersonnelEnum.PayoutType.PAYROLL.getCode(), refreshed.getPayoutMonth(),
                refreshed.getSalespersonId(), refreshed.getId(), refreshed.getVersion(),
                PersonnelEnum.Action.UPDATE_ACCOUNT.getCode(), before, after,
                form.getRequestId(), hash);
        return this.toView(refreshed, true, true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalesPayrollVO submit(PersonnelPayoutActionVO form) {
        UserPrincipal user = this.requireFinance(SUBMIT_AUTHORITY, "无权提交工资复核");
        String hash = PersonnelSubmissionHash.hash(java.util.Arrays.asList("PAYROLL_SUBMIT", form.getId(), form.getVersion()));
        PersonnelPayoutChange existing = changeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null) {
            return this.replayChange(existing);
        }
        SalesPayroll payroll = this.lockPayroll(form.getId());
        Assert.isTrue(!Objects.equals(payroll.getVersion(), form.getVersion()),
                "finance.payout.version-conflict", "工资发放单已更新，请重新读取后确认");
        boolean submittable = PersonnelEnum.Status.DRAFT.getCode().equals(payroll.getStatus())
                || PersonnelEnum.Status.REJECTED.getCode().equals(payroll.getStatus());
        Assert.isTrue(!submittable, "finance.payout.status-invalid", "只有待核对或已退回的工资单可以提交复核");
        Assert.isTrue(payroll.getAmount().signum() <= 0, "finance.payout.zero-no-payment",
                "零应发工资单无需发放，不能提交复核");
        this.requireCompleteAccount(payroll.getAccountName(), payroll.getBankName(), payroll.getAccountNo());
        PersonnelPayoutSource beforeSource = payoutSupport.load(PersonnelEnum.PayoutType.PAYROLL.getCode(),
                payroll.getId());
        List<PersonnelPayoutItemSnapshot> items = payoutSupport.payrollItemSnapshots(payroll.getId());
        OffsetDateTime now = OffsetDateTime.now();
        this.updatePayroll(payroll, user, update -> {
            update.set(SalesPayroll::getStatus, PersonnelEnum.Status.PENDING.getCode());
            update.set(SalesPayroll::getSubmittedAt, now);
            update.set(SalesPayroll::getRejectReason, null);
            update.set(SalesPayroll::getReviewedBy, null);
            update.set(SalesPayroll::getReviewRoleCode, null);
            update.set(SalesPayroll::getReviewedAt, null);
        });
        SalesPayroll refreshed = super.baseMapper.selectById(payroll.getId());
        PersonnelPayoutSource afterSource = payoutSupport.load(PersonnelEnum.PayoutType.PAYROLL.getCode(),
                refreshed.getId());
        PersonnelPayoutSnapshot before = payoutSupport.snapshot(beforeSource, items);
        PersonnelPayoutSnapshot after = payoutSupport.snapshot(afterSource, items);
        changeService.append(PersonnelEnum.PayoutType.PAYROLL.getCode(), refreshed.getPayoutMonth(),
                refreshed.getSalespersonId(), refreshed.getId(), refreshed.getVersion(),
                PersonnelEnum.Action.SUBMIT.getCode(), before, after, form.getRequestId(), hash);
        return this.toView(refreshed, true, true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalesPayrollVO reject(PersonnelPayoutActionVO form) {
        UserPrincipal user = this.requireFinance(REVIEW_AUTHORITY, "无权复核工资发放单");
        String reason = StringUtils.trimToNull(form.getReason());
        Assert.isNull(reason, "finance.payout.reject-reason-required", "请填写退回原因");
        String hash = PersonnelSubmissionHash.hash(java.util.Arrays.asList("PAYROLL_REJECT", form.getId(), form.getVersion(),
                reason));
        PersonnelPayoutChange existing = changeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null) {
            return this.replayChange(existing);
        }
        SalesPayroll payroll = this.lockPayroll(form.getId());
        Assert.isTrue(!Objects.equals(payroll.getVersion(), form.getVersion()),
                "finance.payout.version-conflict", "工资发放单已更新，请重新读取后确认");
        boolean pending = PersonnelEnum.Status.PENDING.getCode().equals(payroll.getStatus());
        Assert.isTrue(!pending, "finance.payout.status-invalid", "只有待复核的工资单可以退回");
        PersonnelPayoutSource beforeSource = payoutSupport.load(PersonnelEnum.PayoutType.PAYROLL.getCode(),
                payroll.getId());
        List<PersonnelPayoutItemSnapshot> items = payoutSupport.payrollItemSnapshots(payroll.getId());
        OffsetDateTime now = OffsetDateTime.now();
        this.updatePayroll(payroll, user, update -> {
            update.set(SalesPayroll::getStatus, PersonnelEnum.Status.REJECTED.getCode());
            update.set(SalesPayroll::getRejectReason, reason);
            update.set(SalesPayroll::getReviewedBy, user.getId());
            update.set(SalesPayroll::getReviewRoleCode, user.getRoleCode());
            update.set(SalesPayroll::getReviewedAt, now);
        });
        SalesPayroll refreshed = super.baseMapper.selectById(payroll.getId());
        PersonnelPayoutSource afterSource = payoutSupport.load(PersonnelEnum.PayoutType.PAYROLL.getCode(),
                refreshed.getId());
        PersonnelPayoutSnapshot before = payoutSupport.snapshot(beforeSource, items);
        PersonnelPayoutSnapshot after = payoutSupport.snapshot(afterSource, items);
        changeService.append(PersonnelEnum.PayoutType.PAYROLL.getCode(), refreshed.getPayoutMonth(),
                refreshed.getSalespersonId(), refreshed.getId(), refreshed.getVersion(),
                PersonnelEnum.Action.REJECT.getCode(), before, after, form.getRequestId(), hash);
        return this.toView(refreshed, true, true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalesPayrollVO approve(PersonnelPayoutActionVO form) {
        UserPrincipal user = this.requireFinance(REVIEW_AUTHORITY, "无权复核工资发放单");
        String hash = PersonnelSubmissionHash.hash(java.util.Arrays.asList("PAYROLL_APPROVE", form.getId(), form.getVersion()));
        PersonnelPayoutChange existing = changeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null) {
            return this.replayChange(existing);
        }
        SalesPayroll payroll = this.lockPayroll(form.getId());
        Assert.isTrue(!Objects.equals(payroll.getVersion(), form.getVersion()),
                "finance.payout.version-conflict", "工资发放单已更新，请重新读取后确认");
        boolean pending = PersonnelEnum.Status.PENDING.getCode().equals(payroll.getStatus());
        Assert.isTrue(!pending, "finance.payout.status-invalid", "只有待复核的工资单可以通过复核");
        Assert.isTrue(payroll.getAmount().signum() <= 0, "finance.payout.zero-no-payment",
                "零应发工资单无需发放，不能通过复核生成付款单");
        this.requireCompleteAccount(payroll.getAccountName(), payroll.getBankName(), payroll.getAccountNo());
        Assert.isTrue(payoutSupport.existsPaid(PersonnelEnum.PayoutType.PAYROLL.getCode(), payroll.getId()),
                "finance.payout.already-paid", "该工资单已发放，不能重复生成付款单");
        PaymentOrder existingPayment = payoutSupport.loadActivePayment(PersonnelEnum.PayoutType.PAYROLL.getCode(),
                payroll.getId());
        Assert.isTrue(existingPayment != null, "finance.payout.payment-exists", "该工资单已存在有效付款单");
        PersonnelPayoutSource beforeSource = payoutSupport.load(PersonnelEnum.PayoutType.PAYROLL.getCode(),
                payroll.getId());
        List<PersonnelPayoutItemSnapshot> items = payoutSupport.payrollItemSnapshots(payroll.getId());
        OffsetDateTime now = OffsetDateTime.now();
        this.updatePayroll(payroll, user, update -> {
            update.set(SalesPayroll::getStatus, PersonnelEnum.Status.APPROVED.getCode());
            update.set(SalesPayroll::getReviewedBy, user.getId());
            update.set(SalesPayroll::getReviewRoleCode, user.getRoleCode());
            update.set(SalesPayroll::getReviewedAt, now);
            update.set(SalesPayroll::getRejectReason, null);
        });
        SalesPayroll refreshed = super.baseMapper.selectById(payroll.getId());
        PaymentOrder payment = new PaymentOrder();
        payment.setId(IdWorker.getId());
        payment.setPaymentNumber("PO-" + payment.getId());
        payment.setSourceType(PersonnelEnum.PayoutType.PAYROLL.getCode());
        payment.setSourceId(refreshed.getId());
        payment.setPurchaseOrderId(null);
        payment.setRevisionId(null);
        payment.setPaymentStage(null);
        payment.setAmount(refreshed.getAmount());
        payment.setPayeeId(refreshed.getSalespersonId());
        payment.setPayeeName(refreshed.getSalespersonName());
        payment.setAccountName(refreshed.getAccountName());
        payment.setBankName(refreshed.getBankName());
        payment.setAccountNo(refreshed.getAccountNo());
        payment.setStatus("ACTIVE");
        payment.setVersion(0);
        payment.setIsDeleted(false);
        try {
            int inserted = paymentOrderMapper.insert(payment);
            Assert.isTrue(inserted != 1, "finance.payout.payment-save-failed", "创建工资付款单失败，请重试");
        } catch (DuplicateKeyException e) {
            throw new BusinessException("finance.payout.payment-exists", "该工资单已存在有效付款单", e);
        }
        PersonnelPayoutSource afterSource = payoutSupport.load(PersonnelEnum.PayoutType.PAYROLL.getCode(),
                refreshed.getId());
        PersonnelPayoutSnapshot before = payoutSupport.snapshot(beforeSource, items);
        PersonnelPayoutSnapshot after = payoutSupport.snapshot(afterSource, items);
        after.setPaymentOrderId(payment.getId());
        after.setPaymentNumber(payment.getPaymentNumber());
        changeService.append(PersonnelEnum.PayoutType.PAYROLL.getCode(), refreshed.getPayoutMonth(),
                refreshed.getSalespersonId(), refreshed.getId(), refreshed.getVersion(),
                PersonnelEnum.Action.APPROVE.getCode(), before, after, form.getRequestId(), hash);
        return this.toView(refreshed, true, true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalesPayrollVO supplement(PersonnelPayoutSupplementVO form) {
        UserPrincipal user = this.requireFinance(SUPPLEMENT_AUTHORITY, "无权生成工资补发单");
        String reason = StringUtils.trimToNull(form.getReason());
        Assert.isNull(reason, "finance.payout.supplement-reason-required", "请填写补发原因及依据");
        List<PersonnelPayoutSupplementItemVO> requestItems = form.getItems();
        Assert.isEmpty(requestItems, "finance.payout.supplement-items-required", "请提交至少一项补发明细");
        List<Object> hashItems = new ArrayList<>();
        for (PersonnelPayoutSupplementItemVO item : requestItems) {
            hashItems.add(java.util.Arrays.asList(item.getCompletionId(), item.getOriginalItemId(),
                    PersonnelSubmissionHash.amount(item.getAmount())));
        }
        String hash = PersonnelSubmissionHash.hash(java.util.Arrays.asList("PAYROLL_SUPPLEMENT", form.getOriginalId(),
                reason, hashItems));
        PersonnelPayoutChange existing = changeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null) {
            return this.replayChange(existing);
        }
        SalesPayroll original = this.lockPayroll(form.getOriginalId());
        Assert.isTrue(original.getOriginalPayrollId() != null, "finance.payout.supplement-original-invalid",
                "补发只能关联原正常工资单");
        PersonnelPayoutSnapshot originalSource = payoutSupport.snapshot(
                payoutSupport.load(PersonnelEnum.PayoutType.PAYROLL.getCode(), original.getId()), null);
        List<PersonnelPayoutSupplementItemVO> sorted = new ArrayList<>(requestItems);
        sorted.sort(Comparator.comparing(item -> item.getOriginalItemId() == null
                ? Long.MAX_VALUE : item.getOriginalItemId()));
        List<SalesPayrollItem> supplementItems = new ArrayList<>();
        List<PersonnelPayoutItemSnapshot> itemSnapshots = new ArrayList<>();
        Set<Long> seenCompletions = new HashSet<>();
        BigDecimal total = BigDecimal.ZERO;
        for (PersonnelPayoutSupplementItemVO requestItem : sorted) {
            BigDecimal amount = requestItem.getAmount();
            boolean invalidAmount = amount == null || amount.signum() <= 0
                    || amount.stripTrailingZeros().scale() > 2;
            Assert.isTrue(invalidAmount, "finance.payout.supplement-amount-invalid",
                    "补发金额必须大于 0 且最多两位小数");
            SalesOrderCompletion completion = salesOrderCompletionMapper.selectById(requestItem.getCompletionId());
            boolean formalMissing = completion == null || completion.getAutoPostAt() == null
                    || completion.getFundTransactionId() == null;
            Assert.isTrue(formalMissing, "finance.payout.supplement-source-invalid",
                    "补发来源必须是正式已入账的完结记录");
            FundTransaction income = fundTransactionMapper.selectById(completion.getFundTransactionId());
            boolean incomeInvalid = income == null
                    || !FinanceEnum.TransactionType.ORDER_SETTLEMENT.getCode().equals(income.getTransactionType())
                    || !FinanceEnum.TransactionStatus.POSTED.getCode().equals(income.getStatus());
            Assert.isTrue(incomeInvalid, "finance.payout.supplement-source-invalid",
                    "补发来源没有有效订单结算收入流水");
            SalesOrder order = salesOrderMapper.selectById(completion.getOrderId());
            boolean ownerMismatch = order == null
                    || !Objects.equals(order.getSalespersonId(), original.getSalespersonId());
            Assert.isTrue(ownerMismatch, "finance.payout.supplement-source-invalid",
                    "补发来源不属于原工资单销售员");
            BigDecimal entitlement = this.two(completion.getSalespersonAmount());
            Assert.isTrue(entitlement == null || entitlement.signum() <= 0,
                    "finance.payout.supplement-no-entitlement", "该来源没有可补发的冻结销售净提成");
            Long completionId = completion.getId();
            Assert.isTrue(!seenCompletions.add(completionId), "finance.payout.supplement-source-duplicate",
                    "同一补发单不能重复包含同一完结来源");
            if (requestItem.getOriginalItemId() == null) {
                fundTransactionMapper.lockSource("SALES_PAYROLL_ITEM", completionId);
                if (this.firstPayrollItemExists(completionId)) {
                    throw new BusinessException("finance.payout.supplement-already-collected",
                            "该完结来源已被首次归集，不能再按漏计补发");
                }
                Assert.isTrue(amount.compareTo(entitlement) != 0, "finance.payout.supplement-amount-not-provable",
                        "漏计首次补发金额必须等于冻结销售净提成 {0}", entitlement);
                SalesPayrollItem item = new SalesPayrollItem();
                item.setId(IdWorker.getId());
                item.setCompletionId(completionId);
                item.setOriginalItemId(null);
                item.setAmount(amount);
                item.setIsDeleted(false);
                supplementItems.add(item);
                total = total.add(amount);
                itemSnapshots.add(this.itemSnapshot(order, completion, null, amount, entitlement));
            } else {
                SalesPayrollItem originalItem = salesPayrollItemMapper.selectForUpdate(requestItem.getOriginalItemId());
                boolean originalInvalid = originalItem == null
                        || !Objects.equals(originalItem.getPayrollId(), original.getId())
                        || originalItem.getOriginalItemId() != null
                        || !Objects.equals(originalItem.getCompletionId(), completionId);
                Assert.isTrue(originalInvalid, "finance.payout.supplement-original-item-invalid",
                        "正向差额必须关联原正常工资单的同一来源明细");
                BigDecimal allocated = originalItem.getAmount();
                LambdaQueryWrapper<SalesPayrollItem> supplementQuery = Wrappers.lambdaQuery();
                supplementQuery.eq(SalesPayrollItem::getOriginalItemId, originalItem.getId());
                List<SalesPayrollItem> existingSupplements = salesPayrollItemMapper.selectList(supplementQuery);
                for (SalesPayrollItem supplementItem : existingSupplements) {
                    allocated = allocated.add(supplementItem.getAmount());
                }
                BigDecimal remaining = entitlement.subtract(allocated);
                Assert.isTrue(amount.compareTo(remaining) > 0, "finance.payout.supplement-exceeds",
                        "本次补发金额超过该来源剩余可补发金额 {0}", remaining.setScale(2, RoundingMode.HALF_UP));
                SalesPayrollItem item = new SalesPayrollItem();
                item.setId(IdWorker.getId());
                item.setCompletionId(completionId);
                item.setOriginalItemId(originalItem.getId());
                item.setAmount(amount);
                item.setIsDeleted(false);
                supplementItems.add(item);
                total = total.add(amount);
                itemSnapshots.add(this.itemSnapshot(order, completion, originalItem.getId(), amount, entitlement));
            }
        }
        Assert.isTrue(total.signum() <= 0, "finance.payout.supplement-amount-invalid", "补发金额必须大于 0");
        SalesPayroll supplement = new SalesPayroll();
        supplement.setId(IdWorker.getId());
        supplement.setPayrollNumber("PAY-" + supplement.getId());
        supplement.setPayoutMonth(original.getPayoutMonth());
        supplement.setSalespersonId(original.getSalespersonId());
        supplement.setSalespersonName(original.getSalespersonName());
        supplement.setOriginalPayrollId(original.getId());
        supplement.setSupplementReason(reason);
        supplement.setSalespersonVersion(original.getSalespersonVersion());
        supplement.setBaseSalary(SalesPayrollServiceImpl.two(BigDecimal.ZERO));
        supplement.setCommissionAmount(total);
        supplement.setAmount(total);
        supplement.setStatus(PersonnelEnum.Status.DRAFT.getCode());
        supplement.setVersion(0);
        supplement.setIsDeleted(false);
        int inserted = super.baseMapper.insert(supplement);
        Assert.isTrue(inserted != 1, "finance.payout.save-failed", "保存补发工资单失败，请重试");
        for (SalesPayrollItem item : supplementItems) {
            item.setPayrollId(supplement.getId());
            int itemInserted = salesPayrollItemMapper.insert(item);
            Assert.isTrue(itemInserted != 1, "finance.payout.save-failed", "保存补发明细失败，请重试");
        }
        SalesPayroll saved = super.baseMapper.selectById(supplement.getId());
        PersonnelPayoutSource afterSource = payoutSupport.load(PersonnelEnum.PayoutType.PAYROLL.getCode(),
                saved.getId());
        PersonnelPayoutSnapshot after = payoutSupport.snapshot(afterSource, itemSnapshots);
        changeService.append(PersonnelEnum.PayoutType.PAYROLL.getCode(), saved.getPayoutMonth(),
                saved.getSalespersonId(), saved.getId(), saved.getVersion(),
                PersonnelEnum.Action.SUPPLEMENT.getCode(), originalSource, after,
                form.getRequestId(), hash);
        return this.toView(saved, true, true);
    }

    @Override
    public IPage<PersonnelPayoutChangeVO> changes(Long id, Integer pageNum, Integer pageSize) {
        Long scope = this.queryScope();
        SalesPayroll payroll = super.baseMapper.selectById(id);
        boolean denied = payroll == null || (scope != null && !Objects.equals(scope, payroll.getSalespersonId()));
        Assert.isTrue(denied, "finance.payout.not-found", "工资发放单不存在或无权查看");
        List<PersonnelPayoutChange> records = changeService.listByPayout(
                PersonnelEnum.PayoutType.PAYROLL.getCode(), id);
        Page<PersonnelPayoutChangeVO> page = new Page<>(pageNum, pageSize, records.size());
        int from = Math.min((pageNum - 1) * pageSize, records.size());
        int to = Math.min(from + pageSize, records.size());
        List<PersonnelPayoutChangeVO> views = new ArrayList<>();
        Map<Long, String> names = this.userNames(records.stream().map(PersonnelPayoutChange::getCreateUser)
                .filter(Objects::nonNull).distinct().toList());
        for (PersonnelPayoutChange record : records.subList(from, to)) {
            views.add(this.toChangeView(record, names));
        }
        page.setRecords(views);
        return page;
    }

    @Override
    public void generateMonthlyAuto() {
        YearMonth current = payoutSupport.currentPayoutMonth();
        LocalDate monthDate = current.atDay(1);
        YearMonth completionMonth = current.minusMonths(1);
        boolean pending = commissionQueryService.hasPendingPosting(completionMonth);
        if (pending) {
            String message = i18nHelper.getMessage("finance.payout.pending-posting",
                    new Object[] { completionMonth.toString() },
                    "归属完结月 {0} 仍有未入账或入账失败记录，请先处理后再生成",
                    I18nContext.getCurrentLocale().getLocale());
            PersonnelPayoutSnapshot failure = new PersonnelPayoutSnapshot();
            failure.setPayoutType(PersonnelEnum.PayoutType.PAYROLL.getCode());
            failure.setPayoutMonth(monthDate);
            failure.setFailureCode("finance.payout.pending-posting");
            failure.setFailureMessage(message);
            changeService.appendSystemFailure(PersonnelEnum.PayoutType.PAYROLL.getCode(), monthDate, null,
                    message, PersonnelEnum.Action.GENERATE_FAILED.getCode(), failure);
            return;
        }
        LambdaQueryWrapper<Salesperson> query = Wrappers.lambdaQuery();
        query.orderByAsc(Salesperson::getId);
        List<Salesperson> profiles = salespersonMapper.selectList(query);
        for (Salesperson profile : profiles) {
            SalesPayroll existing = super.baseMapper.selectNormal(profile.getId(), monthDate);
            if (existing != null) {
                continue;
            }
            try {
                payrollTransactionService.generateOne(monthDate, profile.getId(), null, null, false);
            } catch (RuntimeException e) {
                this.logGenerationFailure(monthDate, profile.getId(), e, null, null, true);
            }
        }
    }

    @Override
    public SalesPayroll findByRequest(Long userId, UUID requestId) {
        PersonnelPayoutChange change = personnelPayoutChangeMapper.selectByRequest(userId, requestId);
        if (change == null || change.getPayoutId() == null) {
            return null;
        }
        return super.baseMapper.selectById(change.getPayoutId());
    }

    private Long queryScope() {
        Assert.isTrue(!SecurityUtils.hasAuthority(QUERY_AUTHORITY), "finance.payout.permission-denied",
                "无权查询工资发放单");
        DefaultRoleEnum role = SecurityUtils.currentRole();
        if (role == DefaultRoleEnum.FINANCE || role == DefaultRoleEnum.ADMIN
                || role == DefaultRoleEnum.SUPER_ADMIN) {
            return null;
        }
        if (role != DefaultRoleEnum.SALES) {
            throw new AccessDeniedException("403");
        }
        Long salespersonId;
        try {
            salespersonId = SecurityUtils.getCurrentSalesperson().getId();
        } catch (RuntimeException e) {
            throw new AccessDeniedException("403");
        }
        Salesperson profile = salespersonMapper.selectById(salespersonId);
        UserPrincipal user = SecurityUtils.getCurrentUser();
        boolean valid = profile != null && user != null && user.getId().equals(profile.getUserId())
                && TeamEnum.Status.ENABLED.getCode().equals(profile.getStatus());
        if (!valid) {
            throw new AccessDeniedException("403");
        }
        return salespersonId;
    }

    private UserPrincipal requireFinance(String authority, String message) {
        UserPrincipal user = SecurityUtils.getCurrentUser();
        Assert.isNull(user, "finance.payout.login-required", "请先登录后再操作");
        Assert.isTrue(!SecurityUtils.isFinanceRole(), "finance.payout.permission-denied", message);
        Assert.isTrue(!SecurityUtils.hasAuthority(authority), "finance.payout.permission-denied", message);
        return user;
    }

    private SalesPayroll lockPayroll(Long id) {
        SalesPayroll payroll = super.baseMapper.selectForUpdate(id);
        Assert.isNull(payroll, "finance.payout.not-found", "工资发放单不存在或已删除");
        return payroll;
    }

    private void updatePayroll(SalesPayroll payroll, UserPrincipal user,
            java.util.function.Consumer<LambdaUpdateWrapper<SalesPayroll>> customizer) {
        LambdaUpdateWrapper<SalesPayroll> update = Wrappers.lambdaUpdate();
        update.eq(SalesPayroll::getId, payroll.getId());
        update.eq(SalesPayroll::getVersion, payroll.getVersion());
        customizer.accept(update);
        update.set(SalesPayroll::getVersion, payroll.getVersion() + 1);
        int updated = super.baseMapper.update(new SalesPayroll(), update);
        Assert.isTrue(updated != 1, "finance.payout.version-conflict", "工资发放单已更新，请重新读取后确认");
    }

    private void requireCompleteAccount(String accountName, String bankName, String accountNo) {
        boolean missing = StringUtils.isBlank(accountName) || StringUtils.isBlank(bankName)
                || StringUtils.isBlank(accountNo);
        Assert.isTrue(missing, "finance.payout.account-required", "请先维护完整收款户名、开户银行及收款账号");
    }

    private PersonnelPayoutItemSnapshot itemSnapshot(SalesOrder order, SalesOrderCompletion completion,
            Long originalItemId, BigDecimal amount, BigDecimal entitlement) {
        PersonnelPayoutItemSnapshot snapshot = new PersonnelPayoutItemSnapshot();
        snapshot.setCompletionId(completion.getId());
        snapshot.setOriginalItemId(originalItemId);
        snapshot.setAmount(amount);
        snapshot.setOrderNumber(order.getOrderNumber());
        snapshot.setEntitledAmount(entitlement);
        return snapshot;
    }

    private boolean firstPayrollItemExists(Long completionId) {
        LambdaQueryWrapper<SalesPayrollItem> query = Wrappers.lambdaQuery();
        query.eq(SalesPayrollItem::getCompletionId, completionId);
        query.isNull(SalesPayrollItem::getOriginalItemId);
        return salesPayrollItemMapper.exists(query);
    }

    private SalesPayrollVO replayChange(PersonnelPayoutChange change) {
        if (change.getFailureReason() != null) {
            PersonnelPayoutSnapshot snapshot = change.getAfterData();
            String code = snapshot != null && snapshot.getFailureCode() != null
                    ? snapshot.getFailureCode() : "finance.payout.generate-failed";
            String message = snapshot != null && snapshot.getFailureMessage() != null
                    ? snapshot.getFailureMessage() : change.getFailureReason();
            throw new BusinessException(code, message);
        }
        SalesPayroll payroll = super.baseMapper.selectById(change.getPayoutId());
        Assert.isNull(payroll, "finance.payout.not-found", "工资发放单不存在或已删除");
        return this.toView(payroll, true, true);
    }

    private void logGenerationFailure(LocalDate month, Long salespersonId, RuntimeException error,
            UUID requestId, String hash, boolean systemTask) {
        String code;
        String message;
        if (error instanceof BusinessException business && business.getI18nCode() != null) {
            code = business.getI18nCode();
            message = i18nHelper.getMessage(business);
        } else {
            code = "finance.payout.generate-failed";
            message = i18nHelper.getMessage(code, null, "生成工资单失败，请核对配置或来源后重试",
                    I18nContext.getCurrentLocale().getLocale());
        }
        PersonnelPayoutSnapshot failure = new PersonnelPayoutSnapshot();
        failure.setPayoutType(PersonnelEnum.PayoutType.PAYROLL.getCode());
        failure.setPayoutMonth(month);
        failure.setPayeeId(salespersonId);
        failure.setFailureCode(code);
        failure.setFailureMessage(message);
        if (systemTask) {
            changeService.appendSystemFailure(PersonnelEnum.PayoutType.PAYROLL.getCode(), month, salespersonId,
                    message, PersonnelEnum.Action.GENERATE_FAILED.getCode(), failure);
        } else {
            changeService.appendFailure(PersonnelEnum.PayoutType.PAYROLL.getCode(), month, salespersonId,
                    message, PersonnelEnum.Action.GENERATE_FAILED.getCode(), failure, requestId, hash);
        }
    }

    private SalesPayrollQueryVO normalizeQuery(SalesPayrollQueryVO query) {
        SalesPayrollQueryVO criteria = new SalesPayrollQueryVO();
        if (query == null) {
            return criteria;
        }
        criteria.setPayrollNumber(StringUtils.trimToNull(query.getPayrollNumber()));
        criteria.setSalespersonId(query.getSalespersonId());
        criteria.setSalespersonName(StringUtils.trimToNull(query.getSalespersonName()));
        criteria.setStatus(StringUtils.trimToNull(query.getStatus()));
        criteria.setOrderNumber(StringUtils.trimToNull(query.getOrderNumber()));
        criteria.setPaymentState(StringUtils.trimToNull(query.getPaymentState()));
        criteria.setPaymentStateFilter(StringUtils.trimToNull(query.getPaymentStateFilter()));
        criteria.setPayoutMonth(StringUtils.trimToNull(query.getPayoutMonth()));
        if (query.getPayoutMonth() != null) {
            if (criteria.getPayoutMonth() != null) {
                this.parseMonth(criteria.getPayoutMonth());
            }
        }
        if (criteria.getStatus() != null) {
            Assert.isNull(PersonnelEnum.Status.ofCode(criteria.getStatus()), "finance.payout.status-filter-invalid",
                    "工资发放单状态筛选无效");
        }
        if (criteria.getPaymentState() != null) {
            Assert.isNull(PersonnelEnum.PaymentState.ofCode(criteria.getPaymentState()),
                    "finance.payout.payment-state-invalid", "实付进度筛选无效");
        }
        return criteria;
    }

    private LocalDate parseMonthDate(SalesPayrollQueryVO query) {
        if (query == null || query.getPayoutMonth() == null) {
            return null;
        }
        return this.parseMonth(query.getPayoutMonth()).atDay(1);
    }

    private YearMonth parseMonth(String value) {
        Assert.isNull(value, "finance.payout.month-required", "请指定发放月份");
        try {
            return YearMonth.parse(value);
        } catch (RuntimeException e) {
            throw new BusinessException("finance.payout.month-invalid", "月份格式必须为 YYYY-MM");
        }
    }

    private void applyReceiptSummary(SalesPayrollVO view) {
        if (view.getPayoutMonth() != null) {
            YearMonth month = YearMonth.from(view.getPayoutMonth());
            view.setCompletionMonth(month.minusMonths(1).toString());
            view.setPlannedPaymentDate(month.atDay(15).toString());
        }
        PaymentOrder payment = payoutSupport.loadActivePayment(PersonnelEnum.PayoutType.PAYROLL.getCode(),
                view.getId());
        BigDecimal net = BigDecimal.ZERO;
        boolean unknown = false;
        if (payment != null) {
            List<PaymentNetStats> rows = paymentOrderMapper.selectNetStats(List.of(payment.getId()));
            PaymentNetStats stats = rows.isEmpty() ? null : rows.get(0);
            if (stats != null) {
                net = stats.getNetPaidAmount() == null ? BigDecimal.ZERO : stats.getNetPaidAmount();
                unknown = stats.getUnknownCount() != null && stats.getUnknownCount() > 0;
            }
            view.setPaymentOrderId(payment.getId());
            view.setPaymentNumber(payment.getPaymentNumber());
        }
        boolean paid = payoutSupport.existsPaid(PersonnelEnum.PayoutType.PAYROLL.getCode(), view.getId());
        boolean zero = view.getAmount() != null && view.getAmount().signum() <= 0;
        String state;
        if (zero) {
            state = PersonnelEnum.PaymentState.NO_PAYMENT.getCode();
        } else if (unknown) {
            state = PersonnelEnum.PaymentState.UNKNOWN.getCode();
        } else if (paid) {
            state = PersonnelEnum.PaymentState.PAID.getCode();
        } else {
            state = PersonnelEnum.PaymentState.PENDING.getCode();
        }
        view.setPaymentState(state);
        view.setPaidAmount(SalesPayrollServiceImpl.two(net));
        BigDecimal remaining = view.getAmount() == null ? BigDecimal.ZERO : view.getAmount().subtract(net);
        view.setRemainingAmount(remaining.signum() < 0 ? BigDecimal.ZERO : SalesPayrollServiceImpl.two(remaining));
        view.setHasUnknownTransaction(unknown);
        view.setPaidBaseSalary(paid ? SalesPayrollServiceImpl.two(view.getBaseSalary()) : SalesPayrollServiceImpl.two(BigDecimal.ZERO));
    }

    private void applyActions(SalesPayrollVO view, boolean finance) {
        boolean exec = finance && SecurityUtils.hasAuthority(PAY_EXECUTE_AUTHORITY);
        boolean zero = view.getAmount() != null && view.getAmount().signum() <= 0;
        boolean editable = PersonnelEnum.Status.DRAFT.getCode().equals(view.getStatus())
                || PersonnelEnum.Status.REJECTED.getCode().equals(view.getStatus());
        boolean accountComplete = StringUtils.isNotBlank(view.getAccountName())
                && StringUtils.isNotBlank(view.getBankName()) && StringUtils.isNotBlank(view.getAccountNo());
        view.setCanUpdateAccount(finance && editable && !zero
                && SecurityUtils.hasAuthority(UPDATE_ACCOUNT_AUTHORITY));
        view.setCanSubmit(finance && editable && !zero && accountComplete
                && SecurityUtils.hasAuthority(SUBMIT_AUTHORITY));
        view.setCanReview(finance && PersonnelEnum.Status.PENDING.getCode().equals(view.getStatus())
                && !zero && accountComplete && SecurityUtils.hasAuthority(REVIEW_AUTHORITY));
        boolean paid = PersonnelEnum.PaymentState.PAID.getCode().equals(view.getPaymentState());
        boolean unknown = Boolean.TRUE.equals(view.getHasUnknownTransaction());
        boolean approved = PersonnelEnum.Status.APPROVED.getCode().equals(view.getStatus());
        view.setCanPay(exec && approved && !zero && !paid && !unknown
                && view.getPaymentOrderId() != null && accountComplete);
        String reason = null;
        if (zero) {
            reason = "零应发无需发放";
        } else if (PersonnelEnum.Status.DRAFT.getCode().equals(view.getStatus())) {
            reason = accountComplete ? "待核对后提交复核" : "请先维护完整收款资料";
        } else if (PersonnelEnum.Status.PENDING.getCode().equals(view.getStatus())) {
            reason = "待复核";
        } else if (PersonnelEnum.Status.REJECTED.getCode().equals(view.getStatus())) {
            reason = "已退回，请补正后重新提交复核";
        } else if (paid) {
            reason = "已发放";
        } else if (unknown) {
            reason = "存在银行结果待核对记录，请先核实原交易结果";
        } else if (view.getPaymentOrderId() == null) {
            reason = "缺少有效付款单";
        } else if (!exec) {
            reason = "当前角色无付款执行权限";
        }
        view.setBlockReason(reason);
    }

    private SalesPayrollVO toView(SalesPayroll payroll, boolean detail, boolean finance) {
        SalesPayrollVO view = BeanConvertUtils.convert(payroll, SalesPayrollVO.class);
        if (view == null) {
            view = new SalesPayrollVO();
        }
        view.setId(payroll.getId());
        view.setPayrollNumber(payroll.getPayrollNumber());
        view.setPayoutMonth(payroll.getPayoutMonth());
        view.setSalespersonId(payroll.getSalespersonId());
        view.setSalespersonName(payroll.getSalespersonName());
        view.setOriginalPayrollId(payroll.getOriginalPayrollId());
        view.setSupplementReason(payroll.getSupplementReason());
        view.setSalespersonVersion(payroll.getSalespersonVersion());
        view.setBaseSalary(payroll.getBaseSalary());
        view.setCommissionAmount(payroll.getCommissionAmount());
        view.setAmount(payroll.getAmount());
        view.setStatus(payroll.getStatus());
        view.setAccountName(payroll.getAccountName());
        view.setBankName(payroll.getBankName());
        view.setAccountNo(payroll.getAccountNo());
        view.setSubmittedAt(payroll.getSubmittedAt());
        view.setReviewedBy(payroll.getReviewedBy());
        view.setReviewRoleCode(payroll.getReviewRoleCode());
        view.setReviewedAt(payroll.getReviewedAt());
        view.setRejectReason(payroll.getRejectReason());
        view.setVersion(payroll.getVersion());
        view.setCreateUser(payroll.getCreateUser());
        view.setUpdateUser(payroll.getUpdateUser());
        view.setGmtCreate(payroll.getGmtCreate());
        view.setGmtModified(payroll.getGmtModified());
        view.setIsDeleted(payroll.getIsDeleted());
        this.applyReceiptSummary(view);
        Map<Long, String> names = this.userNames(java.util.stream.Stream.of(payroll.getReviewedBy(),
                payroll.getCreateUser()).filter(Objects::nonNull).distinct().toList());
        view.setReviewerName(names.get(payroll.getReviewedBy()));
        view.setSubmitterName(payroll.getCreateUser() == null ? null : names.get(payroll.getCreateUser()));
        List<PersonnelPayoutChange> history = changeService.listByPayout(
                PersonnelEnum.PayoutType.PAYROLL.getCode(), payroll.getId());
        for (PersonnelPayoutChange change : history) {
            if (PersonnelEnum.Action.SUBMIT.getCode().equals(change.getAction())) {
                view.setSubmitterName(this.userNames(change.getCreateUser() == null ? List.of()
                        : List.of(change.getCreateUser())).get(change.getCreateUser()));
            }
        }
        boolean paid = PersonnelEnum.PaymentState.PAID.getCode().equals(view.getPaymentState());
        if (detail) {
            List<SalesPayrollItemVO> items = salesPayrollItemMapper.selectViewsByPayrollId(payroll.getId());
            for (SalesPayrollItemVO item : items) {
                item.setPaidAmount(paid ? SalesPayrollServiceImpl.two(item.getAmount())
                        : SalesPayrollServiceImpl.two(BigDecimal.ZERO));
                item.setEntitledAmount(SalesPayrollServiceImpl.two(item.getEntitledAmount()));
                item.setAmount(SalesPayrollServiceImpl.two(item.getAmount()));
            }
            view.setItems(items);
            PaymentOrder payment = payoutSupport.loadActivePayment(PersonnelEnum.PayoutType.PAYROLL.getCode(),
                    payroll.getId());
            if (payment != null) {
                boolean allowBalance = SecurityUtils.hasAuthority("finance-manager:company-account:balance-query");
                List<FundTransactionVO> transactions = new ArrayList<>();
                for (FundTransaction transaction : paymentOrderMapper.selectPaymentTransactions(payment.getId())) {
                    FundTransactionVO txnView = BeanConvertUtils.convert(transaction, FundTransactionVO.class);
                    if (!allowBalance) {
                        txnView.setBalanceBefore(null);
                        txnView.setBalanceAfter(null);
                    }
                    txnView.setAttachments(fundTransactionAttachmentService.listByTransaction(transaction.getId()));
                    transactions.add(txnView);
                }
                view.setPaymentTransactions(transactions);
            }
        }
        this.applyActions(view, finance);
        return view;
    }

    private List<PersonnelPayoutChangeVO> clistFailures(LocalDate month) {
        return changeService.listFailuresByMonth(PersonnelEnum.PayoutType.PAYROLL.getCode(), month);
    }

    private PersonnelPayoutChangeVO toChangeView(PersonnelPayoutChange record, Map<Long, String> names) {
        PersonnelPayoutChangeVO view = new PersonnelPayoutChangeVO();
        view.setId(record.getId());
        view.setGmtCreate(record.getGmtCreate());
        view.setGmtModified(record.getGmtModified());
        view.setCreateUser(record.getCreateUser());
        view.setUpdateUser(record.getUpdateUser());
        view.setIsDeleted(record.getIsDeleted());
        view.setPayoutType(record.getPayoutType());
        view.setPayoutMonth(record.getPayoutMonth());
        view.setPayeeId(record.getPayeeId());
        view.setPayoutId(record.getPayoutId());
        view.setPayoutVersion(record.getPayoutVersion());
        view.setFailureReason(record.getFailureReason());
        view.setAction(record.getAction());
        view.setOperatorRoleCode(record.getOperatorRoleCode());
        view.setBeforeData(record.getBeforeData());
        view.setAfterData(record.getAfterData());
        view.setRequestId(record.getRequestId());
        String name = record.getCreateUser() == null
                ? FinanceEnum.SYSTEM_ROLE_CODE : names.getOrDefault(record.getCreateUser(), String.valueOf(record.getCreateUser()));
        view.setOperatorName(name);
        return view;
    }

    private Map<Long, String> userNames(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new HashMap<>();
        }
        Map<Long, String> result = new HashMap<>();
        for (SysUser user : sysUserMapper.selectByIds(ids)) {
            result.put(user.getId(), StringUtils.isNotBlank(user.getRealName())
                    ? user.getRealName() : user.getUsername());
        }
        return result;
    }

    private static BigDecimal two(BigDecimal value) {
        return value == null ? null : value.setScale(2, RoundingMode.HALF_UP);
    }
}
