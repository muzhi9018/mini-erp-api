package com.muzhi.minierp.service.finance.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.muzhi.minierp.entity.finance.AgentPayout;
import com.muzhi.minierp.entity.finance.AgentPayoutItem;
import com.muzhi.minierp.entity.finance.FundTransaction;
import com.muzhi.minierp.entity.finance.PaymentOrder;
import com.muzhi.minierp.entity.finance.PersonnelPayoutChange;
import com.muzhi.minierp.entity.finance.SalesOrderCompletion;
import com.muzhi.minierp.entity.sales.SalesOrder;
import com.muzhi.minierp.entity.system.SysUser;
import com.muzhi.minierp.entity.team.Agent;
import com.muzhi.minierp.enums.DefaultRoleEnum;
import com.muzhi.minierp.enums.FinanceEnum;
import com.muzhi.minierp.enums.PersonnelEnum;
import com.muzhi.minierp.enums.TeamEnum;
import com.muzhi.minierp.exception.BusinessException;
import com.muzhi.minierp.i18n.I18nContext;
import com.muzhi.minierp.i18n.I18nHelper;
import com.muzhi.minierp.mapper.finance.AgentPayoutItemMapper;
import com.muzhi.minierp.mapper.finance.AgentPayoutMapper;
import com.muzhi.minierp.mapper.finance.FundTransactionMapper;
import com.muzhi.minierp.mapper.finance.PaymentOrderMapper;
import com.muzhi.minierp.mapper.finance.PersonnelPayoutChangeMapper;
import com.muzhi.minierp.mapper.finance.SalesOrderCompletionMapper;
import com.muzhi.minierp.mapper.sales.SalesOrderMapper;
import com.muzhi.minierp.mapper.system.SysUserMapper;
import com.muzhi.minierp.mapper.team.AgentMapper;
import com.muzhi.minierp.model.UserPrincipal;
import com.muzhi.minierp.model.finance.PaymentNetStats;
import com.muzhi.minierp.model.finance.PersonnelPayoutItemSnapshot;
import com.muzhi.minierp.model.finance.PersonnelPayoutSnapshot;
import com.muzhi.minierp.model.finance.PersonnelPayoutSource;
import com.muzhi.minierp.security.SecurityUtils;
import com.muzhi.minierp.service.finance.IAgentPayoutService;
import com.muzhi.minierp.service.finance.ICommissionQueryService;
import com.muzhi.minierp.service.finance.IFundTransactionAttachmentService;
import com.muzhi.minierp.service.finance.IPersonnelPayoutChangeService;
import com.muzhi.minierp.service.finance.PersonnelPayoutSupport;
import com.muzhi.minierp.service.finance.PersonnelSubmissionHash;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.finance.AgentCommissionVO;
import com.muzhi.minierp.vo.finance.AgentPayoutItemVO;
import com.muzhi.minierp.vo.finance.AgentPayoutPreviewItemVO;
import com.muzhi.minierp.vo.finance.AgentPayoutPreviewVO;
import com.muzhi.minierp.vo.finance.AgentPayoutQueryVO;
import com.muzhi.minierp.vo.finance.AgentPayoutVO;
import com.muzhi.minierp.vo.finance.FundTransactionVO;
import com.muzhi.minierp.vo.finance.PersonnelPayoutActionVO;
import com.muzhi.minierp.vo.finance.PersonnelPayoutChangeVO;
import com.muzhi.minierp.vo.finance.PersonnelPayoutGenerateVO;
import com.muzhi.minierp.vo.finance.PersonnelPayoutStatVO;
import com.muzhi.minierp.vo.finance.PersonnelPayoutSupplementItemVO;
import com.muzhi.minierp.vo.finance.PersonnelPayoutSupplementVO;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * <p>
 * 代理佣金发放单业务实现：独立月结、预览、逐人事务生成、核对复核、唯一付款单及回执查询。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Service
@RequiredArgsConstructor
public class AgentPayoutServiceImpl extends ServiceImpl<AgentPayoutMapper, AgentPayout>
        implements IAgentPayoutService {

    private static final String QUERY_AUTHORITY = "finance-manager:agent-payout:query";

    private static final String GENERATE_AUTHORITY = "finance-manager:agent-payout:generate";

    private static final String UPDATE_ACCOUNT_AUTHORITY = "finance-manager:agent-payout:update-account";

    private static final String SUBMIT_AUTHORITY = "finance-manager:agent-payout:submit";

    private static final String REVIEW_AUTHORITY = "finance-manager:agent-payout:review";

    private static final String SUPPLEMENT_AUTHORITY = "finance-manager:agent-payout:supplement";

    private static final String PAY_EXECUTE_AUTHORITY = "finance-manager:payment-order:execute";

    private final AgentPayoutItemMapper agentPayoutItemMapper;

    private final AgentMapper agentMapper;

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

    private final AgentPayoutTransactionService payoutTransactionService;

    private final I18nHelper i18nHelper;

    @Override
    public IPage<AgentPayoutVO> list(AgentPayoutQueryVO query, Integer pageNum, Integer pageSize) {
        Long scope = this.queryScope();
        AgentPayoutQueryVO criteria = this.normalizeQuery(query);
        LocalDate month = this.parseMonthDate(criteria);
        Page<AgentPayoutVO> page = new Page<>(pageNum, pageSize);
        IPage<AgentPayoutVO> result = super.baseMapper.selectPayoutPage(page, criteria, month, scope);
        for (AgentPayoutVO view : result.getRecords()) {
            this.applyReceiptSummary(view);
            this.applyActions(view, scope == null);
        }
        return result;
    }

    @Override
    public PersonnelPayoutStatVO stat(AgentPayoutQueryVO query) {
        Long scope = this.queryScope();
        AgentPayoutQueryVO criteria = this.normalizeQuery(query);
        LocalDate month = this.parseMonthDate(criteria);
        PersonnelPayoutStatVO stat = super.baseMapper.selectPayoutStat(criteria, month, scope);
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
        stat.setTotalAmount(AgentPayoutServiceImpl.two(stat.getTotalAmount()));
        stat.setPaidAmount(AgentPayoutServiceImpl.two(stat.getPaidAmount()));
        stat.setRemainingAmount(AgentPayoutServiceImpl.two(stat.getRemainingAmount()));
        return stat;
    }

    @Override
    public AgentPayoutVO detail(Long id) {
        Long scope = this.queryScope();
        AgentPayout payout = super.baseMapper.selectById(id);
        boolean denied = payout == null || (scope != null && !Objects.equals(scope, payout.getAgentId()));
        Assert.isTrue(denied, "finance.payout.not-found", "佣金发放单不存在或无权查看");
        return this.toView(payout, true, scope == null);
    }

    @Override
    public AgentPayoutPreviewVO preview(String payoutMonth) {
        this.requireFinance(QUERY_AUTHORITY, "无权预览代理佣金发放");
        YearMonth month = this.parseMonth(payoutMonth);
        LocalDate monthDate = month.atDay(1);
        YearMonth completionMonth = month.minusMonths(1);
        YearMonth currentMonth = payoutSupport.currentPayoutMonth();
        boolean pending = commissionQueryService.hasPendingPosting(completionMonth);
        String monthBlockCode = null;
        String monthBlockMessage = null;
        if (month.isAfter(currentMonth)) {
            monthBlockCode = "FUTURE_MONTH";
            monthBlockMessage = "发放月 " + month + " 尚未到达，不能提前生成代理佣金";
        } else if (!completionMonth.isBefore(currentMonth)) {
            monthBlockCode = "COMPLETION_MONTH_NOT_ENDED";
            monthBlockMessage = "归属完结月 " + completionMonth + " 尚未结束，不能生成代理佣金";
        } else if (pending) {
            monthBlockCode = "PENDING_POSTING";
            monthBlockMessage = "归属完结月 " + completionMonth + " 仍有待入账或入账失败记录，不能生成代理佣金单";
        }
        AgentPayoutPreviewVO out = new AgentPayoutPreviewVO();
        out.setPayoutMonth(month.toString());
        out.setCompletionMonth(completionMonth.toString());
        out.setPlannedPaymentDate(month.atDay(15).toString());
        out.setPendingPosting(pending);
        out.setPendingPostingMessage(pending
                ? "归属完结月 " + completionMonth + " 仍有待入账或入账失败记录，不能生成代理佣金单" : null);
        List<AgentCommissionVO> formal = commissionQueryService.listFormalAgentCommissions(completionMonth);
        Map<Long, List<AgentCommissionVO>> grouped = new LinkedHashMap<>();
        for (AgentCommissionVO record : formal) {
            if (record.getAgentId() == null) {
                continue;
            }
            grouped.computeIfAbsent(record.getAgentId(), key -> new ArrayList<>()).add(record);
        }
        Map<Long, AgentPayout> existingByAgent = new HashMap<>();
        List<AgentPayout> existingNormals = super.baseMapper.selectNormalByMonth(monthDate);
        for (AgentPayout normal : existingNormals) {
            existingByAgent.put(normal.getAgentId(), normal);
        }
        List<AgentPayoutPreviewItemVO> items = new ArrayList<>();
        for (Map.Entry<Long, List<AgentCommissionVO>> entry : grouped.entrySet()) {
            Long agentId = entry.getKey();
            List<AgentCommissionVO> records = entry.getValue();
            records.sort(Comparator.comparing(AgentCommissionVO::getCompletionId));
            BigDecimal amount = BigDecimal.ZERO;
            List<AgentPayoutItemVO> previewItems = new ArrayList<>();
            String name = null;
            for (AgentCommissionVO record : records) {
                BigDecimal itemAmount = AgentPayoutServiceImpl.two(record.getAgentAmount());
                amount = amount.add(itemAmount == null ? BigDecimal.ZERO : itemAmount);
                if (name == null) {
                    name = record.getAgentName();
                }
                AgentPayoutItemVO item = new AgentPayoutItemVO();
                item.setCompletionId(record.getCompletionId());
                item.setAmount(itemAmount);
                item.setEntitledAmount(itemAmount);
                item.setOrderId(record.getOrderId());
                item.setOrderNumber(record.getOrderNumber());
                item.setCustomerName(record.getCustomerName());
                item.setSalespersonName(record.getSalespersonName());
                item.setAgentCommissionShare(record.getAgentCommissionShare());
                item.setAgentProfitShare(record.getAgentProfitShare());
                item.setCompletionTime(record.getCompletionTime());
                item.setPostedAt(record.getPostedAt());
                item.setCompletionMonth(record.getCompletionMonth());
                previewItems.add(item);
            }
            AgentPayoutPreviewItemVO previewItem = new AgentPayoutPreviewItemVO();
            AgentPayout existing = existingByAgent.get(agentId);
            previewItem.setAgentId(agentId);
            previewItem.setAgentName(existing != null ? existing.getAgentName() : name);
            previewItem.setOrderCount((long) records.size());
            previewItem.setAmount(AgentPayoutServiceImpl.two(amount));
            previewItem.setExistingPayoutAmount(existing == null ? null : AgentPayoutServiceImpl.two(existing.getAmount()));
            previewItem.setItems(previewItems);
            previewItem.setPayoutId(existing == null ? null : existing.getId());
            previewItem.setPayoutNumber(existing == null ? null : existing.getPayoutNumber());
            previewItem.setPayoutStatus(existing == null ? null : existing.getStatus());
            previewItem.setCanGenerate(existing == null && monthBlockCode == null);
            if (existing != null) {
                AgentPayoutVO existingView = this.toView(existing, false, true);
                previewItem.setPaymentState(existingView.getPaymentState());
            }
            items.add(previewItem);
        }
        out.setAgents(items);
        out.setFailures(changeService.listFailuresByMonth(
                PersonnelEnum.PayoutType.COMMISSION.getCode(), monthDate));
        out.setBlockCode(monthBlockCode);
        out.setBlockMessage(monthBlockMessage);
        out.setCanGenerate(SecurityUtils.hasAuthority(GENERATE_AUTHORITY) && monthBlockCode == null
                && items.stream().anyMatch(item -> Boolean.TRUE.equals(item.getCanGenerate())));
        return out;
    }

    @Override
    public AgentPayoutVO generate(PersonnelPayoutGenerateVO form) {
        UserPrincipal user = this.requireFinance(GENERATE_AUTHORITY, "无权生成代理佣金发放单");
        YearMonth month = this.parseMonth(form.getPayoutMonth());
        LocalDate monthDate = month.atDay(1);
        Long agentId = form.getPayeeId();
        String hash = PersonnelSubmissionHash.hash(java.util.Arrays.asList("COMMISSION_GENERATE", month.toString(), agentId,
                PersonnelSubmissionHash.amount(null)));
        try {
            AgentPayout payout = payoutTransactionService.generateOne(monthDate, agentId,
                    form.getRequestId(), hash);
            return this.toView(payout, true, true);
        } catch (RuntimeException e) {
            boolean newRequest = form.getRequestId() == null
                    || personnelPayoutChangeMapper.selectByRequest(user.getId(), form.getRequestId()) == null;
            if (newRequest) {
                this.logGenerationFailure(monthDate, agentId, e, form.getRequestId(), hash);
            }
            throw e;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AgentPayoutVO updateAccount(AgentPayoutVO form) {
        UserPrincipal user = this.requireFinance(UPDATE_ACCOUNT_AUTHORITY, "无权维护佣金收款资料");
        String accountName = StringUtils.trimToNull(form.getAccountName());
        String bankName = StringUtils.trimToNull(form.getBankName());
        String accountNo = StringUtils.trimToNull(form.getAccountNo());
        Assert.isNull(accountName, "finance.payout.account-name-required", "请填写收款户名");
        Assert.isNull(bankName, "finance.payout.bank-name-required", "请填写开户银行");
        Assert.isNull(accountNo, "finance.payout.account-no-required", "请填写收款账号");
        String hash = PersonnelSubmissionHash.hash(java.util.Arrays.asList("COMMISSION_UPDATE_ACCOUNT", form.getId(),
                form.getVersion(), accountName, bankName, accountNo));
        PersonnelPayoutChange existing = changeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null) {
            return this.replayChange(existing);
        }
        AgentPayout payout = this.lockPayout(form.getId());
        Assert.isTrue(!Objects.equals(payout.getVersion(), form.getVersion()),
                "finance.payout.version-conflict", "佣金发放单已更新，请重新读取后确认");
        boolean editable = PersonnelEnum.Status.DRAFT.getCode().equals(payout.getStatus())
                || PersonnelEnum.Status.REJECTED.getCode().equals(payout.getStatus());
        Assert.isTrue(!editable, "finance.payout.status-invalid", "只有待核对或已退回的佣金单可以维护收款资料");
        Assert.isTrue(payout.getAmount().signum() <= 0, "finance.payout.zero-no-payment",
                "零应发佣金单无需维护收款资料或发放");
        PersonnelPayoutSource beforeSource = payoutSupport.load(PersonnelEnum.PayoutType.COMMISSION.getCode(),
                payout.getId());
        List<PersonnelPayoutItemSnapshot> items = payoutSupport.commissionItems(payout.getId());
        this.updatePayout(payout, user, update -> {
            update.set(AgentPayout::getAccountName, accountName);
            update.set(AgentPayout::getBankName, bankName);
            update.set(AgentPayout::getAccountNo, accountNo);
        });
        AgentPayout refreshed = super.baseMapper.selectById(payout.getId());
        PersonnelPayoutSource afterSource = payoutSupport.load(PersonnelEnum.PayoutType.COMMISSION.getCode(),
                refreshed.getId());
        changeService.append(PersonnelEnum.PayoutType.COMMISSION.getCode(), refreshed.getPayoutMonth(),
                refreshed.getAgentId(), refreshed.getId(), refreshed.getVersion(),
                PersonnelEnum.Action.UPDATE_ACCOUNT.getCode(), payoutSupport.snapshot(beforeSource, items),
                payoutSupport.snapshot(afterSource, items), form.getRequestId(), hash);
        return this.toView(refreshed, true, true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AgentPayoutVO submit(PersonnelPayoutActionVO form) {
        UserPrincipal user = this.requireFinance(SUBMIT_AUTHORITY, "无权提交佣金复核");
        String hash = PersonnelSubmissionHash.hash(java.util.Arrays.asList("COMMISSION_SUBMIT", form.getId(), form.getVersion()));
        PersonnelPayoutChange existing = changeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null) {
            return this.replayChange(existing);
        }
        AgentPayout payout = this.lockPayout(form.getId());
        Assert.isTrue(!Objects.equals(payout.getVersion(), form.getVersion()),
                "finance.payout.version-conflict", "佣金发放单已更新，请重新读取后确认");
        boolean submittable = PersonnelEnum.Status.DRAFT.getCode().equals(payout.getStatus())
                || PersonnelEnum.Status.REJECTED.getCode().equals(payout.getStatus());
        Assert.isTrue(!submittable, "finance.payout.status-invalid", "只有待核对或已退回的佣金单可以提交复核");
        Assert.isTrue(payout.getAmount().signum() <= 0, "finance.payout.zero-no-payment",
                "零应发佣金单无需发放，不能提交复核");
        this.requireCompleteAccount(payout.getAccountName(), payout.getBankName(), payout.getAccountNo());
        PersonnelPayoutSource beforeSource = payoutSupport.load(PersonnelEnum.PayoutType.COMMISSION.getCode(),
                payout.getId());
        List<PersonnelPayoutItemSnapshot> items = payoutSupport.commissionItems(payout.getId());
        OffsetDateTime now = OffsetDateTime.now();
        this.updatePayout(payout, user, update -> {
            update.set(AgentPayout::getStatus, PersonnelEnum.Status.PENDING.getCode());
            update.set(AgentPayout::getSubmittedAt, now);
            update.set(AgentPayout::getRejectReason, null);
            update.set(AgentPayout::getReviewedBy, null);
            update.set(AgentPayout::getReviewRoleCode, null);
            update.set(AgentPayout::getReviewedAt, null);
        });
        AgentPayout refreshed = super.baseMapper.selectById(payout.getId());
        PersonnelPayoutSource afterSource = payoutSupport.load(PersonnelEnum.PayoutType.COMMISSION.getCode(),
                refreshed.getId());
        changeService.append(PersonnelEnum.PayoutType.COMMISSION.getCode(), refreshed.getPayoutMonth(),
                refreshed.getAgentId(), refreshed.getId(), refreshed.getVersion(),
                PersonnelEnum.Action.SUBMIT.getCode(), payoutSupport.snapshot(beforeSource, items),
                payoutSupport.snapshot(afterSource, items), form.getRequestId(), hash);
        return this.toView(refreshed, true, true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AgentPayoutVO reject(PersonnelPayoutActionVO form) {
        UserPrincipal user = this.requireFinance(REVIEW_AUTHORITY, "无权复核佣金发放单");
        String reason = StringUtils.trimToNull(form.getReason());
        Assert.isNull(reason, "finance.payout.reject-reason-required", "请填写退回原因");
        String hash = PersonnelSubmissionHash.hash(java.util.Arrays.asList("COMMISSION_REJECT", form.getId(), form.getVersion(),
                reason));
        PersonnelPayoutChange existing = changeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null) {
            return this.replayChange(existing);
        }
        AgentPayout payout = this.lockPayout(form.getId());
        Assert.isTrue(!Objects.equals(payout.getVersion(), form.getVersion()),
                "finance.payout.version-conflict", "佣金发放单已更新，请重新读取后确认");
        boolean pending = PersonnelEnum.Status.PENDING.getCode().equals(payout.getStatus());
        Assert.isTrue(!pending, "finance.payout.status-invalid", "只有待复核的佣金单可以退回");
        PersonnelPayoutSource beforeSource = payoutSupport.load(PersonnelEnum.PayoutType.COMMISSION.getCode(),
                payout.getId());
        List<PersonnelPayoutItemSnapshot> items = payoutSupport.commissionItems(payout.getId());
        OffsetDateTime now = OffsetDateTime.now();
        this.updatePayout(payout, user, update -> {
            update.set(AgentPayout::getStatus, PersonnelEnum.Status.REJECTED.getCode());
            update.set(AgentPayout::getRejectReason, reason);
            update.set(AgentPayout::getReviewedBy, user.getId());
            update.set(AgentPayout::getReviewRoleCode, user.getRoleCode());
            update.set(AgentPayout::getReviewedAt, now);
        });
        AgentPayout refreshed = super.baseMapper.selectById(payout.getId());
        PersonnelPayoutSource afterSource = payoutSupport.load(PersonnelEnum.PayoutType.COMMISSION.getCode(),
                refreshed.getId());
        changeService.append(PersonnelEnum.PayoutType.COMMISSION.getCode(), refreshed.getPayoutMonth(),
                refreshed.getAgentId(), refreshed.getId(), refreshed.getVersion(),
                PersonnelEnum.Action.REJECT.getCode(), payoutSupport.snapshot(beforeSource, items),
                payoutSupport.snapshot(afterSource, items), form.getRequestId(), hash);
        return this.toView(refreshed, true, true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AgentPayoutVO approve(PersonnelPayoutActionVO form) {
        UserPrincipal user = this.requireFinance(REVIEW_AUTHORITY, "无权复核佣金发放单");
        String hash = PersonnelSubmissionHash.hash(java.util.Arrays.asList("COMMISSION_APPROVE", form.getId(), form.getVersion()));
        PersonnelPayoutChange existing = changeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null) {
            return this.replayChange(existing);
        }
        AgentPayout payout = this.lockPayout(form.getId());
        Assert.isTrue(!Objects.equals(payout.getVersion(), form.getVersion()),
                "finance.payout.version-conflict", "佣金发放单已更新，请重新读取后确认");
        boolean pending = PersonnelEnum.Status.PENDING.getCode().equals(payout.getStatus());
        Assert.isTrue(!pending, "finance.payout.status-invalid", "只有待复核的佣金单可以通过复核");
        Assert.isTrue(payout.getAmount().signum() <= 0, "finance.payout.zero-no-payment",
                "零应发佣金单无需发放，不能通过复核生成付款单");
        this.requireCompleteAccount(payout.getAccountName(), payout.getBankName(), payout.getAccountNo());
        Assert.isTrue(payoutSupport.existsPaid(PersonnelEnum.PayoutType.COMMISSION.getCode(), payout.getId()),
                "finance.payout.already-paid", "该佣金单已发放，不能重复生成付款单");
        PaymentOrder existingPayment = payoutSupport.loadActivePayment(
                PersonnelEnum.PayoutType.COMMISSION.getCode(), payout.getId());
        Assert.isTrue(existingPayment != null, "finance.payout.payment-exists", "该佣金单已存在有效付款单");
        PersonnelPayoutSource beforeSource = payoutSupport.load(PersonnelEnum.PayoutType.COMMISSION.getCode(),
                payout.getId());
        List<PersonnelPayoutItemSnapshot> items = payoutSupport.commissionItems(payout.getId());
        OffsetDateTime now = OffsetDateTime.now();
        this.updatePayout(payout, user, update -> {
            update.set(AgentPayout::getStatus, PersonnelEnum.Status.APPROVED.getCode());
            update.set(AgentPayout::getReviewedBy, user.getId());
            update.set(AgentPayout::getReviewRoleCode, user.getRoleCode());
            update.set(AgentPayout::getReviewedAt, now);
            update.set(AgentPayout::getRejectReason, null);
        });
        AgentPayout refreshed = super.baseMapper.selectById(payout.getId());
        PaymentOrder payment = new PaymentOrder();
        payment.setId(IdWorker.getId());
        payment.setPaymentNumber("PO-" + payment.getId());
        payment.setSourceType(PersonnelEnum.PayoutType.COMMISSION.getCode());
        payment.setSourceId(refreshed.getId());
        payment.setPurchaseOrderId(null);
        payment.setRevisionId(null);
        payment.setPaymentStage(null);
        payment.setAmount(refreshed.getAmount());
        payment.setPayeeId(refreshed.getAgentId());
        payment.setPayeeName(refreshed.getAgentName());
        payment.setAccountName(refreshed.getAccountName());
        payment.setBankName(refreshed.getBankName());
        payment.setAccountNo(refreshed.getAccountNo());
        payment.setStatus("ACTIVE");
        payment.setVersion(0);
        payment.setIsDeleted(false);
        try {
            int inserted = paymentOrderMapper.insert(payment);
            Assert.isTrue(inserted != 1, "finance.payout.payment-save-failed", "创建佣金付款单失败，请重试");
        } catch (DuplicateKeyException e) {
            throw new BusinessException("finance.payout.payment-exists", "该佣金单已存在有效付款单", e);
        }
        PersonnelPayoutSource afterSource = payoutSupport.load(PersonnelEnum.PayoutType.COMMISSION.getCode(),
                refreshed.getId());
        PersonnelPayoutSnapshot after = payoutSupport.snapshot(afterSource, items);
        after.setPaymentOrderId(payment.getId());
        after.setPaymentNumber(payment.getPaymentNumber());
        changeService.append(PersonnelEnum.PayoutType.COMMISSION.getCode(), refreshed.getPayoutMonth(),
                refreshed.getAgentId(), refreshed.getId(), refreshed.getVersion(),
                PersonnelEnum.Action.APPROVE.getCode(), payoutSupport.snapshot(beforeSource, items),
                after, form.getRequestId(), hash);
        return this.toView(refreshed, true, true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AgentPayoutVO supplement(PersonnelPayoutSupplementVO form) {
        UserPrincipal user = this.requireFinance(SUPPLEMENT_AUTHORITY, "无权生成佣金补发单");
        String reason = StringUtils.trimToNull(form.getReason());
        Assert.isNull(reason, "finance.payout.supplement-reason-required", "请填写补发原因及依据");
        List<PersonnelPayoutSupplementItemVO> requestItems = form.getItems();
        Assert.isEmpty(requestItems, "finance.payout.supplement-items-required", "请提交至少一项补发明细");
        List<Object> hashItems = new ArrayList<>();
        for (PersonnelPayoutSupplementItemVO item : requestItems) {
            hashItems.add(java.util.Arrays.asList(item.getCompletionId(), item.getOriginalItemId(),
                    PersonnelSubmissionHash.amount(item.getAmount())));
        }
        String hash = PersonnelSubmissionHash.hash(java.util.Arrays.asList("COMMISSION_SUPPLEMENT", form.getOriginalId(),
                reason, hashItems));
        PersonnelPayoutChange existing = changeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null) {
            return this.replayChange(existing);
        }
        AgentPayout original = this.lockPayout(form.getOriginalId());
        Assert.isTrue(original.getOriginalPayoutId() != null, "finance.payout.supplement-original-invalid",
                "补发只能关联原正常佣金发放单");
        PersonnelPayoutSnapshot originalSnapshot = payoutSupport.snapshot(
                payoutSupport.load(PersonnelEnum.PayoutType.COMMISSION.getCode(), original.getId()), null);
        List<PersonnelPayoutSupplementItemVO> sorted = new ArrayList<>(requestItems);
        sorted.sort(Comparator.comparing(item -> item.getOriginalItemId() == null
                ? Long.MAX_VALUE : item.getOriginalItemId()));
        List<AgentPayoutItem> supplementItems = new ArrayList<>();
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
                    || !Objects.equals(order.getAgentId(), original.getAgentId());
            Assert.isTrue(ownerMismatch, "finance.payout.supplement-source-invalid",
                    "补发来源不属于原佣金单代理");
            BigDecimal entitlement = AgentPayoutServiceImpl.two(completion.getAgentAmount());
            Assert.isTrue(entitlement == null || entitlement.signum() <= 0,
                    "finance.payout.supplement-no-entitlement", "该来源没有可补发的冻结代理佣金");
            Long completionId = completion.getId();
            Assert.isTrue(!seenCompletions.add(completionId), "finance.payout.supplement-source-duplicate",
                    "同一补发单不能重复包含同一完结来源");
            if (requestItem.getOriginalItemId() == null) {
                fundTransactionMapper.lockSource("AGENT_PAYOUT_ITEM", completionId);
                if (this.firstItemExists(completionId)) {
                    throw new BusinessException("finance.payout.supplement-already-collected",
                            "该完结来源已被首次归集，不能再按漏计补发");
                }
                Assert.isTrue(amount.compareTo(entitlement) != 0, "finance.payout.supplement-amount-not-provable",
                        "漏计首次补发金额必须等于冻结代理佣金 {0}", entitlement);
                AgentPayoutItem item = new AgentPayoutItem();
                item.setId(IdWorker.getId());
                item.setCompletionId(completionId);
                item.setOriginalItemId(null);
                item.setAmount(amount);
                item.setIsDeleted(false);
                supplementItems.add(item);
                total = total.add(amount);
                itemSnapshots.add(this.itemSnapshot(order, completion, null, amount, entitlement));
            } else {
                AgentPayoutItem originalItem = agentPayoutItemMapper.selectForUpdate(
                        requestItem.getOriginalItemId());
                boolean originalInvalid = originalItem == null
                        || !Objects.equals(originalItem.getPayoutId(), original.getId())
                        || originalItem.getOriginalItemId() != null
                        || !Objects.equals(originalItem.getCompletionId(), completionId);
                Assert.isTrue(originalInvalid, "finance.payout.supplement-original-item-invalid",
                        "正向差额必须关联原正常佣金单的同一来源明细");
                BigDecimal allocated = originalItem.getAmount();
                LambdaQueryWrapper<AgentPayoutItem> supplementQuery = Wrappers.lambdaQuery();
                supplementQuery.eq(AgentPayoutItem::getOriginalItemId, originalItem.getId());
                List<AgentPayoutItem> existingSupplements = agentPayoutItemMapper.selectList(supplementQuery);
                for (AgentPayoutItem supplementItem : existingSupplements) {
                    allocated = allocated.add(supplementItem.getAmount());
                }
                BigDecimal remaining = entitlement.subtract(allocated);
                Assert.isTrue(amount.compareTo(remaining) > 0, "finance.payout.supplement-exceeds",
                        "本次补发金额超过该来源剩余可补发金额 {0}", remaining.setScale(2, RoundingMode.HALF_UP));
                AgentPayoutItem item = new AgentPayoutItem();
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
        AgentPayout supplement = new AgentPayout();
        supplement.setId(IdWorker.getId());
        supplement.setPayoutNumber("AP-" + supplement.getId());
        supplement.setPayoutMonth(original.getPayoutMonth());
        supplement.setAgentId(original.getAgentId());
        supplement.setAgentName(original.getAgentName());
        supplement.setOriginalPayoutId(original.getId());
        supplement.setSupplementReason(reason);
        supplement.setAmount(total);
        supplement.setStatus(PersonnelEnum.Status.DRAFT.getCode());
        supplement.setVersion(0);
        supplement.setIsDeleted(false);
        int inserted = super.baseMapper.insert(supplement);
        Assert.isTrue(inserted != 1, "finance.payout.save-failed", "保存补发佣金单失败，请重试");
        for (AgentPayoutItem item : supplementItems) {
            item.setPayoutId(supplement.getId());
            int itemInserted = agentPayoutItemMapper.insert(item);
            Assert.isTrue(itemInserted != 1, "finance.payout.save-failed", "保存补发明细失败，请重试");
        }
        AgentPayout saved = super.baseMapper.selectById(supplement.getId());
        PersonnelPayoutSource afterSource = payoutSupport.load(PersonnelEnum.PayoutType.COMMISSION.getCode(),
                saved.getId());
        changeService.append(PersonnelEnum.PayoutType.COMMISSION.getCode(), saved.getPayoutMonth(),
                saved.getAgentId(), saved.getId(), saved.getVersion(),
                PersonnelEnum.Action.SUPPLEMENT.getCode(), originalSnapshot,
                payoutSupport.snapshot(afterSource, itemSnapshots), form.getRequestId(), hash);
        return this.toView(saved, true, true);
    }

    @Override
    public IPage<PersonnelPayoutChangeVO> changes(Long id, Integer pageNum, Integer pageSize) {
        Long scope = this.queryScope();
        AgentPayout payout = super.baseMapper.selectById(id);
        boolean denied = payout == null || (scope != null && !Objects.equals(scope, payout.getAgentId()));
        Assert.isTrue(denied, "finance.payout.not-found", "佣金发放单不存在或无权查看");
        List<PersonnelPayoutChange> records = changeService.listByPayout(
                PersonnelEnum.PayoutType.COMMISSION.getCode(), id);
        Page<PersonnelPayoutChangeVO> page = new Page<>(pageNum, pageSize, records.size());
        int from = Math.min((pageNum - 1) * pageSize, records.size());
        int to = Math.min(from + pageSize, records.size());
        Map<Long, String> names = this.userNames(records.stream().map(PersonnelPayoutChange::getCreateUser)
                .filter(Objects::nonNull).distinct().toList());
        List<PersonnelPayoutChangeVO> views = new ArrayList<>();
        for (PersonnelPayoutChange record : records.subList(from, to)) {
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
            view.setOperatorName(record.getCreateUser() == null
                    ? FinanceEnum.SYSTEM_ROLE_CODE
                    : names.getOrDefault(record.getCreateUser(), String.valueOf(record.getCreateUser())));
            views.add(view);
        }
        page.setRecords(views);
        return page;
    }

    private Long queryScope() {
        Assert.isTrue(!SecurityUtils.hasAuthority(QUERY_AUTHORITY), "finance.payout.permission-denied",
                "无权查询佣金发放单");
        DefaultRoleEnum role = SecurityUtils.currentRole();
        if (role == DefaultRoleEnum.FINANCE || role == DefaultRoleEnum.ADMIN
                || role == DefaultRoleEnum.SUPER_ADMIN) {
            return null;
        }
        if (role != DefaultRoleEnum.AGENT) {
            throw new AccessDeniedException("403");
        }
        Long agentId;
        try {
            agentId = SecurityUtils.getCurrentAgent().getId();
        } catch (RuntimeException e) {
            throw new AccessDeniedException("403");
        }
        Agent agent = agentMapper.selectById(agentId);
        UserPrincipal user = SecurityUtils.getCurrentUser();
        boolean valid = agent != null && user != null && user.getId().equals(agent.getUserId())
                && TeamEnum.Status.ENABLED.getCode().equals(agent.getStatus());
        if (!valid) {
            throw new AccessDeniedException("403");
        }
        return agentId;
    }

    private UserPrincipal requireFinance(String authority, String message) {
        UserPrincipal user = SecurityUtils.getCurrentUser();
        Assert.isNull(user, "finance.payout.login-required", "请先登录后再操作");
        Assert.isTrue(!SecurityUtils.isFinanceRole(), "finance.payout.permission-denied", message);
        Assert.isTrue(!SecurityUtils.hasAuthority(authority), "finance.payout.permission-denied", message);
        return user;
    }

    private AgentPayout lockPayout(Long id) {
        AgentPayout payout = super.baseMapper.selectForUpdate(id);
        Assert.isNull(payout, "finance.payout.not-found", "佣金发放单不存在或已删除");
        return payout;
    }

    private void updatePayout(AgentPayout payout, UserPrincipal user,
            Consumer<LambdaUpdateWrapper<AgentPayout>> customizer) {
        LambdaUpdateWrapper<AgentPayout> update = Wrappers.lambdaUpdate();
        update.eq(AgentPayout::getId, payout.getId());
        update.eq(AgentPayout::getVersion, payout.getVersion());
        customizer.accept(update);
        update.set(AgentPayout::getVersion, payout.getVersion() + 1);
        int updated = super.baseMapper.update(new AgentPayout(), update);
        Assert.isTrue(updated != 1, "finance.payout.version-conflict", "佣金发放单已更新，请重新读取后确认");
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

    private boolean firstItemExists(Long completionId) {
        LambdaQueryWrapper<AgentPayoutItem> query = Wrappers.lambdaQuery();
        query.eq(AgentPayoutItem::getCompletionId, completionId);
        query.isNull(AgentPayoutItem::getOriginalItemId);
        return agentPayoutItemMapper.exists(query);
    }

    private AgentPayoutVO replayChange(PersonnelPayoutChange change) {
        if (change.getFailureReason() != null) {
            PersonnelPayoutSnapshot snapshot = change.getAfterData();
            String code = snapshot != null && snapshot.getFailureCode() != null
                    ? snapshot.getFailureCode() : "finance.payout.generate-failed";
            String message = snapshot != null && snapshot.getFailureMessage() != null
                    ? snapshot.getFailureMessage() : change.getFailureReason();
            throw new BusinessException(code, message);
        }
        AgentPayout payout = super.baseMapper.selectById(change.getPayoutId());
        Assert.isNull(payout, "finance.payout.not-found", "佣金发放单不存在或已删除");
        return this.toView(payout, true, true);
    }

    private void logGenerationFailure(LocalDate month, Long agentId, RuntimeException error,
            UUID requestId, String hash) {
        String code;
        String message;
        if (error instanceof BusinessException business && business.getI18nCode() != null) {
            code = business.getI18nCode();
            message = i18nHelper.getMessage(business);
        } else {
            code = "finance.payout.generate-failed";
            message = i18nHelper.getMessage(code, null, "生成佣金发放单失败，请核对来源后重试",
                    I18nContext.getCurrentLocale().getLocale());
        }
        PersonnelPayoutSnapshot failure = new PersonnelPayoutSnapshot();
        failure.setPayoutType(PersonnelEnum.PayoutType.COMMISSION.getCode());
        failure.setPayoutMonth(month);
        failure.setPayeeId(agentId);
        failure.setFailureCode(code);
        failure.setFailureMessage(message);
        changeService.appendFailure(PersonnelEnum.PayoutType.COMMISSION.getCode(), month, agentId,
                message, PersonnelEnum.Action.GENERATE_FAILED.getCode(), failure, requestId, hash);
    }

    private AgentPayoutQueryVO normalizeQuery(AgentPayoutQueryVO query) {
        AgentPayoutQueryVO criteria = new AgentPayoutQueryVO();
        if (query == null) {
            return criteria;
        }
        criteria.setPayoutNumber(StringUtils.trimToNull(query.getPayoutNumber()));
        criteria.setAgentId(query.getAgentId());
        criteria.setAgentName(StringUtils.trimToNull(query.getAgentName()));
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
                    "佣金发放单状态筛选无效");
        }
        if (criteria.getPaymentState() != null) {
            Assert.isNull(PersonnelEnum.PaymentState.ofCode(criteria.getPaymentState()),
                    "finance.payout.payment-state-invalid", "实付进度筛选无效");
        }
        return criteria;
    }

    private LocalDate parseMonthDate(AgentPayoutQueryVO query) {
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

    private void applyReceiptSummary(AgentPayoutVO view) {
        if (view.getPayoutMonth() != null) {
            YearMonth month = YearMonth.from(view.getPayoutMonth());
            view.setCompletionMonth(month.minusMonths(1).toString());
            view.setPlannedPaymentDate(month.atDay(15).toString());
        }
        PaymentOrder payment = payoutSupport.loadActivePayment(PersonnelEnum.PayoutType.COMMISSION.getCode(),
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
        boolean paid = payoutSupport.existsPaid(PersonnelEnum.PayoutType.COMMISSION.getCode(), view.getId());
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
        view.setPaidAmount(AgentPayoutServiceImpl.two(net));
        BigDecimal remaining = view.getAmount() == null ? BigDecimal.ZERO : view.getAmount().subtract(net);
        view.setRemainingAmount(remaining.signum() < 0 ? BigDecimal.ZERO
                : AgentPayoutServiceImpl.two(remaining));
        view.setHasUnknownTransaction(unknown);
    }

    private void applyActions(AgentPayoutVO view, boolean finance) {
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

    private AgentPayoutVO toView(AgentPayout payout, boolean detail, boolean finance) {
        AgentPayoutVO view = new AgentPayoutVO();
        view.setId(payout.getId());
        view.setPayoutNumber(payout.getPayoutNumber());
        view.setPayoutMonth(payout.getPayoutMonth());
        view.setAgentId(payout.getAgentId());
        view.setAgentName(payout.getAgentName());
        view.setOriginalPayoutId(payout.getOriginalPayoutId());
        view.setSupplementReason(payout.getSupplementReason());
        view.setAmount(payout.getAmount());
        view.setStatus(payout.getStatus());
        view.setAccountName(payout.getAccountName());
        view.setBankName(payout.getBankName());
        view.setAccountNo(payout.getAccountNo());
        view.setSubmittedAt(payout.getSubmittedAt());
        view.setReviewedBy(payout.getReviewedBy());
        view.setReviewRoleCode(payout.getReviewRoleCode());
        view.setReviewedAt(payout.getReviewedAt());
        view.setRejectReason(payout.getRejectReason());
        view.setVersion(payout.getVersion());
        view.setCreateUser(payout.getCreateUser());
        view.setUpdateUser(payout.getUpdateUser());
        view.setGmtCreate(payout.getGmtCreate());
        view.setGmtModified(payout.getGmtModified());
        view.setIsDeleted(payout.getIsDeleted());
        this.applyReceiptSummary(view);
        Map<Long, String> names = this.userNames(Stream.of(payout.getReviewedBy(), payout.getCreateUser())
                .filter(Objects::nonNull).distinct().toList());
        view.setReviewerName(names.get(payout.getReviewedBy()));
        view.setSubmitterName(payout.getCreateUser() == null ? null : names.get(payout.getCreateUser()));
        List<PersonnelPayoutChange> history = changeService.listByPayout(
                PersonnelEnum.PayoutType.COMMISSION.getCode(), payout.getId());
        for (PersonnelPayoutChange change : history) {
            if (PersonnelEnum.Action.SUBMIT.getCode().equals(change.getAction())) {
                view.setSubmitterName(this.userNames(change.getCreateUser() == null ? List.of()
                        : List.of(change.getCreateUser())).get(change.getCreateUser()));
            }
        }
        boolean paid = PersonnelEnum.PaymentState.PAID.getCode().equals(view.getPaymentState());
        if (detail) {
            List<AgentPayoutItemVO> items = agentPayoutItemMapper.selectViewsByPayoutId(payout.getId());
            for (AgentPayoutItemVO item : items) {
                item.setPaidAmount(paid ? AgentPayoutServiceImpl.two(item.getAmount())
                        : AgentPayoutServiceImpl.two(BigDecimal.ZERO));
                item.setEntitledAmount(AgentPayoutServiceImpl.two(item.getEntitledAmount()));
                item.setAmount(AgentPayoutServiceImpl.two(item.getAmount()));
            }
            view.setItems(items);
            PaymentOrder payment = payoutSupport.loadActivePayment(
                    PersonnelEnum.PayoutType.COMMISSION.getCode(), payout.getId());
            if (payment != null) {
                boolean allowBalance = SecurityUtils.hasAuthority(
                        "finance-manager:company-account:balance-query");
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
