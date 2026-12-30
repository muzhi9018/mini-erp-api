package com.muzhi.minierp.service.purchase.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.muzhi.minierp.entity.finance.SalesOrderCost;
import com.muzhi.minierp.entity.finance.PaymentOrder;
import com.muzhi.minierp.entity.finance.ReimbursementOrder;
import com.muzhi.minierp.entity.product.ProductSnapshot;
import com.muzhi.minierp.entity.purchase.PurchaseChange;
import com.muzhi.minierp.entity.purchase.PurchaseOrderInvoice;
import com.muzhi.minierp.entity.purchase.PurchaseOrderInvoiceItem;
import com.muzhi.minierp.entity.purchase.PurchaseOrderItem;
import com.muzhi.minierp.entity.purchase.PurchaseOrder;
import com.muzhi.minierp.entity.purchase.PurchaseOrderReceipt;
import com.muzhi.minierp.entity.purchase.PurchaseOrderReceiptItem;
import com.muzhi.minierp.entity.purchase.PurchaseOrderRevision;
import com.muzhi.minierp.entity.purchase.Supplier;
import com.muzhi.minierp.entity.sales.SalesOrder;
import com.muzhi.minierp.entity.sales.SalesOrderItem;
import com.muzhi.minierp.entity.system.SysUser;
import com.muzhi.minierp.enums.DefaultRoleEnum;
import com.muzhi.minierp.enums.OrderEnum;
import com.muzhi.minierp.enums.PaymentEnum;
import com.muzhi.minierp.enums.PurchaseEnum;
import com.muzhi.minierp.enums.ReimbursementEnum;
import com.muzhi.minierp.enums.SysUserStatus;
import com.muzhi.minierp.mapper.finance.SalesOrderCostMapper;
import com.muzhi.minierp.mapper.finance.PaymentOrderMapper;
import com.muzhi.minierp.mapper.finance.ReimbursementOrderMapper;
import com.muzhi.minierp.mapper.product.ProductSnapshotMapper;
import com.muzhi.minierp.mapper.purchase.PurchaseOrderInvoiceItemMapper;
import com.muzhi.minierp.mapper.purchase.PurchaseOrderInvoiceMapper;
import com.muzhi.minierp.mapper.purchase.PurchaseOrderItemMapper;
import com.muzhi.minierp.mapper.purchase.PurchaseOrderMapper;
import com.muzhi.minierp.mapper.purchase.PurchaseOrderReceiptItemMapper;
import com.muzhi.minierp.mapper.purchase.PurchaseOrderReceiptMapper;
import com.muzhi.minierp.mapper.purchase.PurchaseOrderRevisionMapper;
import com.muzhi.minierp.mapper.purchase.SupplierMapper;
import com.muzhi.minierp.mapper.sales.SalesOrderItemMapper;
import com.muzhi.minierp.mapper.sales.SalesOrderMapper;
import com.muzhi.minierp.mapper.system.SysUserMapper;
import com.muzhi.minierp.model.UserPrincipal;
import com.muzhi.minierp.model.finance.PaymentNetStats;
import com.muzhi.minierp.model.purchase.PurchaseChangeSnapshot;
import com.muzhi.minierp.model.purchase.PurchaseFinancialSummary;
import com.muzhi.minierp.model.purchase.PurchaseLockContext;
import com.muzhi.minierp.security.SecurityUtils;
import com.muzhi.minierp.service.purchase.IPurchaseAttachmentService;
import com.muzhi.minierp.service.purchase.IPurchaseChangeService;
import com.muzhi.minierp.service.purchase.IPurchaseOrderService;
import com.muzhi.minierp.service.purchase.PurchaseSubmissionHash;
import com.muzhi.minierp.service.purchase.PurchaseSupport;
import com.muzhi.minierp.service.sales.ISalesOrderService;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.finance.PaymentOrderVO;
import com.muzhi.minierp.vo.finance.PurchasePayableVO;
import com.muzhi.minierp.vo.finance.ReimbursementOrderVO;
import com.muzhi.minierp.vo.purchase.OrderPurchaseSummaryVO;
import com.muzhi.minierp.vo.purchase.PurchaseChangeVO;
import com.muzhi.minierp.vo.purchase.PurchaseOrderInvoiceItemVO;
import com.muzhi.minierp.vo.purchase.PurchaseOrderInvoiceVO;
import com.muzhi.minierp.vo.purchase.PurchaseOrderItemVO;
import com.muzhi.minierp.vo.purchase.PurchaseOrderOptionVO;
import com.muzhi.minierp.vo.purchase.PurchaseOrderSourceItemVO;
import com.muzhi.minierp.vo.purchase.PurchaseOrderVO;
import com.muzhi.minierp.vo.purchase.PurchaseOrderReceiptItemVO;
import com.muzhi.minierp.vo.purchase.PurchaseOrderReceiptVO;
import com.muzhi.minierp.vo.purchase.PurchaseOrderRevisionVO;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * <p>
 * 采购单建档、草稿、首次提交取号、唯一业务审批、变更审批、取消、解除关联及订单侧汇总服务。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Service
@RequiredArgsConstructor
public class PurchaseOrderServiceImpl extends ServiceImpl<PurchaseOrderMapper, PurchaseOrder> implements IPurchaseOrderService {

    private final SalesOrderMapper salesOrderMapper;

    private final SalesOrderItemMapper salesOrderItemMapper;

    private final ProductSnapshotMapper productSnapshotMapper;

    private final ISalesOrderService salesOrderService;

    private final SupplierMapper supplierMapper;

    private final SysUserMapper sysUserMapper;

    private final PurchaseOrderRevisionMapper purchaseOrderRevisionMapper;

    private final PurchaseOrderItemMapper purchaseOrderItemMapper;

    private final ReimbursementOrderMapper reimbursementOrderMapper;

    private final PaymentOrderMapper paymentOrderMapper;

    private final PurchaseOrderReceiptMapper purchaseOrderReceiptMapper;

    private final PurchaseOrderReceiptItemMapper purchaseOrderReceiptItemMapper;

    private final PurchaseOrderInvoiceMapper purchaseOrderInvoiceMapper;

    private final PurchaseOrderInvoiceItemMapper purchaseOrderInvoiceItemMapper;

    private final SalesOrderCostMapper salesOrderCostMapper;

    private final IPurchaseAttachmentService attachmentService;

    private final IPurchaseChangeService changeService;

    private final PurchaseSupport support;

    @Override
    public IPage<PurchaseOrderOptionVO> orderOptions(PurchaseOrderOptionVO query, Integer pageNum, Integer pageSize) {
        support.requireUser();
        Long scopeAgentId = null;
        Long scopeSalespersonId = null;
        if (!support.canReadAllOrders()) {
            if (SecurityUtils.currentRole() == DefaultRoleEnum.AGENT) {
                scopeAgentId = support.currentEnabledAgentId();
                if (scopeAgentId == null) {
                    return new Page<>(pageNum, pageSize, 0);
                }
            } else {
                scopeSalespersonId = support.currentEnabledSalespersonId();
                if (scopeSalespersonId == null) {
                    return new Page<>(pageNum, pageSize, 0);
                }
            }
        }
        String keyword = query == null ? null : StringUtils.trimToNull(query.getKeyword());
        Page<SalesOrder> page = new Page<>(pageNum, pageSize);
        super.baseMapper.selectOrderOptionPage(page, query, keyword, scopeAgentId, scopeSalespersonId);
        List<SalesOrder> orders = page.getRecords();
        Map<Long, Integer> activeCounts = new HashMap<>();
        if (!orders.isEmpty()) {
            List<Long> orderIds = orders.stream().map(SalesOrder::getId).toList();
            LambdaQueryWrapper<PurchaseOrder> countQuery = Wrappers.lambdaQuery();
            countQuery.in(PurchaseOrder::getOrderId, orderIds);
            countQuery.isNull(PurchaseOrder::getCancelledAt);
            List<PurchaseOrder> activePurchases = super.baseMapper.selectList(countQuery);
            for (PurchaseOrder po : activePurchases) {
                activeCounts.merge(po.getOrderId(), 1, Integer::sum);
            }
        }
        List<PurchaseOrderOptionVO> records = new ArrayList<>();
        for (SalesOrder order : orders) {
            PurchaseOrderOptionVO option = new PurchaseOrderOptionVO();
            option.setId(order.getId());
            option.setOrderNumber(order.getOrderNumber());
            option.setCustomerName(order.getCustomerName());
            option.setContactName(order.getContactName());
            option.setSalespersonId(order.getSalespersonId());
            option.setSalespersonName(order.getSalespersonName());
            option.setCurrency(order.getCurrency());
            option.setStatus(order.getStatus());
            option.setTotalAmount(order.getTotalAmount());
            option.setActivePurchaseCount(activeCounts.getOrDefault(order.getId(), 0));
            option.setGmtCreate(order.getGmtCreate());
            records.add(option);
        }
        Page<PurchaseOrderOptionVO> result = new Page<>(pageNum, pageSize, page.getTotal());
        result.setRecords(records);
        return result;
    }

    @Override
    public List<PurchaseOrderSourceItemVO> orderItems(Long orderId) {
        salesOrderService.requireReadable(orderId);
        LambdaQueryWrapper<SalesOrderItem> query = Wrappers.lambdaQuery();
        query.eq(SalesOrderItem::getOrderId, orderId);
        query.orderByAsc(SalesOrderItem::getSortOrder, SalesOrderItem::getId);
        List<SalesOrderItem> items = salesOrderItemMapper.selectList(query);
        if (items.isEmpty()) {
            return List.of();
        }
        List<Long> snapshotIds = items.stream().map(SalesOrderItem::getSnapshotId)
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, ProductSnapshot> snapshots = new HashMap<>();
        if (!snapshotIds.isEmpty()) {
            for (ProductSnapshot snapshot : productSnapshotMapper.selectByIds(snapshotIds)) {
                snapshots.put(snapshot.getId(), snapshot);
            }
        }
        List<PurchaseOrderSourceItemVO> views = new ArrayList<>();
        for (SalesOrderItem item : items) {
            PurchaseOrderSourceItemVO view = new PurchaseOrderSourceItemVO();
            view.setOrderItemId(item.getId());
            view.setSnapshotId(item.getSnapshotId());
            view.setOrderQuantity(item.getQuantity());
            if (item.getSnapshotId() != null) {
                ProductSnapshot snapshot = snapshots.get(item.getSnapshotId());
                if (snapshot != null) {
                    view.setProductName(snapshot.getProductName());
                    view.setSpecification(StringUtils.trimToNull(snapshot.getSpecificationText()));
                    view.setUnitName(StringUtils.trimToNull(snapshot.getUnitName()));
                    view.setQuantityScale(snapshot.getQuantityScale() == null ? 0 : snapshot.getQuantityScale());
                } else {
                    view.setProductName(item.getProductName());
                    view.setSpecification(item.getSpecification());
                    view.setUnitName(item.getUnitName());
                    view.setQuantityScale(2);
                }
            } else {
                view.setProductName(item.getProductName());
                view.setSpecification(item.getSpecification());
                view.setUnitName(item.getUnitName());
                view.setQuantityScale(2);
            }
            views.add(view);
        }
        return views;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PurchaseOrderVO saveDraft(PurchaseOrderVO form) {
        UserPrincipal user = support.requireUser();
        String hash = form.getRequestId() == null ? null : this.hashPurchaseForm("DRAFT", form);
        PurchaseChange existing = changeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null) {
            return this.detail(existing.getPurchaseOrderId());
        }
        if (form.getId() == null) {
            return this.createNewOrderAndRevision(user, form, PurchaseEnum.RevisionStatus.DRAFT, hash);
        }
        PurchaseLockContext ctx = support.lockPurchaseChain(form.getId(), form.getOrderId());
        PurchaseOrder order = ctx.getPurchaseOrder();
        support.requireMaintainable(order);
        Assert.isTrue(order.getCancelledAt() != null, "purchase.order.cancelled", "采购单已取消，不能执行此操作");
        Assert.isTrue(!Objects.equals(order.getVersion(), form.getVersion()),
                "purchase.order.version-conflict", "采购单已更新，请重新读取后确认");
        Assert.isTrue(ctx.getApprovedRevision() != null, "purchase.order.draft-not-editable",
                "仅未审批的草稿采购可以保存草稿");
        PurchaseOrderRevision open = ctx.getOpenRevision();
        boolean notDraft = open == null || !PurchaseEnum.RevisionStatus.DRAFT.getCode().equals(open.getStatus());
        Assert.isTrue(notDraft, "purchase.order.draft-not-editable", "仅未审批的草稿采购可以保存草稿");
        if (form.getRevisionId() != null) {
            Assert.isTrue(!open.getId().equals(form.getRevisionId()), "purchase.order.revision-not-found", "采购审批版本不存在");
            Assert.isTrue(!Objects.equals(open.getVersion(), form.getRevisionVersion()),
                    "purchase.order.revision-version-conflict", "采购审批版本已更新，请重新读取后确认");
        }

        SalesOrder targetSalesOrder = this.lockAndValidateTargetOrder(form.getOrderId(), order.getOrderId());
        Supplier supplier = this.loadSupplierForRevision(form.getSupplierId(), open.getSupplierId());
        List<PurchaseOrderItem> previousItems = order.getOrderId() == null ? support.findRevisionItems(open.getId()) : null;
        List<PurchaseOrderItem> newItems = this.buildItems(form, form.getOrderId(), previousItems);
        PurchaseChangeSnapshot beforeRev = support.snapshotRevision(open, support.findRevisionItems(open.getId()),
                attachmentService.listAttachmentIds(PurchaseEnum.AttachmentTarget.ADVANCE, open.getId()));

        PurchaseOrder orderPatch = new PurchaseOrder();
        orderPatch.setId(order.getId());
        orderPatch.setVersion(order.getVersion());
        LambdaUpdateWrapper<PurchaseOrder> orderUpdate = Wrappers.lambdaUpdate();
        orderUpdate.eq(PurchaseOrder::getId, order.getId());
        orderUpdate.set(PurchaseOrder::getOrderId, targetSalesOrder == null ? null : targetSalesOrder.getId());
        orderUpdate.set(PurchaseOrder::getExternalNumber, StringUtils.trimToNull(form.getExternalNumber()));
        int orderUpdated = super.baseMapper.update(orderPatch, orderUpdate);
        Assert.isTrue(orderUpdated != 1, "purchase.order.version-conflict", "采购单已更新，请重新读取后确认");

        Set<Long> allowedAttachments = support.collectOrderRevisionAttachments(order.getId(), attachmentService);
        PurchaseOrderRevision updatedRev = this.overwriteDraftRevision(open, form, supplier, newItems, allowedAttachments);
        PurchaseChangeSnapshot afterRev = support.snapshotRevision(updatedRev, newItems,
                attachmentService.listAttachmentIds(PurchaseEnum.AttachmentTarget.ADVANCE, updatedRev.getId()));
        changeService.append(order.getId(), targetSalesOrder == null ? null : targetSalesOrder.getId(),
                PurchaseEnum.ChangeTarget.REVISION, updatedRev.getId(), updatedRev.getVersion(),
                PurchaseEnum.ChangeAction.UPDATE_DRAFT, beforeRev, afterRev, form.getRequestId(), hash);
        return this.detail(order.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PurchaseOrderVO submit(PurchaseOrderVO form) {
        UserPrincipal user = support.requireUser();
        String hash = this.hashPurchaseForm("SUBMIT", form);
        PurchaseChange existing = changeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null) {
            return this.detail(existing.getPurchaseOrderId());
        }
        if (form.getId() == null) {
            return this.createNewOrderAndRevision(user, form, PurchaseEnum.RevisionStatus.PENDING, hash);
        }

        PurchaseLockContext ctx = support.lockPurchaseChain(form.getId(), form.getOrderId());
        PurchaseOrder order = ctx.getPurchaseOrder();
        support.requireMaintainable(order);
        Assert.isTrue(order.getCancelledAt() != null, "purchase.order.cancelled", "采购单已取消，不能执行此操作");
        Assert.isTrue(!Objects.equals(order.getVersion(), form.getVersion()),
                "purchase.order.version-conflict", "采购单已更新，请重新读取后确认");
        Assert.isTrue(ctx.getApprovedRevision() != null, "purchase.order.already-approved",
                "采购单已审批通过，请使用采购变更流程");

        PurchaseOrderRevision open = ctx.getOpenRevision();
        if (open != null && PurchaseEnum.RevisionStatus.PENDING.getCode().equals(open.getStatus())) {
            Assert.isTrue(true, "purchase.order.open-revision-exists", "当前采购已存在待审批版本");
        }
        PurchaseOrderRevision previousRef = open != null ? open : support.findLatestRevision(order.getId());
        Long prevSupplierId = previousRef == null ? null : previousRef.getSupplierId();
        SalesOrder targetSalesOrder = this.lockAndValidateTargetOrder(form.getOrderId(), order.getOrderId());
        Supplier supplier = this.loadSupplierForRevision(form.getSupplierId(), prevSupplierId);
        List<PurchaseOrderItem> previousItems = order.getOrderId() == null && previousRef != null
                ? support.findRevisionItems(previousRef.getId()) : null;
        List<PurchaseOrderItem> newItems = this.buildItems(form, form.getOrderId(), previousItems);
        Set<Long> allowedAttachments = support.collectOrderRevisionAttachments(order.getId(), attachmentService);

        PurchaseChangeSnapshot beforeOrder = this.snapshotOrder(order);
        // 首次提交分配台北业务日串行正式采购单号，驳回补正沿用原号。
        boolean firstNumbering = order.getPurchaseNumber() == null;
        PurchaseOrder orderPatch = new PurchaseOrder();
        orderPatch.setId(order.getId());
        orderPatch.setVersion(order.getVersion());
        LambdaUpdateWrapper<PurchaseOrder> orderUpdate = Wrappers.lambdaUpdate();
        orderUpdate.eq(PurchaseOrder::getId, order.getId());
        orderUpdate.set(PurchaseOrder::getOrderId, targetSalesOrder == null ? null : targetSalesOrder.getId());
        orderUpdate.set(PurchaseOrder::getExternalNumber, StringUtils.trimToNull(form.getExternalNumber()));
        if (firstNumbering) {
            this.assignPurchaseNumber(order, orderUpdate);
        }
        int orderUpdated = super.baseMapper.update(orderPatch, orderUpdate);
        Assert.isTrue(orderUpdated != 1, "purchase.order.version-conflict", "采购单已更新，请重新读取后确认");
        PurchaseOrder latestOrder = super.baseMapper.selectById(order.getId());

        PurchaseOrderRevision savedRev;
        PurchaseChangeSnapshot beforeRev = null;
        if (open != null && PurchaseEnum.RevisionStatus.DRAFT.getCode().equals(open.getStatus())) {
            if (form.getRevisionId() != null) {
                Assert.isTrue(!open.getId().equals(form.getRevisionId()), "purchase.order.revision-not-found", "采购审批版本不存在");
                Assert.isTrue(!Objects.equals(open.getVersion(), form.getRevisionVersion()),
                        "purchase.order.revision-version-conflict", "采购审批版本已更新，请重新读取后确认");
            }
            beforeRev = support.snapshotRevision(open, support.findRevisionItems(open.getId()),
                    attachmentService.listAttachmentIds(PurchaseEnum.AttachmentTarget.ADVANCE, open.getId()));
            savedRev = this.overwriteAndSubmitDraft(open, form, supplier, newItems, allowedAttachments);
        } else {
            // 驳回后补正保留旧 REJECTED 版本，新建 PENDING 版本并沿用同一采购 ID 和单号。
            savedRev = this.insertRevision(order.getId(), null, null, form, supplier, newItems,
                    PurchaseEnum.RevisionStatus.PENDING, allowedAttachments);
        }

        List<Long> revAttachments = attachmentService.listAttachmentIds(PurchaseEnum.AttachmentTarget.ADVANCE, savedRev.getId());
        PurchaseChangeSnapshot afterOrder = this.snapshotOrder(latestOrder);
        changeService.append(latestOrder.getId(), latestOrder.getOrderId(), PurchaseEnum.ChangeTarget.PURCHASE_ORDER,
                latestOrder.getId(), latestOrder.getVersion(), PurchaseEnum.ChangeAction.SUBMIT,
                beforeOrder, afterOrder, form.getRequestId(), hash);
        changeService.append(latestOrder.getId(), latestOrder.getOrderId(), PurchaseEnum.ChangeTarget.REVISION,
                savedRev.getId(), savedRev.getVersion(), PurchaseEnum.ChangeAction.SUBMIT,
                beforeRev, support.snapshotRevision(savedRev, newItems, revAttachments), null, null);
        return this.detail(latestOrder.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PurchaseOrderVO approve(PurchaseOrderVO form) {
        SecurityUtils.requireFinanceRole();
        UserPrincipal reviewer = support.requireUser();
        String reviewComment = StringUtils.stripToNull(form.getReviewComment());
        String hash = null;
        if (form.getRequestId() != null) {
            // 无意见时沿用旧客户端的四项摘要，保证历史请求可重放。
            List<Object> digestValues = new ArrayList<>();
            digestValues.add("APPROVE");
            digestValues.add(form.getId());
            digestValues.add(form.getRevisionId());
            digestValues.add(form.getRevisionVersion());
            if (reviewComment != null) {
                digestValues.add(reviewComment);
            }
            hash = PurchaseSubmissionHash.hash(digestValues);
        }
        PurchaseChange existing = changeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null) {
            boolean differentOrder = form.getOrderId() != null && !form.getOrderId().equals(existing.getOrderId());
            Assert.isTrue(differentOrder, "purchase.request-conflict", "该提交标识已用于其他内容");
            return this.detail(existing.getPurchaseOrderId());
        }

        PurchaseLockContext ctx = support.lockPurchaseChain(form.getId());
        PurchaseOrder order = ctx.getPurchaseOrder();
        PurchaseOrderRevision pending = this.lockPendingRevision(order, form);

        if (pending.getPreviousRevisionId() == null) {
            this.approveInitial(ctx, pending, reviewer, reviewComment, form.getRequestId(), hash);
        } else {
            this.approveChange(ctx, pending, reviewer, reviewComment, form.getRequestId(), hash);
        }
        return this.detail(order.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PurchaseOrderVO reject(PurchaseOrderVO form) {
        SecurityUtils.requireFinanceRole();
        UserPrincipal reviewer = support.requireUser();
        PurchaseLockContext ctx = support.lockPurchaseChain(form.getId());
        PurchaseOrder order = ctx.getPurchaseOrder();
        PurchaseOrderRevision pending = this.lockPendingRevision(order, form);

        List<PurchaseOrderItem> items = support.findRevisionItems(pending.getId());
        List<Long> attachments = attachmentService.listAttachmentIds(PurchaseEnum.AttachmentTarget.ADVANCE, pending.getId());
        PurchaseChangeSnapshot before = support.snapshotRevision(pending, items, attachments);

        PurchaseOrderRevision patch = new PurchaseOrderRevision();
        patch.setId(pending.getId());
        patch.setVersion(pending.getVersion());
        patch.setStatus(PurchaseEnum.RevisionStatus.REJECTED.getCode());
        patch.setReviewedBy(reviewer.getId());
        patch.setReviewRoleCode(reviewer.getRoleCode());
        patch.setReviewedAt(OffsetDateTime.now());
        patch.setRejectReason(form.getRejectReason().strip());
        int updated = purchaseOrderRevisionMapper.updateById(patch);
        Assert.isTrue(updated != 1, "purchase.order.revision-version-conflict", "采购审批版本已更新，请重新读取后确认");

        PurchaseOrderRevision saved = purchaseOrderRevisionMapper.selectById(pending.getId());
        this.bumpOrderVersion(order);
        PurchaseEnum.ChangeAction action = saved.getPreviousRevisionId() == null
                ? PurchaseEnum.ChangeAction.REJECT
                : PurchaseEnum.ChangeAction.CHANGE_REJECT;
        changeService.append(order.getId(), order.getOrderId(), PurchaseEnum.ChangeTarget.REVISION,
                saved.getId(), saved.getVersion(), action, before,
                support.snapshotRevision(saved, items, attachments), null, null);
        return this.detail(order.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PurchaseOrderVO updateExternalNumber(PurchaseOrderVO form) {
        PurchaseLockContext ctx = support.lockPurchaseChain(form.getId());
        PurchaseOrder order = ctx.getPurchaseOrder();
        support.requireMaintainable(order);
        Assert.isTrue(order.getCancelledAt() != null, "purchase.order.cancelled", "采购单已取消，不能执行此操作");
        Assert.isTrue(!Objects.equals(order.getVersion(), form.getVersion()),
                "purchase.order.version-conflict", "采购单已更新，请重新读取后确认");

        String nextNumber = StringUtils.trimToNull(form.getExternalNumber());
        if (Objects.equals(order.getExternalNumber(), nextNumber)) {
            return this.detail(order.getId());
        }
        PurchaseChangeSnapshot before = this.snapshotOrder(order);
        PurchaseOrder patch = new PurchaseOrder();
        patch.setId(order.getId());
        patch.setVersion(order.getVersion());
        LambdaUpdateWrapper<PurchaseOrder> update = Wrappers.lambdaUpdate();
        update.eq(PurchaseOrder::getId, order.getId());
        update.set(PurchaseOrder::getExternalNumber, nextNumber);
        int updated = super.baseMapper.update(patch, update);
        Assert.isTrue(updated != 1, "purchase.order.version-conflict", "采购单已更新，请重新读取后确认");

        PurchaseOrder saved = super.baseMapper.selectById(order.getId());
        changeService.append(saved.getId(), saved.getOrderId(), PurchaseEnum.ChangeTarget.PURCHASE_ORDER,
                saved.getId(), saved.getVersion(), PurchaseEnum.ChangeAction.UPDATE_EXTERNAL_NUMBER,
                before, this.snapshotOrder(saved), null, null);
        return this.detail(saved.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PurchaseOrderVO submitChange(PurchaseOrderVO form) {
        support.requireUser();
        String hash = this.hashPurchaseForm("CHANGE", form);
        PurchaseChange existing = changeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null) {
            return this.detail(existing.getPurchaseOrderId());
        }

        PurchaseLockContext ctx = support.lockPurchaseChain(form.getId());
        PurchaseOrder order = ctx.getPurchaseOrder();
        support.requireMaintainable(order);
        Assert.isTrue(order.getCancelledAt() != null, "purchase.order.cancelled", "采购单已取消，不能执行此操作");
        PurchaseOrderRevision approved = ctx.getApprovedRevision();
        Assert.isNull(approved, "purchase.change.not-approved", "仅已审批采购可以发起采购变更");
        Assert.isTrue(ctx.getOpenRevision() != null, "purchase.order.open-revision-exists",
                "当前采购已存在草稿或待审批版本");
        Assert.isTrue(!approved.getId().equals(form.getApprovedRevisionId())
                        || !Objects.equals(approved.getVersion(), form.getApprovedRevisionVersion()),
                "purchase.order.revision-version-conflict", "采购审批版本已更新，请重新读取后确认");
        if (ctx.getSalesOrder() != null
                && OrderEnum.Status.COMPLETED.getCode().equals(ctx.getSalesOrder().getStatus())) {
            Assert.isTrue(true, "purchase.change.order-completed", "关联销售订单已完结，不能发起采购变更");
        }
        Assert.isTrue(ctx.hasUnknownPayment(), "purchase.payment.unknown-pending",
                "存在银行结果待核对记录，请先核实原交易结果");

        Supplier supplier = this.loadSupplierForRevision(form.getSupplierId(), approved.getSupplierId());
        List<PurchaseOrderItem> approvedItems = support.findRevisionItems(approved.getId());
        List<PurchaseOrderItem> newItems = this.buildItems(form, order.getOrderId(), approvedItems);
        BigDecimal newTotal = this.sumLineAmounts(newItems);
        BigDecimal newAdvance = form.getAdvanceAmount() == null ? BigDecimal.ZERO : form.getAdvanceAmount();
        BigDecimal newDeposit = form.getDepositAmount() == null ? BigDecimal.ZERO : form.getDepositAmount();
        this.validateRealPaymentProtection(ctx, approved, supplier.getId(), form.getEmployeeId(),
                newTotal, newAdvance, form.getPaymentTerm(), newDeposit);

        Set<Long> allowedAttachments = support.collectOrderRevisionAttachments(order.getId(), attachmentService);
        PurchaseOrderRevision pendingChange = this.insertRevision(order.getId(), approved.getId(),
                form.getChangeReason().strip(), form, supplier, newItems,
                PurchaseEnum.RevisionStatus.PENDING, allowedAttachments);
        this.bumpOrderVersion(order);

        List<Long> revAttachments = attachmentService.listAttachmentIds(PurchaseEnum.AttachmentTarget.ADVANCE,
                pendingChange.getId());
        PurchaseChangeSnapshot before = support.snapshotRevision(approved, approvedItems,
                attachmentService.listAttachmentIds(PurchaseEnum.AttachmentTarget.ADVANCE, approved.getId()));
        PurchaseChangeSnapshot after = support.snapshotRevision(pendingChange, newItems, revAttachments);
        changeService.append(order.getId(), order.getOrderId(), PurchaseEnum.ChangeTarget.REVISION,
                pendingChange.getId(), pendingChange.getVersion(), PurchaseEnum.ChangeAction.CHANGE_SUBMIT,
                before, after, form.getRequestId(), hash);
        return this.detail(order.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PurchaseOrderVO cancel(PurchaseOrderVO form) {
        support.requireUser();
        PurchaseLockContext ctx = support.lockPurchaseChain(form.getId());
        PurchaseOrder order = ctx.getPurchaseOrder();
        support.requireMaintainable(order);
        // 重复取消返回同一结果，不重复终止待办。
        if (order.getCancelledAt() != null) {
            return this.detail(order.getId());
        }
        Assert.isTrue(!Objects.equals(order.getVersion(), form.getVersion()),
                "purchase.order.version-conflict", "采购单已更新，请重新读取后确认");

        if (ctx.getSalesOrder() != null
                && OrderEnum.Status.COMPLETED.getCode().equals(ctx.getSalesOrder().getStatus())) {
            Assert.isTrue(true, "purchase.cancel.order-completed", "关联销售订单已完结，不能取消采购");
        }
        // 在锁内复核全部版本的实际垫付、实付、待核对交易、收货验收及来源成本。
        LambdaQueryWrapper<PurchaseOrderRevision> revQuery = Wrappers.lambdaQuery();
        revQuery.eq(PurchaseOrderRevision::getPurchaseOrderId, order.getId());
        List<PurchaseOrderRevision> allRevisions = purchaseOrderRevisionMapper.selectList(revQuery);
        List<Long> revIds = new ArrayList<>();
        for (PurchaseOrderRevision rev : allRevisions) {
            revIds.add(rev.getId());
            boolean hasAdvance = rev.getAdvanceAmount() != null && rev.getAdvanceAmount().signum() > 0;
            Assert.isTrue(hasAdvance, "purchase.cancel.has-advance", "存在员工实际垫付，禁止普通取消");
        }
        Assert.isTrue(ctx.hasUnknownPayment(), "purchase.cancel.has-unknown-payment",
                "存在结果待核对的付款记录，禁止普通取消");
        for (PaymentOrder payment : ctx.getPayments()) {
            boolean hasPosted = ctx.hasEverPosted(payment.getId());
            Assert.isTrue(hasPosted, "purchase.cancel.has-payment", "存在公司实际付款记录，禁止普通取消");
        }
        if (!revIds.isEmpty()) {
            LambdaQueryWrapper<PurchaseOrderReceipt> receiptQuery = Wrappers.lambdaQuery();
            receiptQuery.in(PurchaseOrderReceipt::getRevisionId, revIds);
            boolean hasReceipt = purchaseOrderReceiptMapper.exists(receiptQuery);
            Assert.isTrue(hasReceipt, "purchase.cancel.has-receipt", "存在收货或验收记录，禁止普通取消");
        }
        LambdaQueryWrapper<SalesOrderCost> costQuery = Wrappers.lambdaQuery();
        costQuery.eq(SalesOrderCost::getPurchaseOrderId, order.getId());
        boolean hasCost = salesOrderCostMapper.exists(costQuery);
        Assert.isTrue(hasCost, "purchase.cancel.has-cost", "存在已确认采购成本，禁止普通取消");

        PurchaseChangeSnapshot beforeOrder = this.snapshotOrder(order);
        List<String> voidedNumbers = new ArrayList<>();
        // 终止全部未执行的草稿/待审版本、有效应付、未作废报销及有效付款单，不产生任何资金流水。
        for (PurchaseOrderRevision rev : allRevisions) {
            boolean open = PurchaseEnum.RevisionStatus.DRAFT.getCode().equals(rev.getStatus())
                    || PurchaseEnum.RevisionStatus.PENDING.getCode().equals(rev.getStatus());
            if (!open) {
                continue;
            }
            PurchaseChangeSnapshot revBefore = support.snapshotRevision(rev, null, null);
            PurchaseOrderRevision revPatch = new PurchaseOrderRevision();
            revPatch.setId(rev.getId());
            revPatch.setVersion(rev.getVersion());
            revPatch.setStatus(PurchaseEnum.RevisionStatus.VOIDED.getCode());
            int revUpdated = purchaseOrderRevisionMapper.updateById(revPatch);
            Assert.isTrue(revUpdated != 1, "purchase.order.revision-version-conflict", "采购审批版本已更新，请重新读取后确认");
            rev.setStatus(PurchaseEnum.RevisionStatus.VOIDED.getCode());
            rev.setVersion(revPatch.getVersion());
            changeService.append(order.getId(), order.getOrderId(), PurchaseEnum.ChangeTarget.REVISION,
                    rev.getId(), rev.getVersion(), PurchaseEnum.ChangeAction.VOID,
                    revBefore, support.snapshotRevision(rev, null, null), null, null);
        }
        for (PaymentOrder payment : ctx.getPayments()) {
            if (!PurchaseEnum.PaymentStatus.ACTIVE.getCode().equals(payment.getStatus())) {
                continue;
            }
            this.voidPayment(ctx, order, payment);
            voidedNumbers.add(payment.getPaymentNumber());
        }
        if (ctx.getReimbursement() != null
                && !ReimbursementEnum.Status.VOIDED.getCode().equals(ctx.getReimbursement().getStatus())) {
            ReimbursementOrder rb = ctx.getReimbursement();
            PurchaseChangeSnapshot rbBefore = this.snapshotReimbursement(rb);
            ReimbursementOrder rbPatch = new ReimbursementOrder();
            rbPatch.setId(rb.getId());
            rbPatch.setVersion(rb.getVersion());
            rbPatch.setStatus(ReimbursementEnum.Status.VOIDED.getCode());
            int rbUpdated = reimbursementOrderMapper.updateById(rbPatch);
            Assert.isTrue(rbUpdated != 1, "purchase.reimbursement.version-conflict", "采购报销单已更新，请重新读取后确认");
            rb.setStatus(ReimbursementEnum.Status.VOIDED.getCode());
            rb.setVersion(rbPatch.getVersion());
            voidedNumbers.add(rb.getReimbursementNumber());
            changeService.append(order.getId(), order.getOrderId(), PurchaseEnum.ChangeTarget.REIMBURSEMENT,
                    rb.getId(), rb.getVersion(), PurchaseEnum.ChangeAction.VOID,
                    rbBefore, this.snapshotReimbursement(rb), null, null);
        }

        PurchaseOrder orderPatch = new PurchaseOrder();
        orderPatch.setId(order.getId());
        orderPatch.setVersion(order.getVersion());
        orderPatch.setCancelledAt(OffsetDateTime.now());
        orderPatch.setCancelReason(form.getCancelReason().strip());
        int orderUpdated = super.baseMapper.updateById(orderPatch);
        Assert.isTrue(orderUpdated != 1, "purchase.order.version-conflict", "采购单已更新，请重新读取后确认");

        PurchaseOrder savedOrder = super.baseMapper.selectById(order.getId());
        PurchaseChangeSnapshot afterOrder = this.snapshotOrder(savedOrder);
        afterOrder.setAffectedNumbers(voidedNumbers.isEmpty() ? null : voidedNumbers);
        changeService.append(savedOrder.getId(), savedOrder.getOrderId(), PurchaseEnum.ChangeTarget.PURCHASE_ORDER,
                savedOrder.getId(), savedOrder.getVersion(), PurchaseEnum.ChangeAction.CANCEL,
                beforeOrder, afterOrder, null, null);
        return this.detail(savedOrder.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PurchaseOrderVO unlinkOrder(PurchaseOrderVO form) {
        support.requireUser();
        PurchaseLockContext ctx = support.lockPurchaseChain(form.getId());
        PurchaseOrder order = ctx.getPurchaseOrder();
        support.requireMaintainable(order);
        Assert.isTrue(order.getCancelledAt() != null, "purchase.order.cancelled", "采购单已取消，不能执行此操作");
        Assert.isTrue(!Objects.equals(order.getVersion(), form.getVersion()),
                "purchase.order.version-conflict", "采购单已更新，请重新读取后确认");
        Assert.isNull(order.getOrderId(), "purchase.unlink.no-order", "当前采购未关联销售订单");

        SalesOrder salesOrder = ctx.getSalesOrder();
        boolean notCancelled = salesOrder == null
                || !OrderEnum.Status.CANCELLED.getCode().equals(salesOrder.getStatus());
        Assert.isTrue(notCancelled, "purchase.unlink.order-not-cancelled",
                "只有关联销售订单已取消时才允许解除关联");

        Long originalOrderId = salesOrder.getId();
        PurchaseChangeSnapshot before = this.snapshotOrder(order);
        before.setOrderNumber(salesOrder.getOrderNumber());

        PurchaseOrder patch = new PurchaseOrder();
        patch.setId(order.getId());
        patch.setVersion(order.getVersion());
        LambdaUpdateWrapper<PurchaseOrder> update = Wrappers.lambdaUpdate();
        update.eq(PurchaseOrder::getId, order.getId());
        update.set(PurchaseOrder::getOrderId, null);
        int updated = super.baseMapper.update(patch, update);
        Assert.isTrue(updated != 1, "purchase.order.version-conflict", "采购单已更新，请重新读取后确认");

        PurchaseOrder saved = super.baseMapper.selectById(order.getId());
        PurchaseChangeSnapshot after = this.snapshotOrder(saved);
        after.setReason(StringUtils.trimToNull(form.getRemark()));
        // 历史记录的 order_id 保留原销售订单，实现订单与采购双向回查解除轨迹。
        changeService.append(saved.getId(), originalOrderId, PurchaseEnum.ChangeTarget.PURCHASE_ORDER,
                saved.getId(), saved.getVersion(), PurchaseEnum.ChangeAction.UNLINK_ORDER,
                before, after, null, null);
        return this.detail(saved.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PurchaseOrderVO reconcileCost(PurchaseOrderVO form) {
        SecurityUtils.requireFinanceRole();
        PurchaseLockContext ctx = support.lockPurchaseChain(form.getId());
        PurchaseOrder order = ctx.getPurchaseOrder();
        Assert.isTrue(order.getCancelledAt() != null, "purchase.order.cancelled", "采购单已取消，不能执行此操作");
        PurchaseOrderRevision approved = ctx.getApprovedRevision();
        Assert.isNull(approved, "purchase.change.not-approved", "仅已审批采购可以更正采购成本");
        Assert.isTrue(ctx.hasPendingChange(), "purchase.change.pending-paused", "采购存在待审批变更，下游操作已暂停");
        // 已解除关联或原销售订单已取消/完结时，禁止更正原订单的历史成本；且须当前批准版已验收通过。
        Assert.isTrue(order.getOrderId() == null || ctx.getSalesOrder() == null,
                "purchase.cost.order-unlinked", "当前采购未关联有效销售订单，不能更正历史订单成本");
        boolean closed = OrderEnum.Status.COMPLETED.getCode().equals(ctx.getSalesOrder().getStatus())
                || OrderEnum.Status.CANCELLED.getCode().equals(ctx.getSalesOrder().getStatus());
        Assert.isTrue(closed, "purchase.change.order-completed", "关联销售订单已完结或取消，不能更正采购成本");
        PurchaseOrderReceipt receipt = support.findReceiptByRevision(approved.getId());
        boolean receiptAccepted = receipt != null
                && PurchaseEnum.ReceiptStatus.ACCEPTED.getCode().equals(receipt.getStatus());
        Assert.isTrue(!receiptAccepted, "purchase.cost.receipt-not-accepted",
                "当前批准采购尚未验收通过，不能更正已确认采购成本");
        LambdaQueryWrapper<SalesOrderCost> costQuery = Wrappers.lambdaQuery();
        costQuery.eq(SalesOrderCost::getPurchaseOrderId, order.getId());
        SalesOrderCost existingCost = salesOrderCostMapper.selectOne(costQuery);
        Assert.isNull(existingCost, "purchase.cost.not-found", "当前采购尚无已确认的关联订单成本");
        boolean costBelongsToCurrentOrder = Objects.equals(existingCost.getOrderId(), order.getOrderId());
        Assert.isTrue(!costBelongsToCurrentOrder, "purchase.cost.order-mismatch",
                "已确认采购成本不属于当前关联销售订单，不能更正历史成本");
        boolean alreadyMatched = existingCost.getAmount().compareTo(approved.getTotalAmount()) == 0;
        Assert.isTrue(alreadyMatched, "purchase.cost.reconcile-not-needed", "已确认采购成本与当前批准金额一致，无需更正");

        PurchaseChangeSnapshot before = this.snapshotOrder(order);
        before.setActionAmount(existingCost.getAmount());

        SalesOrderCost costPatch = new SalesOrderCost();
        costPatch.setId(existingCost.getId());
        costPatch.setAmount(approved.getTotalAmount());
        costPatch.setRemark(form.getCostReconcileReason().strip());
        int costUpdated = salesOrderCostMapper.updateById(costPatch);
        Assert.isTrue(costUpdated != 1, "purchase.cost.not-found", "当前采购尚无已确认的关联订单成本");

        PurchaseOrder saved = this.bumpOrderVersion(order);
        PurchaseChangeSnapshot after = this.snapshotOrder(saved);
        after.setActionAmount(approved.getTotalAmount());
        after.setReason(form.getCostReconcileReason().strip());
        changeService.append(saved.getId(), existingCost.getOrderId(), PurchaseEnum.ChangeTarget.PURCHASE_ORDER,
                saved.getId(), saved.getVersion(), PurchaseEnum.ChangeAction.COST_RECONCILE,
                before, after, null, null);
        return this.detail(saved.getId());
    }

    @Override
    public IPage<PurchaseOrderVO> list(PurchaseOrderVO query, Integer pageNum, Integer pageSize) {
        UserPrincipal user = support.requireUser();
        boolean restrictOwner = !SecurityUtils.isFinanceRole();
        Long salespersonId = restrictOwner && SecurityUtils.currentRole() == DefaultRoleEnum.SALES
                ? support.currentEnabledSalespersonId()
                : null;
        String keyword = query == null ? null : StringUtils.trimToNull(query.getKeyword());
        String orderNumber = query == null ? null : StringUtils.trimToNull(query.getOrderNumber());
        String supplierName = query == null ? null : StringUtils.trimToNull(query.getSupplierName());
        ZoneId taipei = ZoneId.of("Asia/Taipei");
        OffsetDateTime createdFrom = query != null && query.getCreatedFrom() != null
                ? query.getCreatedFrom().atStartOfDay(taipei).toOffsetDateTime()
                : null;
        OffsetDateTime createdTo = query != null && query.getCreatedTo() != null
                ? query.getCreatedTo().plusDays(1).atStartOfDay(taipei).toOffsetDateTime()
                : null;
        Page<PurchaseOrder> page = new Page<>(pageNum, pageSize);
        IPage<PurchaseOrder> result = super.baseMapper.selectPurchaseOrderPage(
                page, query, keyword, orderNumber, supplierName, restrictOwner, user.getId(),
                salespersonId, createdFrom, createdTo);
        List<PurchaseOrderVO> views = this.buildOrderViews(result.getRecords());
        Page<PurchaseOrderVO> out = new Page<>(page.getCurrent(), page.getSize(), result.getTotal());
        out.setRecords(views);
        return out;
    }

    @Override
    public PurchaseOrderVO detail(Long id) {
        PurchaseOrder order = support.requireReadablePurchase(id);
        return this.buildOrderView(order, true);
    }

    @Override
    public IPage<PurchaseChangeVO> changes(Long purchaseOrderId, Integer pageNum, Integer pageSize) {
        support.requireReadablePurchase(purchaseOrderId);
        return changeService.listByPurchaseOrder(purchaseOrderId, pageNum, pageSize,
                support.canReadSupplierBankDetails());
    }

    @Override
    public OrderPurchaseSummaryVO orderSummary(Long orderId) {
        SalesOrder order = salesOrderService.requireReadable(orderId);
        return support.evaluateOrderPurchases(order);
    }

    @Override
    public IPage<PurchaseChangeVO> orderPurchaseChanges(Long orderId, Integer pageNum, Integer pageSize) {
        salesOrderService.requireReadable(orderId);
        return changeService.listBySalesOrder(orderId, pageNum, pageSize,
                support.canReadSupplierBankDetails());
    }

    // ---- 私有业务实现方法 ----

    private PurchaseOrderVO createNewOrderAndRevision(UserPrincipal user, PurchaseOrderVO form,
            PurchaseEnum.RevisionStatus targetStatus, String hash) {
        SalesOrder salesOrder = this.lockAndValidateTargetOrder(form.getOrderId(), null);
        Supplier supplier = this.loadSupplierForRevision(form.getSupplierId(), null);
        List<PurchaseOrderItem> items = this.buildItems(form, form.getOrderId(), null);

        PurchaseOrder order = new PurchaseOrder();
        order.setId(IdWorker.getId());
        order.setOrderId(salesOrder == null ? null : salesOrder.getId());
        order.setExternalNumber(StringUtils.trimToNull(form.getExternalNumber()));
        order.setPurchaserName(support.userName(user.getId()));
        if (StringUtils.isBlank(order.getPurchaserName())) {
            order.setPurchaserName(user.getUsername());
        }
        order.setCreateUser(user.getId());
        order.setUpdateUser(user.getId());
        order.setVersion(0);
        order.setIsDeleted(false);
        if (targetStatus == PurchaseEnum.RevisionStatus.PENDING) {
            LocalDate numberDate = LocalDate.now(ZoneId.of("Asia/Taipei"));
            super.baseMapper.lockDailySequence(numberDate);
            Integer max = super.baseMapper.selectMaxDailySequence(numberDate);
            int nextSeq = PurchaseOrderServiceImpl.nextDailySequence(max);
            order.setNumberDate(numberDate);
            order.setDailySequence(nextSeq);
            order.setPurchaseNumber(PurchaseOrderServiceImpl.formatPurchaseNumber(numberDate, nextSeq));
        }
        super.baseMapper.insert(order);

        PurchaseOrderRevision rev = this.insertRevision(order.getId(), null, null, form, supplier, items,
                targetStatus, Set.of());
        List<Long> revAttachments = attachmentService.listAttachmentIds(PurchaseEnum.AttachmentTarget.ADVANCE, rev.getId());
        PurchaseEnum.ChangeAction action = targetStatus == PurchaseEnum.RevisionStatus.DRAFT
                ? PurchaseEnum.ChangeAction.CREATE_DRAFT
                : PurchaseEnum.ChangeAction.SUBMIT;
        changeService.append(order.getId(), order.getOrderId(), PurchaseEnum.ChangeTarget.PURCHASE_ORDER,
                order.getId(), order.getVersion(), action, null, this.snapshotOrder(order),
                form.getRequestId(), hash);
        changeService.append(order.getId(), order.getOrderId(), PurchaseEnum.ChangeTarget.REVISION,
                rev.getId(), rev.getVersion(), action, null,
                support.snapshotRevision(rev, items, revAttachments), null, null);
        return this.detail(order.getId());
    }

    /**
     * 在采购链加锁后复核订单关联，锁定并校验本次通过或驳回的待审版本。
     */
    private PurchaseOrderRevision lockPendingRevision(PurchaseOrder order, PurchaseOrderVO form) {
        Assert.isTrue(order.getCancelledAt() != null, "purchase.order.cancelled", "采购单已取消，不能执行此操作");
        // 解除关联只递增采购主单版本，旧订单页的审批版本可能仍然有效。
        boolean unlinked = form.getOrderId() != null && !form.getOrderId().equals(order.getOrderId());
        Assert.isTrue(unlinked, "purchase.order.version-conflict", "采购单已更新，请重新读取后确认");
        PurchaseOrderRevision pending = purchaseOrderRevisionMapper.selectForUpdate(form.getRevisionId());
        boolean invalidRev = pending == null || !order.getId().equals(pending.getPurchaseOrderId());
        Assert.isTrue(invalidRev, "purchase.order.revision-not-found", "采购审批版本不存在");
        boolean notPending = !PurchaseEnum.RevisionStatus.PENDING.getCode().equals(pending.getStatus());
        Assert.isTrue(notPending, "purchase.order.revision-not-pending", "只有待审批版本可以执行通过或驳回");
        boolean versionConflict = !Objects.equals(pending.getVersion(), form.getRevisionVersion());
        Assert.isTrue(versionConflict, "purchase.order.revision-version-conflict", "采购审批版本已更新，请重新读取后确认");
        return pending;
    }

    private void approveInitial(PurchaseLockContext ctx, PurchaseOrderRevision pending, UserPrincipal reviewer,
            String reviewComment, java.util.UUID requestId, String hash) {
        PurchaseOrder order = ctx.getPurchaseOrder();
        if (ctx.getSalesOrder() != null) {
            boolean completed = OrderEnum.Status.COMPLETED.getCode().equals(ctx.getSalesOrder().getStatus());
            Assert.isTrue(completed, "purchase.change.order-completed", "关联销售订单已完结，不能审批通过");
        }
        List<PurchaseOrderItem> items = support.findRevisionItems(pending.getId());
        List<Long> attachments = attachmentService.listAttachmentIds(PurchaseEnum.AttachmentTarget.ADVANCE, pending.getId());
        PurchaseChangeSnapshot beforeRev = support.snapshotRevision(pending, items, attachments);

        PurchaseOrderRevision patch = new PurchaseOrderRevision();
        patch.setId(pending.getId());
        patch.setVersion(pending.getVersion());
        patch.setStatus(PurchaseEnum.RevisionStatus.APPROVED.getCode());
        patch.setReviewedBy(reviewer.getId());
        patch.setReviewRoleCode(reviewer.getRoleCode());
        patch.setReviewedAt(OffsetDateTime.now());
        patch.setReviewComment(reviewComment);
        int updated = purchaseOrderRevisionMapper.updateById(patch);
        Assert.isTrue(updated != 1, "purchase.order.revision-version-conflict", "采购审批版本已更新，请重新读取后确认");
        PurchaseOrderRevision approved = purchaseOrderRevisionMapper.selectById(pending.getId());

        // 1. 有员工实垫时自动生成一条待核对报销单，此时不生成员工付款单。
        if (approved.getAdvanceAmount().signum() > 0) {
            ReimbursementOrder rb = this.createReimbursement(order, approved);
            changeService.append(order.getId(), order.getOrderId(), PurchaseEnum.ChangeTarget.REIMBURSEMENT,
                    rb.getId(), rb.getVersion(), PurchaseEnum.ChangeAction.CREATE,
                    null, this.snapshotReimbursement(rb), null, null);
        }

        // 2. 按批准的供应商直付条件自动生成已满足阶段的供应商付款单（仅占计划额度，不出账）。
        List<PaymentOrder> payments = new ArrayList<>();
        support.ensureSupplierStagePayments(order, approved, null, null, payments);
        this.bumpOrderVersion(order);

        PurchaseChangeSnapshot afterRev = support.snapshotRevision(approved, items, attachments);
        changeService.append(order.getId(), order.getOrderId(), PurchaseEnum.ChangeTarget.REVISION,
                approved.getId(), approved.getVersion(), PurchaseEnum.ChangeAction.APPROVE,
                beforeRev, afterRev, requestId, hash);
    }

    private void approveChange(PurchaseLockContext ctx, PurchaseOrderRevision pending, UserPrincipal reviewer,
            String reviewComment, java.util.UUID requestId, String hash) {
        PurchaseOrder order = ctx.getPurchaseOrder();
        PurchaseOrderRevision oldApproved = ctx.getApprovedRevision();
        Assert.isNull(oldApproved, "purchase.change.not-approved", "原批准版本不存在");
        Assert.isTrue(!oldApproved.getId().equals(pending.getPreviousRevisionId()),
                "purchase.order.revision-version-conflict", "采购批准版本已变化，请重新提交变更");
        Assert.isTrue(ctx.hasUnknownPayment(), "purchase.payment.unknown-pending",
                "存在银行结果待核对记录，请先核实原交易结果");
        if (ctx.getSalesOrder() != null
                && OrderEnum.Status.COMPLETED.getCode().equals(ctx.getSalesOrder().getStatus())) {
            Assert.isTrue(true, "purchase.change.order-completed", "关联销售订单已完结，不能审批通过采购变更");
        }

        // 审批前再次在锁内复核实付下限、收款身份及阶段顺序保护。
        this.validateRealPaymentProtection(ctx, oldApproved, pending.getSupplierId(), pending.getEmployeeId(),
                pending.getTotalAmount(), pending.getAdvanceAmount(), pending.getPaymentTerm(),
                pending.getDepositAmount());

        List<PurchaseOrderItem> oldItems = support.findRevisionItems(oldApproved.getId());
        List<Long> oldAdvIds = attachmentService.listAttachmentIds(PurchaseEnum.AttachmentTarget.ADVANCE, oldApproved.getId());
        List<PurchaseOrderItem> newItems = support.findRevisionItems(pending.getId());
        List<Long> newAdvIds = attachmentService.listAttachmentIds(PurchaseEnum.AttachmentTarget.ADVANCE, pending.getId());

        // 先置旧批准版为 SUPERSEDED 释放唯一索引，再批准新版。
        PurchaseChangeSnapshot oldBefore = support.snapshotRevision(oldApproved, oldItems, oldAdvIds);
        PurchaseOrderRevision oldPatch = new PurchaseOrderRevision();
        oldPatch.setId(oldApproved.getId());
        oldPatch.setVersion(oldApproved.getVersion());
        oldPatch.setStatus(PurchaseEnum.RevisionStatus.SUPERSEDED.getCode());
        int oldUpdated = purchaseOrderRevisionMapper.updateById(oldPatch);
        Assert.isTrue(oldUpdated != 1, "purchase.order.revision-version-conflict", "原批准版本已更新，请重新读取后确认");
        oldApproved.setStatus(PurchaseEnum.RevisionStatus.SUPERSEDED.getCode());
        oldApproved.setVersion(oldPatch.getVersion());
        changeService.append(order.getId(), order.getOrderId(), PurchaseEnum.ChangeTarget.REVISION,
                oldApproved.getId(), oldApproved.getVersion(), PurchaseEnum.ChangeAction.SUPERSEDE,
                oldBefore, support.snapshotRevision(oldApproved, oldItems, oldAdvIds), null, null);

        PurchaseChangeSnapshot pendingBefore = support.snapshotRevision(pending, newItems, newAdvIds);
        PurchaseOrderRevision newPatch = new PurchaseOrderRevision();
        newPatch.setId(pending.getId());
        newPatch.setVersion(pending.getVersion());
        newPatch.setStatus(PurchaseEnum.RevisionStatus.APPROVED.getCode());
        newPatch.setReviewedBy(reviewer.getId());
        newPatch.setReviewRoleCode(reviewer.getRoleCode());
        newPatch.setReviewedAt(OffsetDateTime.now());
        newPatch.setReviewComment(reviewComment);
        int newUpdated = purchaseOrderRevisionMapper.updateById(newPatch);
        Assert.isTrue(newUpdated != 1, "purchase.order.revision-version-conflict", "待审版本已更新，请重新读取后确认");
        PurchaseOrderRevision newApproved = purchaseOrderRevisionMapper.selectById(pending.getId());

        // 联动报销与员工付款单：仅当员工、垫付金额或垫付凭证发生变化时才重新核对报销。
        this.syncReimbursementAfterChange(ctx, oldApproved, newApproved, oldAdvIds, newAdvIds);

        // 承接或重置验收与票据核对结果（不抹除原版历史记录）。
        PurchaseOrderReceipt carriedReceipt = this.carryOverReceiptIfUnchanged(order, oldApproved, newApproved, oldItems, newItems);
        PurchaseOrderInvoice carriedInvoice = this.carryOverInvoiceIfUnchanged(order, oldApproved, newApproved, oldItems, newItems,
                carriedReceipt);

        // 联动供应商阶段付款单：作废未执行且被替代的旧单，保留有实付原单并调整阶段额度。
        this.syncSupplierPaymentsAfterChange(ctx, oldApproved, newApproved, carriedReceipt, carriedInvoice);
        this.bumpOrderVersion(order);

        changeService.append(order.getId(), order.getOrderId(), PurchaseEnum.ChangeTarget.REVISION,
                newApproved.getId(), newApproved.getVersion(), PurchaseEnum.ChangeAction.CHANGE_APPROVE,
                pendingBefore, support.snapshotRevision(newApproved, newItems, newAdvIds), requestId, hash);
    }

    private void syncReimbursementAfterChange(PurchaseLockContext ctx, PurchaseOrderRevision oldApproved,
            PurchaseOrderRevision newApproved, List<Long> oldAdvIds, List<Long> newAdvIds) {
        PurchaseOrder order = ctx.getPurchaseOrder();
        ReimbursementOrder rb = ctx.getReimbursement();
        PaymentOrder empPayment = this.findActiveEmployeePayment(ctx.getPayments(), rb == null ? null : rb.getId());

        if (newApproved.getAdvanceAmount().signum() == 0) {
            if (empPayment != null) {
                this.voidPayment(ctx, order, empPayment);
            }
            if (rb != null) {
                PurchaseChangeSnapshot rbBefore = this.snapshotReimbursement(rb);
                ReimbursementOrder rbPatch = new ReimbursementOrder();
                rbPatch.setId(rb.getId());
                rbPatch.setVersion(rb.getVersion());
                rbPatch.setStatus(ReimbursementEnum.Status.VOIDED.getCode());
                int rbUpdated = reimbursementOrderMapper.updateById(rbPatch);
                Assert.isTrue(rbUpdated != 1, "purchase.reimbursement.version-conflict",
                        "采购报销单已更新，请重新读取后确认");
                rb.setStatus(ReimbursementEnum.Status.VOIDED.getCode());
                rb.setVersion(rbPatch.getVersion());
                changeService.append(order.getId(), order.getOrderId(), PurchaseEnum.ChangeTarget.REIMBURSEMENT,
                        rb.getId(), rb.getVersion(), PurchaseEnum.ChangeAction.VOID,
                        rbBefore, this.snapshotReimbursement(rb), null, null);
            }
            return;
        }

        if (rb == null) {
            ReimbursementOrder created = this.createReimbursement(order, newApproved);
            changeService.append(order.getId(), order.getOrderId(), PurchaseEnum.ChangeTarget.REIMBURSEMENT,
                    created.getId(), created.getVersion(), PurchaseEnum.ChangeAction.CREATE,
                    null, this.snapshotReimbursement(created), null, null);
            return;
        }

        boolean advanceChanged = !Objects.equals(oldApproved.getEmployeeId(), newApproved.getEmployeeId())
                || !Objects.equals(oldApproved.getEmployeeName(), newApproved.getEmployeeName())
                || oldApproved.getAdvanceAmount().compareTo(newApproved.getAdvanceAmount()) != 0
                || !Objects.equals(oldAdvIds, newAdvIds)
                || !Objects.equals(this.advanceExpenseDate(oldApproved), this.advanceExpenseDate(newApproved));
        PurchaseChangeSnapshot rbBefore = this.snapshotReimbursement(rb);
        if (!advanceChanged) {
            ReimbursementOrder rbPatch = new ReimbursementOrder();
            rbPatch.setId(rb.getId());
            rbPatch.setVersion(rb.getVersion());
            rbPatch.setSourceRevisionId(newApproved.getId());
            int rbUpdated = reimbursementOrderMapper.updateById(rbPatch);
            Assert.isTrue(rbUpdated != 1, "purchase.reimbursement.version-conflict",
                    "采购报销单已更新，请重新读取后确认");
            rb.setSourceRevisionId(newApproved.getId());
            rb.setVersion(rbPatch.getVersion());
            if (empPayment != null) {
                this.updatePaymentRevisionAndAmount(order, empPayment, newApproved.getId(),
                        newApproved.getAdvanceAmount(), ctx.netPaidOf(empPayment.getId()));
            }
            return;
        }

        // 垫付资料变化时同步快照并重新进入待报销核对，保留原补正凭证历史。
        LambdaUpdateWrapper<ReimbursementOrder> rbUpdate = Wrappers.lambdaUpdate();
        rbUpdate.eq(ReimbursementOrder::getId, rb.getId());
        rbUpdate.set(ReimbursementOrder::getSourceRevisionId, newApproved.getId());
        rbUpdate.set(ReimbursementOrder::getEmployeeId, newApproved.getEmployeeId());
        rbUpdate.set(ReimbursementOrder::getEmployeeName, newApproved.getEmployeeName());
        rbUpdate.set(ReimbursementOrder::getAmount, newApproved.getAdvanceAmount());
        rbUpdate.set(ReimbursementOrder::getExpenseDate, this.advanceExpenseDate(newApproved));
        rbUpdate.set(ReimbursementOrder::getStatus, ReimbursementEnum.Status.PENDING.getCode());
        rbUpdate.set(ReimbursementOrder::getReviewedBy, null);
        rbUpdate.set(ReimbursementOrder::getReviewRoleCode, null);
        rbUpdate.set(ReimbursementOrder::getReviewedAt, null);
        rbUpdate.set(ReimbursementOrder::getRejectReason, null);
        ReimbursementOrder rbPatch = new ReimbursementOrder();
        rbPatch.setVersion(rb.getVersion());
        int rbUpdated = reimbursementOrderMapper.update(rbPatch, rbUpdate);
        Assert.isTrue(rbUpdated != 1, "purchase.reimbursement.version-conflict",
                "采购报销单已更新，请重新读取后确认");
        rb = reimbursementOrderMapper.selectById(rb.getId());
        changeService.append(order.getId(), order.getOrderId(), PurchaseEnum.ChangeTarget.REIMBURSEMENT,
                rb.getId(), rb.getVersion(), PurchaseEnum.ChangeAction.REOPEN,
                rbBefore, this.snapshotReimbursement(rb), null, null);

        if (empPayment != null) {
            if (!ctx.hasEverPosted(empPayment.getId())) {
                this.voidPayment(ctx, order, empPayment);
            } else {
                this.updatePaymentRevisionAndAmount(order, empPayment, newApproved.getId(),
                        newApproved.getAdvanceAmount(), ctx.netPaidOf(empPayment.getId()));
            }
        }
    }

    private void syncSupplierPaymentsAfterChange(PurchaseLockContext ctx, PurchaseOrderRevision oldApproved,
            PurchaseOrderRevision newApproved, PurchaseOrderReceipt carriedReceipt, PurchaseOrderInvoice carriedInvoice) {
        PurchaseOrder order = ctx.getPurchaseOrder();
        BigDecimal newDirect = newApproved.getTotalAmount().subtract(newApproved.getAdvanceAmount());
        PurchaseEnum.PaymentTerm newTerm = PurchaseEnum.PaymentTerm.ofCode(newApproved.getPaymentTerm());
        boolean sameSupplier = Objects.equals(oldApproved.getSupplierId(), newApproved.getSupplierId());
        boolean sameBank = Objects.equals(oldApproved.getAccountName(), newApproved.getAccountName())
                && Objects.equals(oldApproved.getBankName(), newApproved.getBankName())
                && Objects.equals(oldApproved.getAccountNo(), newApproved.getAccountNo());

        Map<PaymentEnum.PaymentStage, BigDecimal> expectedAmounts = new HashMap<>();
        if (newDirect.signum() > 0 && newTerm != null) {
            if (newTerm == PurchaseEnum.PaymentTerm.SPLIT) {
                expectedAmounts.put(PaymentEnum.PaymentStage.DEPOSIT, newApproved.getDepositAmount());
                expectedAmounts.put(PaymentEnum.PaymentStage.BALANCE, newDirect.subtract(newApproved.getDepositAmount()));
            } else {
                expectedAmounts.put(PaymentEnum.PaymentStage.FULL, newDirect);
            }
        }

        for (PaymentOrder payment : ctx.getPayments()) {
            if (!PurchaseEnum.PaymentStatus.ACTIVE.getCode().equals(payment.getStatus())) {
                continue;
            }
            if (!PaymentEnum.SourceType.PURCHASE.getCode().equals(payment.getSourceType())) {
                continue;
            }
            PaymentEnum.PaymentStage stage = PaymentEnum.PaymentStage.ofCode(payment.getPaymentStage());
            if (stage == null || !stage.isSupplierStage()) {
                continue;
            }
            BigDecimal expectedAmount = expectedAmounts.get(stage);
            boolean hasPosted = ctx.hasEverPosted(payment.getId());
            if (expectedAmount == null || expectedAmount.signum() <= 0) {
                this.voidPayment(ctx, order, payment);
                continue;
            }
            boolean stageStillEligible = support.isSupplierStageConditionMet(newApproved, stage,
                    carriedReceipt, carriedInvoice);
            boolean amountChanged = payment.getAmount().compareTo(expectedAmount) != 0;
            if (!hasPosted && (!sameSupplier || !sameBank || !stageStillEligible || amountChanged)) {
                // 未发生实付且收款资料、金额或付款条件变化时作废被替代旧单，待条件满足时按新快照重生成。
                this.voidPayment(ctx, order, payment);
                continue;
            }
            BigDecimal paid = ctx.netPaidOf(payment.getId());
            this.updatePaymentRevisionAndAmount(order, payment, newApproved.getId(), expectedAmount, paid);
        }

        support.ensureSupplierStagePayments(order, newApproved, carriedReceipt, carriedInvoice, ctx.getPayments());
    }

    private PurchaseOrderReceipt carryOverReceiptIfUnchanged(PurchaseOrder order, PurchaseOrderRevision oldApproved,
            PurchaseOrderRevision newApproved, List<PurchaseOrderItem> oldItems, List<PurchaseOrderItem> newItems) {
        PurchaseOrderReceipt oldReceipt = support.findReceiptByRevision(oldApproved.getId());
        if (oldReceipt == null || !this.sameReceiptBasis(oldApproved, newApproved, oldItems, newItems)) {
            return null;
        }
        LambdaQueryWrapper<PurchaseOrderReceiptItem> itemQuery = Wrappers.lambdaQuery();
        itemQuery.eq(PurchaseOrderReceiptItem::getReceiptId, oldReceipt.getId());
        List<PurchaseOrderReceiptItem> oldReceiptItems = purchaseOrderReceiptItemMapper.selectList(itemQuery);
        Map<Long, PurchaseOrderReceiptItem> byOldItem = new HashMap<>();
        for (PurchaseOrderReceiptItem ri : oldReceiptItems) {
            byOldItem.put(ri.getPurchaseItemId(), ri);
        }
        PurchaseOrderReceipt next = new PurchaseOrderReceipt();
        next.setId(IdWorker.getId());
        next.setRevisionId(newApproved.getId());
        next.setReceivedDate(oldReceipt.getReceivedDate());
        next.setStatus(oldReceipt.getStatus());
        next.setRemark(oldReceipt.getRemark());
        next.setVersion(0);
        next.setIsDeleted(false);
        purchaseOrderReceiptMapper.insert(next);
        for (int i = 0; i < oldItems.size(); i++) {
            PurchaseOrderReceiptItem oldLine = byOldItem.get(oldItems.get(i).getId());
            if (oldLine == null) {
                continue;
            }
            PurchaseOrderReceiptItem line = new PurchaseOrderReceiptItem();
            line.setId(IdWorker.getId());
            line.setReceiptId(next.getId());
            line.setPurchaseItemId(newItems.get(i).getId());
            line.setQuantity(oldLine.getQuantity());
            line.setQualityPassed(oldLine.getQualityPassed());
            line.setIsDeleted(false);
            purchaseOrderReceiptItemMapper.insert(line);
        }
        List<Long> carriedFiles = attachmentService.copyLinks(PurchaseEnum.AttachmentTarget.RECEIPT,
                oldReceipt.getId(), next.getId());
        PurchaseChangeSnapshot after = new PurchaseChangeSnapshot();
        after.setId(next.getId());
        after.setVersion(next.getVersion());
        after.setRevisionId(newApproved.getId());
        after.setStatus(next.getStatus());
        after.setBusinessDate(next.getReceivedDate());
        after.setRemark(next.getRemark());
        after.setAttachmentIds(carriedFiles);
        changeService.append(order.getId(), order.getOrderId(), PurchaseEnum.ChangeTarget.RECEIPT,
                next.getId(), next.getVersion(), PurchaseEnum.ChangeAction.CARRY_OVER, null, after, null, null);
        return next;
    }

    private PurchaseOrderInvoice carryOverInvoiceIfUnchanged(PurchaseOrder order, PurchaseOrderRevision oldApproved,
            PurchaseOrderRevision newApproved, List<PurchaseOrderItem> oldItems, List<PurchaseOrderItem> newItems,
            PurchaseOrderReceipt carriedReceipt) {
        PurchaseOrderInvoice oldInvoice = support.findInvoiceByRevision(oldApproved.getId());
        if (oldInvoice == null || !this.sameInvoiceBasis(oldApproved, newApproved, oldItems, newItems)) {
            return null;
        }
        LambdaQueryWrapper<PurchaseOrderInvoiceItem> itemQuery = Wrappers.lambdaQuery();
        itemQuery.eq(PurchaseOrderInvoiceItem::getInvoiceId, oldInvoice.getId());
        List<PurchaseOrderInvoiceItem> oldInvoiceItems = purchaseOrderInvoiceItemMapper.selectList(itemQuery);
        Map<Long, PurchaseOrderInvoiceItem> byOldItem = new HashMap<>();
        for (PurchaseOrderInvoiceItem ii : oldInvoiceItems) {
            byOldItem.put(ii.getPurchaseItemId(), ii);
        }
        String nextStatus = oldInvoice.getStatus();
        boolean receiptAccepted = carriedReceipt != null
                && PurchaseEnum.ReceiptStatus.ACCEPTED.getCode().equals(carriedReceipt.getStatus());
        if (PurchaseEnum.InvoiceStatus.MATCHED.getCode().equals(nextStatus) && !receiptAccepted) {
            nextStatus = PurchaseEnum.InvoiceStatus.WAIT_RECEIPT.getCode();
        }
        PurchaseOrderInvoice next = new PurchaseOrderInvoice();
        next.setId(IdWorker.getId());
        next.setRevisionId(newApproved.getId());
        next.setInvoiceNumber(oldInvoice.getInvoiceNumber());
        next.setInvoiceDate(oldInvoice.getInvoiceDate());
        next.setCompanyName(oldInvoice.getCompanyName());
        next.setSupplierName(oldInvoice.getSupplierName());
        next.setTotalAmount(oldInvoice.getTotalAmount());
        next.setStatus(nextStatus);
        next.setDifferenceReason(oldInvoice.getDifferenceReason());
        next.setCheckedBy(oldInvoice.getCheckedBy());
        next.setCheckRoleCode(oldInvoice.getCheckRoleCode());
        next.setCheckedAt(oldInvoice.getCheckedAt());
        next.setVersion(0);
        next.setIsDeleted(false);
        purchaseOrderInvoiceMapper.insert(next);
        for (int i = 0; i < oldItems.size(); i++) {
            PurchaseOrderInvoiceItem oldLine = byOldItem.get(oldItems.get(i).getId());
            if (oldLine == null) {
                continue;
            }
            PurchaseOrderInvoiceItem line = new PurchaseOrderInvoiceItem();
            line.setId(IdWorker.getId());
            line.setInvoiceId(next.getId());
            line.setPurchaseItemId(newItems.get(i).getId());
            line.setQuantity(oldLine.getQuantity());
            line.setUnitPrice(oldLine.getUnitPrice());
            line.setLineAmount(oldLine.getLineAmount());
            line.setIsDeleted(false);
            purchaseOrderInvoiceItemMapper.insert(line);
        }
        List<Long> carriedFiles = attachmentService.copyLinks(PurchaseEnum.AttachmentTarget.INVOICE,
                oldInvoice.getId(), next.getId());
        PurchaseChangeSnapshot after = new PurchaseChangeSnapshot();
        after.setId(next.getId());
        after.setVersion(next.getVersion());
        after.setRevisionId(newApproved.getId());
        after.setDocumentNumber(next.getInvoiceNumber());
        after.setStatus(next.getStatus());
        after.setTotalAmount(next.getTotalAmount());
        after.setAttachmentIds(carriedFiles);
        changeService.append(order.getId(), order.getOrderId(), PurchaseEnum.ChangeTarget.INVOICE,
                next.getId(), next.getVersion(), PurchaseEnum.ChangeAction.CARRY_OVER, null, after, null, null);
        return next;
    }

    private boolean sameReceiptBasis(PurchaseOrderRevision oldRev, PurchaseOrderRevision newRev,
            List<PurchaseOrderItem> oldItems, List<PurchaseOrderItem> newItems) {
        if (!Objects.equals(oldRev.getSupplierId(), newRev.getSupplierId())
                || !Objects.equals(oldRev.getSupplierName(), newRev.getSupplierName())
                || oldItems.size() != newItems.size()) {
            return false;
        }
        for (int i = 0; i < oldItems.size(); i++) {
            PurchaseOrderItem a = oldItems.get(i);
            PurchaseOrderItem b = newItems.get(i);
            if (!Objects.equals(a.getOrderItemId(), b.getOrderItemId())
                    || !Objects.equals(a.getSnapshotId(), b.getSnapshotId())
                    || !Objects.equals(a.getQuantityScale(), b.getQuantityScale())
                    || !Objects.equals(a.getProductName(), b.getProductName())
                    || !Objects.equals(a.getSpecification(), b.getSpecification())
                    || !Objects.equals(a.getUnitName(), b.getUnitName())
                    || a.getQuantity().compareTo(b.getQuantity()) != 0) {
                return false;
            }
        }
        return true;
    }

    private boolean sameInvoiceBasis(PurchaseOrderRevision oldRev, PurchaseOrderRevision newRev,
            List<PurchaseOrderItem> oldItems, List<PurchaseOrderItem> newItems) {
        if (!Objects.equals(oldRev.getSupplierId(), newRev.getSupplierId())
                || !Objects.equals(oldRev.getSupplierName(), newRev.getSupplierName())
                || oldRev.getTotalAmount().compareTo(newRev.getTotalAmount()) != 0
                || !this.sameReceiptBasis(oldRev, newRev, oldItems, newItems)) {
            return false;
        }
        for (int i = 0; i < oldItems.size(); i++) {
            PurchaseOrderItem a = oldItems.get(i);
            PurchaseOrderItem b = newItems.get(i);
            if (a.getUnitPrice().compareTo(b.getUnitPrice()) != 0
                    || a.getLineAmount().compareTo(b.getLineAmount()) != 0) {
                return false;
            }
        }
        return true;
    }

    private void validateRealPaymentProtection(PurchaseLockContext ctx, PurchaseOrderRevision approved,
            Long newSupplierId, Long newEmployeeId, BigDecimal newTotal, BigDecimal newAdvance,
            String newPaymentTerm, BigDecimal newDeposit) {
        BigDecimal empPaid = BigDecimal.ZERO;
        BigDecimal fullPaid = BigDecimal.ZERO;
        BigDecimal depositPaid = BigDecimal.ZERO;
        BigDecimal balancePaid = BigDecimal.ZERO;
        boolean empEverPosted = false;
        boolean supplierEverPosted = false;

        for (PaymentOrder payment : ctx.getPayments()) {
            BigDecimal netPaid = ctx.netPaidOf(payment.getId());
            boolean posted = ctx.hasEverPosted(payment.getId());
            boolean employeeStage = PaymentEnum.SourceType.REIMBURSEMENT.getCode()
                    .equals(payment.getSourceType());
            PaymentEnum.PaymentStage stage = PaymentEnum.PaymentStage.ofCode(payment.getPaymentStage());
            if (employeeStage) {
                empPaid = empPaid.add(netPaid);
                if (posted) {
                    empEverPosted = true;
                }
            } else if (stage == PaymentEnum.PaymentStage.FULL) {
                fullPaid = fullPaid.add(netPaid);
                if (posted) {
                    supplierEverPosted = true;
                }
            } else if (stage == PaymentEnum.PaymentStage.DEPOSIT) {
                depositPaid = depositPaid.add(netPaid);
                if (posted) {
                    supplierEverPosted = true;
                }
            } else if (stage == PaymentEnum.PaymentStage.BALANCE) {
                balancePaid = balancePaid.add(netPaid);
                if (posted) {
                    supplierEverPosted = true;
                }
            }
        }
        BigDecimal supplierPaid = fullPaid.add(depositPaid).add(balancePaid);
        BigDecimal totalPaid = empPaid.add(supplierPaid);
        BigDecimal newDirect = newTotal.subtract(newAdvance);

        Assert.isTrue(newTotal.compareTo(totalPaid) < 0, "purchase.change.total-below-paid",
                "变更后采购总额不能低于已实付净额 {0}", totalPaid.setScale(2, RoundingMode.HALF_UP));
        Assert.isTrue(newAdvance.compareTo(empPaid) < 0, "purchase.change.advance-below-paid",
                "变更后员工垫付金额不能低于员工已实付净额 {0}", empPaid.setScale(2, RoundingMode.HALF_UP));
        Assert.isTrue(newDirect.compareTo(supplierPaid) < 0, "purchase.change.direct-below-paid",
                "变更后公司直付金额不能低于供应商已实付净额 {0}", supplierPaid.setScale(2, RoundingMode.HALF_UP));

        if (empEverPosted) {
            boolean empChanged = !Objects.equals(approved.getEmployeeId(), newEmployeeId);
            Assert.isTrue(empChanged, "purchase.change.employee-locked-by-paid",
                    "员工报销已有实付记录，不能变更垫付员工");
        }
        if (supplierEverPosted) {
            boolean supChanged = !Objects.equals(approved.getSupplierId(), newSupplierId);
            Assert.isTrue(supChanged, "purchase.change.supplier-locked-by-paid",
                    "供应商已有实付记录，不能变更供应商");
            boolean termChanged = !Objects.equals(approved.getPaymentTerm(), newPaymentTerm);
            Assert.isTrue(termChanged, "purchase.change.payment-term-locked-by-paid",
                    "供应商已有实付记录，不能变更直付阶段方式");
            if (PurchaseEnum.PaymentTerm.SPLIT.getCode().equals(newPaymentTerm)) {
                Assert.isTrue(newDeposit.compareTo(depositPaid) < 0, "purchase.change.deposit-below-paid",
                        "变更后订金金额不能低于订金已实付净额 {0}", depositPaid.setScale(2, RoundingMode.HALF_UP));
                BigDecimal newBalance = newDirect.subtract(newDeposit);
                Assert.isTrue(newBalance.compareTo(balancePaid) < 0, "purchase.change.balance-below-paid",
                        "变更后尾款金额不能低于尾款已实付净额 {0}", balancePaid.setScale(2, RoundingMode.HALF_UP));
            }
        }
    }

    private void voidPayment(PurchaseLockContext ctx, PurchaseOrder order, PaymentOrder payment) {
        // 已实付、部分实付或结果待核对的付款单不能释放采购阶段。
        boolean cannotVoid = ctx.hasEverPosted(payment.getId()) || ctx.hasUnknown(payment.getId());
        Assert.isTrue(cannotVoid, "purchase.payment.cannot-void",
                "只有未实付且无结果待核对的付款单可以释放采购阶段");
        PurchaseChangeSnapshot before = support.snapshotPayment(payment, BigDecimal.ZERO);
        PaymentOrder patch = new PaymentOrder();
        patch.setId(payment.getId());
        patch.setVersion(payment.getVersion());
        patch.setStatus(PurchaseEnum.PaymentStatus.VOIDED.getCode());
        int updated = paymentOrderMapper.updateById(patch);
        Assert.isTrue(updated != 1, "purchase.payment.version-conflict", "采购付款单已更新，请重新读取后确认");
        payment.setStatus(PurchaseEnum.PaymentStatus.VOIDED.getCode());
        payment.setVersion(patch.getVersion());
        changeService.append(order.getId(), order.getOrderId(), PurchaseEnum.ChangeTarget.PAYMENT,
                payment.getId(), payment.getVersion(), PurchaseEnum.ChangeAction.VOID,
                before, support.snapshotPayment(payment, BigDecimal.ZERO), null, null);
    }

    private void updatePaymentRevisionAndAmount(PurchaseOrder order, PaymentOrder payment,
            Long newRevisionId, BigDecimal newAmount, BigDecimal netPaid) {
        PurchaseChangeSnapshot before = support.snapshotPayment(payment, netPaid);
        PaymentOrder patch = new PaymentOrder();
        patch.setId(payment.getId());
        patch.setVersion(payment.getVersion());
        patch.setRevisionId(newRevisionId);
        patch.setAmount(newAmount);
        int updated = paymentOrderMapper.updateById(patch);
        Assert.isTrue(updated != 1, "purchase.payment.version-conflict", "采购付款单已更新，请重新读取后确认");
        payment.setAmount(newAmount);
        payment.setRevisionId(newRevisionId);
        payment.setVersion(patch.getVersion());
        changeService.append(order.getId(), order.getOrderId(), PurchaseEnum.ChangeTarget.PAYMENT,
                payment.getId(), payment.getVersion(), PurchaseEnum.ChangeAction.UPDATE_AMOUNT,
                before, support.snapshotPayment(payment, netPaid), null, null);
    }

    private ReimbursementOrder createReimbursement(PurchaseOrder order, PurchaseOrderRevision approved) {
        ReimbursementOrder rb = new ReimbursementOrder();
        long rbId = IdWorker.getId();
        rb.setId(rbId);
        rb.setReimbursementNumber("RB-" + rbId);
        rb.setReimbursementType(ReimbursementEnum.Type.PURCHASE.getCode());
        rb.setSourceType(ReimbursementEnum.SourceType.PURCHASE.getCode());
        rb.setSourceId(order.getId());
        rb.setSourceRevisionId(approved.getId());
        rb.setEmployeeId(approved.getEmployeeId());
        rb.setEmployeeName(approved.getEmployeeName());
        rb.setAmount(approved.getAdvanceAmount());
        rb.setExpenseDate(this.advanceExpenseDate(approved));
        rb.setDescription(StringUtils.trimToNull(approved.getRemark()));
        rb.setStatus(ReimbursementEnum.Status.PENDING.getCode());
        rb.setVersion(0);
        rb.setIsDeleted(false);
        reimbursementOrderMapper.insert(rb);
        return rb;
    }

    private LocalDate advanceExpenseDate(PurchaseOrderRevision revision) {
        if (revision == null || revision.getAdvancedAt() == null) {
            return null;
        }
        return revision.getAdvancedAt().atZoneSameInstant(ZoneId.of("Asia/Taipei")).toLocalDate();
    }

    private PaymentOrder findActiveEmployeePayment(List<PaymentOrder> payments, Long reimbursementId) {
        if (payments == null) {
            return null;
        }
        for (PaymentOrder payment : payments) {
            boolean active = PurchaseEnum.PaymentStatus.ACTIVE.getCode().equals(payment.getStatus());
            boolean employeeSource = PaymentEnum.SourceType.REIMBURSEMENT.getCode().equals(payment.getSourceType());
            boolean sameReimbursement = reimbursementId == null || reimbursementId.equals(payment.getSourceId());
            if (active && employeeSource && sameReimbursement) {
                return payment;
            }
        }
        return null;
    }

    private SalesOrder lockAndValidateTargetOrder(Long targetOrderId, Long currentOrderId) {
        if (targetOrderId == null) {
            return null;
        }
        SalesOrder salesOrder = salesOrderService.lockOrder(targetOrderId);
        boolean completed = OrderEnum.Status.COMPLETED.getCode().equals(salesOrder.getStatus());
        boolean cancelled = OrderEnum.Status.CANCELLED.getCode().equals(salesOrder.getStatus());
        if (completed || (cancelled && !Objects.equals(targetOrderId, currentOrderId))) {
            Assert.isTrue(true, "purchase.order.sales-order-closed", "关联销售订单已取消或完结，不能关联新采购");
        }
        return salesOrder;
    }

    private Supplier loadSupplierForRevision(Long supplierId, Long previousSupplierId) {
        Supplier supplier = supplierMapper.selectById(supplierId);
        Assert.isNull(supplier, "purchase.supplier.not-found", "供应商不存在或已删除");
        boolean keepingSame = previousSupplierId != null && previousSupplierId.equals(supplierId);
        if (!keepingSame) {
            boolean disabled = !OrderEnum.ConfigStatus.ENABLED.getCode().equals(supplier.getStatus());
            Assert.isTrue(disabled, "purchase.supplier.disabled", "供应商已停用，不能用于新采购或更换供应商");
        }
        return supplier;
    }

    private PurchaseOrder bumpOrderVersion(PurchaseOrder order) {
        PurchaseOrder patch = new PurchaseOrder();
        patch.setId(order.getId());
        patch.setVersion(order.getVersion());
        LambdaUpdateWrapper<PurchaseOrder> update = Wrappers.lambdaUpdate();
        update.eq(PurchaseOrder::getId, order.getId());
        update.set(PurchaseOrder::getExternalNumber, order.getExternalNumber());
        int updated = super.baseMapper.update(patch, update);
        Assert.isTrue(updated != 1, "purchase.order.version-conflict", "采购单已更新，请重新读取后确认");
        PurchaseOrder refreshed = super.baseMapper.selectById(order.getId());
        order.setVersion(refreshed.getVersion());
        return refreshed;
    }

    private List<PurchaseOrderItem> buildItems(PurchaseOrderVO form, Long orderId, List<PurchaseOrderItem> previousApprovedItems) {
        Map<Long, Deque<PurchaseOrderItem>> prevByOrderItem = new HashMap<>();
        if (previousApprovedItems != null) {
            for (PurchaseOrderItem prev : previousApprovedItems) {
                if (prev.getOrderItemId() != null) {
                    prevByOrderItem.computeIfAbsent(prev.getOrderItemId(), key -> new ArrayDeque<>()).addLast(prev);
                }
            }
        }
        List<PurchaseOrderItemVO> inputs = form.getItems();
        List<PurchaseOrderItem> items = new ArrayList<>();
        for (int i = 0; i < inputs.size(); i++) {
            int pos = i + 1;
            PurchaseOrderItemVO input = inputs.get(i);
            PurchaseOrderItem item = new PurchaseOrderItem();
            item.setId(IdWorker.getId());
            item.setProductName(input.getProductName().strip());
            item.setSpecification(StringUtils.trimToNull(input.getSpecification()));
            item.setUnitName(StringUtils.trimToNull(input.getUnitName()));
            item.setRemark(StringUtils.trimToNull(input.getRemark()));
            item.setSortOrder(i);
            item.setIsDeleted(false);

            Long orderItemId = input.getOrderItemId();
            int scale = 2;
            Long snapshotId = null;
            if (orderItemId != null) {
                SalesOrderItem orderItem = salesOrderItemMapper.selectById(orderItemId);
                Deque<PurchaseOrderItem> prevQueue = prevByOrderItem.get(orderItemId);
                PurchaseOrderItem prevItem = prevQueue == null ? null : prevQueue.peekFirst();
                boolean belongsToCurrentOrder = orderItem != null && orderId != null
                        && orderId.equals(orderItem.getOrderId());
                boolean carriedFromUnlinked = orderId == null && prevItem != null;
                Assert.isTrue(!belongsToCurrentOrder && !carriedFromUnlinked,
                        "purchase.item.order-item-invalid", "第 {0} 行来源订单明细与当前关联订单不符", pos);
                if (belongsToCurrentOrder && orderItem.getSnapshotId() != null) {
                    ProductSnapshot snapshot = productSnapshotMapper.selectById(orderItem.getSnapshotId());
                    snapshotId = orderItem.getSnapshotId();
                    scale = snapshot != null && snapshot.getQuantityScale() != null ? snapshot.getQuantityScale() : 0;
                } else if (carriedFromUnlinked) {
                    prevQueue.pollFirst();
                    snapshotId = prevItem.getSnapshotId();
                    scale = prevItem.getQuantityScale();
                } else {
                    // 订单手工行无 SKU 快照，数量精度按 2 位校验。
                    snapshotId = null;
                    scale = 2;
                }
                if (input.getSnapshotId() != null && !Objects.equals(input.getSnapshotId(), snapshotId)) {
                    Assert.isTrue(true, "purchase.item.order-item-invalid",
                            "第 {0} 行来源订单明细快照与原记录不符", pos);
                }
            }
            item.setOrderItemId(orderItemId);
            item.setSnapshotId(snapshotId);
            item.setQuantityScale(scale);

            BigDecimal qty = input.getQuantity().stripTrailingZeros();
            boolean scaleExceeded = qty.scale() > scale;
            Assert.isTrue(scaleExceeded, "purchase.item.quantity-scale",
                    "第 {0} 行数量最多支持 {1} 位小数", pos, scale);
            item.setQuantity(input.getQuantity());
            item.setUnitPrice(input.getUnitPrice());
            item.setLineAmount(input.getQuantity().multiply(input.getUnitPrice()).setScale(2, RoundingMode.HALF_UP));
            items.add(item);
        }
        return items;
    }

    private PurchaseOrderRevision insertRevision(Long purchaseOrderId, Long previousRevisionId, String changeReason,
            PurchaseOrderVO form, Supplier supplier, List<PurchaseOrderItem> items,
            PurchaseEnum.RevisionStatus status, Set<Long> allowedAttachments) {
        PurchaseOrderRevision rev = new PurchaseOrderRevision();
        rev.setId(IdWorker.getId());
        rev.setPurchaseOrderId(purchaseOrderId);
        rev.setPreviousRevisionId(previousRevisionId);
        rev.setChangeReason(changeReason);
        rev.setStatus(status.getCode());
        this.applyRevisionFields(rev, form, supplier, items, status == PurchaseEnum.RevisionStatus.PENDING);
        rev.setVersion(0);
        rev.setIsDeleted(false);
        purchaseOrderRevisionMapper.insert(rev);

        for (PurchaseOrderItem item : items) {
            item.setRevisionId(rev.getId());
            purchaseOrderItemMapper.insert(item);
        }
        if (rev.getAdvanceAmount().signum() > 0) {
            attachmentService.replace(PurchaseEnum.AttachmentTarget.ADVANCE, rev.getId(),
                    form.getAdvanceAttachmentIds(), allowedAttachments);
        }
        return purchaseOrderRevisionMapper.selectById(rev.getId());
    }

    private PurchaseOrderRevision overwriteDraftRevision(PurchaseOrderRevision draft, PurchaseOrderVO form,
            Supplier supplier, List<PurchaseOrderItem> items, Set<Long> allowedAttachments) {
        return this.overwriteDraftInternal(draft, form, supplier, items, allowedAttachments,
                PurchaseEnum.RevisionStatus.DRAFT);
    }

    private PurchaseOrderRevision overwriteAndSubmitDraft(PurchaseOrderRevision draft, PurchaseOrderVO form,
            Supplier supplier, List<PurchaseOrderItem> items, Set<Long> allowedAttachments) {
        return this.overwriteDraftInternal(draft, form, supplier, items, allowedAttachments,
                PurchaseEnum.RevisionStatus.PENDING);
    }

    private PurchaseOrderRevision overwriteDraftInternal(PurchaseOrderRevision draft, PurchaseOrderVO form,
            Supplier supplier, List<PurchaseOrderItem> items, Set<Long> allowedAttachments,
            PurchaseEnum.RevisionStatus targetStatus) {
        this.applyRevisionFields(draft, form, supplier, items, targetStatus == PurchaseEnum.RevisionStatus.PENDING);
        draft.setStatus(targetStatus.getCode());

        LambdaUpdateWrapper<PurchaseOrderRevision> update = Wrappers.lambdaUpdate();
        update.eq(PurchaseOrderRevision::getId, draft.getId());
        update.set(PurchaseOrderRevision::getStatus, draft.getStatus());
        update.set(PurchaseOrderRevision::getBusinessDate, draft.getBusinessDate());
        update.set(PurchaseOrderRevision::getSupplierId, draft.getSupplierId());
        update.set(PurchaseOrderRevision::getSupplierVersion, draft.getSupplierVersion());
        update.set(PurchaseOrderRevision::getSupplierName, draft.getSupplierName());
        update.set(PurchaseOrderRevision::getContactName, draft.getContactName());
        update.set(PurchaseOrderRevision::getContactPhone, draft.getContactPhone());
        update.set(PurchaseOrderRevision::getAccountName, draft.getAccountName());
        update.set(PurchaseOrderRevision::getBankName, draft.getBankName());
        update.set(PurchaseOrderRevision::getAccountNo, draft.getAccountNo());
        update.set(PurchaseOrderRevision::getTotalAmount, draft.getTotalAmount());
        update.set(PurchaseOrderRevision::getAdvanceAmount, draft.getAdvanceAmount());
        update.set(PurchaseOrderRevision::getEmployeeId, draft.getEmployeeId());
        update.set(PurchaseOrderRevision::getEmployeeName, draft.getEmployeeName());
        update.set(PurchaseOrderRevision::getAdvancedAt, draft.getAdvancedAt());
        update.set(PurchaseOrderRevision::getPaymentTerm, draft.getPaymentTerm());
        update.set(PurchaseOrderRevision::getDepositAmount, draft.getDepositAmount());
        update.set(PurchaseOrderRevision::getInvoiceRequired, draft.getInvoiceRequired());
        update.set(PurchaseOrderRevision::getRemark, draft.getRemark());
        update.set(PurchaseOrderRevision::getSubmittedAt, draft.getSubmittedAt());
        PurchaseOrderRevision versionCarrier = new PurchaseOrderRevision();
        versionCarrier.setVersion(draft.getVersion());
        int updated = purchaseOrderRevisionMapper.update(versionCarrier, update);
        Assert.isTrue(updated != 1, "purchase.order.revision-version-conflict", "采购审批版本已更新，请重新读取后确认");

        LambdaQueryWrapper<PurchaseOrderItem> deleteItems = Wrappers.lambdaQuery();
        deleteItems.eq(PurchaseOrderItem::getRevisionId, draft.getId());
        purchaseOrderItemMapper.delete(deleteItems);
        for (PurchaseOrderItem item : items) {
            item.setRevisionId(draft.getId());
            purchaseOrderItemMapper.insert(item);
        }
        List<Long> files = draft.getAdvanceAmount().signum() > 0 ? form.getAdvanceAttachmentIds() : List.of();
        attachmentService.replace(PurchaseEnum.AttachmentTarget.ADVANCE, draft.getId(), files, allowedAttachments);
        return purchaseOrderRevisionMapper.selectById(draft.getId());
    }

    private void applyRevisionFields(PurchaseOrderRevision rev, PurchaseOrderVO form, Supplier supplier,
            List<PurchaseOrderItem> items, boolean submitting) {
        BigDecimal total = this.sumLineAmounts(items);
        BigDecimal advance = form.getAdvanceAmount() == null ? BigDecimal.ZERO : form.getAdvanceAmount();
        BigDecimal direct = total.subtract(advance);
        rev.setBusinessDate(form.getBusinessDate());
        rev.setSupplierId(supplier.getId());
        rev.setSupplierVersion(supplier.getVersion());
        rev.setSupplierName(supplier.getName());
        rev.setContactName(supplier.getContactName());
        rev.setContactPhone(supplier.getContactPhone());
        rev.setAccountName(supplier.getAccountName());
        rev.setBankName(supplier.getBankName());
        rev.setAccountNo(supplier.getAccountNo());
        rev.setTotalAmount(total);
        rev.setAdvanceAmount(advance);
        if (advance.signum() > 0) {
            SysUser employee = sysUserMapper.selectById(form.getEmployeeId());
            boolean invalidEmp = employee == null
                    || (employee.getStatus() != null && !SysUserStatus.ENABLED.eq(employee.getStatus())
                    && !Objects.equals(rev.getEmployeeId(), form.getEmployeeId()));
            Assert.isTrue(invalidEmp, "purchase.order.employee-not-found", "实际垫付员工账号不存在或已停用");
            rev.setEmployeeId(employee.getId());
            String empName = StringUtils.isNotBlank(employee.getRealName()) ? employee.getRealName() : employee.getUsername();
            rev.setEmployeeName(empName);
            rev.setAdvancedAt(form.getAdvancedAt());
        } else {
            rev.setEmployeeId(null);
            rev.setEmployeeName(null);
            rev.setAdvancedAt(null);
        }
        if (direct.signum() == 0) {
            rev.setPaymentTerm(null);
            rev.setDepositAmount(BigDecimal.ZERO);
            rev.setInvoiceRequired(false);
        } else {
            rev.setPaymentTerm(form.getPaymentTerm());
            BigDecimal deposit = PurchaseEnum.PaymentTerm.SPLIT.getCode().equals(form.getPaymentTerm())
                    ? form.getDepositAmount()
                    : BigDecimal.ZERO;
            rev.setDepositAmount(deposit);
            rev.setInvoiceRequired(Boolean.TRUE.equals(form.getInvoiceRequired()));
        }
        rev.setRemark(StringUtils.trimToNull(form.getRemark()));
        if (submitting) {
            rev.setSubmittedAt(OffsetDateTime.now());
        }
    }

    private BigDecimal sumLineAmounts(List<PurchaseOrderItem> items) {
        BigDecimal total = BigDecimal.ZERO;
        for (PurchaseOrderItem item : items) {
            total = total.add(item.getLineAmount());
        }
        return total;
    }

    private void assignPurchaseNumber(PurchaseOrder order, LambdaUpdateWrapper<PurchaseOrder> update) {
        LocalDate numberDate = LocalDate.now(ZoneId.of("Asia/Taipei"));
        super.baseMapper.lockDailySequence(numberDate);
        Integer max = super.baseMapper.selectMaxDailySequence(numberDate);
        int nextSeq = PurchaseOrderServiceImpl.nextDailySequence(max);
        String number = PurchaseOrderServiceImpl.formatPurchaseNumber(numberDate, nextSeq);
        order.setNumberDate(numberDate);
        order.setDailySequence(nextSeq);
        order.setPurchaseNumber(number);
        update.set(PurchaseOrder::getPurchaseNumber, number);
        update.set(PurchaseOrder::getNumberDate, numberDate);
        update.set(PurchaseOrder::getDailySequence, nextSeq);
    }

    /**
     * 当日流水从 1 递增，超过 9999 自然扩位。
     */
    static int nextDailySequence(Integer max) {
        Assert.isTrue(max != null && max >= Integer.MAX_VALUE, "purchase.order.number-exhausted", "今日采购单号已用完");
        return max == null ? 1 : max + 1;
    }

    /**
     * 格式化正式采购单号 PO-YYYYMMDD-0001。
     */
    static String formatPurchaseNumber(LocalDate date, int sequence) {
        return String.format(Locale.ROOT, "PO-%04d%02d%02d-%04d",
                date.getYear(), date.getMonthValue(), date.getDayOfMonth(), sequence);
    }

    private List<PurchaseOrderVO> buildOrderViews(List<PurchaseOrder> orders) {
        if (orders == null || orders.isEmpty()) {
            return List.of();
        }
        List<Long> orderIds = orders.stream().map(PurchaseOrder::getId).toList();
        List<PurchaseOrderRevision> allRevisions = support.findRevisionsByOrderIds(orderIds);
        Map<Long, List<PurchaseOrderRevision>> revisionsByOrder = new HashMap<>();
        Map<Long, PurchaseOrderRevision> approvedByOrder = new HashMap<>();
        Map<Long, PurchaseOrderRevision> openByOrder = new HashMap<>();
        Set<Long> reviewerIds = new HashSet<>();
        for (PurchaseOrderRevision revision : allRevisions) {
            revisionsByOrder.computeIfAbsent(revision.getPurchaseOrderId(), key -> new ArrayList<>())
                    .add(revision);
            if (revision.getReviewedBy() != null) {
                reviewerIds.add(revision.getReviewedBy());
            }
            if (PurchaseEnum.RevisionStatus.APPROVED.getCode().equals(revision.getStatus())) {
                approvedByOrder.put(revision.getPurchaseOrderId(), revision);
            } else if (PurchaseEnum.RevisionStatus.DRAFT.getCode().equals(revision.getStatus())
                    || PurchaseEnum.RevisionStatus.PENDING.getCode().equals(revision.getStatus())) {
                openByOrder.put(revision.getPurchaseOrderId(), revision);
            }
        }
        Map<Long, String> reviewerNames = support.userNames(reviewerIds);
        Set<Long> salesOrderIds = new HashSet<>();
        for (PurchaseOrder order : orders) {
            if (order.getOrderId() != null) {
                salesOrderIds.add(order.getOrderId());
            }
        }
        Map<Long, SalesOrder> salesOrderById = support.findSalesOrdersByIds(salesOrderIds);
        Map<Long, List<PaymentOrder>> paymentsByPurchase = support.findPaymentsByPurchaseOrderIds(orderIds);
        List<Long> paymentIds = paymentsByPurchase.values().stream()
                .flatMap(List::stream).map(PaymentOrder::getId).toList();
        Map<Long, PaymentNetStats> netStats = support.loadNetStats(paymentIds);
        List<Long> approvedRevisionIds = approvedByOrder.values().stream()
                .map(PurchaseOrderRevision::getId).toList();
        Map<Long, PurchaseOrderReceipt> receiptByRevision = support.findReceiptsByRevisionIds(approvedRevisionIds);
        Map<Long, PurchaseOrderInvoice> invoiceByRevision = support.findInvoicesByRevisionIds(approvedRevisionIds);
        Map<Long, SalesOrderCost> costByPurchase = support.findSalesOrderCostsByPurchaseOrderIds(orderIds);

        List<PurchaseOrderVO> views = new ArrayList<>();
        for (PurchaseOrder order : orders) {
            PurchaseOrderVO view = BeanConvertUtils.convert(order, PurchaseOrderVO.class);
            view.setCancelled(order.getCancelledAt() != null);
            SalesOrder salesOrder = order.getOrderId() == null ? null : salesOrderById.get(order.getOrderId());
            if (salesOrder != null) {
                view.setOrderNumber(salesOrder.getOrderNumber());
                view.setOrderStatus(salesOrder.getStatus());
            }
            List<PurchaseOrderRevision> orderRevisions = revisionsByOrder.getOrDefault(order.getId(), List.of());
            PurchaseOrderRevision approved = approvedByOrder.get(order.getId());
            PurchaseOrderRevision open = openByOrder.get(order.getId());
            PurchaseOrderRevision current = approved != null ? approved
                    : (open != null ? open : (orderRevisions.isEmpty() ? null : orderRevisions.get(0)));
            boolean pendingChange = approved != null && open != null
                    && (PurchaseEnum.RevisionStatus.PENDING.getCode().equals(open.getStatus())
                    || PurchaseEnum.RevisionStatus.DRAFT.getCode().equals(open.getStatus()));
            view.setHasPendingChange(pendingChange);
            if (current != null) {
                view.setCurrentRevision(this.toRevisionView(current, false, reviewerNames));
            }
            if (open != null) {
                view.setOpenRevision(this.toRevisionView(open, false, reviewerNames));
            }
            List<PaymentOrder> payments = paymentsByPurchase.getOrDefault(order.getId(), List.of());
            PurchaseFinancialSummary financials = support.calculatePurchaseFinancials(
                    order, approved, payments, netStats);
            view.setHasUnknownPayment(financials.getHasUnknownPayment());
            view.setWriteoffStatus(financials.getWriteoffStatus());
            PurchaseOrderReceipt receipt = approved == null ? null : receiptByRevision.get(approved.getId());
            String receiptStatus = receipt == null
                    ? PurchaseEnum.ReceiptStatus.PENDING.getCode() : receipt.getStatus();
            view.setReceiptStatus(receiptStatus);
            PurchaseOrderInvoice invoice = approved == null ? null : invoiceByRevision.get(approved.getId());
            String invoiceStatus = invoice == null
                    ? PurchaseEnum.InvoiceStatus.MISSING.getCode() : invoice.getStatus();
            view.setInvoiceStatus(invoiceStatus);
            SalesOrderCost cost = costByPurchase.get(order.getId());
            view.setConfirmedCostAmount(cost == null ? null : cost.getAmount());
            boolean costMatches = cost == null
                    ? (order.getOrderId() == null)
                    : (approved != null && cost.getAmount().compareTo(approved.getTotalAmount()) == 0);
            view.setCostMatchesApproved(costMatches);

            List<String> blockers = new ArrayList<>();
            if (order.getCancelledAt() == null) {
                if (approved == null) {
                    blockers.add(PurchaseEnum.OrderCompletionBlocker.UNAPPROVED_PURCHASE.getCode());
                }
                if (pendingChange) {
                    blockers.add(PurchaseEnum.OrderCompletionBlocker.PENDING_CHANGE.getCode());
                }
                boolean settled = approved != null
                        && financials.getPaidAmount().compareTo(approved.getTotalAmount()) >= 0;
                if (approved != null && !settled) {
                    blockers.add(PurchaseEnum.OrderCompletionBlocker.UNSETTLED_PAYABLE.getCode());
                }
                if (Boolean.TRUE.equals(financials.getHasUnknownPayment())) {
                    blockers.add(PurchaseEnum.OrderCompletionBlocker.UNKNOWN_PAYMENT.getCode());
                }
                if (!PurchaseEnum.ReceiptStatus.ACCEPTED.getCode().equals(receiptStatus)) {
                    blockers.add(PurchaseEnum.OrderCompletionBlocker.RECEIPT_NOT_ACCEPTED.getCode());
                }
                if (!PurchaseEnum.InvoiceStatus.MATCHED.getCode().equals(invoiceStatus)) {
                    blockers.add(PurchaseEnum.OrderCompletionBlocker.INVOICE_NOT_MATCHED.getCode());
                }
                if (order.getOrderId() != null) {
                    if (cost == null) {
                        blockers.add(PurchaseEnum.OrderCompletionBlocker.COST_MISSING.getCode());
                    } else if (approved != null
                            && cost.getAmount().compareTo(approved.getTotalAmount()) != 0) {
                        blockers.add(PurchaseEnum.OrderCompletionBlocker.COST_AMOUNT_MISMATCH.getCode());
                    }
                }
            }
            view.setCompletionBlockers(blockers);
            view.setClosed(order.getCancelledAt() == null && blockers.isEmpty());
            views.add(view);
        }
        return views;
    }

    private PurchaseOrderVO buildOrderView(PurchaseOrder order, boolean includeFullDetail) {
        PurchaseOrderVO view = BeanConvertUtils.convert(order, PurchaseOrderVO.class);
        view.setCancelled(order.getCancelledAt() != null);
        if (order.getOrderId() != null) {
            SalesOrder salesOrder = salesOrderMapper.selectById(order.getOrderId());
            if (salesOrder != null) {
                view.setOrderNumber(salesOrder.getOrderNumber());
                view.setOrderStatus(salesOrder.getStatus());
            }
        }

        LambdaQueryWrapper<PurchaseOrderRevision> revQuery = Wrappers.lambdaQuery();
        revQuery.eq(PurchaseOrderRevision::getPurchaseOrderId, order.getId());
        revQuery.orderByDesc(PurchaseOrderRevision::getGmtCreate, PurchaseOrderRevision::getId);
        List<PurchaseOrderRevision> allRevs = purchaseOrderRevisionMapper.selectList(revQuery);
        PurchaseOrderRevision approved = null;
        PurchaseOrderRevision open = null;
        for (PurchaseOrderRevision rev : allRevs) {
            if (PurchaseEnum.RevisionStatus.APPROVED.getCode().equals(rev.getStatus())) {
                approved = rev;
            } else if (PurchaseEnum.RevisionStatus.DRAFT.getCode().equals(rev.getStatus())
                    || PurchaseEnum.RevisionStatus.PENDING.getCode().equals(rev.getStatus())) {
                open = rev;
            }
        }
        PurchaseOrderRevision current = approved != null ? approved : (open != null ? open : (allRevs.isEmpty() ? null : allRevs.get(0)));
        boolean pendingChange = approved != null && open != null
                && (PurchaseEnum.RevisionStatus.PENDING.getCode().equals(open.getStatus())
                || PurchaseEnum.RevisionStatus.DRAFT.getCode().equals(open.getStatus()));
        view.setHasPendingChange(pendingChange);
        if (current != null) {
            view.setCurrentRevision(this.toRevisionView(current, includeFullDetail));
        }
        if (open != null) {
            view.setOpenRevision(this.toRevisionView(open, includeFullDetail));
        }
        if (includeFullDetail) {
            List<PurchaseOrderRevisionVO> revViews = new ArrayList<>();
            for (PurchaseOrderRevision rev : allRevs) {
                revViews.add(this.toRevisionView(rev, true));
            }
            view.setRevisions(revViews);
        }

        ReimbursementOrder rb = support.findActiveReimbursement(order.getId());
        List<PaymentOrder> payments = support.loadPaymentsByPurchaseOrder(order.getId());
        Map<Long, PaymentNetStats> netStats = support.loadNetStats(
                payments.stream().map(PaymentOrder::getId).toList());
        PurchaseFinancialSummary financials = support.calculatePurchaseFinancials(
                order, approved, payments, netStats);
        BigDecimal paidAmount = financials.getPaidAmount();
        BigDecimal empReimbursed = financials.getCompanyReimbursedAmount();
        boolean hasUnknown = Boolean.TRUE.equals(financials.getHasUnknownPayment());
        view.setHasUnknownPayment(hasUnknown);
        view.setWriteoffStatus(financials.getWriteoffStatus());

        PurchaseOrderReceipt receipt = approved == null ? null : support.findReceiptByRevision(approved.getId());
        String receiptStatus = receipt == null ? PurchaseEnum.ReceiptStatus.PENDING.getCode() : receipt.getStatus();
        view.setReceiptStatus(receiptStatus);

        PurchaseOrderInvoice invoice = approved == null ? null : support.findInvoiceByRevision(approved.getId());
        String invoiceStatus = invoice == null ? PurchaseEnum.InvoiceStatus.MISSING.getCode() : invoice.getStatus();
        view.setInvoiceStatus(invoiceStatus);

        LambdaQueryWrapper<SalesOrderCost> costQuery = Wrappers.lambdaQuery();
        costQuery.eq(SalesOrderCost::getPurchaseOrderId, order.getId());
        SalesOrderCost cost = salesOrderCostMapper.selectOne(costQuery);
        view.setConfirmedCostAmount(cost == null ? null : cost.getAmount());
        boolean costMatches = cost == null
                ? (order.getOrderId() == null)
                : (approved != null && cost.getAmount().compareTo(approved.getTotalAmount()) == 0);
        view.setCostMatchesApproved(costMatches);

        List<String> blockers = new ArrayList<>();
        if (order.getCancelledAt() == null) {
            if (approved == null) {
                blockers.add(PurchaseEnum.OrderCompletionBlocker.UNAPPROVED_PURCHASE.getCode());
            }
            if (pendingChange) {
                blockers.add(PurchaseEnum.OrderCompletionBlocker.PENDING_CHANGE.getCode());
            }
            boolean settled = approved != null && paidAmount.compareTo(approved.getTotalAmount()) >= 0;
            if (approved != null && !settled) {
                blockers.add(PurchaseEnum.OrderCompletionBlocker.UNSETTLED_PAYABLE.getCode());
            }
            if (hasUnknown) {
                blockers.add(PurchaseEnum.OrderCompletionBlocker.UNKNOWN_PAYMENT.getCode());
            }
            if (!PurchaseEnum.ReceiptStatus.ACCEPTED.getCode().equals(receiptStatus)) {
                blockers.add(PurchaseEnum.OrderCompletionBlocker.RECEIPT_NOT_ACCEPTED.getCode());
            }
            if (!PurchaseEnum.InvoiceStatus.MATCHED.getCode().equals(invoiceStatus)) {
                blockers.add(PurchaseEnum.OrderCompletionBlocker.INVOICE_NOT_MATCHED.getCode());
            }
            if (order.getOrderId() != null) {
                if (cost == null) {
                    blockers.add(PurchaseEnum.OrderCompletionBlocker.COST_MISSING.getCode());
                } else if (approved != null && cost.getAmount().compareTo(approved.getTotalAmount()) != 0) {
                    blockers.add(PurchaseEnum.OrderCompletionBlocker.COST_AMOUNT_MISMATCH.getCode());
                }
            }
        }
        view.setCompletionBlockers(blockers);
        view.setClosed(order.getCancelledAt() == null && blockers.isEmpty());

        if (includeFullDetail) {
            if (approved != null) {
                PurchasePayableVO apView = new PurchasePayableVO();
                apView.setId(order.getId());
                apView.setPurchaseOrderId(order.getId());
                apView.setRevisionId(approved.getId());
                apView.setPayableNumber("AP-" + order.getPurchaseNumber());
                String payableStatus = order.getCancelledAt() != null
                        ? PurchaseEnum.PayableStatus.VOIDED.getCode()
                        : PurchaseEnum.PayableStatus.ACTIVE.getCode();
                apView.setStatus(payableStatus);
                apView.setPurchaseNumber(order.getPurchaseNumber());
                apView.setExternalNumber(order.getExternalNumber());
                apView.setOrderId(order.getOrderId());
                apView.setOrderNumber(view.getOrderNumber());
                apView.setSupplierId(approved.getSupplierId());
                apView.setSupplierName(approved.getSupplierName());
                apView.setTotalAmount(financials.getTotalAmount());
                apView.setAdvanceAmount(financials.getAdvanceAmount());
                apView.setDirectAmount(financials.getDirectAmount());
                apView.setPaymentTerm(approved.getPaymentTerm());
                apView.setDepositAmount(approved.getDepositAmount());
                apView.setInvoiceRequired(approved.getInvoiceRequired());
                apView.setPlannedWriteoffAmount(financials.getPlannedWriteoffAmount());
                apView.setPaidAmount(paidAmount);
                apView.setUnpaidAmount(financials.getUnpaidAmount());
                apView.setCompanyReimbursedAmount(empReimbursed);
                apView.setCompanyDirectPaidAmount(financials.getCompanyDirectPaidAmount());
                apView.setSupplierCumulativeReceived(financials.getSupplierCumulativeReceived());
                apView.setWriteoffStatus(view.getWriteoffStatus());
                apView.setReceiptStatus(receiptStatus);
                apView.setInvoiceStatus(invoiceStatus);
                apView.setHasPendingChange(pendingChange);
                apView.setHasUnknownPayment(hasUnknown);
                view.setPayable(apView);
            }
            if (rb != null && approved != null) {
                ReimbursementOrderVO rbView = BeanConvertUtils.convert(rb, ReimbursementOrderVO.class);
                rbView.setPurchaseOrderId(order.getId());
                rbView.setPurchaseNumber(order.getPurchaseNumber());
                rbView.setOrderId(order.getOrderId());
                rbView.setOrderNumber(view.getOrderNumber());
                PurchaseOrderRevision rbRevision = purchaseOrderRevisionMapper.selectById(rb.getSourceRevisionId());
                rbView.setAdvancedAt(rbRevision != null ? rbRevision.getAdvancedAt() : approved.getAdvancedAt());
                BigDecimal rbPaid = empReimbursed;
                rbView.setPaidAmount(rbPaid);
                BigDecimal rbUnpaid = rb.getAmount().subtract(rbPaid);
                rbView.setUnpaidAmount(rbUnpaid.signum() < 0 ? BigDecimal.ZERO : rbUnpaid);
                rbView.setHasPendingChange(pendingChange);
                rbView.setAdvanceAttachments(attachmentService.listViews(PurchaseEnum.AttachmentTarget.ADVANCE,
                        rb.getSourceRevisionId()));
                rbView.setSupplementAttachments(attachmentService.listViews(PurchaseEnum.AttachmentTarget.REIMBURSEMENT, rb.getId()));
                view.setReimbursement(rbView);
            }
            List<PaymentOrderVO> payViews = new ArrayList<>();
            for (PaymentOrder payment : payments) {
                PaymentNetStats stat = netStats.get(payment.getId());
                BigDecimal net = stat == null || stat.getNetPaidAmount() == null ? BigDecimal.ZERO : stat.getNetPaidAmount();
                boolean payUnknown = stat != null && stat.getUnknownCount() != null && stat.getUnknownCount() > 0;
                ReimbursementOrder paymentRb = rb;
                if (PaymentEnum.SourceType.REIMBURSEMENT.getCode().equals(payment.getSourceType())
                        && (paymentRb == null || !Objects.equals(paymentRb.getId(), payment.getSourceId()))) {
                    paymentRb = payment.getSourceId() == null
                            ? null : reimbursementOrderMapper.selectById(payment.getSourceId());
                }
                PaymentOrderVO pv = support.buildPaymentView(payment, order, approved, paymentRb, receipt, invoice,
                        net, payUnknown, pendingChange);
                payViews.add(pv);
            }
            view.setPayments(payViews);
            if (receipt != null) {
                view.setReceipt(this.toReceiptView(order.getId(), receipt));
            }
            if (invoice != null) {
                view.setInvoice(this.toInvoiceView(order.getId(), invoice));
            }
        }
        return view;
    }

    private PurchaseOrderRevisionVO toRevisionView(PurchaseOrderRevision rev, boolean includeItems) {
        return this.toRevisionView(rev, includeItems, null);
    }

    private PurchaseOrderRevisionVO toRevisionView(PurchaseOrderRevision rev, boolean includeItems,
            Map<Long, String> reviewerNames) {
        PurchaseOrderRevisionVO view = BeanConvertUtils.convert(rev, PurchaseOrderRevisionVO.class);
        BigDecimal direct = rev.getTotalAmount().subtract(rev.getAdvanceAmount());
        view.setDirectAmount(direct);
        if (PurchaseEnum.PaymentTerm.SPLIT.getCode().equals(rev.getPaymentTerm())) {
            view.setBalanceAmount(direct.subtract(rev.getDepositAmount()));
        } else {
            view.setBalanceAmount(BigDecimal.ZERO);
        }
        String reviewerName;
        if (reviewerNames == null) {
            reviewerName = support.userName(rev.getReviewedBy());
        } else {
            reviewerName = rev.getReviewedBy() == null ? null : reviewerNames.get(rev.getReviewedBy());
        }
        view.setReviewerName(reviewerName);
        if (includeItems) {
            List<PurchaseOrderItem> items = support.findRevisionItems(rev.getId());
            view.setItems(BeanConvertUtils.mapList(items, PurchaseOrderItemVO.class));
            view.setAdvanceAttachmentIds(attachmentService.listAttachmentIds(PurchaseEnum.AttachmentTarget.ADVANCE, rev.getId()));
            view.setAdvanceAttachments(attachmentService.listViews(PurchaseEnum.AttachmentTarget.ADVANCE, rev.getId()));
        }
        support.maskRevisionBankIfNeeded(view);
        return view;
    }

    private PurchaseOrderReceiptVO toReceiptView(Long purchaseOrderId, PurchaseOrderReceipt receipt) {
        PurchaseOrderReceiptVO view = BeanConvertUtils.convert(receipt, PurchaseOrderReceiptVO.class);
        view.setPurchaseOrderId(purchaseOrderId);
        view.setCreatorName(support.userName(receipt.getCreateUser()));
        LambdaQueryWrapper<PurchaseOrderReceiptItem> query = Wrappers.lambdaQuery();
        query.eq(PurchaseOrderReceiptItem::getReceiptId, receipt.getId());
        query.orderByAsc(PurchaseOrderReceiptItem::getId);
        List<PurchaseOrderReceiptItem> lines = purchaseOrderReceiptItemMapper.selectList(query);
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

    private PurchaseOrderInvoiceVO toInvoiceView(Long purchaseOrderId, PurchaseOrderInvoice invoice) {
        PurchaseOrderInvoiceVO view = BeanConvertUtils.convert(invoice, PurchaseOrderInvoiceVO.class);
        view.setPurchaseOrderId(purchaseOrderId);
        view.setCreatorName(support.userName(invoice.getCreateUser()));
        view.setCheckerName(support.userName(invoice.getCheckedBy()));
        LambdaQueryWrapper<PurchaseOrderInvoiceItem> query = Wrappers.lambdaQuery();
        query.eq(PurchaseOrderInvoiceItem::getInvoiceId, invoice.getId());
        query.orderByAsc(PurchaseOrderInvoiceItem::getId);
        List<PurchaseOrderInvoiceItem> lines = purchaseOrderInvoiceItemMapper.selectList(query);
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

    private PurchaseChangeSnapshot snapshotOrder(PurchaseOrder order) {
        PurchaseChangeSnapshot snapshot = new PurchaseChangeSnapshot();
        snapshot.setId(order.getId());
        snapshot.setVersion(order.getVersion());
        snapshot.setDocumentNumber(order.getPurchaseNumber());
        snapshot.setExternalNumber(order.getExternalNumber());
        snapshot.setOrderId(order.getOrderId());
        snapshot.setStatus(order.getCancelledAt() != null ? "CANCELLED" : "ACTIVE");
        snapshot.setReason(order.getCancelReason());
        return snapshot;
    }

    private PurchaseChangeSnapshot snapshotReimbursement(ReimbursementOrder rb) {
        PurchaseChangeSnapshot snapshot = new PurchaseChangeSnapshot();
        snapshot.setId(rb.getId());
        snapshot.setVersion(rb.getVersion());
        snapshot.setDocumentNumber(rb.getReimbursementNumber());
        snapshot.setRevisionId(rb.getSourceRevisionId());
        snapshot.setStatus(rb.getStatus());
        snapshot.setReason(rb.getRejectReason());
        return snapshot;
    }

    private String hashPurchaseForm(String action, PurchaseOrderVO form) {
        List<Object> itemsDigest = new ArrayList<>();
        if (form.getItems() != null) {
            for (PurchaseOrderItemVO item : form.getItems()) {
                itemsDigest.add(Arrays.asList(
                        item.getOrderItemId(), item.getProductName(), item.getSpecification(),
                        item.getUnitName(), PurchaseSubmissionHash.amount(item.getQuantity()),
                        PurchaseSubmissionHash.amount(item.getUnitPrice()), item.getRemark()
                ));
            }
        }
        return PurchaseSubmissionHash.hash(Arrays.asList(
                action, form.getId(), form.getVersion(), form.getRevisionId(), form.getApprovedRevisionId(),
                form.getOrderId(), StringUtils.trimToNull(form.getExternalNumber()),
                form.getBusinessDate() == null ? null : form.getBusinessDate().toString(),
                form.getSupplierId(), PurchaseSubmissionHash.amount(form.getAdvanceAmount()),
                form.getEmployeeId(), PurchaseSubmissionHash.instant(form.getAdvancedAt()),
                form.getPaymentTerm(), PurchaseSubmissionHash.amount(form.getDepositAmount()),
                Boolean.TRUE.equals(form.getInvoiceRequired()), StringUtils.trimToNull(form.getRemark()),
                StringUtils.trimToNull(form.getChangeReason()), form.getAdvanceAttachmentIds(), itemsDigest
        ));
    }
}
