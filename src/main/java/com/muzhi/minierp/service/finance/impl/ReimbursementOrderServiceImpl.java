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
import com.muzhi.minierp.entity.finance.ReimbursementOrder;
import com.muzhi.minierp.entity.purchase.PurchaseChange;
import com.muzhi.minierp.entity.purchase.PurchaseOrderInvoice;
import com.muzhi.minierp.entity.purchase.PurchaseOrder;
import com.muzhi.minierp.entity.purchase.PurchaseOrderReceipt;
import com.muzhi.minierp.entity.purchase.PurchaseOrderRevision;
import com.muzhi.minierp.entity.sales.SalesOrder;
import com.muzhi.minierp.enums.HttpStatus;
import com.muzhi.minierp.enums.PaymentEnum;
import com.muzhi.minierp.enums.PurchaseEnum;
import com.muzhi.minierp.enums.ReimbursementEnum;
import com.muzhi.minierp.mapper.finance.PaymentOrderMapper;
import com.muzhi.minierp.mapper.finance.ReimbursementOrderMapper;
import com.muzhi.minierp.mapper.purchase.PurchaseOrderMapper;
import com.muzhi.minierp.mapper.purchase.PurchaseOrderRevisionMapper;
import com.muzhi.minierp.mapper.sales.SalesOrderMapper;
import com.muzhi.minierp.model.UserPrincipal;
import com.muzhi.minierp.model.finance.PaymentNetStats;
import com.muzhi.minierp.model.purchase.PurchaseChangeSnapshot;
import com.muzhi.minierp.model.purchase.PurchaseLockContext;
import com.muzhi.minierp.security.SecurityUtils;
import com.muzhi.minierp.service.finance.IFundTransactionAttachmentService;
import com.muzhi.minierp.service.finance.IReimbursementOrderService;
import com.muzhi.minierp.service.purchase.IPurchaseAttachmentService;
import com.muzhi.minierp.service.purchase.IPurchaseChangeService;
import com.muzhi.minierp.service.purchase.PurchaseSubmissionHash;
import com.muzhi.minierp.service.purchase.PurchaseSupport;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.finance.FundTransactionVO;
import com.muzhi.minierp.vo.finance.ReimbursementOrderStatVO;
import com.muzhi.minierp.vo.finance.ReimbursementOrderVO;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Objects;

/**
 * <p>
 * 员工报销单独立核对、凭证补正及员工报销付款单生成服务。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Service
@RequiredArgsConstructor
public class ReimbursementOrderServiceImpl extends ServiceImpl<ReimbursementOrderMapper, ReimbursementOrder>
        implements IReimbursementOrderService {

    private static final String BALANCE_QUERY_AUTHORITY = "finance-manager:company-account:balance-query";

    private final PurchaseOrderMapper purchaseOrderMapper;

    private final PurchaseOrderRevisionMapper purchaseOrderRevisionMapper;

    private final PaymentOrderMapper paymentOrderMapper;

    private final SalesOrderMapper salesOrderMapper;

    private final IPurchaseAttachmentService attachmentService;

    private final IFundTransactionAttachmentService fundTransactionAttachmentService;

    private final IPurchaseChangeService changeService;

    private final PurchaseSupport support;

    @Override
    public IPage<ReimbursementOrderVO> list(ReimbursementOrderVO query, Integer pageNum, Integer pageSize) {
        UserPrincipal user = support.requireUser();
        boolean finance = SecurityUtils.isFinanceRole();
        String keyword = query == null ? null : StringUtils.trimToNull(query.getKeyword());
        Page<ReimbursementOrder> page = new Page<>(pageNum, pageSize);
        IPage<ReimbursementOrder> result = super.baseMapper.selectReimbursementOrderPage(
                page, query, keyword, finance, user.getId());
        List<ReimbursementOrderVO> views = this.buildViews(result.getRecords(), false);
        Page<ReimbursementOrderVO> out = new Page<>(page.getCurrent(), page.getSize(), result.getTotal());
        out.setRecords(views);
        return out;
    }

    @Override
    public ReimbursementOrderStatVO stat(ReimbursementOrderVO query) {
        UserPrincipal user = support.requireUser();
        boolean finance = SecurityUtils.isFinanceRole();
        String keyword = query == null ? null : StringUtils.trimToNull(query.getKeyword());
        return super.baseMapper.selectReimbursementOrderStat(query, keyword, finance, user.getId());
    }

    @Override
    public ReimbursementOrderVO detail(Long id) {
        ReimbursementOrder rb = super.baseMapper.selectById(id);
        Assert.isNull(rb, "purchase.reimbursement.not-found", "采购报销单不存在");
        this.checkReadable(rb);
        return this.buildViews(List.of(rb), true).get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReimbursementOrderVO supplement(ReimbursementOrderVO form) {
        UserPrincipal user = support.requireUser();
        String hash = form.getRequestId() == null ? null
                : PurchaseSubmissionHash.hash(Arrays.asList("RB_SUPPLEMENT", form.getId(), form.getVersion(),
                form.getAttachmentIds()));
        PurchaseChange existing = changeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null) {
            return this.detail(existing.getTargetId());
        }

        ReimbursementOrder initial = super.baseMapper.selectById(form.getId());
        Assert.isNull(initial, "purchase.reimbursement.not-found", "采购报销单不存在");
        Long purchaseOrderId = this.requirePurchaseSourceId(initial);
        PurchaseLockContext ctx = support.lockPurchaseChain(purchaseOrderId);
        PurchaseOrder order = ctx.getPurchaseOrder();
        ReimbursementOrder locked = super.baseMapper.selectForUpdate(form.getId());
        Assert.isNull(locked, "purchase.reimbursement.not-found", "采购报销单不存在");
        boolean allowed = SecurityUtils.isFinanceRole()
                || (user.getId() != null && user.getId().equals(locked.getEmployeeId()));
        if (!allowed) {
            throw new AccessDeniedException(HttpStatus.FORBIDDEN.getI18nCode());
        }
        Assert.isTrue(order.getCancelledAt() != null, "purchase.order.cancelled", "采购单已取消，不能执行此操作");
        Assert.isTrue(ctx.hasPendingChange(), "purchase.change.pending-paused", "采购存在待审批变更，下游操作已暂停");
        Assert.isTrue(!Objects.equals(locked.getVersion(), form.getVersion()),
                "purchase.reimbursement.version-conflict", "采购报销单已更新，请重新读取后确认");
        boolean editable = ReimbursementEnum.Status.PENDING.getCode().equals(locked.getStatus())
                || ReimbursementEnum.Status.REJECTED.getCode().equals(locked.getStatus());
        Assert.isTrue(!editable, "purchase.reimbursement.status-invalid", "已通过或已作废报销不能补正垫付凭证");

        List<Long> beforeSupplements = attachmentService.listAttachmentIds(
                PurchaseEnum.AttachmentTarget.REIMBURSEMENT, locked.getId());
        PurchaseChangeSnapshot before = this.snapshot(locked, beforeSupplements);
        // 补正凭证追加在 REIMBURSEMENT 维度，绝不覆盖审批版本的 ADVANCE 原件。
        List<Long> afterSupplements = attachmentService.append(
                PurchaseEnum.AttachmentTarget.REIMBURSEMENT, locked.getId(), form.getAttachmentIds());

        LambdaUpdateWrapper<ReimbursementOrder> update = Wrappers.lambdaUpdate();
        update.eq(ReimbursementOrder::getId, locked.getId());
        update.set(ReimbursementOrder::getStatus, ReimbursementEnum.Status.PENDING.getCode());
        update.set(ReimbursementOrder::getRejectReason, null);
        ReimbursementOrder versionCarrier = new ReimbursementOrder();
        versionCarrier.setVersion(locked.getVersion());
        int updated = super.baseMapper.update(versionCarrier, update);
        Assert.isTrue(updated != 1, "purchase.reimbursement.version-conflict", "采购报销单已更新，请重新读取后确认");

        ReimbursementOrder saved = super.baseMapper.selectById(locked.getId());
        changeService.append(order.getId(), order.getOrderId(), PurchaseEnum.ChangeTarget.REIMBURSEMENT,
                saved.getId(), saved.getVersion(), PurchaseEnum.ChangeAction.SUPPLEMENT,
                before, this.snapshot(saved, afterSupplements), form.getRequestId(), hash);
        return this.detail(saved.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReimbursementOrderVO approve(ReimbursementOrderVO form) {
        SecurityUtils.requireFinanceRole();
        UserPrincipal reviewer = support.requireUser();
        String accountName = form.getAccountName().strip();
        String bankName = form.getBankName().strip();
        String accountNo = form.getAccountNo().strip();
        String hash = form.getRequestId() == null ? null
                : PurchaseSubmissionHash.hash(Arrays.asList("RB_APPROVE", form.getId(), form.getVersion(),
                accountName, bankName, accountNo));
        PurchaseChange existing = changeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null) {
            return this.detail(existing.getTargetId());
        }

        ReimbursementOrder initial = super.baseMapper.selectById(form.getId());
        Assert.isNull(initial, "purchase.reimbursement.not-found", "采购报销单不存在");
        Long purchaseOrderId = this.requirePurchaseSourceId(initial);
        PurchaseLockContext ctx = support.lockPurchaseChain(purchaseOrderId);
        PurchaseOrder order = ctx.getPurchaseOrder();
        PurchaseOrderRevision approvedRev = ctx.getApprovedRevision();
        Assert.isTrue(order.getCancelledAt() != null, "purchase.order.cancelled", "采购单已取消，不能执行此操作");
        Assert.isNull(approvedRev, "purchase.change.not-approved", "采购尚未审批通过");
        Assert.isTrue(ctx.hasPendingChange(), "purchase.change.pending-paused", "采购存在待审批变更，下游操作已暂停");

        ReimbursementOrder locked = super.baseMapper.selectForUpdate(form.getId());
        Assert.isNull(locked, "purchase.reimbursement.not-found", "采购报销单不存在");
        Assert.isTrue(!Objects.equals(locked.getVersion(), form.getVersion()),
                "purchase.reimbursement.version-conflict", "采购报销单已更新，请重新读取后确认");
        boolean pending = ReimbursementEnum.Status.PENDING.getCode().equals(locked.getStatus());
        Assert.isTrue(!pending, "purchase.reimbursement.status-invalid", "只有待核对报销单可以通过核对");
        boolean sourceValid = ReimbursementEnum.SourceType.PURCHASE.getCode().equals(locked.getSourceType())
                && Objects.equals(locked.getSourceId(), order.getId())
                && Objects.equals(locked.getSourceRevisionId(), approvedRev.getId())
                && Objects.equals(locked.getEmployeeId(), approvedRev.getEmployeeId())
                && Objects.equals(locked.getEmployeeName(), approvedRev.getEmployeeName())
                && locked.getAmount() != null
                && approvedRev.getAdvanceAmount() != null
                && locked.getAmount().compareTo(approvedRev.getAdvanceAmount()) == 0
                && Objects.equals(locked.getExpenseDate(), this.advanceExpenseDate(approvedRev));
        Assert.isTrue(!sourceValid, "purchase.reimbursement.source-mismatch",
                "报销来源、员工、金额或费用日期与当前批准采购不一致");

        List<Long> supplements = attachmentService.listAttachmentIds(
                PurchaseEnum.AttachmentTarget.REIMBURSEMENT, locked.getId());
        PurchaseChangeSnapshot before = this.snapshot(locked, supplements);

        ReimbursementOrder patch = new ReimbursementOrder();
        patch.setId(locked.getId());
        patch.setVersion(locked.getVersion());
        patch.setStatus(ReimbursementEnum.Status.APPROVED.getCode());
        patch.setReviewedBy(reviewer.getId());
        patch.setReviewRoleCode(reviewer.getRoleCode());
        patch.setReviewedAt(OffsetDateTime.now());
        int updated = super.baseMapper.updateById(patch);
        Assert.isTrue(updated != 1, "purchase.reimbursement.version-conflict", "采购报销单已更新，请重新读取后确认");
        ReimbursementOrder saved = super.baseMapper.selectById(locked.getId());

        // 核对通过后生成或复用当前有效的员工报销付款单，仅占计划额度不出账，不等待收货或发票。
        this.ensureEmployeePayment(ctx, saved, approvedRev, accountName, bankName, accountNo);

        changeService.append(order.getId(), order.getOrderId(), PurchaseEnum.ChangeTarget.REIMBURSEMENT,
                saved.getId(), saved.getVersion(), PurchaseEnum.ChangeAction.APPROVE,
                before, this.snapshot(saved, supplements), form.getRequestId(), hash);
        return this.detail(saved.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReimbursementOrderVO reject(ReimbursementOrderVO form) {
        SecurityUtils.requireFinanceRole();
        UserPrincipal reviewer = support.requireUser();
        ReimbursementOrder initial = super.baseMapper.selectById(form.getId());
        Assert.isNull(initial, "purchase.reimbursement.not-found", "采购报销单不存在");
        Long purchaseOrderId = this.requirePurchaseSourceId(initial);
        PurchaseLockContext ctx = support.lockPurchaseChain(purchaseOrderId);
        PurchaseOrder order = ctx.getPurchaseOrder();
        Assert.isTrue(order.getCancelledAt() != null, "purchase.order.cancelled", "采购单已取消，不能执行此操作");
        Assert.isTrue(ctx.hasPendingChange(), "purchase.change.pending-paused", "采购存在待审批变更，下游操作已暂停");

        ReimbursementOrder locked = super.baseMapper.selectForUpdate(form.getId());
        Assert.isNull(locked, "purchase.reimbursement.not-found", "采购报销单不存在");
        Assert.isTrue(!Objects.equals(locked.getVersion(), form.getVersion()),
                "purchase.reimbursement.version-conflict", "采购报销单已更新，请重新读取后确认");
        boolean pending = ReimbursementEnum.Status.PENDING.getCode().equals(locked.getStatus());
        Assert.isTrue(!pending, "purchase.reimbursement.status-invalid", "只有待核对报销单可以驳回");

        List<Long> supplements = attachmentService.listAttachmentIds(
                PurchaseEnum.AttachmentTarget.REIMBURSEMENT, locked.getId());
        PurchaseChangeSnapshot before = this.snapshot(locked, supplements);

        ReimbursementOrder patch = new ReimbursementOrder();
        patch.setId(locked.getId());
        patch.setVersion(locked.getVersion());
        patch.setStatus(ReimbursementEnum.Status.REJECTED.getCode());
        patch.setReviewedBy(reviewer.getId());
        patch.setReviewRoleCode(reviewer.getRoleCode());
        patch.setReviewedAt(OffsetDateTime.now());
        patch.setRejectReason(form.getRejectReason().strip());
        int updated = super.baseMapper.updateById(patch);
        Assert.isTrue(updated != 1, "purchase.reimbursement.version-conflict", "采购报销单已更新，请重新读取后确认");

        ReimbursementOrder saved = super.baseMapper.selectById(locked.getId());
        changeService.append(order.getId(), order.getOrderId(), PurchaseEnum.ChangeTarget.REIMBURSEMENT,
                saved.getId(), saved.getVersion(), PurchaseEnum.ChangeAction.REJECT,
                before, this.snapshot(saved, supplements), null, null);
        return this.detail(saved.getId());
    }

    private void ensureEmployeePayment(PurchaseLockContext ctx, ReimbursementOrder rb,
            PurchaseOrderRevision approvedRev, String accountName, String bankName, String accountNo) {
        PurchaseOrder order = ctx.getPurchaseOrder();
        PaymentOrder activeEmp = null;
        BigDecimal otherPlanned = BigDecimal.ZERO;
        for (PaymentOrder payment : ctx.getPayments()) {
            if (!PurchaseEnum.PaymentStatus.ACTIVE.getCode().equals(payment.getStatus())) {
                continue;
            }
            boolean employeeSource = PaymentEnum.SourceType.REIMBURSEMENT.getCode().equals(payment.getSourceType());
            if (employeeSource && Objects.equals(payment.getSourceId(), rb.getId())) {
                activeEmp = payment;
            } else {
                otherPlanned = otherPlanned.add(payment.getAmount());
            }
        }
        BigDecimal advance = approvedRev.getAdvanceAmount();
        boolean plannedExceeds = otherPlanned.add(advance).compareTo(approvedRev.getTotalAmount()) > 0;
        Assert.isTrue(plannedExceeds, "purchase.payment.planned-exceeds-payable", "各阶段计划付款合计超过供应商应付全额");

        if (activeEmp != null) {
            BigDecimal paid = ctx.netPaidOf(activeEmp.getId());
            boolean everPosted = ctx.hasEverPosted(activeEmp.getId());
            PurchaseChangeSnapshot before = support.snapshotPayment(activeEmp, paid);
            LambdaUpdateWrapper<PaymentOrder> update = Wrappers.lambdaUpdate();
            update.eq(PaymentOrder::getId, activeEmp.getId());
            update.set(PaymentOrder::getSourceType, PaymentEnum.SourceType.REIMBURSEMENT.getCode());
            update.set(PaymentOrder::getSourceId, rb.getId());
            update.set(PaymentOrder::getPurchaseOrderId, order.getId());
            update.set(PaymentOrder::getRevisionId, approvedRev.getId());
            update.set(PaymentOrder::getPaymentStage, null);
            update.set(PaymentOrder::getAmount, advance);
            update.set(PaymentOrder::getPayeeId, approvedRev.getEmployeeId());
            update.set(PaymentOrder::getPayeeName, approvedRev.getEmployeeName());
            if (!everPosted) {
                update.set(PaymentOrder::getAccountName, accountName);
                update.set(PaymentOrder::getBankName, bankName);
                update.set(PaymentOrder::getAccountNo, accountNo);
            }
            PaymentOrder versionCarrier = new PaymentOrder();
            versionCarrier.setVersion(activeEmp.getVersion());
            int updated = paymentOrderMapper.update(versionCarrier, update);
            Assert.isTrue(updated != 1, "purchase.payment.version-conflict", "采购付款单已更新，请重新读取后确认");
            PaymentOrder refreshed = paymentOrderMapper.selectById(activeEmp.getId());
            changeService.append(order.getId(), order.getOrderId(), PurchaseEnum.ChangeTarget.PAYMENT,
                    refreshed.getId(), refreshed.getVersion(), PurchaseEnum.ChangeAction.UPDATE_AMOUNT,
                    before, support.snapshotPayment(refreshed, paid), null, null);
            return;
        }

        long paymentId = IdWorker.getId();
        PaymentOrder payment = new PaymentOrder();
        payment.setId(paymentId);
        payment.setPaymentNumber("PP-" + paymentId);
        payment.setSourceType(PaymentEnum.SourceType.REIMBURSEMENT.getCode());
        payment.setSourceId(rb.getId());
        payment.setPurchaseOrderId(order.getId());
        payment.setRevisionId(approvedRev.getId());
        payment.setPaymentStage(null);
        payment.setAmount(advance);
        payment.setPayeeId(approvedRev.getEmployeeId());
        payment.setPayeeName(approvedRev.getEmployeeName());
        payment.setAccountName(accountName);
        payment.setBankName(bankName);
        payment.setAccountNo(accountNo);
        payment.setStatus(PurchaseEnum.PaymentStatus.ACTIVE.getCode());
        payment.setVersion(0);
        payment.setIsDeleted(false);
        paymentOrderMapper.insert(payment);

        changeService.append(order.getId(), order.getOrderId(), PurchaseEnum.ChangeTarget.PAYMENT,
                payment.getId(), payment.getVersion(), PurchaseEnum.ChangeAction.CREATE,
                null, support.snapshotPayment(payment, BigDecimal.ZERO), null, null);
    }

    private List<ReimbursementOrderVO> buildViews(List<ReimbursementOrder> records, boolean includeDetail) {
        if (records == null || records.isEmpty()) {
            return List.of();
        }
        Set<Long> purchaseIds = new HashSet<>();
        Set<Long> sourceRevisionIds = new HashSet<>();
        Set<Long> reimbursementIds = new HashSet<>();
        for (ReimbursementOrder rb : records) {
            reimbursementIds.add(rb.getId());
            if (ReimbursementEnum.SourceType.PURCHASE.getCode().equals(rb.getSourceType())
                    && rb.getSourceId() != null) {
                purchaseIds.add(rb.getSourceId());
            }
            if (rb.getSourceRevisionId() != null) {
                sourceRevisionIds.add(rb.getSourceRevisionId());
            }
        }
        Map<Long, PurchaseOrder> orderById = support.findPurchaseOrdersByIds(purchaseIds);
        Map<Long, PurchaseOrderRevision> sourceRevisionById = support.findRevisionsByIds(sourceRevisionIds);
        Map<Long, PurchaseOrderRevision> approvedByOrder = support.findApprovedRevisions(purchaseIds);
        Map<Long, PurchaseOrderRevision> openByOrder = support.findOpenRevisions(purchaseIds);
        Set<Long> salesOrderIds = new HashSet<>();
        for (PurchaseOrder order : orderById.values()) {
            if (order.getOrderId() != null) {
                salesOrderIds.add(order.getOrderId());
            }
        }
        Map<Long, SalesOrder> salesOrderById = support.findSalesOrdersByIds(salesOrderIds);
        Set<Long> invoiceRevisionIds = new HashSet<>();
        for (ReimbursementOrder rb : records) {
            PurchaseOrderRevision sourceRevision = rb.getSourceRevisionId() == null
                    ? null : sourceRevisionById.get(rb.getSourceRevisionId());
            PurchaseOrderRevision approved = rb.getSourceId() == null
                    ? null : approvedByOrder.get(rb.getSourceId());
            PurchaseOrderRevision invoiceRevision = sourceRevision != null ? sourceRevision : approved;
            if (invoiceRevision != null) {
                invoiceRevisionIds.add(invoiceRevision.getId());
            }
        }
        Map<Long, PurchaseOrderInvoice> invoiceByRevision = support.findInvoicesByRevisionIds(invoiceRevisionIds);
        List<Long> approvedRevisionIds = approvedByOrder.values().stream()
                .map(PurchaseOrderRevision::getId).toList();
        Map<Long, PurchaseOrderReceipt> receiptByRevision = support.findReceiptsByRevisionIds(approvedRevisionIds);
        Map<Long, List<PaymentOrder>> paymentsByReimbursement =
                support.findPaymentsByReimbursementIds(reimbursementIds);
        List<Long> paymentIds = paymentsByReimbursement.values().stream()
                .flatMap(List::stream).map(PaymentOrder::getId).toList();
        Map<Long, PaymentNetStats> stats = support.loadNetStats(paymentIds);
        Set<Long> reviewerIds = new HashSet<>();
        for (ReimbursementOrder rb : records) {
            if (rb.getReviewedBy() != null) {
                reviewerIds.add(rb.getReviewedBy());
            }
        }
        Map<Long, String> reviewerNames = support.userNames(reviewerIds);

        List<ReimbursementOrderVO> views = new ArrayList<>();
        for (ReimbursementOrder rb : records) {
            ReimbursementOrderVO view = BeanConvertUtils.convert(rb, ReimbursementOrderVO.class);
            boolean purchaseSource = ReimbursementEnum.SourceType.PURCHASE.getCode().equals(rb.getSourceType());
            PurchaseOrder order = purchaseSource && rb.getSourceId() != null
                    ? orderById.get(rb.getSourceId()) : null;
            PurchaseOrderRevision sourceRevision = rb.getSourceRevisionId() == null
                    ? null : sourceRevisionById.get(rb.getSourceRevisionId());
            PurchaseOrderRevision approved = order == null ? null : approvedByOrder.get(order.getId());
            PurchaseOrderRevision open = order == null ? null : openByOrder.get(order.getId());
            boolean pendingChange = order != null && approved != null && open != null
                    && PurchaseEnum.RevisionStatus.PENDING.getCode().equals(open.getStatus());

            if (order != null) {
                view.setPurchaseOrderId(order.getId());
                view.setPurchaseNumber(order.getPurchaseNumber());
                view.setOrderId(order.getOrderId());
                SalesOrder salesOrder = order.getOrderId() == null ? null : salesOrderById.get(order.getOrderId());
                if (salesOrder != null) {
                    view.setOrderNumber(salesOrder.getOrderNumber());
                }
            } else if (purchaseSource) {
                view.setPurchaseOrderId(rb.getSourceId());
            }
            if (sourceRevision != null) {
                view.setAdvancedAt(sourceRevision.getAdvancedAt());
            }
            PurchaseOrderRevision invoiceRevision = sourceRevision != null ? sourceRevision : approved;
            if (invoiceRevision != null) {
                PurchaseOrderInvoice invoice = invoiceByRevision.get(invoiceRevision.getId());
                view.setInvoiceStatus(invoice == null
                        ? PurchaseEnum.InvoiceStatus.MISSING.getCode() : invoice.getStatus());
                view.setInvoiceNumber(invoice == null ? null : invoice.getInvoiceNumber());
            }
            view.setHasPendingChange(pendingChange);
            String reviewerName = rb.getReviewedBy() == null
                    ? null : reviewerNames.get(rb.getReviewedBy());
            view.setReviewerName(reviewerName);

            List<PaymentOrder> empPayments = paymentsByReimbursement.getOrDefault(rb.getId(), List.of());
            PaymentOrder currentPayment = null;
            for (PaymentOrder payment : empPayments) {
                if (PurchaseEnum.PaymentStatus.ACTIVE.getCode().equals(payment.getStatus())) {
                    currentPayment = payment;
                    break;
                }
            }
            if (currentPayment == null && !empPayments.isEmpty()) {
                currentPayment = empPayments.get(0);
            }
            BigDecimal paid = BigDecimal.ZERO;
            boolean hasUnknown = false;
            for (PaymentOrder payment : empPayments) {
                PaymentNetStats stat = stats.get(payment.getId());
                if (stat != null) {
                    if (stat.getNetPaidAmount() != null) {
                        paid = paid.add(stat.getNetPaidAmount());
                    }
                    if (stat.getUnknownCount() != null && stat.getUnknownCount() > 0) {
                        hasUnknown = true;
                    }
                }
            }
            view.setPaidAmount(paid);
            BigDecimal amount = rb.getAmount() == null ? BigDecimal.ZERO : rb.getAmount();
            BigDecimal unpaid = amount.subtract(paid);
            view.setUnpaidAmount(unpaid.signum() < 0 ? BigDecimal.ZERO : unpaid);
            view.setHasUnknownPayment(hasUnknown);

            if (currentPayment != null) {
                PaymentNetStats currentStat = stats.get(currentPayment.getId());
                BigDecimal currentNet = currentStat == null || currentStat.getNetPaidAmount() == null
                        ? BigDecimal.ZERO : currentStat.getNetPaidAmount();
                boolean currentUnknown = currentStat != null && currentStat.getUnknownCount() != null
                        && currentStat.getUnknownCount() > 0;
                view.setPaymentId(currentPayment.getId());
                view.setPaymentNumber(currentPayment.getPaymentNumber());
                view.setPaymentStatus(currentPayment.getStatus());
                if (support.canReadEmployeeBankDetails(currentPayment.getPayeeId())) {
                    view.setAccountName(currentPayment.getAccountName());
                    view.setBankName(currentPayment.getBankName());
                    view.setAccountNo(currentPayment.getAccountNo());
                }
                view.setExecutionStatus(support.computePaymentExecutionStatus(
                        currentPayment, currentNet, currentUnknown, pendingChange, rb));
                PurchaseOrderReceipt receipt = approved == null ? null : receiptByRevision.get(approved.getId());
                PurchaseOrderInvoice invoice = approved == null ? null : invoiceByRevision.get(approved.getId());
                String blockReason = support.paymentBlockReason(order, approved, currentPayment, currentNet,
                        currentUnknown, pendingChange, rb, receipt, invoice);
                view.setExecutable(blockReason == null);
            } else {
                view.setExecutable(false);
            }

            if (includeDetail) {
                if (rb.getSourceRevisionId() != null) {
                    view.setAdvanceAttachments(attachmentService.listViews(
                            PurchaseEnum.AttachmentTarget.ADVANCE, rb.getSourceRevisionId()));
                } else {
                    view.setAdvanceAttachments(List.of());
                }
                view.setSupplementAttachments(attachmentService.listViews(
                        PurchaseEnum.AttachmentTarget.REIMBURSEMENT, rb.getId()));
                if (currentPayment != null) {
                    List<FundTransaction> txns = paymentOrderMapper.selectPaymentTransactions(currentPayment.getId());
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
                } else {
                    view.setTransactions(List.of());
                }
            }
            views.add(view);
        }
        return views;
    }

    private void checkReadable(ReimbursementOrder rb) {
        if (SecurityUtils.isFinanceRole()) {
            return;
        }
        UserPrincipal user = support.requireUser();
        boolean own = user.getId() != null && user.getId().equals(rb.getEmployeeId());
        Assert.isTrue(!own, "purchase.reimbursement.not-found", "采购报销单不存在");
    }

    private Long requirePurchaseSourceId(ReimbursementOrder rb) {
        boolean purchaseSource = ReimbursementEnum.SourceType.PURCHASE.getCode().equals(rb.getSourceType());
        Assert.isTrue(!purchaseSource || rb.getSourceId() == null,
                "purchase.reimbursement.source-mismatch", "报销来源与采购归属不一致");
        return rb.getSourceId();
    }

    private LocalDate advanceExpenseDate(PurchaseOrderRevision revision) {
        if (revision == null || revision.getAdvancedAt() == null) {
            return null;
        }
        return revision.getAdvancedAt().atZoneSameInstant(ZoneId.of("Asia/Taipei")).toLocalDate();
    }

    private PurchaseChangeSnapshot snapshot(ReimbursementOrder rb, List<Long> supplements) {
        PurchaseChangeSnapshot snap = new PurchaseChangeSnapshot();
        snap.setId(rb.getId());
        snap.setVersion(rb.getVersion());
        snap.setDocumentNumber(rb.getReimbursementNumber());
        snap.setRevisionId(rb.getSourceRevisionId());
        snap.setStatus(rb.getStatus());
        snap.setReason(rb.getRejectReason());
        snap.setEmployeeId(rb.getEmployeeId());
        snap.setEmployeeName(rb.getEmployeeName());
        snap.setTotalAmount(rb.getAmount());
        snap.setAttachmentIds(supplements);
        return snap;
    }
}
