package com.muzhi.minierp.service.purchase.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.muzhi.minierp.entity.finance.CostItem;
import com.muzhi.minierp.entity.finance.SalesOrderCost;
import com.muzhi.minierp.entity.purchase.PurchaseChange;
import com.muzhi.minierp.entity.purchase.PurchaseOrderInvoice;
import com.muzhi.minierp.entity.purchase.PurchaseOrderItem;
import com.muzhi.minierp.entity.purchase.PurchaseOrder;
import com.muzhi.minierp.entity.purchase.PurchaseOrderReceipt;
import com.muzhi.minierp.entity.purchase.PurchaseOrderReceiptItem;
import com.muzhi.minierp.entity.purchase.PurchaseOrderRevision;
import com.muzhi.minierp.entity.sales.SalesOrder;
import com.muzhi.minierp.enums.OrderEnum;
import com.muzhi.minierp.enums.PurchaseEnum;
import com.muzhi.minierp.mapper.finance.CostItemMapper;
import com.muzhi.minierp.mapper.finance.SalesOrderCostMapper;
import com.muzhi.minierp.mapper.purchase.PurchaseOrderInvoiceMapper;
import com.muzhi.minierp.mapper.purchase.PurchaseOrderReceiptItemMapper;
import com.muzhi.minierp.mapper.purchase.PurchaseOrderReceiptMapper;
import com.muzhi.minierp.model.UserPrincipal;
import com.muzhi.minierp.model.purchase.PurchaseChangeItemSnapshot;
import com.muzhi.minierp.model.purchase.PurchaseChangeSnapshot;
import com.muzhi.minierp.model.purchase.PurchaseLockContext;
import com.muzhi.minierp.service.purchase.IPurchaseAttachmentService;
import com.muzhi.minierp.service.purchase.IPurchaseChangeService;
import com.muzhi.minierp.service.purchase.IPurchaseOrderReceiptService;
import com.muzhi.minierp.service.purchase.PurchaseSubmissionHash;
import com.muzhi.minierp.service.purchase.PurchaseSupport;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.purchase.PurchaseOrderReceiptItemVO;
import com.muzhi.minierp.vo.purchase.PurchaseOrderReceiptVO;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
 * 采购收货验收、异常处理、同源订单成本单次归集及下游付款/三单匹配联动服务。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Service
@RequiredArgsConstructor
public class PurchaseOrderReceiptServiceImpl extends ServiceImpl<PurchaseOrderReceiptMapper, PurchaseOrderReceipt> implements IPurchaseOrderReceiptService {

    private final PurchaseOrderReceiptItemMapper purchaseOrderReceiptItemMapper;

    private final PurchaseOrderInvoiceMapper purchaseOrderInvoiceMapper;

    private final SalesOrderCostMapper salesOrderCostMapper;

    private final CostItemMapper costItemMapper;

    private final IPurchaseAttachmentService attachmentService;

    private final IPurchaseChangeService changeService;

    private final PurchaseSupport support;

    @Override
    public PurchaseOrderReceiptVO detail(Long purchaseOrderId) {
        support.requireReadablePurchase(purchaseOrderId);
        PurchaseOrderRevision approved = support.findApprovedRevision(purchaseOrderId);
        if (approved == null) {
            return null;
        }
        PurchaseOrderReceipt receipt = support.findReceiptByRevision(approved.getId());
        if (receipt == null) {
            return null;
        }
        return this.buildView(purchaseOrderId, receipt);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PurchaseOrderReceiptVO save(PurchaseOrderReceiptVO form) {
        UserPrincipal user = support.requireUser();
        String hash = form.getRequestId() == null ? null : this.hashReceipt(form);
        PurchaseChange existingReq = changeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existingReq != null) {
            return this.detail(existingReq.getPurchaseOrderId());
        }

        PurchaseLockContext ctx = support.lockPurchaseChain(form.getPurchaseOrderId());
        PurchaseOrder order = ctx.getPurchaseOrder();
        support.requireMaintainable(order);
        Assert.isTrue(order.getCancelledAt() != null, "purchase.order.cancelled", "采购单已取消，不能执行此操作");
        PurchaseOrderRevision approved = ctx.getApprovedRevision();
        Assert.isNull(approved, "purchase.receipt.not-approved", "采购尚未审批通过，不能登记收货验收");
        Assert.isTrue(ctx.hasPendingChange(), "purchase.change.pending-paused", "采购存在待审批变更，下游操作已暂停");
        if (ctx.getSalesOrder() != null
                && OrderEnum.Status.COMPLETED.getCode().equals(ctx.getSalesOrder().getStatus())) {
            Assert.isTrue(true, "purchase.order.sales-order-completed",
                    "关联销售订单已完结，不能修改收货验收状态");
        }

        List<PurchaseOrderItem> approvedItems = support.findRevisionItems(approved.getId());
        Map<Long, PurchaseOrderItem> approvedById = new HashMap<>();
        for (PurchaseOrderItem item : approvedItems) {
            approvedById.put(item.getId(), item);
        }
        Assert.isTrue(form.getItems().size() != approvedItems.size(), "purchase.receipt.item-mismatch",
                "验收明细必须完整对应当前批准采购明细");

        boolean hasException = false;
        for (PurchaseOrderReceiptItemVO input : form.getItems()) {
            PurchaseOrderItem ordered = approvedById.get(input.getPurchaseItemId());
            Assert.isNull(ordered, "purchase.receipt.item-mismatch", "验收明细必须完整对应当前批准采购明细");
            if (input.getQuantity().compareTo(ordered.getQuantity()) != 0
                    || !Boolean.TRUE.equals(input.getQualityPassed())) {
                hasException = true;
            }
        }
        String remark = StringUtils.trimToNull(form.getRemark());
        if (hasException) {
            Assert.isTrue(remark == null, "purchase.receipt.remark-required",
                    "存在数量或规格质量异常时必须填写异常说明");
        }
        PurchaseEnum.ReceiptStatus nextStatus = hasException
                ? PurchaseEnum.ReceiptStatus.EXCEPTION
                : PurchaseEnum.ReceiptStatus.ACCEPTED;

        PurchaseOrderReceipt existing = support.findReceiptByRevision(approved.getId());
        PurchaseChangeSnapshot before = null;
        PurchaseOrderReceipt saved;
        PurchaseEnum.ChangeAction action;
        if (existing == null) {
            action = PurchaseEnum.ChangeAction.RECORD;
            PurchaseOrderReceipt receipt = new PurchaseOrderReceipt();
            receipt.setId(IdWorker.getId());
            receipt.setRevisionId(approved.getId());
            receipt.setReceivedDate(form.getReceivedDate());
            receipt.setStatus(nextStatus.getCode());
            receipt.setRemark(remark);
            receipt.setVersion(0);
            receipt.setIsDeleted(false);
            super.baseMapper.insert(receipt);
            saved = super.baseMapper.selectById(receipt.getId());
        } else {
            Assert.isTrue(!Objects.equals(existing.getVersion(), form.getVersion()),
                    "purchase.receipt.version-conflict", "收货验收记录已更新，请重新读取后确认");
            action = PurchaseEnum.ChangeAction.UPDATE;
            before = this.snapshot(existing, this.findReceiptItems(existing.getId()),
                    attachmentService.listAttachmentIds(PurchaseEnum.AttachmentTarget.RECEIPT, existing.getId()));
            LambdaUpdateWrapper<PurchaseOrderReceipt> update = Wrappers.lambdaUpdate();
            update.eq(PurchaseOrderReceipt::getId, existing.getId());
            update.set(PurchaseOrderReceipt::getReceivedDate, form.getReceivedDate());
            update.set(PurchaseOrderReceipt::getStatus, nextStatus.getCode());
            update.set(PurchaseOrderReceipt::getRemark, remark);
            PurchaseOrderReceipt versionCarrier = new PurchaseOrderReceipt();
            versionCarrier.setVersion(existing.getVersion());
            int updated = super.baseMapper.update(versionCarrier, update);
            Assert.isTrue(updated != 1, "purchase.receipt.version-conflict", "收货验收记录已更新，请重新读取后确认");
            saved = super.baseMapper.selectById(existing.getId());
        }

        Map<Long, PurchaseOrderReceiptItem> existingLinesByItem = new HashMap<>();
        for (PurchaseOrderReceiptItem existingLine : this.findReceiptItems(saved.getId())) {
            existingLinesByItem.put(existingLine.getPurchaseItemId(), existingLine);
        }
        List<PurchaseOrderReceiptItem> savedItems = new ArrayList<>();
        for (PurchaseOrderReceiptItemVO input : form.getItems()) {
            PurchaseOrderReceiptItem oldLine = existingLinesByItem.get(input.getPurchaseItemId());
            if (oldLine != null) {
                PurchaseOrderReceiptItem patch = new PurchaseOrderReceiptItem();
                patch.setId(oldLine.getId());
                patch.setQuantity(input.getQuantity());
                patch.setQualityPassed(input.getQualityPassed());
                purchaseOrderReceiptItemMapper.updateById(patch);
                oldLine.setQuantity(input.getQuantity());
                oldLine.setQualityPassed(input.getQualityPassed());
                savedItems.add(oldLine);
            } else {
                PurchaseOrderReceiptItem line = new PurchaseOrderReceiptItem();
                line.setId(IdWorker.getId());
                line.setReceiptId(saved.getId());
                line.setPurchaseItemId(input.getPurchaseItemId());
                line.setQuantity(input.getQuantity());
                line.setQualityPassed(input.getQualityPassed());
                line.setIsDeleted(false);
                purchaseOrderReceiptItemMapper.insert(line);
                savedItems.add(line);
            }
        }

        Set<Long> allowed = new HashSet<>(attachmentService.listAttachmentIds(
                PurchaseEnum.AttachmentTarget.RECEIPT, saved.getId()));
        List<Long> finalFiles = attachmentService.replace(PurchaseEnum.AttachmentTarget.RECEIPT,
                saved.getId(), form.getAttachmentIds(), allowed);

        // 验收通过时联动三单匹配、按阶段生成供应商付款单及单次归集关联订单成本；退回异常时降级原已匹配票据。
        if (nextStatus == PurchaseEnum.ReceiptStatus.ACCEPTED) {
            PurchaseOrderInvoice invoice = this.rematchWaitingInvoice(order, approved);
            support.ensureSupplierStagePayments(order, approved, saved, invoice, ctx.getPayments());
            this.ensureSingleSalesOrderCost(ctx.getSalesOrder(), order, approved, user);
        } else {
            this.downgradeMatchedInvoice(order, approved);
        }

        PurchaseChangeSnapshot after = this.snapshot(saved, savedItems, finalFiles);
        changeService.append(order.getId(), order.getOrderId(), PurchaseEnum.ChangeTarget.RECEIPT,
                saved.getId(), saved.getVersion(), action, before, after, form.getRequestId(), hash);
        return this.buildView(order.getId(), saved);
    }

    /**
     * 票据已核对一致且仅待验收（WAIT_RECEIPT）时，验收通过后自动完成三单匹配。
     */
    private PurchaseOrderInvoice rematchWaitingInvoice(PurchaseOrder order, PurchaseOrderRevision approved) {
        PurchaseOrderInvoice invoice = support.findInvoiceByRevision(approved.getId());
        if (invoice == null || !PurchaseEnum.InvoiceStatus.WAIT_RECEIPT.getCode().equals(invoice.getStatus())) {
            return invoice;
        }
        PurchaseChangeSnapshot before = new PurchaseChangeSnapshot();
        before.setId(invoice.getId());
        before.setVersion(invoice.getVersion());
        before.setDocumentNumber(invoice.getInvoiceNumber());
        before.setStatus(invoice.getStatus());

        PurchaseOrderInvoice patch = new PurchaseOrderInvoice();
        patch.setId(invoice.getId());
        patch.setVersion(invoice.getVersion());
        patch.setStatus(PurchaseEnum.InvoiceStatus.MATCHED.getCode());
        int updated = purchaseOrderInvoiceMapper.updateById(patch);
        Assert.isTrue(updated != 1, "purchase.invoice.version-conflict", "票据记录已更新，请重新读取后确认");
        PurchaseOrderInvoice matched = purchaseOrderInvoiceMapper.selectById(invoice.getId());

        PurchaseChangeSnapshot after = new PurchaseChangeSnapshot();
        after.setId(matched.getId());
        after.setVersion(matched.getVersion());
        after.setDocumentNumber(matched.getInvoiceNumber());
        after.setStatus(matched.getStatus());
        changeService.append(order.getId(), order.getOrderId(), PurchaseEnum.ChangeTarget.INVOICE,
                matched.getId(), matched.getVersion(), PurchaseEnum.ChangeAction.REMATCH, before, after, null, null);
        return matched;
    }

    /**
     * 验收退回异常时，原三单一致（MATCHED）的票据不能继续保持 MATCHED，须降级回 WAIT_RECEIPT。
     */
    private void downgradeMatchedInvoice(PurchaseOrder order, PurchaseOrderRevision approved) {
        PurchaseOrderInvoice invoice = support.findInvoiceByRevision(approved.getId());
        if (invoice == null || !PurchaseEnum.InvoiceStatus.MATCHED.getCode().equals(invoice.getStatus())) {
            return;
        }
        PurchaseChangeSnapshot before = new PurchaseChangeSnapshot();
        before.setId(invoice.getId());
        before.setVersion(invoice.getVersion());
        before.setDocumentNumber(invoice.getInvoiceNumber());
        before.setStatus(invoice.getStatus());

        PurchaseOrderInvoice patch = new PurchaseOrderInvoice();
        patch.setId(invoice.getId());
        patch.setVersion(invoice.getVersion());
        patch.setStatus(PurchaseEnum.InvoiceStatus.WAIT_RECEIPT.getCode());
        int updated = purchaseOrderInvoiceMapper.updateById(patch);
        Assert.isTrue(updated != 1, "purchase.invoice.version-conflict", "票据记录已更新，请重新读取后确认");
        PurchaseOrderInvoice downgraded = purchaseOrderInvoiceMapper.selectById(invoice.getId());

        PurchaseChangeSnapshot after = new PurchaseChangeSnapshot();
        after.setId(downgraded.getId());
        after.setVersion(downgraded.getVersion());
        after.setDocumentNumber(downgraded.getInvoiceNumber());
        after.setStatus(downgraded.getStatus());
        changeService.append(order.getId(), order.getOrderId(), PurchaseEnum.ChangeTarget.INVOICE,
                downgraded.getId(), downgraded.getVersion(), PurchaseEnum.ChangeAction.REMATCH, before, after, null, null);
    }

    /**
     * 仅对当前有效关联且未取消、未完结的销售订单，按采购来源归集唯一一条全额采购成本。
     */
    private void ensureSingleSalesOrderCost(SalesOrder salesOrder, PurchaseOrder order, PurchaseOrderRevision approved,
            UserPrincipal user) {
        if (order.getOrderId() == null || salesOrder == null) {
            return;
        }
        boolean orderClosed = OrderEnum.Status.CANCELLED.getCode().equals(salesOrder.getStatus())
                || OrderEnum.Status.COMPLETED.getCode().equals(salesOrder.getStatus());
        if (orderClosed) {
            return;
        }
        LambdaQueryWrapper<SalesOrderCost> existsQuery = Wrappers.lambdaQuery();
        existsQuery.eq(SalesOrderCost::getPurchaseOrderId, order.getId());
        if (salesOrderCostMapper.exists(existsQuery)) {
            return;
        }
        LambdaQueryWrapper<CostItem> itemQuery = Wrappers.lambdaQuery();
        itemQuery.eq(CostItem::getSource, OrderEnum.CostSource.PURCHASE.getCode());
        itemQuery.eq(CostItem::getStatus, OrderEnum.ConfigStatus.ENABLED.getCode());
        CostItem systemItem = costItemMapper.selectOne(itemQuery);
        Assert.isNull(systemItem, "purchase.cost.system-item-missing", "系统采购成本项未初始化或已停用");

        SalesOrderCost cost = new SalesOrderCost();
        cost.setId(IdWorker.getId());
        cost.setOrderId(salesOrder.getId());
        cost.setCostItemId(systemItem.getId());
        cost.setCostItemName(systemItem.getName());
        cost.setSource(OrderEnum.CostSource.PURCHASE.getCode());
        cost.setPurchaseOrderId(order.getId());
        cost.setAmount(approved.getTotalAmount());
        cost.setOccurredAt(OffsetDateTime.now());
        cost.setCreateRoleCode(user.getRoleCode());
        cost.setRemark("采购单 " + order.getPurchaseNumber() + " 验收通过自动归集");
        cost.setIsDeleted(false);
        salesOrderCostMapper.insert(cost);
    }

    private List<PurchaseOrderReceiptItem> findReceiptItems(Long receiptId) {
        LambdaQueryWrapper<PurchaseOrderReceiptItem> query = Wrappers.lambdaQuery();
        query.eq(PurchaseOrderReceiptItem::getReceiptId, receiptId);
        query.orderByAsc(PurchaseOrderReceiptItem::getId);
        return purchaseOrderReceiptItemMapper.selectList(query);
    }

    private PurchaseOrderReceiptVO buildView(Long purchaseOrderId, PurchaseOrderReceipt receipt) {
        PurchaseOrderReceiptVO view = BeanConvertUtils.convert(receipt, PurchaseOrderReceiptVO.class);
        view.setPurchaseOrderId(purchaseOrderId);
        view.setCreatorName(support.userName(receipt.getCreateUser()));
        List<PurchaseOrderReceiptItem> lines = this.findReceiptItems(receipt.getId());
        Map<Long, PurchaseOrderItem> pItems = new HashMap<>();
        for (PurchaseOrderItem pi : support.findRevisionItems(receipt.getRevisionId())) {
            pItems.put(pi.getId(), pi);
        }
        List<PurchaseOrderReceiptItemVO> lineViews = new ArrayList<>();
        for (PurchaseOrderReceiptItem line : lines) {
            PurchaseOrderReceiptItemVO lv = BeanConvertUtils.convert(line, PurchaseOrderReceiptItemVO.class);
            PurchaseOrderItem pi = pItems.get(line.getPurchaseItemId());
            if (pi != null) {
                lv.setProductName(pi.getProductName());
                lv.setSpecification(pi.getSpecification());
                lv.setUnitName(pi.getUnitName());
                lv.setOrderedQuantity(pi.getQuantity());
            }
            lineViews.add(lv);
        }
        view.setItems(lineViews);
        view.setAttachmentIds(attachmentService.listAttachmentIds(PurchaseEnum.AttachmentTarget.RECEIPT, receipt.getId()));
        view.setAttachments(attachmentService.listViews(PurchaseEnum.AttachmentTarget.RECEIPT, receipt.getId()));
        return view;
    }

    private PurchaseChangeSnapshot snapshot(PurchaseOrderReceipt receipt, List<PurchaseOrderReceiptItem> lines,
            List<Long> attachmentIds) {
        PurchaseChangeSnapshot snap = new PurchaseChangeSnapshot();
        snap.setId(receipt.getId());
        snap.setVersion(receipt.getVersion());
        snap.setRevisionId(receipt.getRevisionId());
        snap.setBusinessDate(receipt.getReceivedDate());
        snap.setStatus(receipt.getStatus());
        snap.setRemark(receipt.getRemark());
        snap.setAttachmentIds(attachmentIds);
        List<PurchaseChangeItemSnapshot> itemSnaps = new ArrayList<>();
        for (PurchaseOrderReceiptItem line : lines) {
            PurchaseChangeItemSnapshot is = new PurchaseChangeItemSnapshot();
            is.setPurchaseItemId(line.getPurchaseItemId());
            is.setQuantity(line.getQuantity());
            is.setQualityPassed(line.getQualityPassed());
            itemSnaps.add(is);
        }
        snap.setItems(itemSnaps);
        return snap;
    }

    private String hashReceipt(PurchaseOrderReceiptVO form) {
        List<Object> itemsDigest = new ArrayList<>();
        for (PurchaseOrderReceiptItemVO item : form.getItems()) {
            itemsDigest.add(Arrays.asList(item.getPurchaseItemId(), PurchaseSubmissionHash.amount(item.getQuantity()),
                    item.getQualityPassed()));
        }
        return PurchaseSubmissionHash.hash(Arrays.asList(
                "RECEIPT_SAVE", form.getPurchaseOrderId(), form.getVersion(),
                form.getReceivedDate() == null ? null : form.getReceivedDate().toString(),
                StringUtils.trimToNull(form.getRemark()), form.getAttachmentIds(), itemsDigest
        ));
    }
}
