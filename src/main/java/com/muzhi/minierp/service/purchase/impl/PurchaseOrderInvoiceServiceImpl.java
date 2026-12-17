package com.muzhi.minierp.service.purchase.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.muzhi.minierp.entity.purchase.PurchaseChange;
import com.muzhi.minierp.entity.purchase.PurchaseOrderInvoice;
import com.muzhi.minierp.entity.purchase.PurchaseOrderInvoiceItem;
import com.muzhi.minierp.entity.purchase.PurchaseOrderItem;
import com.muzhi.minierp.entity.purchase.PurchaseOrder;
import com.muzhi.minierp.entity.purchase.PurchaseOrderReceipt;
import com.muzhi.minierp.entity.purchase.PurchaseOrderRevision;
import com.muzhi.minierp.enums.OrderEnum;
import com.muzhi.minierp.enums.PurchaseEnum;
import com.muzhi.minierp.mapper.purchase.PurchaseOrderInvoiceItemMapper;
import com.muzhi.minierp.mapper.purchase.PurchaseOrderInvoiceMapper;
import com.muzhi.minierp.model.UserPrincipal;
import com.muzhi.minierp.model.purchase.PurchaseChangeItemSnapshot;
import com.muzhi.minierp.model.purchase.PurchaseChangeSnapshot;
import com.muzhi.minierp.model.purchase.PurchaseLockContext;
import com.muzhi.minierp.security.SecurityUtils;
import com.muzhi.minierp.service.purchase.IPurchaseAttachmentService;
import com.muzhi.minierp.service.purchase.IPurchaseChangeService;
import com.muzhi.minierp.service.purchase.IPurchaseOrderInvoiceService;
import com.muzhi.minierp.service.purchase.PurchaseSubmissionHash;
import com.muzhi.minierp.service.purchase.PurchaseSupport;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.purchase.PurchaseOrderInvoiceItemVO;
import com.muzhi.minierp.vo.purchase.PurchaseOrderInvoiceVO;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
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
 * 采购票据登记、财务核票及三单匹配服务，按批准约定联动供应商见票付款阶段。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Service
@RequiredArgsConstructor
public class PurchaseOrderInvoiceServiceImpl extends ServiceImpl<PurchaseOrderInvoiceMapper, PurchaseOrderInvoice> implements IPurchaseOrderInvoiceService {

    private final PurchaseOrderInvoiceItemMapper purchaseOrderInvoiceItemMapper;

    private final IPurchaseAttachmentService attachmentService;

    private final IPurchaseChangeService changeService;

    private final PurchaseSupport support;

    @Override
    public PurchaseOrderInvoiceVO detail(Long purchaseOrderId) {
        support.requireReadablePurchase(purchaseOrderId);
        PurchaseOrderRevision approved = support.findApprovedRevision(purchaseOrderId);
        if (approved == null) {
            return null;
        }
        PurchaseOrderInvoice invoice = support.findInvoiceByRevision(approved.getId());
        if (invoice == null) {
            return null;
        }
        return this.buildView(purchaseOrderId, invoice);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PurchaseOrderInvoiceVO save(PurchaseOrderInvoiceVO form) {
        support.requireUser();
        String hash = form.getRequestId() == null ? null : this.hashInvoiceSave(form);
        PurchaseChange existingReq = changeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existingReq != null) {
            return this.detail(existingReq.getPurchaseOrderId());
        }

        PurchaseLockContext ctx = support.lockPurchaseChain(form.getPurchaseOrderId());
        PurchaseOrder order = ctx.getPurchaseOrder();
        support.requireMaintainable(order);
        Assert.isTrue(order.getCancelledAt() != null, "purchase.order.cancelled", "采购单已取消，不能执行此操作");
        PurchaseOrderRevision approved = ctx.getApprovedRevision();
        Assert.isNull(approved, "purchase.invoice.not-approved", "采购尚未审批通过，不能登记票据");
        Assert.isTrue(ctx.hasPendingChange(), "purchase.change.pending-paused", "采购存在待审批变更，下游操作已暂停");
        if (ctx.getSalesOrder() != null
                && OrderEnum.Status.COMPLETED.getCode().equals(ctx.getSalesOrder().getStatus())) {
            Assert.isTrue(true, "purchase.order.sales-order-completed",
                    "关联销售订单已完结，不能修改票据状态");
        }

        List<PurchaseOrderItem> approvedItems = support.findRevisionItems(approved.getId());
        Set<Long> approvedIds = new HashSet<>();
        for (PurchaseOrderItem item : approvedItems) {
            approvedIds.add(item.getId());
        }
        Assert.isTrue(form.getItems().size() != approvedItems.size(), "purchase.invoice.item-mismatch",
                "票据明细必须完整对应当前批准采购明细");
        for (PurchaseOrderInvoiceItemVO input : form.getItems()) {
            Assert.isTrue(!approvedIds.contains(input.getPurchaseItemId()), "purchase.invoice.item-mismatch",
                    "票据明细必须完整对应当前批准采购明细");
        }

        PurchaseOrderInvoice existing = support.findInvoiceByRevision(approved.getId());
        PurchaseChangeSnapshot before = null;
        PurchaseOrderInvoice saved;
        PurchaseEnum.ChangeAction action;
        if (existing == null) {
            action = PurchaseEnum.ChangeAction.REGISTER;
            PurchaseOrderInvoice invoice = new PurchaseOrderInvoice();
            invoice.setId(IdWorker.getId());
            invoice.setRevisionId(approved.getId());
            invoice.setInvoiceNumber(form.getInvoiceNumber().strip());
            invoice.setInvoiceDate(form.getInvoiceDate());
            invoice.setCompanyName(form.getCompanyName().strip());
            invoice.setSupplierName(form.getSupplierName().strip());
            invoice.setTotalAmount(form.getTotalAmount());
            invoice.setStatus(PurchaseEnum.InvoiceStatus.PENDING.getCode());
            invoice.setVersion(0);
            invoice.setIsDeleted(false);
            super.baseMapper.insert(invoice);
            saved = super.baseMapper.selectById(invoice.getId());
        } else {
            Assert.isTrue(!Objects.equals(existing.getVersion(), form.getVersion()),
                    "purchase.invoice.version-conflict", "票据记录已更新，请重新读取后确认");
            action = PurchaseEnum.ChangeAction.UPDATE;
            before = this.snapshot(existing, this.findInvoiceItems(existing.getId()),
                    attachmentService.listAttachmentIds(PurchaseEnum.AttachmentTarget.INVOICE, existing.getId()));
            LambdaUpdateWrapper<PurchaseOrderInvoice> update = Wrappers.lambdaUpdate();
            update.eq(PurchaseOrderInvoice::getId, existing.getId());
            update.set(PurchaseOrderInvoice::getInvoiceNumber, form.getInvoiceNumber().strip());
            update.set(PurchaseOrderInvoice::getInvoiceDate, form.getInvoiceDate());
            update.set(PurchaseOrderInvoice::getCompanyName, form.getCompanyName().strip());
            update.set(PurchaseOrderInvoice::getSupplierName, form.getSupplierName().strip());
            update.set(PurchaseOrderInvoice::getTotalAmount, form.getTotalAmount());
            update.set(PurchaseOrderInvoice::getStatus, PurchaseEnum.InvoiceStatus.PENDING.getCode());
            update.set(PurchaseOrderInvoice::getDifferenceReason, null);
            update.set(PurchaseOrderInvoice::getCheckedBy, null);
            update.set(PurchaseOrderInvoice::getCheckRoleCode, null);
            update.set(PurchaseOrderInvoice::getCheckedAt, null);
            PurchaseOrderInvoice versionCarrier = new PurchaseOrderInvoice();
            versionCarrier.setVersion(existing.getVersion());
            int updated = super.baseMapper.update(versionCarrier, update);
            Assert.isTrue(updated != 1, "purchase.invoice.version-conflict", "票据记录已更新，请重新读取后确认");
            saved = super.baseMapper.selectById(existing.getId());
        }

        Map<Long, PurchaseOrderInvoiceItem> existingLinesByItem = new HashMap<>();
        for (PurchaseOrderInvoiceItem existingLine : this.findInvoiceItems(saved.getId())) {
            existingLinesByItem.put(existingLine.getPurchaseItemId(), existingLine);
        }
        List<PurchaseOrderInvoiceItem> savedLines = new ArrayList<>();
        for (PurchaseOrderInvoiceItemVO input : form.getItems()) {
            BigDecimal lineAmount = input.getQuantity().multiply(input.getUnitPrice()).setScale(2, RoundingMode.HALF_UP);
            PurchaseOrderInvoiceItem oldLine = existingLinesByItem.get(input.getPurchaseItemId());
            if (oldLine != null) {
                PurchaseOrderInvoiceItem patch = new PurchaseOrderInvoiceItem();
                patch.setId(oldLine.getId());
                patch.setQuantity(input.getQuantity());
                patch.setUnitPrice(input.getUnitPrice());
                patch.setLineAmount(lineAmount);
                purchaseOrderInvoiceItemMapper.updateById(patch);
                oldLine.setQuantity(input.getQuantity());
                oldLine.setUnitPrice(input.getUnitPrice());
                oldLine.setLineAmount(lineAmount);
                savedLines.add(oldLine);
            } else {
                PurchaseOrderInvoiceItem line = new PurchaseOrderInvoiceItem();
                line.setId(IdWorker.getId());
                line.setInvoiceId(saved.getId());
                line.setPurchaseItemId(input.getPurchaseItemId());
                line.setQuantity(input.getQuantity());
                line.setUnitPrice(input.getUnitPrice());
                line.setLineAmount(lineAmount);
                line.setIsDeleted(false);
                purchaseOrderInvoiceItemMapper.insert(line);
                savedLines.add(line);
            }
        }

        Set<Long> allowed = new HashSet<>(attachmentService.listAttachmentIds(
                PurchaseEnum.AttachmentTarget.INVOICE, saved.getId()));
        List<Long> files = attachmentService.replace(PurchaseEnum.AttachmentTarget.INVOICE,
                saved.getId(), form.getAttachmentIds(), allowed);

        changeService.append(order.getId(), order.getOrderId(), PurchaseEnum.ChangeTarget.INVOICE,
                saved.getId(), saved.getVersion(), action, before, this.snapshot(saved, savedLines, files),
                form.getRequestId(), hash);
        return this.buildView(order.getId(), saved);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PurchaseOrderInvoiceVO check(PurchaseOrderInvoiceVO form) {
        SecurityUtils.requireFinanceRole();
        UserPrincipal checker = support.requireUser();
        PurchaseLockContext ctx = support.lockPurchaseChain(form.getPurchaseOrderId());
        PurchaseOrder order = ctx.getPurchaseOrder();
        Assert.isTrue(order.getCancelledAt() != null, "purchase.order.cancelled", "采购单已取消，不能执行此操作");
        PurchaseOrderRevision approved = ctx.getApprovedRevision();
        Assert.isNull(approved, "purchase.invoice.not-approved", "采购尚未审批通过");
        Assert.isTrue(ctx.hasPendingChange(), "purchase.change.pending-paused", "采购存在待审批变更，下游操作已暂停");
        if (ctx.getSalesOrder() != null
                && OrderEnum.Status.COMPLETED.getCode().equals(ctx.getSalesOrder().getStatus())) {
            Assert.isTrue(true, "purchase.order.sales-order-completed",
                    "关联销售订单已完结，不能修改票据核对状态");
        }

        PurchaseOrderInvoice invoice = support.findInvoiceByRevision(approved.getId());
        Assert.isNull(invoice, "purchase.invoice.not-found", "当前采购尚未登记票据");
        boolean idMismatch = !Objects.equals(invoice.getId(), form.getId());
        Assert.isTrue(idMismatch, "purchase.invoice.id-mismatch",
                "当前核对的票据记录已变更，请重新读取最新票据后再核对");
        Assert.isTrue(!Objects.equals(invoice.getVersion(), form.getVersion()),
                "purchase.invoice.version-conflict", "票据记录已更新，请重新读取后确认");

        List<PurchaseOrderItem> approvedItems = support.findRevisionItems(approved.getId());
        List<PurchaseOrderInvoiceItem> invoiceItems = this.findInvoiceItems(invoice.getId());
        List<Long> files = attachmentService.listAttachmentIds(PurchaseEnum.AttachmentTarget.INVOICE, invoice.getId());
        PurchaseChangeSnapshot before = this.snapshot(invoice, invoiceItems, files);

        List<String> diffs = this.compareInvoiceToPurchase(approved, approvedItems, invoice, invoiceItems, files);
        if (Boolean.FALSE.equals(form.getHeaderMatched())) {
            diffs.add(form.getDifferenceReason().strip());
        }

        PurchaseOrderReceipt receipt = support.findReceiptByRevision(approved.getId());
        boolean receiptAccepted = receipt != null
                && PurchaseEnum.ReceiptStatus.ACCEPTED.getCode().equals(receipt.getStatus());

        PurchaseEnum.InvoiceStatus nextStatus;
        String diffReason = null;
        if (!diffs.isEmpty()) {
            nextStatus = PurchaseEnum.InvoiceStatus.MISMATCH;
            String joined = String.join("；", diffs);
            if (Boolean.TRUE.equals(form.getHeaderMatched()) && StringUtils.isNotBlank(form.getDifferenceReason())) {
                joined = joined + "；" + form.getDifferenceReason().strip();
            }
            diffReason = joined.length() > 1024 ? joined.substring(0, 1024) : joined;
        } else if (receiptAccepted) {
            nextStatus = PurchaseEnum.InvoiceStatus.MATCHED;
        } else {
            nextStatus = PurchaseEnum.InvoiceStatus.WAIT_RECEIPT;
        }

        LambdaUpdateWrapper<PurchaseOrderInvoice> update = Wrappers.lambdaUpdate();
        update.eq(PurchaseOrderInvoice::getId, invoice.getId());
        update.set(PurchaseOrderInvoice::getStatus, nextStatus.getCode());
        update.set(PurchaseOrderInvoice::getDifferenceReason, diffReason);
        update.set(PurchaseOrderInvoice::getCheckedBy, checker.getId());
        update.set(PurchaseOrderInvoice::getCheckRoleCode, checker.getRoleCode());
        update.set(PurchaseOrderInvoice::getCheckedAt, OffsetDateTime.now());
        PurchaseOrderInvoice versionCarrier = new PurchaseOrderInvoice();
        versionCarrier.setVersion(invoice.getVersion());
        int updated = super.baseMapper.update(versionCarrier, update);
        Assert.isTrue(updated != 1, "purchase.invoice.version-conflict", "票据记录已更新，请重新读取后确认");
        PurchaseOrderInvoice saved = super.baseMapper.selectById(invoice.getId());

        // 核票资料一致（WAIT_RECEIPT 或 MATCHED）时检查是否触发约定的见票供应商付款单。
        if (nextStatus == PurchaseEnum.InvoiceStatus.WAIT_RECEIPT
                || nextStatus == PurchaseEnum.InvoiceStatus.MATCHED) {
            support.ensureSupplierStagePayments(order, approved, receipt, saved, ctx.getPayments());
        }

        changeService.append(order.getId(), order.getOrderId(), PurchaseEnum.ChangeTarget.INVOICE,
                saved.getId(), saved.getVersion(), PurchaseEnum.ChangeAction.CHECK,
                before, this.snapshot(saved, invoiceItems, files), null, null);
        return this.buildView(order.getId(), saved);
    }

    private List<String> compareInvoiceToPurchase(PurchaseOrderRevision approved, List<PurchaseOrderItem> approvedItems,
            PurchaseOrderInvoice invoice, List<PurchaseOrderInvoiceItem> invoiceItems, List<Long> files) {
        List<String> diffs = new ArrayList<>();
        if (files.isEmpty()) {
            diffs.add("缺少票据凭证附件");
        }
        if (!Objects.equals(StringUtils.trimToEmpty(approved.getSupplierName()),
                StringUtils.trimToEmpty(invoice.getSupplierName()))) {
            diffs.add("票面供应商名称与采购供应商不一致");
        }
        if (invoice.getTotalAmount().compareTo(approved.getTotalAmount()) != 0) {
            diffs.add("票面全额与采购总额不一致");
        }
        Map<Long, PurchaseOrderInvoiceItem> invByItemId = new HashMap<>();
        BigDecimal sum = BigDecimal.ZERO;
        for (PurchaseOrderInvoiceItem line : invoiceItems) {
            invByItemId.put(line.getPurchaseItemId(), line);
            sum = sum.add(line.getLineAmount());
        }
        if (sum.compareTo(invoice.getTotalAmount()) != 0) {
            diffs.add("票面明细小计合计与票面全额不一致");
        }
        for (int i = 0; i < approvedItems.size(); i++) {
            PurchaseOrderItem ordered = approvedItems.get(i);
            PurchaseOrderInvoiceItem billed = invByItemId.get(ordered.getId());
            if (billed == null) {
                diffs.add("缺少第 " + (i + 1) + " 行票据明细");
                continue;
            }
            if (billed.getQuantity().compareTo(ordered.getQuantity()) != 0) {
                diffs.add("第 " + (i + 1) + " 行票面数量与采购数量不一致");
            }
            if (billed.getUnitPrice().compareTo(ordered.getUnitPrice()) != 0) {
                diffs.add("第 " + (i + 1) + " 行票面单价与采购单价不一致");
            }
            if (billed.getLineAmount().compareTo(ordered.getLineAmount()) != 0) {
                diffs.add("第 " + (i + 1) + " 行票面小计与采购小计不一致");
            }
        }
        return diffs;
    }

    private List<PurchaseOrderInvoiceItem> findInvoiceItems(Long invoiceId) {
        LambdaQueryWrapper<PurchaseOrderInvoiceItem> query = Wrappers.lambdaQuery();
        query.eq(PurchaseOrderInvoiceItem::getInvoiceId, invoiceId);
        query.orderByAsc(PurchaseOrderInvoiceItem::getId);
        return purchaseOrderInvoiceItemMapper.selectList(query);
    }

    private PurchaseOrderInvoiceVO buildView(Long purchaseOrderId, PurchaseOrderInvoice invoice) {
        PurchaseOrderInvoiceVO view = BeanConvertUtils.convert(invoice, PurchaseOrderInvoiceVO.class);
        view.setPurchaseOrderId(purchaseOrderId);
        view.setCreatorName(support.userName(invoice.getCreateUser()));
        view.setCheckerName(support.userName(invoice.getCheckedBy()));
        List<PurchaseOrderInvoiceItem> lines = this.findInvoiceItems(invoice.getId());
        Map<Long, PurchaseOrderItem> pItems = new HashMap<>();
        for (PurchaseOrderItem pi : support.findRevisionItems(invoice.getRevisionId())) {
            pItems.put(pi.getId(), pi);
        }
        List<PurchaseOrderInvoiceItemVO> lineViews = new ArrayList<>();
        for (PurchaseOrderInvoiceItem line : lines) {
            PurchaseOrderInvoiceItemVO lv = BeanConvertUtils.convert(line, PurchaseOrderInvoiceItemVO.class);
            PurchaseOrderItem pi = pItems.get(line.getPurchaseItemId());
            if (pi != null) {
                lv.setProductName(pi.getProductName());
                lv.setSpecification(pi.getSpecification());
                lv.setUnitName(pi.getUnitName());
                lv.setOrderedQuantity(pi.getQuantity());
                lv.setOrderedUnitPrice(pi.getUnitPrice());
                lv.setOrderedLineAmount(pi.getLineAmount());
            }
            lineViews.add(lv);
        }
        view.setItems(lineViews);
        view.setAttachmentIds(attachmentService.listAttachmentIds(PurchaseEnum.AttachmentTarget.INVOICE, invoice.getId()));
        view.setAttachments(attachmentService.listViews(PurchaseEnum.AttachmentTarget.INVOICE, invoice.getId()));
        return view;
    }

    private PurchaseChangeSnapshot snapshot(PurchaseOrderInvoice invoice, List<PurchaseOrderInvoiceItem> lines,
            List<Long> files) {
        PurchaseChangeSnapshot snap = new PurchaseChangeSnapshot();
        snap.setId(invoice.getId());
        snap.setVersion(invoice.getVersion());
        snap.setRevisionId(invoice.getRevisionId());
        snap.setDocumentNumber(invoice.getInvoiceNumber());
        snap.setBusinessDate(invoice.getInvoiceDate());
        snap.setCompanyName(invoice.getCompanyName());
        snap.setCounterpartyName(invoice.getSupplierName());
        snap.setTotalAmount(invoice.getTotalAmount());
        snap.setStatus(invoice.getStatus());
        snap.setReason(invoice.getDifferenceReason());
        snap.setAttachmentIds(files);
        List<PurchaseChangeItemSnapshot> itemSnaps = new ArrayList<>();
        for (PurchaseOrderInvoiceItem line : lines) {
            PurchaseChangeItemSnapshot is = new PurchaseChangeItemSnapshot();
            is.setPurchaseItemId(line.getPurchaseItemId());
            is.setQuantity(line.getQuantity());
            is.setUnitPrice(line.getUnitPrice());
            is.setLineAmount(line.getLineAmount());
            itemSnaps.add(is);
        }
        snap.setItems(itemSnaps);
        return snap;
    }

    private String hashInvoiceSave(PurchaseOrderInvoiceVO form) {
        List<Object> itemsDigest = new ArrayList<>();
        for (PurchaseOrderInvoiceItemVO item : form.getItems()) {
            itemsDigest.add(Arrays.asList(item.getPurchaseItemId(), PurchaseSubmissionHash.amount(item.getQuantity()),
                    PurchaseSubmissionHash.amount(item.getUnitPrice())));
        }
        return PurchaseSubmissionHash.hash(Arrays.asList(
                "INVOICE_SAVE", form.getPurchaseOrderId(), form.getVersion(), form.getInvoiceNumber().strip(),
                form.getInvoiceDate() == null ? null : form.getInvoiceDate().toString(),
                form.getCompanyName().strip(), form.getSupplierName().strip(),
                PurchaseSubmissionHash.amount(form.getTotalAmount()), form.getAttachmentIds(), itemsDigest
        ));
    }
}
