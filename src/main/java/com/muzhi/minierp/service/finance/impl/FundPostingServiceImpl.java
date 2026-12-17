package com.muzhi.minierp.service.finance.impl;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.muzhi.minierp.entity.finance.CompanyAccount;
import com.muzhi.minierp.entity.finance.FundTransaction;
import com.muzhi.minierp.entity.finance.SalesOrderCompletion;
import com.muzhi.minierp.entity.sales.SalesOrder;
import com.muzhi.minierp.enums.OssModelEnum;
import com.muzhi.minierp.enums.CurrencyEnum;
import com.muzhi.minierp.enums.FinanceEnum;
import com.muzhi.minierp.enums.HttpStatus;
import com.muzhi.minierp.enums.OrderEnum;
import com.muzhi.minierp.enums.PurchaseEnum;
import com.muzhi.minierp.mapper.finance.FundTransactionMapper;
import com.muzhi.minierp.mapper.finance.SalesOrderCompletionMapper;
import com.muzhi.minierp.mapper.sales.SalesOrderMapper;
import com.muzhi.minierp.model.UserPrincipal;
import com.muzhi.minierp.model.finance.AccountPostingState;
import com.muzhi.minierp.model.finance.CorrectionPosting;
import com.muzhi.minierp.model.finance.FundActor;
import com.muzhi.minierp.model.finance.FundTransactionCorrection;
import com.muzhi.minierp.model.finance.OpeningAdjustmentPosting;
import com.muzhi.minierp.model.finance.OrderSettlementPosting;
import com.muzhi.minierp.model.finance.PaymentPosting;
import com.muzhi.minierp.model.finance.RefundPosting;
import com.muzhi.minierp.model.finance.UnknownPaymentPosting;
import com.muzhi.minierp.security.SecurityUtils;
import com.muzhi.minierp.service.finance.ICompanyAccountService;
import com.muzhi.minierp.service.finance.IFundPostingService;
import com.muzhi.minierp.service.finance.IFundTransactionAttachmentService;
import com.muzhi.minierp.service.finance.ISalesOrderCompletionAttachmentService;
import com.muzhi.minierp.service.finance.FundTimePrecision;
import com.muzhi.minierp.service.finance.FundSubmissionHash;
import com.muzhi.minierp.service.finance.FundTransactionEligibility;
import com.muzhi.minierp.service.finance.PurchaseFundGuard;
import com.muzhi.minierp.util.Assert;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * <p>
 * 统一资金记账实现：先锁来源，再按账户 ID 升序加锁并重新读取余额，
 * 在同一事务内写入流水、凭证和幂等结果。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Service
@RequiredArgsConstructor
public class FundPostingServiceImpl implements IFundPostingService {

    private final FundTransactionMapper fundTransactionMapper;

    private final ICompanyAccountService companyAccountService;

    private final SalesOrderCompletionMapper salesOrderCompletionMapper;

    private final ISalesOrderCompletionAttachmentService salesOrderCompletionAttachmentService;

    private final SalesOrderMapper salesOrderMapper;

    private final FundTransactionEligibility transactionEligibility;

    private final IFundTransactionAttachmentService fundTransactionAttachmentService;

    private final PurchaseFundGuard purchaseFundGuard;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FundTransaction postOrderSettlement(OrderSettlementPosting posting) {
        Assert.isNull(posting, "finance.fund.form-required", "请提交资金记账信息");
        FundActor actor = this.requireWriter(true);
        Long completionId = this.requireId(posting.getCompletionId(), "finance.fund.source-required",
                "请指定订单完结来源");
        Long accountId = this.requireId(posting.getAccountId(), "finance.fund.account-required",
                "请选择公司账户");
        OffsetDateTime occurredAt = this.validateOccurredAt(posting.getOccurredAt());
        String reason = StringUtils.trimToNull(posting.getReason());
        String remark = StringUtils.trimToNull(posting.getRemark());
        String requestHash = posting.getRequestId() == null ? null : FundSubmissionHash.digest(posting);
        if (posting.getRequestId() != null) {
            FundTransaction existing = this.checkRequest(actor, posting.getRequestId(), requestHash);
            if (existing != null) {
                return existing;
            }
        }
        FinanceEnum.TransactionType type = FinanceEnum.TransactionType.ORDER_SETTLEMENT;
        boolean directAttachments = posting.getAttachmentIds() != null && !posting.getAttachmentIds().isEmpty();
        Assert.isTrue(directAttachments, "finance.fund.field-not-allowed",
                "订单结算凭证必须来自锁定的完结记录");
        fundTransactionMapper.lockSource(type.getCode(), completionId);
        SalesOrderCompletion snapshot = salesOrderCompletionMapper.selectById(completionId);
        Assert.isNull(snapshot, "finance.fund.source-not-found", "订单完结来源不存在或已删除");
        SalesOrder order = salesOrderMapper.selectForUpdate(snapshot.getOrderId());
        Assert.isNull(order, "order.not-found", "订单不存在或已删除");
        SalesOrderCompletion completion = salesOrderCompletionMapper.selectForUpdate(completionId);
        Assert.isNull(completion, "finance.fund.source-not-found", "订单完结来源不存在或已删除");
        boolean legacy = completion.getAutoPostAt() == null;
        Assert.isTrue(legacy, "order.posting.legacy-not-postable", "历史完结记录不参与独立入账");
        boolean completed = OrderEnum.Status.COMPLETED.getCode().equals(order.getStatus());
        Assert.isTrue(!completed, "order.posting.order-not-completed", "订单未处于已完结状态，不能入账");
        Long expectedAccountId = completion.getAccountId();
        boolean accountMismatch = expectedAccountId == null || !expectedAccountId.equals(accountId);
        Assert.isTrue(accountMismatch, "order.posting.account-mismatch",
                "入账账户必须使用完结记录锁定的公司账户");
        Long expectedOrderId = completion.getOrderId();
        boolean orderMismatch = expectedOrderId == null || !expectedOrderId.equals(order.getId());
        Assert.isTrue(orderMismatch, "finance.fund.source-conflict", "订单结算来源与订单不一致");
        boolean occurredMissing = completion.getSettledAt() == null
                || !FundTimePrecision.sameInstant(occurredAt, completion.getSettledAt());
        Assert.isTrue(occurredMissing, "order.posting.occurred-at-mismatch",
                "入账发生时间必须使用完结记录锁定的实际结算时间");
        BigDecimal amount = this.requireAmount(completion.getSettlementAmount(), true,
                "finance.fund.amount-nonnegative-invalid", "结算金额不能为负，最多两位小数");
        FundTransaction existing = this.findExistingSource(type, completionId, order.getOrderNumber(),
                order.getCustomerName(), order.getId(), accountId, amount, occurredAt, null);
        if (existing != null) {
            return existing;
        }
        String currentVersion = salesOrderMapper.selectFinanceVersion(order.getId(), accountId);
        boolean sourceChanged = completion.getPreviewVersion() == null
                || !completion.getPreviewVersion().equals(currentVersion);
        Assert.isTrue(sourceChanged, "order.posting.source-changed",
                "完结来源数据已变化，请修订并重新核对后入账");
        List<Long> accountIds = List.of(accountId);
        Map<Long, CompanyAccount> accounts = companyAccountService.lockAccounts(accountIds);
        CompanyAccount account = accounts.get(accountId);
        companyAccountService.requireEnabledForPosting(account);
        companyAccountService.requirePurposeForPosting(account, true);
        boolean accountVersionConflict = !Objects.equals(account.getVersion(), completion.getAccountVersion());
        Assert.isTrue(accountVersionConflict, "order.posting.account-version-conflict",
                "公司账户资料已变化，请修订结算账户后重试");
        Map<Long, AccountPostingState> states = this.readStates(accountIds);
        AccountPostingState state = states.get(accountId);
        companyAccountService.requireAfterOpeningForPosting(state, occurredAt);
        FundTransaction transaction = this.newBaseTransaction(type, completionId, order.getOrderNumber(), null,
                order.getId(), order.getCustomerName(), amount, occurredAt, reason, remark, null);
        transaction.setRequestId(posting.getRequestId());
        transaction.setRequestHash(requestHash);
        this.insertPosted(transaction, account, state, actor, states);
        List<Long> attachmentIds = salesOrderCompletionAttachmentService.activeAttachmentIds(completionId);
        fundTransactionAttachmentService.appendVerified(transaction.getId(), attachmentIds,
                OssModelEnum.ORDER_SETTLEMENT_VOUCHER.getPrefix());
        return fundTransactionMapper.selectById(transaction.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FundTransaction postPayment(PaymentPosting posting) {
        Assert.isNull(posting, "finance.fund.form-required", "请提交资金记账信息");
        FundActor actor = this.requireWriter(true);
        OffsetDateTime occurredAt = this.validateExpensePosting(posting, true);
        String requestHash = posting.getRequestId() == null ? null
                : FundSubmissionHash.digest(posting, FinanceEnum.TransactionType.PAYMENT);
        return this.postTypedSource(actor, FinanceEnum.TransactionType.PAYMENT, posting.getSourceId(),
                posting.getSourceNumber(), posting.getSourceDetailId(), posting.getOrderId(), posting.getCounterparty(),
                posting.getAccountId(), posting.getAmount(), occurredAt, posting.getReason(),
                posting.getRemark(), posting.getRequestId(), requestHash, posting.getAttachmentIds());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FundTransaction postPayroll(PaymentPosting posting) {
        Assert.isNull(posting, "finance.fund.form-required", "请提交资金记账信息");
        FundActor actor = this.requireWriter(true);
        OffsetDateTime occurredAt = this.validateExpensePosting(posting, false);
        String requestHash = posting.getRequestId() == null ? null
                : FundSubmissionHash.digest(posting, FinanceEnum.TransactionType.PAYROLL);
        return this.postTypedSource(actor, FinanceEnum.TransactionType.PAYROLL, posting.getSourceId(),
                posting.getSourceNumber(), posting.getSourceDetailId(), null, posting.getCounterparty(),
                posting.getAccountId(), posting.getAmount(), occurredAt, posting.getReason(),
                posting.getRemark(), posting.getRequestId(), requestHash, posting.getAttachmentIds());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FundTransaction postCommission(PaymentPosting posting) {
        Assert.isNull(posting, "finance.fund.form-required", "请提交资金记账信息");
        FundActor actor = this.requireWriter(true);
        OffsetDateTime occurredAt = this.validateExpensePosting(posting, false);
        String requestHash = posting.getRequestId() == null ? null
                : FundSubmissionHash.digest(posting, FinanceEnum.TransactionType.COMMISSION);
        return this.postTypedSource(actor, FinanceEnum.TransactionType.COMMISSION, posting.getSourceId(),
                posting.getSourceNumber(), posting.getSourceDetailId(), null, posting.getCounterparty(),
                posting.getAccountId(), posting.getAmount(), occurredAt, posting.getReason(),
                posting.getRemark(), posting.getRequestId(), requestHash, posting.getAttachmentIds());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FundTransaction postOpeningAdjustment(OpeningAdjustmentPosting posting) {
        Assert.isNull(posting, "finance.fund.form-required", "请提交期初调整信息");
        FundActor actor = this.requireWriter(false);
        this.requireRequestId(posting.getRequestId());
        Long accountId = this.requireId(posting.getAccountId(), "finance.fund.account-required",
                "请选择公司账户");
        BigDecimal amount = this.requireNonZeroAmount(posting.getAmount());
        String reason = this.requireReason(posting.getReason());
        String remark = StringUtils.trimToNull(posting.getRemark());
        String requestHash = FundSubmissionHash.digest(posting);
        FundTransaction existing = this.checkRequest(actor, posting.getRequestId(), requestHash);
        if (existing != null) {
            return existing;
        }
        List<Long> accountIds = List.of(accountId);
        Map<Long, CompanyAccount> accounts = companyAccountService.lockAccounts(accountIds);
        CompanyAccount account = accounts.get(accountId);
        companyAccountService.requireEnabledForPosting(account);
        Map<Long, AccountPostingState> states = this.readStates(accountIds);
        AccountPostingState state = states.get(accountId);
        FundTransaction transaction = this.newBaseTransaction(FinanceEnum.TransactionType.OPENING_ADJUSTMENT,
                null, "OPENING-" + state.getOpeningId(), null, null, null, amount, state.getCutoffAt(),
                reason, remark, null);
        transaction.setSourceId(transaction.getId());
        transaction.setRequestId(posting.getRequestId());
        transaction.setRequestHash(requestHash);
        this.insertPosted(transaction, account, state, actor, states);
        fundTransactionAttachmentService.append(transaction.getId(), posting.getAttachmentIds());
        return fundTransactionMapper.selectById(transaction.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FundTransaction postRefund(RefundPosting posting) {
        Assert.isNull(posting, "finance.fund.form-required", "请提交退款信息");
        FundActor actor = this.requireWriter(false);
        this.requireRequestId(posting.getRequestId());
        Long originalId = this.requireId(posting.getOriginalTransactionId(),
                "finance.fund.original-required", "请指定被退款的原资金记录");
        this.checkOptionalId(posting.getAccountId());
        BigDecimal refundAmount = this.requireAmount(posting.getAmount(), false,
                "finance.fund.amount-positive-invalid", "退款金额必须大于 0，最多两位小数");
        OffsetDateTime occurredAt = this.validateOccurredAt(posting.getOccurredAt());
        String reason = this.requireReason(posting.getReason());
        String remark = StringUtils.trimToNull(posting.getRemark());
        Assert.isEmpty(posting.getAttachmentIds(), "finance.fund.attachments-required",
                "真实退款至少需要一份凭证");
        String requestHash = FundSubmissionHash.digest(posting);
        FundTransaction existing = this.checkRequest(actor, posting.getRequestId(), requestHash);
        if (existing != null) {
            return existing;
        }
        PurchaseFundGuard.LockedPayment purchaseLock = purchaseFundGuard.beforeRefund(originalId);
        FundTransaction original = fundTransactionMapper.selectForUpdate(originalId);
        Assert.isNull(original, "finance.fund.transaction-not-found", "资金记录不存在或已删除");
        this.requireRefundable(original);
        boolean beforeOriginal = occurredAt.isBefore(original.getOccurredAt());
        Assert.isTrue(beforeOriginal, "finance.fund.refund-time-before-original", "退款时间不能早于原交易发生时间");
        List<FundTransaction> refunds = fundTransactionMapper.selectRefunds(original.getId());
        BigDecimal refunded = BigDecimal.ZERO;
        for (FundTransaction refund : refunds) {
            refunded = refunded.add(refund.getAmount().abs());
        }
        BigDecimal originalAmount = original.getAmount().abs();
        BigDecimal remaining = originalAmount.subtract(refunded);
        boolean exceeds = refundAmount.compareTo(remaining) > 0;
        Assert.isTrue(exceeds, "finance.fund.refund-exceeds", "本次退回金额超过剩余可退金额 {0}",
                remaining.setScale(2));
        Long accountId = posting.getAccountId() == null ? original.getAccountId() : posting.getAccountId();
        accountId = this.requireId(accountId, "finance.fund.account-required", "请选择公司账户");
        BigDecimal signedAmount = original.getAmount().signum() > 0
                ? refundAmount.negate()
                : refundAmount;
        boolean inflow = signedAmount.signum() > 0;
        List<Long> accountIds = List.of(accountId);
        Map<Long, CompanyAccount> accounts = companyAccountService.lockAccounts(accountIds);
        CompanyAccount account = accounts.get(accountId);
        companyAccountService.requireEnabledForPosting(account);
        companyAccountService.requirePurposeForPosting(account, inflow);
        Map<Long, AccountPostingState> states = this.readStates(accountIds);
        AccountPostingState state = states.get(accountId);
        companyAccountService.requireAfterOpeningForPosting(state, occurredAt);
        FundTransaction refund = this.newBaseTransaction(FinanceEnum.TransactionType.REFUND, null,
                original.getSourceNumber(), original.getSourceDetailId(), original.getOrderId(),
                original.getCounterparty(), signedAmount, occurredAt, reason, remark, original.getId());
        refund.setSourceId(refund.getId());
        refund.setRequestId(posting.getRequestId());
        refund.setRequestHash(requestHash);
        this.insertPosted(refund, account, state, actor, states);
        fundTransactionAttachmentService.append(refund.getId(), posting.getAttachmentIds());
        if (purchaseLock != null) {
            purchaseFundGuard.afterAdjustment(purchaseLock, PurchaseEnum.ChangeAction.FUND_REFUND,
                    refund.getId(), refundAmount, reason);
        }
        return fundTransactionMapper.selectById(refund.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FundTransactionCorrection reverse(CorrectionPosting posting) {
        Assert.isNull(posting, "finance.fund.form-required", "请提交冲正信息");
        FundActor actor = this.requireWriter(false);
        this.requireRequestId(posting.getRequestId());
        boolean correctionOnly = posting.getAccountId() != null
                || posting.getAmount() != null || posting.getOccurredAt() != null;
        Assert.isTrue(correctionOnly, "finance.fund.field-not-allowed", "冲正不能提交更正重记字段");
        Long originalId = this.requireId(posting.getOriginalTransactionId(),
                "finance.fund.original-required", "请指定被更正的原资金记录");
        String reason = this.requireReason(posting.getReason());
        String remark = StringUtils.trimToNull(posting.getRemark());
        String requestHash = FundSubmissionHash.digest(posting, FinanceEnum.TransactionType.REVERSAL);
        FundTransaction existing = this.checkRequest(actor, posting.getRequestId(), requestHash);
        if (existing != null) {
            FundTransaction replacement = fundTransactionMapper.selectByOriginalAndType(
                    existing.getOriginalTransactionId(), FinanceEnum.TransactionType.REPLACEMENT.getCode());
            return new FundTransactionCorrection(existing, replacement);
        }
        PurchaseFundGuard.LockedPayment purchaseLock = purchaseFundGuard.beforeReverse(originalId);
        FundTransaction original = this.loadCorrectable(originalId);
        Long accountId = this.requireId(original.getAccountId(), "finance.fund.account-required",
                "请选择公司账户");
        List<Long> accountIds = List.of(accountId);
        Map<Long, CompanyAccount> accounts = companyAccountService.lockAccounts(accountIds);
        CompanyAccount account = accounts.get(accountId);
        companyAccountService.requireEnabledForPosting(account);
        boolean inflow = original.getAmount().signum() > 0;
        companyAccountService.requirePurposeForPosting(account, inflow);
        Map<Long, AccountPostingState> states = this.readStates(accountIds);
        AccountPostingState state = states.get(accountId);
        companyAccountService.requireAfterOpeningForPosting(state, original.getOccurredAt());
        Long correctionEventId = IdWorker.getId();
        FundTransaction reversal = this.newBaseTransaction(FinanceEnum.TransactionType.REVERSAL, correctionEventId,
                original.getSourceNumber(), original.getSourceDetailId(), original.getOrderId(),
                original.getCounterparty(), original.getAmount().negate(), original.getOccurredAt(),
                reason, remark, original.getId());
        reversal.setRequestId(posting.getRequestId());
        reversal.setRequestHash(requestHash);
        this.insertPosted(reversal, account, state, actor, states);
        if (purchaseLock != null) {
            purchaseFundGuard.afterAdjustment(purchaseLock, PurchaseEnum.ChangeAction.FUND_REVERSE,
                    reversal.getId(), original.getAmount().abs(), reason);
        }
        return new FundTransactionCorrection(reversal, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FundTransactionCorrection correct(CorrectionPosting posting) {
        Assert.isNull(posting, "finance.fund.form-required", "请提交更正信息");
        FundActor actor = this.requireWriter(false);
        this.requireRequestId(posting.getRequestId());
        Long originalId = this.requireId(posting.getOriginalTransactionId(),
                "finance.fund.original-required", "请指定被更正的原资金记录");
        Long targetAccountId = this.requireId(posting.getAccountId(), "finance.fund.account-required",
                "请选择公司账户");
        BigDecimal correctedAmount = this.requireAmount(posting.getAmount(), false,
                "finance.fund.amount-positive-invalid", "更正金额必须大于 0，最多两位小数");
        OffsetDateTime occurredAt = this.validateOccurredAt(posting.getOccurredAt());
        String reason = this.requireReason(posting.getReason());
        String remark = StringUtils.trimToNull(posting.getRemark());
        String requestHash = FundSubmissionHash.digest(posting, FinanceEnum.TransactionType.REPLACEMENT);
        FundTransaction existing = this.checkRequest(actor, posting.getRequestId(), requestHash);
        if (existing != null) {
            FundTransaction replacement = fundTransactionMapper.selectByOriginalAndType(
                    existing.getOriginalTransactionId(), FinanceEnum.TransactionType.REPLACEMENT.getCode());
            return new FundTransactionCorrection(existing, replacement);
        }
        PurchaseFundGuard.LockedPayment purchaseLock = purchaseFundGuard.beforeCorrect(originalId,
                correctedAmount);
        FundTransaction original = this.loadCorrectable(originalId);
        Long originalAccountId = this.requireId(original.getAccountId(), "finance.fund.account-required",
                "请选择公司账户");
        BigDecimal signedReplacement = original.getAmount().signum() > 0
                ? correctedAmount
                : correctedAmount.negate();
        boolean inflow = original.getAmount().signum() > 0;
        List<Long> accountIds = List.of(originalAccountId, targetAccountId);
        Map<Long, CompanyAccount> accounts = companyAccountService.lockAccounts(accountIds);
        CompanyAccount originalAccount = accounts.get(originalAccountId);
        CompanyAccount targetAccount = accounts.get(targetAccountId);
        companyAccountService.requireEnabledForPosting(originalAccount);
        companyAccountService.requireEnabledForPosting(targetAccount);
        companyAccountService.requirePurposeForPosting(originalAccount, inflow);
        companyAccountService.requirePurposeForPosting(targetAccount, inflow);
        Map<Long, AccountPostingState> states = this.readStates(accounts.keySet());
        AccountPostingState originalState = states.get(originalAccountId);
        companyAccountService.requireAfterOpeningForPosting(originalState, original.getOccurredAt());
        AccountPostingState targetState = states.get(targetAccountId);
        companyAccountService.requireAfterOpeningForPosting(targetState, occurredAt);
        BigDecimal reversalAmount = original.getAmount().negate();
        Map<Long, BigDecimal> netAmounts = new LinkedHashMap<>();
        netAmounts.merge(originalAccountId, reversalAmount, BigDecimal::add);
        netAmounts.merge(targetAccountId, signedReplacement, BigDecimal::add);
        for (Map.Entry<Long, BigDecimal> entry : netAmounts.entrySet()) {
            AccountPostingState currentState = states.get(entry.getKey());
            BigDecimal finalBalance = currentState.getBalance().add(entry.getValue());
            boolean negative = finalBalance.signum() < 0;
            Assert.isTrue(negative, "finance.fund.balance-insufficient", "公司账户账面余额不足，请核对后重试");
        }
        Long correctionEventId = IdWorker.getId();
        FundTransaction reversal = this.newBaseTransaction(FinanceEnum.TransactionType.REVERSAL, correctionEventId,
                original.getSourceNumber(), original.getSourceDetailId(), original.getOrderId(),
                original.getCounterparty(), original.getAmount().negate(), original.getOccurredAt(),
                reason, remark, original.getId());
        reversal.setRequestId(posting.getRequestId());
        reversal.setRequestHash(requestHash);
        FundTransaction replacement = this.newBaseTransaction(FinanceEnum.TransactionType.REPLACEMENT,
                correctionEventId, original.getSourceNumber(), original.getSourceDetailId(), original.getOrderId(),
                original.getCounterparty(), signedReplacement, occurredAt, reason, remark, original.getId());
        boolean sameAccount = originalAccountId.equals(targetAccountId);
        if (sameAccount && original.getAmount().signum() > 0) {
            // 同账户收入调减时先重记增加余额，再冲正原收入，避免合法最终余额被中间负数阻断。
            this.insertPosted(replacement, targetAccount, states.get(targetAccountId), actor, states);
            this.insertPosted(reversal, originalAccount, states.get(originalAccountId), actor, states);
        } else {
            this.insertPosted(reversal, originalAccount, states.get(originalAccountId), actor, states);
            this.insertPosted(replacement, targetAccount, states.get(targetAccountId), actor, states);
        }
        if (purchaseLock != null) {
            purchaseFundGuard.afterAdjustment(purchaseLock, PurchaseEnum.ChangeAction.FUND_CORRECT,
                    replacement.getId(), correctedAmount, reason);
        }
        return new FundTransactionCorrection(reversal, replacement);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FundTransaction recordUnknown(UnknownPaymentPosting posting) {
        Assert.isNull(posting, "finance.fund.form-required", "请提交结果待核对信息");
        FundActor actor = this.requireWriter(true);
        FinanceEnum.TransactionType type = this.requireUnknownType(posting.getTransactionType());
        Long sourceId = this.requireId(posting.getSourceId(), "finance.fund.source-required", "请指定业务来源");
        String sourceNumber = this.requireSourceNumber(posting.getSourceNumber());
        this.checkOptionalId(posting.getSourceDetailId());
        this.checkOptionalId(posting.getOrderId());
        boolean orderNotAllowed = type != FinanceEnum.TransactionType.PAYMENT && posting.getOrderId() != null;
        Assert.isTrue(orderNotAllowed, "finance.fund.field-not-allowed", "工资及佣金发放不能关联销售订单");
        Long accountId = this.requireId(posting.getAccountId(), "finance.fund.account-required",
                "请选择公司账户");
        BigDecimal amount = this.requireAmount(posting.getAmount(), false,
                "finance.fund.amount-positive-invalid", "金额必须大于 0，最多两位小数");
        OffsetDateTime occurredAt = this.validateOccurredAt(posting.getOccurredAt());
        String reason = this.requireReason(posting.getReason());
        String remark = StringUtils.trimToNull(posting.getRemark());
        String counterparty = StringUtils.trimToNull(posting.getCounterparty());
        BigDecimal signedAmount = type.isExpense() ? amount.negate() : amount;
        fundTransactionMapper.lockSource(type.getCode(), sourceId);
        FundTransaction existing = this.findExistingSource(type, sourceId, sourceNumber, counterparty,
                posting.getOrderId(), accountId, signedAmount, occurredAt, posting.getSourceDetailId());
        if (existing != null) {
            return existing;
        }
        List<Long> accountIds = List.of(accountId);
        Map<Long, CompanyAccount> accounts = companyAccountService.lockAccounts(accountIds);
        CompanyAccount account = accounts.get(accountId);
        companyAccountService.requireEnabledForPosting(account);
        companyAccountService.requirePurposeForPosting(account, !type.isExpense());
        Map<Long, AccountPostingState> states = this.readStates(accountIds);
        AccountPostingState state = states.get(accountId);
        companyAccountService.requireAfterOpeningForPosting(state, occurredAt);
        FundTransaction transaction = this.newBaseTransaction(type, sourceId, sourceNumber,
                posting.getSourceDetailId(), posting.getOrderId(), counterparty,
                signedAmount, occurredAt, reason, remark, null);
        transaction.setStatus(FinanceEnum.TransactionStatus.UNKNOWN.getCode());
        transaction.setAccountId(account.getId());
        transaction.setAccountVersion(account.getVersion());
        transaction.setCreateUser(actor.userId());
        transaction.setCreateRoleCode(actor.roleCode());
        int inserted = fundTransactionMapper.insert(transaction);
        Assert.isTrue(inserted != 1, "finance.fund.save-failed", "保存资金记录失败，请重试");
        fundTransactionAttachmentService.append(transaction.getId(), posting.getAttachmentIds());
        return fundTransactionMapper.selectById(transaction.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FundTransaction confirmUnknownSuccess(Long id, Integer version) {
        FundActor actor = this.requireWriter(true);
        this.requireId(id, "finance.fund.transaction-required", "请指定待核对记录");
        this.requireVersion(version);
        FundTransaction transaction = fundTransactionMapper.selectForUpdate(id);
        Assert.isNull(transaction, "finance.fund.transaction-not-found", "资金记录不存在或已删除");
        this.requireUnknown(transaction, version);
        Long accountId = this.requireId(transaction.getAccountId(), "finance.fund.account-required",
                "请选择公司账户");
        List<Long> accountIds = List.of(accountId);
        Map<Long, CompanyAccount> accounts = companyAccountService.lockAccounts(accountIds);
        CompanyAccount account = accounts.get(accountId);
        companyAccountService.requireEnabledForPosting(account);
        FinanceEnum.TransactionType type = this.requireUnknownType(transaction.getTransactionType());
        companyAccountService.requirePurposeForPosting(account, !type.isExpense());
        Map<Long, AccountPostingState> states = this.readStates(accountIds);
        AccountPostingState state = states.get(accountId);
        companyAccountService.requireAfterOpeningForPosting(state, transaction.getOccurredAt());
        this.insertUpdatedPosted(transaction, account, state, actor);
        return fundTransactionMapper.selectById(transaction.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FundTransaction confirmUnknownFailed(Long id, Integer version, String reason) {
        FundActor actor = this.requireWriter(true);
        this.requireId(id, "finance.fund.transaction-required", "请指定待核对记录");
        this.requireVersion(version);
        FundTransaction transaction = fundTransactionMapper.selectForUpdate(id);
        Assert.isNull(transaction, "finance.fund.transaction-not-found", "资金记录不存在或已删除");
        this.requireUnknown(transaction, version);
        String failureReason = StringUtils.trimToNull(reason);
        if (failureReason != null) {
            transaction.setReason(failureReason);
        }
        transaction.setStatus(FinanceEnum.TransactionStatus.FAILED.getCode());
        transaction.setConfirmedBy(actor.userId());
        transaction.setConfirmRoleCode(actor.roleCode());
        transaction.setConfirmedAt(OffsetDateTime.now());
        int updated = fundTransactionMapper.updateById(transaction);
        Assert.isTrue(updated != 1, "finance.fund.version-conflict", "资金记录已更新，请重新读取后确认");
        return fundTransactionMapper.selectById(transaction.getId());
    }

    private FundTransaction postTypedSource(FundActor actor, FinanceEnum.TransactionType type, Long sourceId,
            String sourceNumber, Long sourceDetailId, Long orderId, String counterparty, Long accountId,
            BigDecimal positiveAmount, OffsetDateTime occurredAt, String reason, String remark, UUID requestId,
            String requestHash, List<Long> attachmentIds) {
        occurredAt = FundTimePrecision.toDatabasePrecision(occurredAt);
        if (requestId != null) {
            FundTransaction existing = this.checkRequest(actor, requestId, requestHash);
            if (existing != null) {
                return existing;
            }
        }
        fundTransactionMapper.lockSource(type.getCode(), sourceId);
        BigDecimal signedAmount = type.isExpense() ? positiveAmount.negate() : positiveAmount;
        FundTransaction existing = this.findExistingSource(type, sourceId, sourceNumber, counterparty, orderId,
                accountId, signedAmount, occurredAt, sourceDetailId);
        if (existing != null) {
            return existing;
        }
        List<Long> accountIds = List.of(accountId);
        Map<Long, CompanyAccount> accounts = companyAccountService.lockAccounts(accountIds);
        CompanyAccount account = accounts.get(accountId);
        companyAccountService.requireEnabledForPosting(account);
        companyAccountService.requirePurposeForPosting(account, !type.isExpense());
        Map<Long, AccountPostingState> states = this.readStates(accountIds);
        AccountPostingState state = states.get(accountId);
        companyAccountService.requireAfterOpeningForPosting(state, occurredAt);
        FundTransaction transaction = this.newBaseTransaction(type, sourceId, sourceNumber, sourceDetailId,
                orderId, counterparty, signedAmount, occurredAt, reason, remark, null);
        transaction.setRequestId(requestId);
        transaction.setRequestHash(requestHash);
        this.insertPosted(transaction, account, state, actor, states);
        fundTransactionAttachmentService.append(transaction.getId(), attachmentIds);
        return fundTransactionMapper.selectById(transaction.getId());
    }

    private OffsetDateTime validateExpensePosting(PaymentPosting posting, boolean allowOrder) {
        this.requireId(posting.getSourceId(), "finance.fund.source-required", "请指定业务来源");
        this.requireSourceNumber(posting.getSourceNumber());
        this.checkOptionalId(posting.getSourceDetailId());
        this.checkOptionalId(posting.getOrderId());
        Assert.isTrue(!allowOrder && posting.getOrderId() != null, "finance.fund.field-not-allowed",
                "工资及佣金发放不能关联销售订单");
        this.requireId(posting.getAccountId(), "finance.fund.account-required", "请选择公司账户");
        this.requireAmount(posting.getAmount(), false, "finance.fund.amount-positive-invalid",
                "金额必须大于 0，最多两位小数");
        return this.validateOccurredAt(posting.getOccurredAt());
    }

    private FundTransaction newBaseTransaction(FinanceEnum.TransactionType type, Long sourceId, String sourceNumber,
            Long sourceDetailId, Long orderId, String counterparty, BigDecimal amount, OffsetDateTime occurredAt,
            String reason, String remark, Long originalTransactionId) {
        FundTransaction transaction = new FundTransaction();
        transaction.setId(IdWorker.getId());
        transaction.setTransactionType(type.getCode());
        transaction.setSourceId(sourceId);
        transaction.setSourceNumber(sourceNumber);
        transaction.setSourceDetailId(sourceDetailId);
        transaction.setOrderId(orderId);
        transaction.setCounterparty(counterparty);
        transaction.setOriginalTransactionId(originalTransactionId);
        transaction.setAmount(amount);
        transaction.setOccurredAt(occurredAt);
        transaction.setReason(reason);
        transaction.setRemark(remark);
        transaction.setVersion(0);
        transaction.setIsDeleted(false);
        return transaction;
    }

    private void insertPosted(FundTransaction transaction, CompanyAccount account, AccountPostingState state,
            FundActor actor, Map<Long, AccountPostingState> states) {
        AccountPostingState next = this.fillPosting(transaction, account, state, actor, false);
        int inserted = fundTransactionMapper.insert(transaction);
        Assert.isTrue(inserted != 1, "finance.fund.save-failed", "保存资金流水失败，请重试");
        states.put(account.getId(), next);
    }

    private void insertUpdatedPosted(FundTransaction transaction, CompanyAccount account, AccountPostingState state,
            FundActor actor) {
        this.fillPosting(transaction, account, state, actor, true);
        int updated = fundTransactionMapper.updateById(transaction);
        Assert.isTrue(updated != 1, "finance.fund.version-conflict", "资金记录已更新，请重新读取后确认");
    }

    /**
     * 计算流水号、账户序号及前后余额，余额不足或为负时拒绝。
     */
    private AccountPostingState fillPosting(FundTransaction transaction, CompanyAccount account,
            AccountPostingState state, FundActor actor, boolean preserveCreator) {
        BigDecimal balanceBefore = state.getBalance();
        BigDecimal balanceAfter = balanceBefore.add(transaction.getAmount());
        boolean negative = balanceAfter.signum() < 0;
        Assert.isTrue(negative, "finance.fund.balance-insufficient", "公司账户账面余额不足，请核对后重试");
        boolean overflow = balanceAfter.compareTo(CurrencyEnum.AMOUNT_UPPER_EXCLUSIVE) >= 0;
        Assert.isTrue(overflow, "finance.fund.balance-overflow", "入账后公司账户余额超出支持范围");
        OffsetDateTime now = OffsetDateTime.now();
        long sequence = state.getLastSequence() + 1;
        transaction.setStatus(FinanceEnum.TransactionStatus.POSTED.getCode());
        transaction.setAccountId(account.getId());
        transaction.setAccountVersion(account.getVersion());
        transaction.setPostedAt(now);
        transaction.setLedgerNumber("FT-" + transaction.getId());
        transaction.setAccountSequence(sequence);
        transaction.setBalanceBefore(balanceBefore);
        transaction.setBalanceAfter(balanceAfter);
        if (!preserveCreator) {
            transaction.setCreateUser(actor.userId());
            transaction.setCreateRoleCode(actor.roleCode());
        }
        transaction.setConfirmedBy(actor.userId());
        transaction.setConfirmRoleCode(actor.roleCode());
        transaction.setConfirmedAt(now);
        AccountPostingState next = new AccountPostingState();
        next.setOpeningId(state.getOpeningId());
        next.setOpeningBalance(state.getOpeningBalance());
        next.setCutoffAt(state.getCutoffAt());
        next.setLastSequence(sequence);
        next.setBalance(balanceAfter);
        return next;
    }

    private Map<Long, AccountPostingState> readStates(Iterable<Long> accountIds) {
        Map<Long, AccountPostingState> states = new LinkedHashMap<>();
        for (Long accountId : accountIds) {
            AccountPostingState state = companyAccountService.requireOpenedState(accountId);
            states.put(accountId, state);
        }
        return states;
    }

    private FundTransaction findExistingSource(FinanceEnum.TransactionType type, Long sourceId, String sourceNumber,
            String counterparty, Long orderId, Long accountId, BigDecimal signedAmount, OffsetDateTime occurredAt,
            Long sourceDetailId) {
        FundTransaction existing = fundTransactionMapper.selectBySource(type.getCode(), sourceId);
        if (existing == null && type == FinanceEnum.TransactionType.ORDER_SETTLEMENT) {
            existing = fundTransactionMapper.selectByOrder(type.getCode(), orderId);
        }
        if (existing == null) {
            return null;
        }
        boolean same = this.sameContent(existing, sourceId, sourceNumber, counterparty, orderId, accountId,
                signedAmount, occurredAt, sourceDetailId);
        Assert.isTrue(!same, "finance.fund.source-conflict", "同一业务来源已登记不同内容的资金记录");
        return existing;
    }

    private boolean sameContent(FundTransaction existing, Long sourceId, String sourceNumber, String counterparty,
            Long orderId, Long accountId, BigDecimal signedAmount, OffsetDateTime occurredAt, Long sourceDetailId) {
        if (!Objects.equals(existing.getSourceId(), sourceId)) {
            return false;
        }
        if (!Objects.equals(existing.getSourceNumber(), sourceNumber)) {
            return false;
        }
        if (!Objects.equals(existing.getCounterparty(), counterparty)) {
            return false;
        }
        if (!Objects.equals(existing.getOrderId(), orderId)) {
            return false;
        }
        if (!Objects.equals(existing.getAccountId(), accountId)) {
            return false;
        }
        if (existing.getAmount() == null || signedAmount == null) {
            if (existing.getAmount() != null || signedAmount != null) {
                return false;
            }
        } else if (existing.getAmount().compareTo(signedAmount) != 0) {
            return false;
        }
        if (existing.getOccurredAt() == null || occurredAt == null) {
            if (existing.getOccurredAt() != null || occurredAt != null) {
                return false;
            }
        } else if (!FundTimePrecision.sameInstant(existing.getOccurredAt(), occurredAt)) {
            return false;
        }
        return Objects.equals(existing.getSourceDetailId(), sourceDetailId);
    }

    private FundTransaction checkRequest(FundActor actor, UUID requestId, String requestHash) {
        if (requestId == null) {
            return null;
        }
        Assert.isNull(actor.userId(), "finance.fund.request-required", "系统任务不能使用人工幂等标识");
        fundTransactionMapper.lockRequest(actor.userId(), requestId);
        FundTransaction existing = fundTransactionMapper.selectByRequest(actor.userId(), requestId);
        if (existing == null) {
            return null;
        }
        boolean conflict = !Objects.equals(existing.getRequestHash(), requestHash);
        Assert.isTrue(conflict, "finance.fund.request-conflict", "该提交标识已用于其他内容");
        return existing;
    }

    private FundTransaction loadCorrectable(Long id) {
        FundTransaction original = fundTransactionMapper.selectForUpdate(id);
        Assert.isNull(original, "finance.fund.transaction-not-found", "资金记录不存在或已删除");
        boolean notPosted = !FinanceEnum.TransactionStatus.POSTED.getCode().equals(original.getStatus());
        Assert.isTrue(notPosted, "finance.fund.correction-not-allowed", "只有已入账流水可以执行记账更正");
        boolean eligible = transactionEligibility.isCorrectionEligible(original);
        Assert.isTrue(!eligible, "finance.fund.correction-not-allowed", "该来源不支持记账冲正或更正重记");
        FundTransaction reversalChild = fundTransactionMapper.selectByOriginalAndType(original.getId(),
                FinanceEnum.TransactionType.REVERSAL.getCode());
        FundTransaction replacementChild = fundTransactionMapper.selectByOriginalAndType(original.getId(),
                FinanceEnum.TransactionType.REPLACEMENT.getCode());
        boolean corrected = reversalChild != null || replacementChild != null;
        Assert.isTrue(corrected, "finance.fund.correction-not-allowed", "该流水已更正，请针对当前有效记录操作");
        List<FundTransaction> refunds = fundTransactionMapper.selectRefunds(original.getId());
        Assert.isTrue(!refunds.isEmpty(), "finance.fund.correction-not-allowed", "该流水已有真实退款，不能直接更正");
        return original;
    }

    private void requireRefundable(FundTransaction original) {
        boolean notPosted = !FinanceEnum.TransactionStatus.POSTED.getCode().equals(original.getStatus());
        Assert.isTrue(notPosted, "finance.fund.refund-not-allowed", "只有已入账流水可以办理真实退款");
        FundTransaction effective = transactionEligibility.resolveEffective(original);
        boolean current = effective != null && original.getId().equals(effective.getId());
        Assert.isTrue(!current, "finance.fund.refund-not-allowed", "原流水已更正，请针对当前有效记录办理退款");
        boolean eligible = transactionEligibility.isRefundEligible(original);
        Assert.isTrue(!eligible, "finance.fund.refund-not-allowed", "该来源没有真实收付，不能办理真实退款");
    }

    private void requireUnknown(FundTransaction transaction, Integer version) {
        boolean notUnknown = !FinanceEnum.TransactionStatus.UNKNOWN.getCode().equals(transaction.getStatus());
        Assert.isTrue(notUnknown, "finance.fund.status-not-unknown", "只有结果待核对记录可以确认结果");
        boolean conflict = !Objects.equals(transaction.getVersion(), version);
        Assert.isTrue(conflict, "finance.fund.version-conflict", "资金记录已更新，请重新读取后确认");
    }

    private FinanceEnum.TransactionType requireUnknownType(String code) {
        FinanceEnum.TransactionType type = FinanceEnum.TransactionType.ofCode(code);
        boolean invalid = type == null || !type.isExpense();
        Assert.isTrue(invalid, "finance.fund.transaction-type-invalid", "资金类型不支持结果待核对登记");
        return type;
    }

    private FundActor requireWriter(boolean allowSystem) {
        UserPrincipal user = SecurityUtils.getCurrentUser();
        if (user == null) {
            if (!allowSystem) {
                throw new AccessDeniedException(HttpStatus.FORBIDDEN.getI18nCode());
            }
            return new FundActor(null, FinanceEnum.SYSTEM_ROLE_CODE);
        }
        SecurityUtils.requireFinanceRole();
        return new FundActor(user.getId(), user.getRoleCode());
    }

    private OffsetDateTime validateOccurredAt(OffsetDateTime occurredAt) {
        Assert.isNull(occurredAt, "finance.fund.occurred-at-required", "请填写实际发生时间");
        OffsetDateTime normalized = FundTimePrecision.toDatabasePrecision(occurredAt);
        boolean future = normalized.isAfter(OffsetDateTime.now());
        Assert.isTrue(future, "finance.fund.occurred-at-future", "实际发生时间不能晚于当前时间");
        return normalized;
    }

    private void requireRequestId(UUID requestId) {
        Assert.isNull(requestId, "finance.fund.request-required", "请提供本次提交的唯一标识");
    }

    private void requireVersion(Integer version) {
        boolean invalid = version == null || version < 0 || version == Integer.MAX_VALUE;
        Assert.isTrue(invalid, "finance.fund.version-required", "请提交有效的记录版本");
    }

    private Long requireId(Long id, String code, String message) {
        boolean missing = id == null || id <= 0;
        Assert.isTrue(missing, code, message);
        return id;
    }

    private void checkOptionalId(Long id) {
        if (id == null) {
            return;
        }
        boolean invalid = id <= 0;
        Assert.isTrue(invalid, "finance.fund.id-invalid", "业务 ID 必须大于 0");
    }

    private String requireSourceNumber(String sourceNumber) {
        String value = StringUtils.trimToNull(sourceNumber);
        Assert.isNull(value, "finance.fund.source-number-required", "请填写来源业务单号");
        return value;
    }

    private String requireReason(String reason) {
        String value = StringUtils.trimToNull(reason);
        Assert.isNull(value, "finance.fund.reason-required", "请填写原因或核对依据");
        return value;
    }

    private BigDecimal requireAmount(BigDecimal amount, boolean allowZero, String code, String message) {
        boolean invalid = amount == null
                || (allowZero ? amount.signum() < 0 : amount.signum() <= 0)
                || amount.compareTo(CurrencyEnum.AMOUNT_UPPER_EXCLUSIVE) >= 0
                || amount.stripTrailingZeros().scale() > 2;
        Assert.isTrue(invalid, code, message);
        return amount;
    }

    private BigDecimal requireNonZeroAmount(BigDecimal amount) {
        boolean invalid = amount == null || amount.signum() == 0
                || amount.abs().compareTo(CurrencyEnum.AMOUNT_UPPER_EXCLUSIVE) >= 0
                || amount.stripTrailingZeros().scale() > 2;
        Assert.isTrue(invalid, "finance.fund.amount-nonzero-invalid", "调整金额不能为零，最多两位小数");
        return amount;
    }
}
