package com.muzhi.minierp.service.finance.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.muzhi.minierp.entity.finance.FundTransaction;
import com.muzhi.minierp.entity.finance.PaymentOrder;
import com.muzhi.minierp.entity.finance.PersonnelPayoutChange;
import com.muzhi.minierp.entity.finance.ReimbursementOrder;
import com.muzhi.minierp.entity.purchase.PurchaseChange;
import com.muzhi.minierp.entity.purchase.PurchaseOrderInvoice;
import com.muzhi.minierp.entity.purchase.PurchaseOrder;
import com.muzhi.minierp.entity.purchase.PurchaseOrderReceipt;
import com.muzhi.minierp.entity.purchase.PurchaseOrderRevision;
import com.muzhi.minierp.entity.sales.SalesOrder;
import com.muzhi.minierp.entity.sales.SalesOrderProblem;
import com.muzhi.minierp.entity.sales.SalesOrderProblemChange;
import com.muzhi.minierp.entity.sales.SalesOrderProblemLossItem;
import com.muzhi.minierp.entity.sales.SalesOrderProblemRevision;
import com.muzhi.minierp.enums.DefaultRoleEnum;
import com.muzhi.minierp.exception.BusinessException;
import com.muzhi.minierp.enums.FinanceEnum;
import com.muzhi.minierp.enums.PaymentEnum;
import com.muzhi.minierp.enums.PersonnelEnum;
import com.muzhi.minierp.enums.ProblemEnum;
import com.muzhi.minierp.enums.PurchaseEnum;
import com.muzhi.minierp.enums.ReimbursementEnum;
import com.muzhi.minierp.mapper.finance.FundTransactionMapper;
import com.muzhi.minierp.mapper.finance.PaymentOrderMapper;
import com.muzhi.minierp.mapper.finance.ReimbursementOrderMapper;
import com.muzhi.minierp.mapper.purchase.PurchaseOrderMapper;
import com.muzhi.minierp.mapper.sales.SalesOrderMapper;
import com.muzhi.minierp.model.UserPrincipal;
import com.muzhi.minierp.model.finance.PaymentNetStats;
import com.muzhi.minierp.model.finance.PaymentPosting;
import com.muzhi.minierp.model.finance.PersonnelPayoutSnapshot;
import com.muzhi.minierp.model.finance.PersonnelPayoutSource;
import com.muzhi.minierp.model.finance.UnknownPaymentPosting;
import com.muzhi.minierp.model.purchase.PurchaseChangeSnapshot;
import com.muzhi.minierp.model.purchase.PurchaseFinancialSummary;
import com.muzhi.minierp.model.purchase.PurchaseLockContext;
import com.muzhi.minierp.model.sales.ProblemChangeSnapshot;
import com.muzhi.minierp.model.sales.ProblemOrderLockContext;
import com.muzhi.minierp.security.SecurityUtils;
import com.muzhi.minierp.service.finance.IFundPostingService;
import com.muzhi.minierp.service.finance.IFundTransactionAttachmentService;
import com.muzhi.minierp.service.finance.IPaymentOrderService;
import com.muzhi.minierp.service.finance.IPersonnelPayoutChangeService;
import com.muzhi.minierp.service.finance.PersonnelPayoutSupport;
import com.muzhi.minierp.service.finance.PersonnelSubmissionHash;
import com.muzhi.minierp.service.purchase.IPurchaseChangeService;
import com.muzhi.minierp.service.purchase.PurchaseSubmissionHash;
import com.muzhi.minierp.service.purchase.PurchaseSupport;
import com.muzhi.minierp.service.sales.ISalesOrderProblemChangeService;
import com.muzhi.minierp.service.sales.ISalesOrderProblemLossItemService;
import com.muzhi.minierp.service.sales.ISalesOrderProblemService;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.finance.FundTransactionVO;
import com.muzhi.minierp.vo.finance.PaymentOrderExecuteVO;
import com.muzhi.minierp.vo.finance.PaymentOrderStatVO;
import com.muzhi.minierp.vo.finance.PaymentOrderVO;
import com.muzhi.minierp.vo.finance.PurchasePayableStatVO;
import com.muzhi.minierp.vo.finance.PurchasePayableVO;
import com.muzhi.minierp.vo.purchase.PurchaseChangeVO;
import com.muzhi.minierp.vo.sales.SalesOrderProblemLossItemVO;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * <p>
 * 统一付款单查询、分笔实付执行及银行结果待核对处理服务，统一复用 F1 资金记账。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Service
@RequiredArgsConstructor
public class PaymentOrderServiceImpl extends ServiceImpl<PaymentOrderMapper, PaymentOrder>
        implements IPaymentOrderService {

    private static final String BALANCE_QUERY_AUTHORITY = "finance-manager:company-account:balance-query";

    private final PurchaseOrderMapper purchaseOrderMapper;

    private final SalesOrderMapper salesOrderMapper;

    private final ReimbursementOrderMapper reimbursementOrderMapper;

    private final FundTransactionMapper fundTransactionMapper;

    private final IFundPostingService fundPostingService;

    private final IFundTransactionAttachmentService fundTransactionAttachmentService;

    private final IPurchaseChangeService changeService;

    private final PurchaseSupport support;

    private final PersonnelPayoutSupport personnelPayoutSupport;

    private final IPersonnelPayoutChangeService personnelPayoutChangeService;

    private final ISalesOrderProblemService salesOrderProblemService;

    private final ISalesOrderProblemLossItemService salesOrderProblemLossItemService;

    private final ISalesOrderProblemChangeService salesOrderProblemChangeService;

    @Override
    public IPage<PaymentOrderVO> list(PaymentOrderVO query, Integer pageNum, Integer pageSize) {
        UserPrincipal user = support.requireUser();
        boolean finance = SecurityUtils.isFinanceRole();
        boolean hasPaymentQuery = SecurityUtils.hasAuthority(PurchaseSupport.PAYMENT_QUERY_AUTHORITY);
        Long salespersonId = !finance && hasPaymentQuery
                && SecurityUtils.currentRole() == DefaultRoleEnum.SALES
                ? support.currentEnabledSalespersonId() : null;
        String keyword = query == null ? null : StringUtils.trimToNull(query.getKeyword());
        String payeeName = query == null ? null : StringUtils.trimToNull(query.getPayeeName());
        String execStatus = query == null ? null : StringUtils.trimToNull(query.getExecutionStatus());
        Page<PaymentOrder> page = new Page<>(pageNum, pageSize);
        IPage<PaymentOrder> result = super.baseMapper.selectPaymentOrderPage(page, query, keyword, payeeName,
                execStatus, finance, hasPaymentQuery, user.getId(), salespersonId);
        List<PaymentOrderVO> views = this.buildPaymentViews(result.getRecords());
        Page<PaymentOrderVO> out = new Page<>(page.getCurrent(), page.getSize(), result.getTotal());
        out.setRecords(views);
        return out;
    }

    @Override
    public PaymentOrderStatVO stat(PaymentOrderVO query) {
        UserPrincipal user = support.requireUser();
        boolean finance = SecurityUtils.isFinanceRole();
        boolean hasPaymentQuery = SecurityUtils.hasAuthority(PurchaseSupport.PAYMENT_QUERY_AUTHORITY);
        Long salespersonId = !finance && hasPaymentQuery
                && SecurityUtils.currentRole() == DefaultRoleEnum.SALES
                ? support.currentEnabledSalespersonId() : null;
        String keyword = query == null ? null : StringUtils.trimToNull(query.getKeyword());
        String payeeName = query == null ? null : StringUtils.trimToNull(query.getPayeeName());
        String execStatus = query == null ? null : StringUtils.trimToNull(query.getExecutionStatus());
        return super.baseMapper.selectPaymentOrderStat(query, keyword, payeeName, execStatus,
                finance, hasPaymentQuery, user.getId(), salespersonId);
    }

    @Override
    public PaymentOrderVO detail(Long id) {
        PaymentOrder payment = super.baseMapper.selectById(id);
        Assert.isNull(payment, "purchase.payment.not-found", "付款单不存在");
        PurchaseOrder purchaseOrder = this.loadPurchaseOrder(payment);
        boolean readable = this.isReadable(payment, purchaseOrder);
        Assert.isTrue(!readable, "purchase.payment.not-found", "付款单不存在");
        return this.buildView(payment, purchaseOrder, true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaymentOrderVO execute(PaymentOrderExecuteVO form) {
        SecurityUtils.requireFinanceRole();
        support.requireUser();
        PaymentOrder executeSnapshot = super.baseMapper.selectById(form.getPaymentId());
        Assert.isNull(executeSnapshot, "purchase.payment.not-found", "付款单不存在");
        if (this.isPersonnelSource(executeSnapshot.getSourceType())) {
            return this.executePersonnelPayment(form, executeSnapshot);
        }
        if (this.isCompensationSource(executeSnapshot.getSourceType())) {
            return this.executeCompensationPayment(form, executeSnapshot);
        }
        String hash = this.hashExecute("EXECUTE", form);
        PurchaseChange existing = changeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null) {
            return this.replayResult(existing);
        }

        PurchaseLockContext ctx = this.lockByPaymentId(form.getPaymentId());
        PaymentOrder payment = this.requireTargetPayment(ctx, form.getPaymentId(), form.getVersion());
        this.validateExecutable(ctx, payment, form.getAmount());

        BigDecimal beforePaid = ctx.netPaidOf(payment.getId());
        PurchaseChangeSnapshot before = support.snapshotPayment(payment, beforePaid);
        long executionId = IdWorker.getId();

        PaymentPosting posting = new PaymentPosting();
        posting.setSourceId(executionId);
        posting.setSourceNumber(payment.getPaymentNumber());
        posting.setSourceDetailId(payment.getId());
        posting.setOrderId(ctx.getPurchaseOrder().getOrderId());
        posting.setCounterparty(payment.getPayeeName());
        posting.setAccountId(form.getAccountId());
        posting.setAmount(form.getAmount());
        posting.setOccurredAt(form.getOccurredAt());
        posting.setRemark(StringUtils.trimToNull(form.getRemark()));
        posting.setAttachmentIds(form.getAttachmentIds());
        FundTransaction posted = fundPostingService.postPayment(posting);

        PaymentOrder saved = this.bumpPaymentVersion(payment);
        PurchaseChangeSnapshot after = support.snapshotPayment(saved, beforePaid.add(form.getAmount()));
        after.setActionAmount(form.getAmount());
        after.setCompanyAccountId(form.getAccountId());
        after.setOccurredAt(posted.getOccurredAt());
        after.setExecutionId(executionId);
        after.setFundTransactionId(posted.getId());
        after.setRemark(StringUtils.trimToNull(form.getRemark()));
        after.setAttachmentIds(form.getAttachmentIds());
        changeService.append(ctx.getPurchaseOrder().getId(), ctx.getPurchaseOrder().getOrderId(),
                PurchaseEnum.ChangeTarget.PAYMENT, saved.getId(), saved.getVersion(),
                PurchaseEnum.ChangeAction.EXECUTE, before, after, form.getRequestId(), hash);

        PaymentOrderVO view = this.buildDetailView(saved.getId());
        view.setLatestExecutionId(executionId);
        view.setLatestTransactionId(posted.getId());
        return view;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaymentOrderVO recordUnknown(PaymentOrderExecuteVO form) {
        SecurityUtils.requireFinanceRole();
        support.requireUser();
        PaymentOrder unknownSnapshot = super.baseMapper.selectById(form.getPaymentId());
        Assert.isNull(unknownSnapshot, "purchase.payment.not-found", "付款单不存在");
        if (this.isPersonnelSource(unknownSnapshot.getSourceType())) {
            return this.recordUnknownPersonnelPayment(form, unknownSnapshot);
        }
        if (this.isCompensationSource(unknownSnapshot.getSourceType())) {
            return this.recordUnknownCompensationPayment(form, unknownSnapshot);
        }
        String hash = this.hashExecute("RECORD_UNKNOWN", form);
        PurchaseChange existing = changeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null) {
            return this.replayResult(existing);
        }

        PurchaseLockContext ctx = this.lockByPaymentId(form.getPaymentId());
        PaymentOrder payment = this.requireTargetPayment(ctx, form.getPaymentId(), form.getVersion());
        this.validateExecutable(ctx, payment, form.getAmount());

        BigDecimal beforePaid = ctx.netPaidOf(payment.getId());
        PurchaseChangeSnapshot before = support.snapshotPayment(payment, beforePaid);
        long executionId = IdWorker.getId();

        UnknownPaymentPosting posting = new UnknownPaymentPosting();
        posting.setTransactionType(FinanceEnum.TransactionType.PAYMENT.getCode());
        posting.setSourceId(executionId);
        posting.setSourceNumber(payment.getPaymentNumber());
        posting.setSourceDetailId(payment.getId());
        posting.setOrderId(ctx.getPurchaseOrder().getOrderId());
        posting.setCounterparty(payment.getPayeeName());
        posting.setAccountId(form.getAccountId());
        posting.setAmount(form.getAmount());
        posting.setOccurredAt(form.getOccurredAt());
        posting.setReason(form.getReason().strip());
        posting.setRemark(StringUtils.trimToNull(form.getRemark()));
        posting.setAttachmentIds(form.getAttachmentIds());
        FundTransaction unknown = fundPostingService.recordUnknown(posting);

        PaymentOrder saved = this.bumpPaymentVersion(payment);
        PurchaseChangeSnapshot after = support.snapshotPayment(saved, beforePaid);
        after.setActionAmount(form.getAmount());
        after.setCompanyAccountId(form.getAccountId());
        after.setOccurredAt(unknown.getOccurredAt());
        after.setExecutionId(executionId);
        after.setFundTransactionId(unknown.getId());
        after.setReason(form.getReason().strip());
        after.setRemark(StringUtils.trimToNull(form.getRemark()));
        after.setAttachmentIds(form.getAttachmentIds());
        changeService.append(ctx.getPurchaseOrder().getId(), ctx.getPurchaseOrder().getOrderId(),
                PurchaseEnum.ChangeTarget.PAYMENT, saved.getId(), saved.getVersion(),
                PurchaseEnum.ChangeAction.RECORD_UNKNOWN, before, after, form.getRequestId(), hash);

        PaymentOrderVO view = this.buildDetailView(saved.getId());
        view.setLatestExecutionId(executionId);
        view.setLatestTransactionId(unknown.getId());
        return view;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaymentOrderVO confirmUnknownSuccess(PaymentOrderExecuteVO form) {
        SecurityUtils.requireFinanceRole();
        support.requireUser();
        PaymentOrder successSnapshot = super.baseMapper.selectById(form.getPaymentId());
        Assert.isNull(successSnapshot, "purchase.payment.not-found", "付款单不存在");
        if (this.isPersonnelSource(successSnapshot.getSourceType())) {
            return this.confirmUnknownSuccessPersonnel(form, successSnapshot);
        }
        if (this.isCompensationSource(successSnapshot.getSourceType())) {
            return this.confirmUnknownSuccessCompensation(form, successSnapshot);
        }
        String hash = form.getRequestId() == null ? null
                : PurchaseSubmissionHash.hash(Arrays.asList("CONFIRM_SUCCESS", form.getPaymentId(), form.getVersion(),
                form.getTransactionId(), form.getTransactionVersion(), form.getAttachmentIds()));
        PurchaseChange existing = changeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null) {
            return this.replayResult(existing);
        }

        PurchaseLockContext ctx = this.lockByPaymentId(form.getPaymentId());
        PaymentOrder payment = this.requireTargetPayment(ctx, form.getPaymentId(), form.getVersion());
        PurchaseOrder order = ctx.getPurchaseOrder();
        PurchaseOrderRevision approved = ctx.getApprovedRevision();
        ReimbursementOrder rb = ctx.getReimbursement();
        Assert.isTrue(order.getCancelledAt() != null, "purchase.order.cancelled", "采购单已取消，不能执行此操作");
        Assert.isNull(approved, "purchase.change.not-approved", "采购尚未审批通过");
        boolean paymentActive = PurchaseEnum.PaymentStatus.ACTIVE.getCode().equals(payment.getStatus());
        Assert.isTrue(!paymentActive, "purchase.payment.not-active", "只有有效的付款单可以确认原交易成功");
        boolean sourceSupported = PaymentEnum.SourceType.REIMBURSEMENT.getCode().equals(payment.getSourceType())
                || PaymentEnum.SourceType.PURCHASE.getCode().equals(payment.getSourceType());
        Assert.isTrue(!sourceSupported, "purchase.payment.target-mismatch",
                "付款单的批准版本、收款对象或来源与当前采购不一致，不能执行支付");
        boolean targetConsistent = support.isPaymentTargetConsistent(approved, rb, payment);
        Assert.isTrue(!targetConsistent, "purchase.payment.target-mismatch",
                "付款单的批准版本、收款对象或来源与当前采购不一致，不能执行支付");

        FundTransaction targetTxn = this.verifyPaymentTransaction(payment, form.getTransactionId());
        BigDecimal txnAmount = targetTxn.getAmount().abs();
        BigDecimal beforePaid = ctx.netPaidOf(payment.getId());
        BigDecimal stageRemaining = payment.getAmount().subtract(beforePaid);
        Assert.isTrue(txnAmount.compareTo(stageRemaining) > 0, "purchase.payment.amount-exceeds-stage",
                "本次确认实付金额超过本阶段剩余可付金额 {0}", stageRemaining.setScale(2, RoundingMode.HALF_UP));
        BigDecimal payablePaid = BigDecimal.ZERO;
        for (PaymentOrder p : ctx.getPayments()) {
            payablePaid = payablePaid.add(ctx.netPaidOf(p.getId()));
        }
        BigDecimal payableRemaining = approved.getTotalAmount().subtract(payablePaid);
        Assert.isTrue(txnAmount.compareTo(payableRemaining) > 0, "purchase.payment.amount-exceeds-payable",
                "本次确认实付金额超过供应商应付未核销金额 {0}", payableRemaining.setScale(2, RoundingMode.HALF_UP));

        // 确认原交易实际成功必须已有有效支付回单或本次补充有效回单，缺失时保留 UNKNOWN 且余额不变。
        boolean hasNewAttachments = form.getAttachmentIds() != null && !form.getAttachmentIds().isEmpty();
        boolean hasExistingAttachments = fundTransactionAttachmentService.listByTransaction(targetTxn.getId())
                .stream()
                .anyMatch(file -> file != null && file.getFileSize() != null && file.getFileSize() > 0);
        Assert.isTrue(!hasNewAttachments && !hasExistingAttachments,
                "finance.fund.attachments-required", "确认原交易成功前必须已有或补充有效的银行支付回单");
        PurchaseChangeSnapshot before = support.snapshotPayment(payment, beforePaid);

        FundTransaction posted = fundPostingService.confirmUnknownSuccess(form.getTransactionId(),
                form.getTransactionVersion());
        if (hasNewAttachments) {
            fundTransactionAttachmentService.append(posted.getId(), form.getAttachmentIds());
        }

        PaymentOrder saved = this.bumpPaymentVersion(payment);
        PurchaseChangeSnapshot after = support.snapshotPayment(saved, beforePaid.add(txnAmount));
        after.setActionAmount(txnAmount);
        after.setCompanyAccountId(posted.getAccountId());
        after.setOccurredAt(posted.getOccurredAt());
        after.setExecutionId(posted.getSourceId());
        after.setFundTransactionId(posted.getId());
        after.setAttachmentIds(form.getAttachmentIds());
        changeService.append(ctx.getPurchaseOrder().getId(), ctx.getPurchaseOrder().getOrderId(),
                PurchaseEnum.ChangeTarget.PAYMENT, saved.getId(), saved.getVersion(),
                PurchaseEnum.ChangeAction.CONFIRM_SUCCESS, before, after, form.getRequestId(), hash);

        PaymentOrderVO view = this.buildDetailView(saved.getId());
        view.setLatestExecutionId(posted.getSourceId());
        view.setLatestTransactionId(posted.getId());
        return view;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaymentOrderVO confirmUnknownFailed(PaymentOrderExecuteVO form) {
        SecurityUtils.requireFinanceRole();
        support.requireUser();
        PaymentOrder failedSnapshot = super.baseMapper.selectById(form.getPaymentId());
        Assert.isNull(failedSnapshot, "purchase.payment.not-found", "付款单不存在");
        if (this.isPersonnelSource(failedSnapshot.getSourceType())) {
            return this.confirmUnknownFailedPersonnel(form, failedSnapshot);
        }
        if (this.isCompensationSource(failedSnapshot.getSourceType())) {
            return this.confirmUnknownFailedCompensation(form, failedSnapshot);
        }
        String hash = form.getRequestId() == null ? null
                : PurchaseSubmissionHash.hash(Arrays.asList("CONFIRM_FAILED", form.getPaymentId(), form.getVersion(),
                form.getTransactionId(), form.getTransactionVersion(), form.getReason().strip()));
        PurchaseChange existing = changeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null) {
            return this.replayResult(existing);
        }

        PurchaseLockContext ctx = this.lockByPaymentId(form.getPaymentId());
        PaymentOrder payment = this.requireTargetPayment(ctx, form.getPaymentId(), form.getVersion());
        this.verifyPaymentTransaction(payment, form.getTransactionId());
        BigDecimal beforePaid = ctx.netPaidOf(payment.getId());
        PurchaseChangeSnapshot before = support.snapshotPayment(payment, beforePaid);

        FundTransaction failed = fundPostingService.confirmUnknownFailed(form.getTransactionId(),
                form.getTransactionVersion(), form.getReason().strip());

        PaymentOrder saved = this.bumpPaymentVersion(payment);
        PurchaseChangeSnapshot after = support.snapshotPayment(saved, beforePaid);
        after.setExecutionId(failed.getSourceId());
        after.setFundTransactionId(failed.getId());
        after.setReason(form.getReason().strip());
        changeService.append(ctx.getPurchaseOrder().getId(), ctx.getPurchaseOrder().getOrderId(),
                PurchaseEnum.ChangeTarget.PAYMENT, saved.getId(), saved.getVersion(),
                PurchaseEnum.ChangeAction.CONFIRM_FAILED, before, after, form.getRequestId(), hash);

        PaymentOrderVO view = this.buildDetailView(saved.getId());
        view.setLatestExecutionId(failed.getSourceId());
        view.setLatestTransactionId(failed.getId());
        return view;
    }

    @Override
    public IPage<PurchaseChangeVO> changes(Long paymentId, Integer pageNum, Integer pageSize) {
        PaymentOrder payment = super.baseMapper.selectById(paymentId);
        Assert.isNull(payment, "purchase.payment.not-found", "付款单不存在");
        PurchaseOrder order = this.loadPurchaseOrder(payment);
        Assert.isTrue(!this.isReadable(payment, order), "purchase.payment.not-found", "付款单不存在");
        if (this.isPersonnelSource(payment.getSourceType())) {
            return this.listPersonnelPaymentChanges(payment, pageNum, pageSize);
        }
        if (this.isCompensationSource(payment.getSourceType())) {
            return this.listCompensationPaymentChanges(payment, pageNum, pageSize);
        }
        IPage<PurchaseChangeVO> result = changeService.listByPayment(paymentId, pageNum, pageSize,
                support.canReadSupplierBankDetails());
        result.getRecords().forEach(record -> record.setRecordType("PURCHASE"));
        return result;
    }

    private List<PaymentOrderVO> buildPaymentViews(List<PaymentOrder> payments) {
        if (payments == null || payments.isEmpty()) {
            return List.of();
        }
        List<Long> paymentIds = payments.stream().map(PaymentOrder::getId).toList();
        Map<Long, PaymentNetStats> stats = support.loadNetStats(paymentIds);
        Set<Long> reimbursementIds = new HashSet<>();
        Set<Long> purchaseOrderIds = new HashSet<>();
        for (PaymentOrder payment : payments) {
            if (payment.getPurchaseOrderId() != null) {
                purchaseOrderIds.add(payment.getPurchaseOrderId());
            }
            if (PaymentEnum.SourceType.REIMBURSEMENT.getCode().equals(payment.getSourceType())
                    && payment.getSourceId() != null) {
                reimbursementIds.add(payment.getSourceId());
            }
        }
        Map<Long, ReimbursementOrder> reimbursementById =
                new HashMap<>(support.findReimbursementsByIds(reimbursementIds));
        for (Long reimbursementId : reimbursementIds) {
            ReimbursementOrder rb = reimbursementById.get(reimbursementId);
            if (rb != null && ReimbursementEnum.SourceType.PURCHASE.getCode().equals(rb.getSourceType())
                    && rb.getSourceId() != null) {
                purchaseOrderIds.add(rb.getSourceId());
            }
        }
        Map<Long, PurchaseOrder> orderById = new HashMap<>();
        if (!purchaseOrderIds.isEmpty()) {
            for (PurchaseOrder order : purchaseOrderMapper.selectByIds(purchaseOrderIds)) {
                orderById.put(order.getId(), order);
            }
        }
        Map<Long, PurchaseOrderRevision> approvedByOrder = support.findApprovedRevisions(purchaseOrderIds);
        Map<Long, PurchaseOrderRevision> openByOrder = support.findOpenRevisions(purchaseOrderIds);
        List<Long> approvedRevisionIds = approvedByOrder.values().stream()
                .map(PurchaseOrderRevision::getId).toList();
        Map<Long, PurchaseOrderReceipt> receiptByRevision = support.findReceiptsByRevisionIds(approvedRevisionIds);
        Map<Long, PurchaseOrderInvoice> invoiceByRevision = support.findInvoicesByRevisionIds(approvedRevisionIds);
        List<PaymentOrderVO> views = new ArrayList<>();
        for (PaymentOrder payment : payments) {
            ReimbursementOrder rb = PaymentEnum.SourceType.REIMBURSEMENT.getCode().equals(payment.getSourceType())
                    ? reimbursementById.get(payment.getSourceId()) : null;
            Long purchaseOrderId = payment.getPurchaseOrderId();
            if (purchaseOrderId == null && rb != null
                    && ReimbursementEnum.SourceType.PURCHASE.getCode().equals(rb.getSourceType())) {
                purchaseOrderId = rb.getSourceId();
            }
            PurchaseOrder order = purchaseOrderId == null ? null : orderById.get(purchaseOrderId);
            PurchaseOrderRevision approved = order == null ? null : approvedByOrder.get(order.getId());
            PurchaseOrderRevision open = order == null ? null : openByOrder.get(order.getId());
            boolean pendingChange = order != null && approved != null && open != null
                    && PurchaseEnum.RevisionStatus.PENDING.getCode().equals(open.getStatus());
            PurchaseOrderReceipt receipt = approved == null ? null : receiptByRevision.get(approved.getId());
            PurchaseOrderInvoice invoice = approved == null ? null : invoiceByRevision.get(approved.getId());
            PaymentNetStats stat = stats.get(payment.getId());
            BigDecimal net = stat == null || stat.getNetPaidAmount() == null
                    ? BigDecimal.ZERO : stat.getNetPaidAmount();
            boolean unknown = stat != null && stat.getUnknownCount() != null && stat.getUnknownCount() > 0;
            views.add(support.buildPaymentView(payment, order, approved, rb, receipt, invoice,
                    net, unknown, pendingChange));
        }
        return views;
    }

    private PurchaseLockContext lockByPaymentId(Long paymentId) {
        PaymentOrder snapshot = super.baseMapper.selectById(paymentId);
        Assert.isNull(snapshot, "purchase.payment.not-found", "付款单不存在");
        Assert.isTrue(snapshot.getPurchaseOrderId() == null, "purchase.payment.target-mismatch",
                "付款单未关联采购，当前阶段暂不支持执行");
        return support.lockPurchaseChain(snapshot.getPurchaseOrderId());
    }

    private PaymentOrder requireTargetPayment(PurchaseLockContext ctx, Long paymentId, Integer expectedVersion) {
        PaymentOrder target = null;
        for (PaymentOrder candidate : ctx.getPayments()) {
            if (paymentId.equals(candidate.getId())) {
                target = candidate;
                break;
            }
        }
        Assert.isNull(target, "purchase.payment.not-found", "付款单不存在");
        boolean versionConflict = !Objects.equals(target.getVersion(), expectedVersion);
        Assert.isTrue(versionConflict, "purchase.payment.version-conflict", "付款单已更新，请重新读取后确认。");
        return target;
    }

    private void validateExecutable(PurchaseLockContext ctx, PaymentOrder payment, BigDecimal amount) {
        PurchaseOrder order = ctx.getPurchaseOrder();
        PurchaseOrderRevision approved = ctx.getApprovedRevision();
        ReimbursementOrder rb = ctx.getReimbursement();
        Assert.isTrue(order.getCancelledAt() != null, "purchase.order.cancelled", "采购单已取消，不能执行此操作");
        Assert.isNull(approved, "purchase.change.not-approved", "采购尚未审批通过");
        Assert.isTrue(ctx.hasPendingChange(), "purchase.change.pending-paused", "采购存在待审批变更，下游操作已暂停");
        boolean active = PurchaseEnum.PaymentStatus.ACTIVE.getCode().equals(payment.getStatus());
        Assert.isTrue(!active, "purchase.payment.not-active", "只有有效的付款单可以执行支付");
        PaymentEnum.SourceType sourceType = PaymentEnum.SourceType.ofCode(payment.getSourceType());
        if (sourceType == PaymentEnum.SourceType.REIMBURSEMENT) {
            boolean rbApproved = rb != null
                    && ReimbursementEnum.Status.APPROVED.getCode().equals(rb.getStatus());
            Assert.isTrue(!rbApproved, "purchase.payment.reimbursement-not-approved", "来源报销单尚未通过财务核对");
            boolean targetConsistent = support.isPaymentTargetConsistent(approved, rb, payment);
            Assert.isTrue(!targetConsistent, "purchase.payment.target-mismatch",
                    "付款单的批准版本、收款对象或来源与当前采购不一致，不能执行支付");
        } else if (sourceType == PaymentEnum.SourceType.PURCHASE) {
            PaymentEnum.PaymentStage stage = PaymentEnum.PaymentStage.ofCode(payment.getPaymentStage());
            Assert.isTrue(stage == null || !stage.isSupplierStage(), "purchase.payment.target-mismatch",
                    "付款单的批准版本、收款对象或来源与当前采购不一致，不能执行支付");
            boolean targetConsistent = support.isPaymentTargetConsistent(approved, rb, payment);
            Assert.isTrue(!targetConsistent, "purchase.payment.target-mismatch",
                    "付款单的批准版本、收款对象或来源与当前采购不一致，不能执行支付");
            PurchaseOrderReceipt receipt = support.findReceiptByRevision(approved.getId());
            PurchaseOrderInvoice invoice = support.findInvoiceByRevision(approved.getId());
            boolean conditionMet = support.isSupplierStageConditionMet(approved, stage, receipt, invoice);
            Assert.isTrue(!conditionMet, "purchase.payment.condition-not-met",
                    "当前付款阶段的验收或票据条件未满足，不能执行支付");
        } else {
            Assert.isTrue(true, "purchase.payment.target-mismatch",
                    "付款单的批准版本、收款对象或来源与当前采购不一致，不能执行支付");
        }
        Assert.isTrue(ctx.hasUnknown(payment.getId()), "purchase.payment.unknown-pending",
                "存在银行结果待核对记录，请先核实原交易结果");
        BigDecimal planned = BigDecimal.ZERO;
        for (PaymentOrder candidate : ctx.getPayments()) {
            if (PurchaseEnum.PaymentStatus.ACTIVE.getCode().equals(candidate.getStatus())) {
                planned = planned.add(candidate.getAmount());
            }
        }
        Assert.isTrue(planned.compareTo(approved.getTotalAmount()) > 0, "purchase.payment.planned-exceeds-payable",
                "各阶段计划付款合计超过供应商应付全额");

        BigDecimal stagePaid = ctx.netPaidOf(payment.getId());
        BigDecimal stageRemaining = payment.getAmount().subtract(stagePaid);
        boolean exceedsStage = amount.compareTo(stageRemaining) > 0;
        Assert.isTrue(exceedsStage, "purchase.payment.amount-exceeds-stage",
                "本次实付金额超过本阶段剩余可付金额 {0}", stageRemaining.setScale(2, RoundingMode.HALF_UP));

        BigDecimal payablePaid = BigDecimal.ZERO;
        for (PaymentOrder p : ctx.getPayments()) {
            payablePaid = payablePaid.add(ctx.netPaidOf(p.getId()));
        }
        BigDecimal payableRemaining = approved.getTotalAmount().subtract(payablePaid);
        boolean exceedsPayable = amount.compareTo(payableRemaining) > 0;
        Assert.isTrue(exceedsPayable, "purchase.payment.amount-exceeds-payable",
                "本次实付金额超过供应商应付未核销金额 {0}", payableRemaining.setScale(2, RoundingMode.HALF_UP));
    }

    private FundTransaction verifyPaymentTransaction(PaymentOrder payment, Long transactionId) {
        FundTransaction txn = fundTransactionMapper.selectById(transactionId);
        Assert.isNull(txn, "finance.fund.transaction-not-found", "资金记录不存在或已删除");
        boolean belongs = FinanceEnum.TransactionType.PAYMENT.getCode().equals(txn.getTransactionType())
                && payment.getId().equals(txn.getSourceDetailId())
                && Objects.equals(payment.getPaymentNumber(), txn.getSourceNumber());
        Assert.isTrue(!belongs, "purchase.payment.transaction-mismatch", "资金记录不属于当前付款单");
        return txn;
    }

    private PaymentOrder bumpPaymentVersion(PaymentOrder payment) {
        PaymentOrder patch = new PaymentOrder();
        patch.setId(payment.getId());
        patch.setVersion(payment.getVersion());
        patch.setStatus(payment.getStatus());
        int updated = super.baseMapper.updateById(patch);
        Assert.isTrue(updated != 1, "purchase.payment.version-conflict", "付款单已更新，请重新读取后确认。");
        return super.baseMapper.selectById(payment.getId());
    }

    private PaymentOrderVO replayResult(PurchaseChange existing) {
        PaymentOrderVO view = this.buildDetailView(existing.getTargetId());
        if (existing.getAfterData() != null) {
            view.setLatestExecutionId(existing.getAfterData().getExecutionId());
            view.setLatestTransactionId(existing.getAfterData().getFundTransactionId());
        }
        return view;
    }

    /**
     * 供已通过写入鉴权的执行、待核对确认及幂等重放返回本次付款结果，避免强依赖额外查询权限。
     */
    private PaymentOrderVO buildDetailView(Long paymentId) {
        PaymentOrder payment = super.baseMapper.selectById(paymentId);
        Assert.isNull(payment, "purchase.payment.not-found", "付款单不存在");
        PurchaseOrder order = this.loadPurchaseOrder(payment);
        return this.buildView(payment, order, true);
    }

    private PurchaseOrder loadPurchaseOrder(PaymentOrder payment) {
        if (payment == null) {
            return null;
        }
        if (payment.getPurchaseOrderId() != null) {
            return purchaseOrderMapper.selectById(payment.getPurchaseOrderId());
        }
        if (PaymentEnum.SourceType.REIMBURSEMENT.getCode().equals(payment.getSourceType())
                && payment.getSourceId() != null) {
            ReimbursementOrder rb = reimbursementOrderMapper.selectById(payment.getSourceId());
            if (rb != null && ReimbursementEnum.SourceType.PURCHASE.getCode().equals(rb.getSourceType())
                    && rb.getSourceId() != null) {
                return purchaseOrderMapper.selectById(rb.getSourceId());
            }
        }
        return null;
    }

    private boolean isReadable(PaymentOrder payment, PurchaseOrder order) {
        boolean hasPaymentQuery = SecurityUtils.hasAuthority(PurchaseSupport.PAYMENT_QUERY_AUTHORITY);
        if (this.isPersonnelSource(payment.getSourceType())
                || this.isCompensationSource(payment.getSourceType())) {
            return SecurityUtils.isFinanceRole() && hasPaymentQuery;
        }
        boolean hasPayableQuery = SecurityUtils.hasAuthority(PurchaseSupport.PAYABLE_QUERY_AUTHORITY);
        if (hasPaymentQuery || hasPayableQuery) {
            if (SecurityUtils.isFinanceRole()) {
                return true;
            }
            return this.isOwnEmployeePayment(payment) || support.isPurchaseReadable(order);
        }
        // 仅报销查询权限在付款入口只允许访问本人员工报销付款单，不得访问供应商付款或他人员工付款。
        return this.isOwnEmployeePayment(payment);
    }

    private boolean isOwnEmployeePayment(PaymentOrder payment) {
        UserPrincipal user = SecurityUtils.getCurrentUser();
        return user != null
                && PaymentEnum.SourceType.REIMBURSEMENT.getCode().equals(payment.getSourceType())
                && user.getId().equals(payment.getPayeeId());
    }

    private PaymentOrderVO buildView(PaymentOrder payment, PurchaseOrder order, boolean includeTransactions) {
        ReimbursementOrder rb = null;
        if (PaymentEnum.SourceType.REIMBURSEMENT.getCode().equals(payment.getSourceType())
                && payment.getSourceId() != null) {
            rb = reimbursementOrderMapper.selectById(payment.getSourceId());
        }
        PurchaseOrderRevision approved = order == null ? null : support.findApprovedRevision(order.getId());
        PurchaseOrderRevision open = order == null ? null : support.findOpenRevision(order.getId());
        boolean pendingChange = order != null && approved != null && open != null
                && PurchaseEnum.RevisionStatus.PENDING.getCode().equals(open.getStatus());
        PurchaseOrderReceipt receipt = approved == null ? null : support.findReceiptByRevision(approved.getId());
        PurchaseOrderInvoice invoice = approved == null ? null : support.findInvoiceByRevision(approved.getId());

        Map<Long, PaymentNetStats> stats = support.loadNetStats(List.of(payment.getId()));
        PaymentNetStats stat = stats.get(payment.getId());
        BigDecimal net = stat == null || stat.getNetPaidAmount() == null ? BigDecimal.ZERO : stat.getNetPaidAmount();
        boolean unknown = stat != null && stat.getUnknownCount() != null && stat.getUnknownCount() > 0;
        PaymentOrderVO view = support.buildPaymentView(payment, order, approved, rb, receipt, invoice,
                net, unknown, pendingChange);

        if (includeTransactions) {
            List<FundTransaction> txns = super.baseMapper.selectPaymentTransactions(payment.getId());
            boolean allowBalance = SecurityUtils.hasAuthority(BALANCE_QUERY_AUTHORITY);
            List<FundTransactionVO> txnViews = new ArrayList<>();
            for (FundTransaction txn : txns) {
                FundTransactionVO tv = BeanConvertUtils.convert(txn, FundTransactionVO.class);
                if (!allowBalance) {
                    tv.setBalanceBefore(null);
                    tv.setBalanceAfter(null);
                }
                tv.setAttachments(fundTransactionAttachmentService.listByTransaction(txn.getId()));
                txnViews.add(tv);
            }
            view.setTransactions(txnViews);
        }
        return view;
    }

    @Override
    public IPage<PurchasePayableVO> listPayables(PurchasePayableVO query, Integer pageNum, Integer pageSize) {
        UserPrincipal user = support.requireUser();
        boolean finance = SecurityUtils.isFinanceRole();
        Long salespersonId = !finance && SecurityUtils.currentRole() == DefaultRoleEnum.SALES
                ? support.currentEnabledSalespersonId() : null;
        if (query != null) {
            query.setSupplierName(StringUtils.trimToNull(query.getSupplierName()));
        }
        String keyword = query == null ? null : StringUtils.trimToNull(query.getKeyword());
        String writeoffStatus = query == null ? null : StringUtils.trimToNull(query.getWriteoffStatus());
        Page<PurchaseOrder> page = new Page<>(pageNum, pageSize);
        IPage<PurchaseOrder> result = super.baseMapper.selectPayablePage(page, query, keyword, writeoffStatus,
                finance, user.getId(), salespersonId);
        List<PurchasePayableVO> views = this.buildPayableViews(result.getRecords());
        Page<PurchasePayableVO> out = new Page<>(page.getCurrent(), page.getSize(), result.getTotal());
        out.setRecords(views);
        return out;
    }

    @Override
    public PurchasePayableStatVO statPayables(PurchasePayableVO query) {
        UserPrincipal user = support.requireUser();
        boolean finance = SecurityUtils.isFinanceRole();
        Long salespersonId = !finance && SecurityUtils.currentRole() == DefaultRoleEnum.SALES
                ? support.currentEnabledSalespersonId() : null;
        if (query != null) {
            query.setSupplierName(StringUtils.trimToNull(query.getSupplierName()));
        }
        String keyword = query == null ? null : StringUtils.trimToNull(query.getKeyword());
        String writeoffStatus = query == null ? null : StringUtils.trimToNull(query.getWriteoffStatus());
        return super.baseMapper.selectPayableStat(query, keyword, writeoffStatus,
                finance, user.getId(), salespersonId);
    }

    @Override
    public PurchasePayableVO payableDetail(Long purchaseOrderId) {
        PurchaseOrder order = support.requireReadablePurchase(purchaseOrderId);
        PurchaseOrderRevision approved = support.findApprovedRevision(order.getId());
        Assert.isNull(approved, "purchase.payable.not-found", "供应商应付不存在");
        return this.buildPayableViews(List.of(order)).get(0);
    }

    private List<PurchasePayableVO> buildPayableViews(List<PurchaseOrder> orders) {
        if (orders == null || orders.isEmpty()) {
            return List.of();
        }
        List<Long> orderIds = orders.stream().map(PurchaseOrder::getId).toList();
        Map<Long, PurchaseOrderRevision> approvedByOrder = support.findApprovedRevisions(orderIds);
        Map<Long, PurchaseOrderRevision> openByOrder = support.findOpenRevisions(orderIds);
        Map<Long, List<PaymentOrder>> paymentsByPurchase = support.findPaymentsByPurchaseOrderIds(orderIds);
        List<Long> paymentIds = paymentsByPurchase.values().stream()
                .flatMap(List::stream).map(PaymentOrder::getId).toList();
        Map<Long, PaymentNetStats> stats = support.loadNetStats(paymentIds);
        Map<Long, ReimbursementOrder> activeRbByPurchase =
                support.findActiveReimbursementsByPurchaseOrderIds(orderIds);
        Set<Long> allReimbursementIds = new HashSet<>(activeRbByPurchase.values().stream()
                .map(ReimbursementOrder::getId).toList());
        for (List<PaymentOrder> payments : paymentsByPurchase.values()) {
            for (PaymentOrder payment : payments) {
                if (PaymentEnum.SourceType.REIMBURSEMENT.getCode().equals(payment.getSourceType())
                        && payment.getSourceId() != null) {
                    allReimbursementIds.add(payment.getSourceId());
                }
            }
        }
        Map<Long, ReimbursementOrder> rbById = new HashMap<>(support.findReimbursementsByIds(allReimbursementIds));
        for (ReimbursementOrder rb : activeRbByPurchase.values()) {
            rbById.putIfAbsent(rb.getId(), rb);
        }
        List<Long> approvedRevisionIds = approvedByOrder.values().stream()
                .map(PurchaseOrderRevision::getId).toList();
        Map<Long, PurchaseOrderReceipt> receiptByRevision = support.findReceiptsByRevisionIds(approvedRevisionIds);
        Map<Long, PurchaseOrderInvoice> invoiceByRevision = support.findInvoicesByRevisionIds(approvedRevisionIds);
        List<Long> salesOrderIds = orders.stream().map(PurchaseOrder::getOrderId)
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, SalesOrder> salesOrderById = support.findSalesOrdersByIds(salesOrderIds);

        List<PurchasePayableVO> views = new ArrayList<>();
        for (PurchaseOrder order : orders) {
            PurchaseOrderRevision approved = approvedByOrder.get(order.getId());
            if (approved == null) {
                continue;
            }
            List<PaymentOrder> payments = paymentsByPurchase.getOrDefault(order.getId(), List.of());
            PurchaseFinancialSummary financials = support.calculatePurchaseFinancials(
                    order, approved, payments, stats);
            boolean pendingChange = openByOrder.get(order.getId()) != null
                    && PurchaseEnum.RevisionStatus.PENDING.getCode()
                            .equals(openByOrder.get(order.getId()).getStatus());
            PurchaseOrderReceipt receipt = receiptByRevision.get(approved.getId());
            PurchaseOrderInvoice invoice = invoiceByRevision.get(approved.getId());
            ReimbursementOrder activeRb = activeRbByPurchase.get(order.getId());

            PurchasePayableVO view = new PurchasePayableVO();
            view.setId(order.getId());
            view.setPurchaseOrderId(order.getId());
            view.setRevisionId(approved.getId());
            view.setPayableNumber("AP-" + order.getPurchaseNumber());
            String status = order.getCancelledAt() != null
                    ? PurchaseEnum.PayableStatus.VOIDED.getCode()
                    : PurchaseEnum.PayableStatus.ACTIVE.getCode();
            view.setStatus(status);
            view.setPurchaseNumber(order.getPurchaseNumber());
            view.setExternalNumber(order.getExternalNumber());
            view.setOrderId(order.getOrderId());
            SalesOrder salesOrder = order.getOrderId() == null ? null : salesOrderById.get(order.getOrderId());
            if (salesOrder != null) {
                view.setOrderNumber(salesOrder.getOrderNumber());
            }
            view.setSupplierId(approved.getSupplierId());
            view.setSupplierName(approved.getSupplierName());
            view.setTotalAmount(financials.getTotalAmount());
            view.setAdvanceAmount(financials.getAdvanceAmount());
            view.setDirectAmount(financials.getDirectAmount());
            view.setPaymentTerm(approved.getPaymentTerm());
            view.setDepositAmount(approved.getDepositAmount());
            view.setInvoiceRequired(approved.getInvoiceRequired());
            view.setReceiptStatus(receipt == null
                    ? PurchaseEnum.ReceiptStatus.PENDING.getCode() : receipt.getStatus());
            view.setInvoiceStatus(invoice == null
                    ? PurchaseEnum.InvoiceStatus.MISSING.getCode() : invoice.getStatus());
            view.setPlannedWriteoffAmount(financials.getPlannedWriteoffAmount());
            view.setPaidAmount(financials.getPaidAmount());
            view.setUnpaidAmount(financials.getUnpaidAmount());
            view.setCompanyReimbursedAmount(financials.getCompanyReimbursedAmount());
            view.setCompanyDirectPaidAmount(financials.getCompanyDirectPaidAmount());
            view.setSupplierCumulativeReceived(financials.getSupplierCumulativeReceived());
            view.setWriteoffStatus(financials.getWriteoffStatus());
            view.setHasPendingChange(pendingChange);
            view.setHasUnknownPayment(financials.getHasUnknownPayment());

            List<PaymentOrderVO> allPaymentViews = new ArrayList<>();
            List<PaymentOrderVO> executableSupplierViews = new ArrayList<>();
            for (PaymentOrder payment : payments) {
                PaymentNetStats stat = stats.get(payment.getId());
                BigDecimal net = stat == null || stat.getNetPaidAmount() == null
                        ? BigDecimal.ZERO : stat.getNetPaidAmount();
                boolean unknown = stat != null && stat.getUnknownCount() != null && stat.getUnknownCount() > 0;
                boolean employeePayment = PaymentEnum.SourceType.REIMBURSEMENT.getCode()
                        .equals(payment.getSourceType());
                ReimbursementOrder paymentRb = employeePayment ? rbById.get(payment.getSourceId()) : activeRb;
                if (employeePayment && (paymentRb == null
                        || !Objects.equals(paymentRb.getId(), payment.getSourceId()))) {
                    paymentRb = rbById.get(payment.getSourceId());
                }
                PaymentOrderVO pv = support.buildPaymentView(payment, order, approved, paymentRb,
                        receipt, invoice, net, unknown, pendingChange);
                allPaymentViews.add(pv);
                // 应付入口仅关联可执行供应商阶段付款单，绝不混入员工报销付款单。
                if (!employeePayment && Boolean.TRUE.equals(pv.getExecutable())) {
                    executableSupplierViews.add(pv);
                }
            }
            view.setPayments(allPaymentViews);
            view.setExecutableSupplierPayments(executableSupplierViews);
            views.add(view);
        }
        return views;
    }

    private String hashExecute(String action, PaymentOrderExecuteVO form) {
        return PurchaseSubmissionHash.hash(Arrays.asList(
                action, form.getPaymentId(), form.getVersion(), form.getAccountId(),
                PurchaseSubmissionHash.amount(form.getAmount()), PurchaseSubmissionHash.instant(form.getOccurredAt()),
                StringUtils.trimToNull(form.getReason()), StringUtils.trimToNull(form.getRemark()),
                form.getAttachmentIds()
        ));
    }

    private boolean isPersonnelSource(String sourceType) {
        return PaymentEnum.SourceType.PAYROLL.getCode().equals(sourceType)
                || PaymentEnum.SourceType.COMMISSION.getCode().equals(sourceType);
    }

    private String hashPersonnel(String action, PaymentOrderExecuteVO form) {
        return PersonnelSubmissionHash.hash(Arrays.asList(
                action, form.getPaymentId(), form.getVersion(), form.getSourceVersion(),
                form.getAccountId(), PersonnelSubmissionHash.amount(form.getAmount()),
                PurchaseSubmissionHash.instant(form.getOccurredAt()),
                StringUtils.trimToNull(form.getReason()), StringUtils.trimToNull(form.getRemark()),
                form.getAttachmentIds(), form.getTransactionId(), form.getTransactionVersion()
        ));
    }

    private PaymentOrderVO executePersonnelPayment(PaymentOrderExecuteVO form, PaymentOrder snapshot) {
        Assert.isNull(form.getRequestId(), "finance.payout.request-required", "请提供本次提交的唯一标识");
        Assert.isNull(form.getSourceVersion(), "finance.payout.source-version-required",
                "请提交来源发放单版本");
        String payoutType = snapshot.getSourceType();
        String hash = this.hashPersonnel("EXECUTE", form);
        PersonnelPayoutChange existing = personnelPayoutChangeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null) {
            return this.replayPersonnelChange(existing, form.getPaymentId());
        }
        PersonnelPayoutSource source = personnelPayoutSupport.lock(payoutType, snapshot.getSourceId());
        Assert.isNull(source, "finance.payout.not-found", "工资或佣金发放单不存在或已删除");
        PaymentOrder payment = super.baseMapper.selectForUpdate(form.getPaymentId());
        Assert.isNull(payment, "purchase.payment.not-found", "付款单不存在");
        this.validatePersonnelPayment(payment, source, form.getPaymentId(), form.getVersion(),
                form.getSourceVersion(), form.getAmount(), form.getAccountId(), false);
        BigDecimal paidAlready = this.personnelNetPaid(payment.getId());
        Assert.isTrue(paidAlready.signum() > 0 || personnelPayoutSupport.existsPaid(payoutType, source.getPayoutId()),
                "finance.payout.already-paid", "该发放单已发放，不能重复或分笔支付");
        long executionId = IdWorker.getId();
        PaymentPosting posting = new PaymentPosting();
        posting.setSourceId(executionId);
        posting.setSourceNumber(payment.getPaymentNumber());
        posting.setSourceDetailId(payment.getId());
        posting.setOrderId(null);
        posting.setCounterparty(payment.getPayeeName());
        posting.setAccountId(form.getAccountId());
        posting.setAmount(form.getAmount());
        posting.setOccurredAt(form.getOccurredAt());
        posting.setReason(StringUtils.trimToNull(form.getReason()));
        posting.setRemark(StringUtils.trimToNull(form.getRemark()));
        posting.setAttachmentIds(form.getAttachmentIds());
        posting.setRequestId(form.getRequestId());
        FinanceEnum.TransactionType txnType = FinanceEnum.TransactionType.ofCode(payoutType);
        FundTransaction posted = txnType == FinanceEnum.TransactionType.PAYROLL
                ? fundPostingService.postPayroll(posting)
                : fundPostingService.postCommission(posting);
        this.verifyPersonnelTransaction(posted, payment, payoutType, executionId, form.getAccountId(),
                form.getAmount(), FinanceEnum.TransactionStatus.POSTED);
        PaymentOrder saved = this.bumpPaymentVersion(payment);
        PersonnelPayoutSource updatedSource = personnelPayoutSupport.bumpVersion(payoutType, source);
        List<com.muzhi.minierp.model.finance.PersonnelPayoutItemSnapshot> items =
                this.personnelItemSnapshots(payoutType, source.getPayoutId());
        PersonnelPayoutSnapshot before = personnelPayoutSupport.snapshot(source, items);
        PersonnelPayoutSnapshot after = personnelPayoutSupport.snapshot(updatedSource, items);
        after.setPaymentOrderId(saved.getId());
        after.setPaymentNumber(saved.getPaymentNumber());
        after.setTransactionId(posted.getId());
        after.setExecutionId(executionId);
        after.setReason(StringUtils.trimToNull(form.getReason()));
        after.setPaymentState(PersonnelEnum.PaymentState.PAID.getCode());
        personnelPayoutChangeService.append(payoutType, source.getPayoutMonth(), source.getPayeeId(),
                source.getPayoutId(), updatedSource.getVersion(), PersonnelEnum.Action.PAID.getCode(),
                before, after, form.getRequestId(), hash);
        PaymentOrderVO view = this.buildDetailView(saved.getId());
        view.setLatestExecutionId(executionId);
        view.setLatestTransactionId(posted.getId());
        return view;
    }

    private PaymentOrderVO recordUnknownPersonnelPayment(PaymentOrderExecuteVO form, PaymentOrder snapshot) {
        Assert.isNull(form.getRequestId(), "finance.payout.request-required", "请提供本次提交的唯一标识");
        Assert.isNull(form.getSourceVersion(), "finance.payout.source-version-required",
                "请提交来源发放单版本");
        String payoutType = snapshot.getSourceType();
        String hash = this.hashPersonnel("RECORD_UNKNOWN", form);
        PersonnelPayoutChange existing = personnelPayoutChangeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null) {
            return this.replayPersonnelChange(existing, form.getPaymentId());
        }
        PersonnelPayoutSource source = personnelPayoutSupport.lock(payoutType, snapshot.getSourceId());
        Assert.isNull(source, "finance.payout.not-found", "工资或佣金发放单不存在或已删除");
        PaymentOrder payment = super.baseMapper.selectForUpdate(form.getPaymentId());
        Assert.isNull(payment, "purchase.payment.not-found", "付款单不存在");
        this.validatePersonnelPayment(payment, source, form.getPaymentId(), form.getVersion(),
                form.getSourceVersion(), form.getAmount(), form.getAccountId(), false);
        Assert.isTrue(personnelPayoutSupport.existsPaid(payoutType, source.getPayoutId()),
                "finance.payout.already-paid", "该发放单已发放，不能重复登记支出");
        long executionId = IdWorker.getId();
        UnknownPaymentPosting posting = new UnknownPaymentPosting();
        posting.setTransactionType(payoutType);
        posting.setSourceId(executionId);
        posting.setSourceNumber(payment.getPaymentNumber());
        posting.setSourceDetailId(payment.getId());
        posting.setOrderId(null);
        posting.setCounterparty(payment.getPayeeName());
        posting.setAccountId(form.getAccountId());
        posting.setAmount(form.getAmount());
        posting.setOccurredAt(form.getOccurredAt());
        posting.setReason(form.getReason().strip());
        posting.setRemark(StringUtils.trimToNull(form.getRemark()));
        posting.setAttachmentIds(form.getAttachmentIds());
        FundTransaction unknown = fundPostingService.recordUnknown(posting);
        this.verifyPersonnelTransaction(unknown, payment, payoutType, executionId, form.getAccountId(),
                form.getAmount(), FinanceEnum.TransactionStatus.UNKNOWN);
        PaymentOrder saved = this.bumpPaymentVersion(payment);
        PersonnelPayoutSource updatedSource = personnelPayoutSupport.bumpVersion(payoutType, source);
        List<com.muzhi.minierp.model.finance.PersonnelPayoutItemSnapshot> items =
                this.personnelItemSnapshots(payoutType, source.getPayoutId());
        PersonnelPayoutSnapshot before = personnelPayoutSupport.snapshot(source, items);
        PersonnelPayoutSnapshot after = personnelPayoutSupport.snapshot(updatedSource, items);
        after.setPaymentOrderId(saved.getId());
        after.setPaymentNumber(saved.getPaymentNumber());
        after.setTransactionId(unknown.getId());
        after.setExecutionId(executionId);
        after.setReason(form.getReason().strip());
        after.setPaymentState(PersonnelEnum.PaymentState.UNKNOWN.getCode());
        personnelPayoutChangeService.append(payoutType, source.getPayoutMonth(), source.getPayeeId(),
                source.getPayoutId(), updatedSource.getVersion(), PersonnelEnum.Action.RECORD_UNKNOWN.getCode(),
                before, after, form.getRequestId(), hash);
        PaymentOrderVO view = this.buildDetailView(saved.getId());
        view.setLatestExecutionId(executionId);
        view.setLatestTransactionId(unknown.getId());
        return view;
    }

    private PaymentOrderVO confirmUnknownSuccessPersonnel(PaymentOrderExecuteVO form, PaymentOrder snapshot) {
        Assert.isNull(form.getRequestId(), "finance.payout.request-required", "请提供本次提交的唯一标识");
        Assert.isNull(form.getSourceVersion(), "finance.payout.source-version-required",
                "请提交来源发放单版本");
        String payoutType = snapshot.getSourceType();
        String hash = this.hashPersonnel("CONFIRM_SUCCESS", form);
        PersonnelPayoutChange existing = personnelPayoutChangeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null) {
            return this.replayPersonnelChange(existing, form.getPaymentId());
        }
        PersonnelPayoutSource source = personnelPayoutSupport.lock(payoutType, snapshot.getSourceId());
        Assert.isNull(source, "finance.payout.not-found", "工资或佣金发放单不存在或已删除");
        PaymentOrder payment = super.baseMapper.selectForUpdate(form.getPaymentId());
        Assert.isNull(payment, "purchase.payment.not-found", "付款单不存在");
        this.validatePersonnelPayment(payment, source, form.getPaymentId(), form.getVersion(),
                form.getSourceVersion(), payment.getAmount(), null, true);
        Assert.isTrue(personnelPayoutSupport.existsPaid(payoutType, source.getPayoutId()),
                "finance.payout.already-paid", "该发放单已领取过成功发放回执");
        FundTransaction targetTxn = this.verifyPersonnelUnknownTransaction(form.getTransactionId(),
                form.getTransactionVersion(), payment, payoutType);
        BigDecimal txnAmount = targetTxn.getAmount().abs();
        Assert.isTrue(txnAmount.compareTo(payment.getAmount()) != 0, "finance.payout.full-payment-required",
                "工资及佣金只允许按整单全额一次支付");
        boolean hasNewAttachments = form.getAttachmentIds() != null && !form.getAttachmentIds().isEmpty();
        boolean hasExistingAttachments = fundTransactionAttachmentService.listByTransaction(targetTxn.getId())
                .stream()
                .anyMatch(file -> file != null && file.getFileSize() != null && file.getFileSize() > 0);
        Assert.isTrue(!hasNewAttachments && !hasExistingAttachments,
                "finance.fund.attachments-required", "确认原交易成功前必须已有或补充有效的银行支付回单");
        FundTransaction posted = fundPostingService.confirmUnknownSuccess(form.getTransactionId(),
                form.getTransactionVersion());
        if (hasNewAttachments) {
            fundTransactionAttachmentService.append(posted.getId(), form.getAttachmentIds());
        }
        this.verifyPersonnelTransaction(posted, payment, payoutType, targetTxn.getSourceId(),
                posted.getAccountId(), txnAmount, FinanceEnum.TransactionStatus.POSTED);
        PaymentOrder saved = this.bumpPaymentVersion(payment);
        PersonnelPayoutSource updatedSource = personnelPayoutSupport.bumpVersion(payoutType, source);
        List<com.muzhi.minierp.model.finance.PersonnelPayoutItemSnapshot> items =
                this.personnelItemSnapshots(payoutType, source.getPayoutId());
        PersonnelPayoutSnapshot before = personnelPayoutSupport.snapshot(source, items);
        PersonnelPayoutSnapshot after = personnelPayoutSupport.snapshot(updatedSource, items);
        after.setPaymentOrderId(saved.getId());
        after.setPaymentNumber(saved.getPaymentNumber());
        after.setTransactionId(posted.getId());
        after.setExecutionId(posted.getSourceId());
        after.setPaymentState(PersonnelEnum.PaymentState.PAID.getCode());
        personnelPayoutChangeService.append(payoutType, source.getPayoutMonth(), source.getPayeeId(),
                source.getPayoutId(), updatedSource.getVersion(), PersonnelEnum.Action.PAID.getCode(),
                before, after, form.getRequestId(), hash);
        PaymentOrderVO view = this.buildDetailView(saved.getId());
        view.setLatestExecutionId(posted.getSourceId());
        view.setLatestTransactionId(posted.getId());
        return view;
    }

    private PaymentOrderVO confirmUnknownFailedPersonnel(PaymentOrderExecuteVO form, PaymentOrder snapshot) {
        Assert.isNull(form.getRequestId(), "finance.payout.request-required", "请提供本次提交的唯一标识");
        Assert.isNull(form.getSourceVersion(), "finance.payout.source-version-required",
                "请提交来源发放单版本");
        String payoutType = snapshot.getSourceType();
        String hash = this.hashPersonnel("CONFIRM_FAILED", form);
        PersonnelPayoutChange existing = personnelPayoutChangeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null) {
            return this.replayPersonnelChange(existing, form.getPaymentId());
        }
        PersonnelPayoutSource source = personnelPayoutSupport.lock(payoutType, snapshot.getSourceId());
        Assert.isNull(source, "finance.payout.not-found", "工资或佣金发放单不存在或已删除");
        PaymentOrder payment = super.baseMapper.selectForUpdate(form.getPaymentId());
        Assert.isNull(payment, "purchase.payment.not-found", "付款单不存在");
        this.validatePersonnelPayment(payment, source, form.getPaymentId(), form.getVersion(),
                form.getSourceVersion(), payment.getAmount(), null, true);
        this.verifyPersonnelUnknownTransaction(form.getTransactionId(), form.getTransactionVersion(),
                payment, payoutType);
        FundTransaction failed = fundPostingService.confirmUnknownFailed(form.getTransactionId(),
                form.getTransactionVersion(), form.getReason().strip());
        PaymentOrder saved = this.bumpPaymentVersion(payment);
        PersonnelPayoutSource updatedSource = personnelPayoutSupport.bumpVersion(payoutType, source);
        List<com.muzhi.minierp.model.finance.PersonnelPayoutItemSnapshot> items =
                this.personnelItemSnapshots(payoutType, source.getPayoutId());
        PersonnelPayoutSnapshot before = personnelPayoutSupport.snapshot(source, items);
        PersonnelPayoutSnapshot after = personnelPayoutSupport.snapshot(updatedSource, items);
        after.setPaymentOrderId(saved.getId());
        after.setPaymentNumber(saved.getPaymentNumber());
        after.setTransactionId(failed.getId());
        after.setExecutionId(failed.getSourceId());
        after.setReason(form.getReason().strip());
        after.setPaymentState(PersonnelEnum.PaymentState.PENDING.getCode());
        personnelPayoutChangeService.append(payoutType, source.getPayoutMonth(), source.getPayeeId(),
                source.getPayoutId(), updatedSource.getVersion(), PersonnelEnum.Action.CONFIRM_FAILED.getCode(),
                before, after, form.getRequestId(), hash);
        PaymentOrderVO view = this.buildDetailView(saved.getId());
        view.setLatestExecutionId(failed.getSourceId());
        view.setLatestTransactionId(failed.getId());
        return view;
    }

    private void validatePersonnelPayment(PaymentOrder payment, PersonnelPayoutSource source, Long paymentId,
            Integer expectedVersion, Integer sourceVersion, BigDecimal formAmount, Long accountId,
            boolean allowUnknown) {
        boolean matches = Objects.equals(payment.getSourceType(), source.getPayoutType())
                && Objects.equals(payment.getSourceId(), source.getPayoutId());
        Assert.isTrue(!matches, "finance.payout.snapshot-mismatch", "付款单来源与发放单不一致");
        Assert.isTrue(!Objects.equals(payment.getVersion(), expectedVersion),
                "purchase.payment.version-conflict", "付款单已更新，请重新读取后确认。");
        Assert.isTrue(!PurchaseEnum.PaymentStatus.ACTIVE.getCode().equals(payment.getStatus()),
                "purchase.payment.not-active", "只有有效的付款单可以执行支付");
        Assert.isTrue(!PersonnelEnum.Status.APPROVED.getCode().equals(source.getStatus()),
                "finance.payout.not-approved", "来源发放单尚未复核通过");
        boolean sourceVersionConflict = sourceVersion == null
                || !Objects.equals(source.getVersion(), sourceVersion);
        Assert.isTrue(sourceVersionConflict, "finance.payout.source-version-conflict",
                "来源发放单已更新，请重新读取后确认");
        boolean snapshotConsistent = Objects.equals(payment.getPayeeId(), source.getPayeeId())
                && Objects.equals(payment.getPayeeName(), source.getPayeeName())
                && Objects.equals(payment.getAccountName(), source.getAccountName())
                && Objects.equals(payment.getBankName(), source.getBankName())
                && Objects.equals(payment.getAccountNo(), source.getAccountNo())
                && payment.getAmount() != null && source.getAmount() != null
                && payment.getAmount().compareTo(source.getAmount()) == 0
                && payment.getAmount().signum() > 0
                && StringUtils.isNotBlank(payment.getAccountName())
                && StringUtils.isNotBlank(payment.getBankName())
                && StringUtils.isNotBlank(payment.getAccountNo());
        Assert.isTrue(!snapshotConsistent, "finance.payout.snapshot-mismatch",
                "付款单收款对象、收款资料或金额与来源发放单不一致，不能支付");
        if (accountId != null) {
            Assert.isTrue(accountId <= 0, "finance.fund.account-required", "请选择公司账户");
        }
        if (formAmount != null) {
            boolean fullAmount = formAmount.compareTo(payment.getAmount()) == 0
                    && formAmount.compareTo(source.getAmount()) == 0 && formAmount.signum() > 0;
            Assert.isTrue(!fullAmount, "finance.payout.full-payment-required",
                    "工资及佣金只允许按整单全额一次支付");
        }
        PaymentNetStats stat = this.personnelNetStats(payment.getId());
        boolean unknown = stat != null && stat.getUnknownCount() != null && stat.getUnknownCount() > 0;
        if (allowUnknown) {
            Assert.isTrue(!unknown, "finance.payout.unknown-required", "不存在待核实的银行原交易");
        } else {
            Assert.isTrue(unknown, "purchase.payment.unknown-pending",
                    "存在银行结果待核对记录，请先核实原交易结果");
        }
        boolean hasPaid = stat != null && stat.getNetPaidAmount() != null && stat.getNetPaidAmount().signum() > 0;
        if (!allowUnknown) {
            Assert.isTrue(hasPaid, "finance.payout.already-paid", "该发放单已有有效实付记录，不能重复支付");
        }
    }

    private PaymentNetStats personnelNetStats(Long paymentId) {
        List<PaymentNetStats> rows = super.baseMapper.selectNetStats(List.of(paymentId));
        return rows.isEmpty() ? null : rows.get(0);
    }

    private BigDecimal personnelNetPaid(Long paymentId) {
        PaymentNetStats stat = this.personnelNetStats(paymentId);
        return stat == null || stat.getNetPaidAmount() == null ? BigDecimal.ZERO : stat.getNetPaidAmount();
    }

    private FundTransaction verifyPersonnelUnknownTransaction(Long transactionId, Integer transactionVersion,
            PaymentOrder payment, String payoutType) {
        Assert.isTrue(transactionId == null || transactionId <= 0, "finance.fund.transaction-required",
                "请指定待核对记录");
        FundTransaction txn = fundTransactionMapper.selectById(transactionId);
        Assert.isNull(txn, "finance.fund.transaction-not-found", "资金记录不存在或已删除");
        boolean belongs = payoutType.equals(txn.getTransactionType())
                && Objects.equals(txn.getSourceDetailId(), payment.getId())
                && Objects.equals(txn.getSourceNumber(), payment.getPaymentNumber())
                && txn.getOrderId() == null;
        Assert.isTrue(!belongs, "purchase.payment.transaction-mismatch", "资金记录不属于当前发放付款单");
        boolean notUnknown = !FinanceEnum.TransactionStatus.UNKNOWN.getCode().equals(txn.getStatus());
        Assert.isTrue(notUnknown, "finance.fund.status-not-unknown", "只有结果待核对记录可以确认结果");
        Assert.isTrue(!Objects.equals(txn.getVersion(), transactionVersion),
                "finance.fund.version-conflict", "资金记录已更新，请重新读取后确认");
        boolean amountMismatch = txn.getAmount() == null
                || txn.getAmount().abs().compareTo(payment.getAmount()) != 0;
        Assert.isTrue(amountMismatch, "finance.payout.full-payment-required",
                "工资及佣金只允许按整单全额一次支付");
        return txn;
    }

    private void verifyPersonnelTransaction(FundTransaction transaction, PaymentOrder payment, String payoutType,
            long executionId, Long accountId, BigDecimal positiveAmount, FinanceEnum.TransactionStatus status) {
        boolean invalid = transaction == null
                || !payoutType.equals(transaction.getTransactionType())
                || !status.getCode().equals(transaction.getStatus())
                || transaction.getOrderId() != null
                || !Objects.equals(transaction.getSourceId(), executionId)
                || !Objects.equals(transaction.getSourceDetailId(), payment.getId())
                || !Objects.equals(transaction.getSourceNumber(), payment.getPaymentNumber())
                || !Objects.equals(transaction.getCounterparty(), payment.getPayeeName())
                || accountId == null || !Objects.equals(transaction.getAccountId(), accountId);
        if (!invalid) {
            BigDecimal signed = transaction.getAmount();
            if (signed == null || signed.abs().compareTo(positiveAmount) != 0) {
                invalid = true;
            } else if (status == FinanceEnum.TransactionStatus.POSTED && signed.signum() >= 0) {
                invalid = true;
            } else if (status == FinanceEnum.TransactionStatus.UNKNOWN && signed.signum() >= 0) {
                invalid = true;
            }
        }
        if (invalid) {
            throw new BusinessException("finance.payout.transaction-mismatch",
                    "工资或佣金资金记录与付款单不一致，操作已回滚");
        }
    }

    private List<com.muzhi.minierp.model.finance.PersonnelPayoutItemSnapshot> personnelItemSnapshots(
            String payoutType, Long payoutId) {
        if (PersonnelEnum.PayoutType.PAYROLL.getCode().equals(payoutType)) {
            return personnelPayoutSupport.payrollItemSnapshots(payoutId);
        }
        return personnelPayoutSupport.commissionItems(payoutId);
    }

    private PaymentOrderVO replayPersonnelChange(PersonnelPayoutChange existing, Long paymentId) {
        PaymentOrderVO view = this.buildDetailView(paymentId);
        if (existing.getAfterData() != null) {
            view.setLatestExecutionId(existing.getAfterData().getExecutionId());
            view.setLatestTransactionId(existing.getAfterData().getTransactionId());
        }
        return view;
    }

    private IPage<PurchaseChangeVO> listPersonnelPaymentChanges(PaymentOrder payment, Integer pageNum,
            Integer pageSize) {
        String payoutType = payment.getSourceType();
        List<PersonnelPayoutChange> records = personnelPayoutChangeService.listByPayout(payoutType,
                payment.getSourceId());
        int from = Math.min((pageNum - 1) * pageSize, records.size());
        int to = Math.min(from + pageSize, records.size());
        List<Long> userIds = new ArrayList<>();
        for (PersonnelPayoutChange record : records) {
            if (record.getCreateUser() != null) {
                userIds.add(record.getCreateUser());
            }
        }
        Map<Long, String> names = support.userNames(userIds);
        List<PurchaseChangeVO> views = new ArrayList<>();
        for (PersonnelPayoutChange record : records.subList(from, to)) {
            PurchaseChangeVO view = new PurchaseChangeVO();
            view.setId(record.getId());
            view.setGmtCreate(record.getGmtCreate());
            view.setCreateUser(record.getCreateUser());
            view.setTargetType(payoutType);
            view.setTargetId(payment.getSourceId());
            view.setTargetVersion(record.getPayoutVersion());
            view.setAction(record.getAction());
            view.setOperatorRoleCode(record.getOperatorRoleCode());
            view.setRecordType(payoutType);
            view.setRequestId(record.getRequestId());
            view.setBeforeData(this.toPurchaseSnapshot(record.getBeforeData()));
            view.setAfterData(this.toPurchaseSnapshot(record.getAfterData()));
            view.setOperatorName(record.getCreateUser() == null
                    ? FinanceEnum.SYSTEM_ROLE_CODE : names.get(record.getCreateUser()));
            views.add(view);
        }
        Page<PurchaseChangeVO> result = new Page<>(pageNum, pageSize, records.size());
        result.setRecords(views);
        return result;
    }

    private PurchaseChangeSnapshot toPurchaseSnapshot(PersonnelPayoutSnapshot snapshot) {
        if (snapshot == null) {
            return null;
        }
        PurchaseChangeSnapshot target = new PurchaseChangeSnapshot();
        target.setId(snapshot.getPayoutId());
        target.setVersion(snapshot.getPayoutVersion());
        target.setStatus(snapshot.getPaymentState() == null ? snapshot.getStatus() : snapshot.getPaymentState());
        target.setDocumentNumber(snapshot.getDocumentNumber() == null
                ? snapshot.getPaymentNumber() : snapshot.getDocumentNumber());
        target.setSourceType(snapshot.getPayoutType());
        target.setTotalAmount(snapshot.getAmount());
        if (PersonnelEnum.PaymentState.PAID.getCode().equals(snapshot.getPaymentState())) {
            target.setPaidAmount(snapshot.getAmount());
            target.setRemainingAmount(BigDecimal.ZERO);
        }
        target.setCounterpartyId(snapshot.getPayeeId());
        target.setCounterpartyName(snapshot.getPayeeName());
        target.setAccountName(snapshot.getAccountName());
        target.setBankName(snapshot.getBankName());
        target.setAccountNo(snapshot.getAccountNo());
        String reason = snapshot.getReason() != null ? snapshot.getReason()
                : (snapshot.getRejectReason() != null ? snapshot.getRejectReason()
                : (snapshot.getSupplementReason() != null ? snapshot.getSupplementReason()
                : snapshot.getFailureMessage()));
        target.setReason(reason);
        target.setExecutionId(snapshot.getExecutionId());
        target.setFundTransactionId(snapshot.getTransactionId());
        if (snapshot.getAmount() != null && snapshot.getExecutionId() != null) {
            target.setActionAmount(snapshot.getAmount());
        }
        return target;
    }

    private boolean isCompensationSource(String sourceType) {
        return PaymentEnum.SourceType.COMPENSATION.getCode().equals(sourceType);
    }

    private String hashCompensation(String action, PaymentOrderExecuteVO form) {
        return PurchaseSubmissionHash.hash(Arrays.asList(
                action, form.getPaymentId(), form.getVersion(), form.getSourceVersion(),
                form.getAccountId(), PurchaseSubmissionHash.amount(form.getAmount()),
                PurchaseSubmissionHash.instant(form.getOccurredAt()),
                StringUtils.trimToNull(form.getReason()), StringUtils.trimToNull(form.getRemark()),
                form.getAttachmentIds(), form.getTransactionId(), form.getTransactionVersion()
        ));
    }

    private PaymentOrderVO executeCompensationPayment(PaymentOrderExecuteVO form, PaymentOrder snapshot) {
        String hash = this.hashCompensation("EXECUTE_COMPENSATION", form);
        SalesOrderProblemChange existing = salesOrderProblemChangeService.lockAndCheckRequest(
                form.getRequestId(), hash);
        if (existing != null) {
            return this.replayCompensationChange(existing, form.getPaymentId());
        }

        ProblemOrderLockContext ctx = salesOrderProblemService.lockProblemChain(snapshot.getSourceId());
        PaymentOrder payment = this.requireCompensationPayment(ctx, form.getPaymentId(), form.getVersion(),
                form.getSourceVersion(), true);
        this.validateCompensationExecutable(ctx, payment, form.getAmount());

        SalesOrderProblem problem = ctx.getProblem();
        SalesOrderProblemRevision confirmed = ctx.getConfirmedRevision();
        BigDecimal beforePaymentPaid = ctx.netPaidOf(payment.getId());
        BigDecimal beforeProblemPaid = ctx.totalNetPaid();
        long executionId = IdWorker.getId();

        PaymentPosting posting = new PaymentPosting();
        posting.setSourceId(executionId);
        posting.setSourceNumber(payment.getPaymentNumber());
        posting.setSourceDetailId(payment.getId());
        posting.setOrderId(problem.getOrderId());
        posting.setCounterparty(payment.getPayeeName());
        posting.setAccountId(form.getAccountId());
        posting.setAmount(form.getAmount());
        posting.setOccurredAt(form.getOccurredAt());
        posting.setRemark(StringUtils.trimToNull(form.getRemark()));
        posting.setAttachmentIds(form.getAttachmentIds());
        FundTransaction posted = fundPostingService.postPayment(posting);

        PaymentOrder savedPayment = this.bumpPaymentVersion(payment);
        SalesOrderProblem savedProblem = salesOrderProblemService.bumpProblemVersion(problem);
        ProblemChangeSnapshot before = this.compensationSnapshot(problem, confirmed, payment,
                beforePaymentPaid, beforeProblemPaid);
        ProblemChangeSnapshot after = this.compensationSnapshot(savedProblem, confirmed, savedPayment,
                beforePaymentPaid.add(form.getAmount()), beforeProblemPaid.add(form.getAmount()));
        after.setActionAmount(form.getAmount().setScale(2, RoundingMode.HALF_UP));
        after.setCompanyAccountId(form.getAccountId());
        after.setOccurredAt(posted.getOccurredAt());
        after.setExecutionId(executionId);
        after.setFundTransactionId(posted.getId());
        after.setRemark(StringUtils.trimToNull(form.getRemark()));
        salesOrderProblemChangeService.append(savedProblem.getId(), savedProblem.getVersion(),
                confirmed.getId(), ProblemEnum.ChangeAction.EXECUTE_PAYMENT, before, after,
                form.getRequestId(), hash);

        PaymentOrderVO view = this.buildDetailView(savedPayment.getId());
        view.setLatestExecutionId(executionId);
        view.setLatestTransactionId(posted.getId());
        return view;
    }

    private PaymentOrderVO recordUnknownCompensationPayment(PaymentOrderExecuteVO form, PaymentOrder snapshot) {
        String hash = this.hashCompensation("RECORD_UNKNOWN_COMPENSATION", form);
        SalesOrderProblemChange existing = salesOrderProblemChangeService.lockAndCheckRequest(
                form.getRequestId(), hash);
        if (existing != null) {
            return this.replayCompensationChange(existing, form.getPaymentId());
        }

        ProblemOrderLockContext ctx = salesOrderProblemService.lockProblemChain(snapshot.getSourceId());
        PaymentOrder payment = this.requireCompensationPayment(ctx, form.getPaymentId(), form.getVersion(),
                form.getSourceVersion(), true);
        this.validateCompensationExecutable(ctx, payment, form.getAmount());

        SalesOrderProblem problem = ctx.getProblem();
        SalesOrderProblemRevision confirmed = ctx.getConfirmedRevision();
        BigDecimal beforePaymentPaid = ctx.netPaidOf(payment.getId());
        BigDecimal beforeProblemPaid = ctx.totalNetPaid();
        long executionId = IdWorker.getId();

        UnknownPaymentPosting posting = new UnknownPaymentPosting();
        posting.setTransactionType(FinanceEnum.TransactionType.PAYMENT.getCode());
        posting.setSourceId(executionId);
        posting.setSourceNumber(payment.getPaymentNumber());
        posting.setSourceDetailId(payment.getId());
        posting.setOrderId(problem.getOrderId());
        posting.setCounterparty(payment.getPayeeName());
        posting.setAccountId(form.getAccountId());
        posting.setAmount(form.getAmount());
        posting.setOccurredAt(form.getOccurredAt());
        posting.setReason(form.getReason().strip());
        posting.setRemark(StringUtils.trimToNull(form.getRemark()));
        posting.setAttachmentIds(form.getAttachmentIds());
        FundTransaction unknown = fundPostingService.recordUnknown(posting);

        PaymentOrder savedPayment = this.bumpPaymentVersion(payment);
        SalesOrderProblem savedProblem = salesOrderProblemService.bumpProblemVersion(problem);
        ProblemChangeSnapshot before = this.compensationSnapshot(problem, confirmed, payment,
                beforePaymentPaid, beforeProblemPaid);
        ProblemChangeSnapshot after = this.compensationSnapshot(savedProblem, confirmed, savedPayment,
                beforePaymentPaid, beforeProblemPaid);
        after.setActionAmount(form.getAmount().setScale(2, RoundingMode.HALF_UP));
        after.setCompanyAccountId(form.getAccountId());
        after.setOccurredAt(unknown.getOccurredAt());
        after.setExecutionId(executionId);
        after.setFundTransactionId(unknown.getId());
        after.setReason(form.getReason().strip());
        after.setRemark(StringUtils.trimToNull(form.getRemark()));
        salesOrderProblemChangeService.append(savedProblem.getId(), savedProblem.getVersion(),
                confirmed.getId(), ProblemEnum.ChangeAction.RECORD_UNKNOWN, before, after,
                form.getRequestId(), hash);

        PaymentOrderVO view = this.buildDetailView(savedPayment.getId());
        view.setLatestExecutionId(executionId);
        view.setLatestTransactionId(unknown.getId());
        return view;
    }

    private PaymentOrderVO confirmUnknownSuccessCompensation(PaymentOrderExecuteVO form, PaymentOrder snapshot) {
        String hash = form.getRequestId() == null ? null : this.hashCompensation("CONFIRM_SUCCESS_COMPENSATION", form);
        SalesOrderProblemChange existing = salesOrderProblemChangeService.lockAndCheckRequest(
                form.getRequestId(), hash);
        if (existing != null) {
            return this.replayCompensationChange(existing, form.getPaymentId());
        }

        ProblemOrderLockContext ctx = salesOrderProblemService.lockProblemChain(snapshot.getSourceId());
        PaymentOrder payment = this.requireCompensationPayment(ctx, form.getPaymentId(), form.getVersion(),
                form.getSourceVersion(), true);
        SalesOrderProblem problem = ctx.getProblem();
        SalesOrderProblemRevision confirmed = ctx.getConfirmedRevision();
        Assert.isNull(confirmed, "order.problem.not-confirmed", "来源问题单尚未完成财务确认");
        Assert.isTrue(ctx.getDraftRevision() != null, "order.problem.change-pending",
                "来源问题单存在待确认财务变更，变更确认前不能确认付款");
        boolean processing = ProblemEnum.Status.PROCESSING.getCode().equals(problem.getStatus());
        Assert.isTrue(!processing, "order.problem.not-processing", "只有处理中的问题单可以确认原赔付交易成功");

        FundTransaction targetTxn = this.verifyPaymentTransaction(payment, form.getTransactionId());
        Assert.isTrue(!Objects.equals(targetTxn.getOrderId(), problem.getOrderId()),
                "purchase.payment.transaction-mismatch", "资金记录不属于当前赔付付款单");
        BigDecimal txnAmount = targetTxn.getAmount().abs();
        BigDecimal beforePaymentPaid = ctx.netPaidOf(payment.getId());
        BigDecimal beforeProblemPaid = ctx.totalNetPaid();
        BigDecimal paymentRemaining = payment.getAmount().subtract(beforePaymentPaid);
        Assert.isTrue(txnAmount.compareTo(paymentRemaining) > 0, "order.problem.payment-exceeds-order",
                "本次确认实付金额超过本付款单剩余可付金额 {0}", paymentRemaining.setScale(2, RoundingMode.HALF_UP));
        BigDecimal problemRemaining = confirmed.getCompensationAmount().subtract(beforeProblemPaid);
        Assert.isTrue(txnAmount.compareTo(problemRemaining) > 0, "order.problem.payment-exceeds-confirmed",
                "本次确认实付金额超过问题单剩余待付赔付金额 {0}", problemRemaining.setScale(2, RoundingMode.HALF_UP));
        this.verifyCompensationSourceCap(problem, confirmed, beforeProblemPaid.add(txnAmount));

        boolean hasNewAttachments = form.getAttachmentIds() != null && !form.getAttachmentIds().isEmpty();
        boolean hasExistingAttachments = fundTransactionAttachmentService.listByTransaction(targetTxn.getId())
                .stream()
                .anyMatch(file -> file != null && file.getFileSize() != null && file.getFileSize() > 0);
        Assert.isTrue(!hasNewAttachments && !hasExistingAttachments,
                "finance.fund.attachments-required", "确认原交易成功前必须已有或补充有效的银行支付回单");

        FundTransaction posted = fundPostingService.confirmUnknownSuccess(form.getTransactionId(),
                form.getTransactionVersion());
        if (hasNewAttachments) {
            fundTransactionAttachmentService.append(posted.getId(), form.getAttachmentIds());
        }

        PaymentOrder savedPayment = this.bumpPaymentVersion(payment);
        SalesOrderProblem savedProblem = salesOrderProblemService.bumpProblemVersion(problem);
        ProblemChangeSnapshot before = this.compensationSnapshot(problem, confirmed, payment,
                beforePaymentPaid, beforeProblemPaid);
        ProblemChangeSnapshot after = this.compensationSnapshot(savedProblem, confirmed, savedPayment,
                beforePaymentPaid.add(txnAmount), beforeProblemPaid.add(txnAmount));
        after.setActionAmount(txnAmount.setScale(2, RoundingMode.HALF_UP));
        after.setCompanyAccountId(posted.getAccountId());
        after.setOccurredAt(posted.getOccurredAt());
        after.setExecutionId(posted.getSourceId());
        after.setFundTransactionId(posted.getId());
        salesOrderProblemChangeService.append(savedProblem.getId(), savedProblem.getVersion(),
                confirmed.getId(), ProblemEnum.ChangeAction.CONFIRM_SUCCESS, before, after,
                form.getRequestId(), hash);

        PaymentOrderVO view = this.buildDetailView(savedPayment.getId());
        view.setLatestExecutionId(posted.getSourceId());
        view.setLatestTransactionId(posted.getId());
        return view;
    }

    private PaymentOrderVO confirmUnknownFailedCompensation(PaymentOrderExecuteVO form, PaymentOrder snapshot) {
        String hash = form.getRequestId() == null ? null : this.hashCompensation("CONFIRM_FAILED_COMPENSATION", form);
        SalesOrderProblemChange existing = salesOrderProblemChangeService.lockAndCheckRequest(
                form.getRequestId(), hash);
        if (existing != null) {
            return this.replayCompensationChange(existing, form.getPaymentId());
        }

        ProblemOrderLockContext ctx = salesOrderProblemService.lockProblemChain(snapshot.getSourceId());
        PaymentOrder payment = this.requireCompensationPayment(ctx, form.getPaymentId(), form.getVersion(),
                form.getSourceVersion(), false);
        SalesOrderProblem problem = ctx.getProblem();
        SalesOrderProblemRevision confirmed = ctx.getConfirmedRevision();
        FundTransaction targetTxn = this.verifyPaymentTransaction(payment, form.getTransactionId());
        Assert.isTrue(!Objects.equals(targetTxn.getOrderId(), problem.getOrderId()),
                "purchase.payment.transaction-mismatch", "资金记录不属于当前赔付付款单");

        BigDecimal beforePaymentPaid = ctx.netPaidOf(payment.getId());
        BigDecimal beforeProblemPaid = ctx.totalNetPaid();
        FundTransaction failed = fundPostingService.confirmUnknownFailed(form.getTransactionId(),
                form.getTransactionVersion(), form.getReason().strip());

        PaymentOrder savedPayment = this.bumpPaymentVersion(payment);
        SalesOrderProblem savedProblem = salesOrderProblemService.bumpProblemVersion(problem);
        ProblemChangeSnapshot before = this.compensationSnapshot(problem, confirmed, payment,
                beforePaymentPaid, beforeProblemPaid);
        ProblemChangeSnapshot after = this.compensationSnapshot(savedProblem, confirmed, savedPayment,
                beforePaymentPaid, beforeProblemPaid);
        after.setExecutionId(failed.getSourceId());
        after.setFundTransactionId(failed.getId());
        after.setReason(form.getReason().strip());
        salesOrderProblemChangeService.append(savedProblem.getId(), savedProblem.getVersion(),
                confirmed == null ? null : confirmed.getId(), ProblemEnum.ChangeAction.CONFIRM_FAILED,
                before, after, form.getRequestId(), hash);

        PaymentOrderVO view = this.buildDetailView(savedPayment.getId());
        view.setLatestExecutionId(failed.getSourceId());
        view.setLatestTransactionId(failed.getId());
        return view;
    }

    private PaymentOrder requireCompensationPayment(ProblemOrderLockContext ctx, Long paymentId,
            Integer expectedVersion, Integer sourceVersion, boolean requireActive) {
        PaymentOrder target = null;
        for (PaymentOrder candidate : ctx.getPayments()) {
            if (paymentId.equals(candidate.getId())) {
                target = candidate;
                break;
            }
        }
        Assert.isNull(target, "purchase.payment.not-found", "付款单不存在");
        boolean versionConflict = !Objects.equals(target.getVersion(), expectedVersion);
        Assert.isTrue(versionConflict, "purchase.payment.version-conflict", "付款单已更新，请重新读取后确认。");
        if (sourceVersion != null) {
            boolean sourceConflict = !Objects.equals(ctx.getProblem().getVersion(), sourceVersion);
            Assert.isTrue(sourceConflict, "order.problem.version-conflict", "问题单已更新，请刷新后确认");
        }
        if (requireActive) {
            boolean active = PurchaseEnum.PaymentStatus.ACTIVE.getCode().equals(target.getStatus());
            Assert.isTrue(!active, "purchase.payment.not-active", "只有有效的付款单可以执行支付");
        }
        return target;
    }

    private void validateCompensationExecutable(ProblemOrderLockContext ctx, PaymentOrder payment, BigDecimal amount) {
        SalesOrderProblem problem = ctx.getProblem();
        SalesOrderProblemRevision confirmed = ctx.getConfirmedRevision();
        boolean processing = ProblemEnum.Status.PROCESSING.getCode().equals(problem.getStatus());
        Assert.isTrue(!processing, "order.problem.not-processing", "只有处理中的问题单可以执行赔付支付");
        Assert.isNull(confirmed, "order.problem.not-confirmed", "来源问题单尚未完成财务确认");
        Assert.isTrue(ctx.getDraftRevision() != null, "order.problem.change-pending",
                "来源问题单存在待确认财务变更，变更确认前暂停执行付款");
        boolean needComp = confirmed.getCompensationAmount() != null
                && confirmed.getCompensationAmount().signum() > 0;
        Assert.isTrue(!needComp, "order.problem.no-compensation", "来源问题单已确认为无需赔付");
        Assert.isTrue(ctx.hasAnyUnknownPayment(), "purchase.payment.unknown-pending",
                "存在银行结果待核对记录，请先核实原交易结果");
        boolean missingSnapshot = StringUtils.isBlank(payment.getPayeeName())
                || StringUtils.isBlank(payment.getAccountName())
                || StringUtils.isBlank(payment.getBankName())
                || StringUtils.isBlank(payment.getAccountNo());
        Assert.isTrue(missingSnapshot, "order.problem.payee-snapshot-invalid", "赔付付款单收款资料快照不完整");

        BigDecimal paymentPaid = ctx.netPaidOf(payment.getId());
        BigDecimal paymentRemaining = payment.getAmount().subtract(paymentPaid);
        boolean exceedsPayment = amount.compareTo(paymentRemaining) > 0;
        Assert.isTrue(exceedsPayment, "order.problem.payment-exceeds-order",
                "本次实付金额超过本付款单剩余可付金额 {0}", paymentRemaining.setScale(2, RoundingMode.HALF_UP));

        BigDecimal problemRemaining = ctx.remainingCompensationAmount();
        boolean exceedsProblem = amount.compareTo(problemRemaining) > 0;
        Assert.isTrue(exceedsProblem, "order.problem.payment-exceeds-confirmed",
                "本次实付金额超过问题单剩余待付赔付金额 {0}", problemRemaining.setScale(2, RoundingMode.HALF_UP));
        this.verifyCompensationSourceCap(problem, confirmed,
                ctx.totalNetPaid().add(ctx.totalUnknownAmount()).add(amount));
    }

    private void verifyCompensationSourceCap(SalesOrderProblem problem, SalesOrderProblemRevision confirmed,
            BigDecimal projectedPaid) {
        List<SalesOrderProblemLossItem> items = salesOrderProblemLossItemService.listByRevision(confirmed.getId());
        List<SalesOrderProblemLossItemVO> itemViews = BeanConvertUtils.mapList(items, SalesOrderProblemLossItemVO.class);
        BigDecimal maxCompensable = salesOrderProblemLossItemService.calculateMaxCompensableAmount(
                problem.getOrderId(), problem.getId(), itemViews);
        boolean exceedsCompensable = projectedPaid.compareTo(maxCompensable) > 0;
        Assert.isTrue(exceedsCompensable, "order.problem.compensation-exceeds-compensable",
                "确认赔付或占用总额超过同源剩余可赔付额度 {0}，已支付或已占用的同源费用不能重复赔付",
                maxCompensable.setScale(2, RoundingMode.HALF_UP));
    }

    private ProblemChangeSnapshot compensationSnapshot(SalesOrderProblem problem, SalesOrderProblemRevision confirmed,
            PaymentOrder payment, BigDecimal paymentNetPaid, BigDecimal problemNetPaid) {
        ProblemChangeSnapshot snap = new ProblemChangeSnapshot();
        snap.setProblemId(problem.getId());
        snap.setProblemNumber(problem.getProblemNumber());
        snap.setOrderId(problem.getOrderId());
        snap.setVersion(problem.getVersion());
        snap.setStatus(problem.getStatus());
        if (confirmed != null) {
            snap.setRevisionId(confirmed.getId());
            snap.setRevisionStatus(confirmed.getStatus());
            snap.setCompensationAmount(confirmed.getCompensationAmount().setScale(2, RoundingMode.HALF_UP));
        }
        snap.setPaymentOrderId(payment.getId());
        snap.setPaymentNumber(payment.getPaymentNumber());
        snap.setPaymentVersion(payment.getVersion());
        snap.setPaymentAmount(payment.getAmount().setScale(2, RoundingMode.HALF_UP));
        snap.setPaymentNetPaid(paymentNetPaid.setScale(2, RoundingMode.HALF_UP));
        snap.setProblemNetPaid(problemNetPaid.setScale(2, RoundingMode.HALF_UP));
        snap.setPayeeName(payment.getPayeeName());
        snap.setAccountName(payment.getAccountName());
        snap.setBankName(payment.getBankName());
        snap.setAccountNo(payment.getAccountNo());
        return snap;
    }

    private PaymentOrderVO replayCompensationChange(SalesOrderProblemChange existing, Long paymentId) {
        PaymentOrderVO view = this.buildDetailView(paymentId);
        if (existing.getAfterData() != null) {
            view.setLatestExecutionId(existing.getAfterData().getExecutionId());
            view.setLatestTransactionId(existing.getAfterData().getFundTransactionId());
        }
        return view;
    }

    private IPage<PurchaseChangeVO> listCompensationPaymentChanges(PaymentOrder payment, Integer pageNum,
            Integer pageSize) {
        IPage<SalesOrderProblemChange> page = salesOrderProblemChangeService.listByPayment(
                payment.getSourceId(), payment.getId(), pageNum, pageSize);
        List<Long> userIds = new ArrayList<>();
        for (SalesOrderProblemChange record : page.getRecords()) {
            if (record.getCreateUser() != null) {
                userIds.add(record.getCreateUser());
            }
        }
        Map<Long, String> names = support.userNames(userIds);
        List<PurchaseChangeVO> views = new ArrayList<>();
        for (SalesOrderProblemChange record : page.getRecords()) {
            PurchaseChangeVO view = new PurchaseChangeVO();
            view.setId(record.getId());
            view.setGmtCreate(record.getGmtCreate());
            view.setCreateUser(record.getCreateUser());
            view.setTargetType(PaymentEnum.SourceType.COMPENSATION.getCode());
            view.setTargetId(payment.getId());
            view.setTargetVersion(record.getProblemVersion());
            view.setAction(record.getAction());
            view.setOperatorRoleCode(record.getOperatorRoleCode());
            view.setRecordType(PaymentEnum.SourceType.COMPENSATION.getCode());
            view.setRequestId(record.getRequestId());
            view.setBeforeData(this.toPurchaseSnapshot(record.getBeforeData()));
            view.setAfterData(this.toPurchaseSnapshot(record.getAfterData()));
            view.setOperatorName(names.get(record.getCreateUser()));
            views.add(view);
        }
        Page<PurchaseChangeVO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(views);
        return result;
    }

    private PurchaseChangeSnapshot toPurchaseSnapshot(ProblemChangeSnapshot snapshot) {
        if (snapshot == null) {
            return null;
        }
        PurchaseChangeSnapshot target = new PurchaseChangeSnapshot();
        target.setId(snapshot.getPaymentOrderId() != null ? snapshot.getPaymentOrderId() : snapshot.getProblemId());
        target.setVersion(snapshot.getPaymentVersion() != null ? snapshot.getPaymentVersion() : snapshot.getVersion());
        target.setStatus(snapshot.getStatus());
        target.setDocumentNumber(snapshot.getPaymentNumber() != null
                ? snapshot.getPaymentNumber() : snapshot.getProblemNumber());
        target.setSourceType(PaymentEnum.SourceType.COMPENSATION.getCode());
        target.setRevisionId(snapshot.getRevisionId());
        target.setTotalAmount(snapshot.getPaymentAmount() != null
                ? snapshot.getPaymentAmount() : snapshot.getCompensationAmount());
        target.setPaidAmount(snapshot.getPaymentNetPaid() != null
                ? snapshot.getPaymentNetPaid() : snapshot.getProblemNetPaid());
        if (target.getTotalAmount() != null && target.getPaidAmount() != null) {
            BigDecimal rem = target.getTotalAmount().subtract(target.getPaidAmount());
            target.setRemainingAmount(rem.signum() < 0 ? BigDecimal.ZERO : rem);
        }
        target.setActionAmount(snapshot.getActionAmount());
        target.setCounterpartyName(snapshot.getPayeeName());
        target.setAccountName(snapshot.getAccountName());
        target.setBankName(snapshot.getBankName());
        target.setAccountNo(snapshot.getAccountNo());
        target.setCompanyAccountId(snapshot.getCompanyAccountId());
        target.setOccurredAt(snapshot.getOccurredAt());
        target.setExecutionId(snapshot.getExecutionId());
        target.setFundTransactionId(snapshot.getFundTransactionId());
        target.setReason(snapshot.getReason());
        target.setRemark(snapshot.getRemark());
        return target;
    }

}
