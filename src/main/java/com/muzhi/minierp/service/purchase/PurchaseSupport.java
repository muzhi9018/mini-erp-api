package com.muzhi.minierp.service.purchase;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.muzhi.minierp.entity.finance.SalesOrderCost;
import com.muzhi.minierp.entity.finance.PaymentOrder;
import com.muzhi.minierp.entity.finance.ReimbursementOrder;
import com.muzhi.minierp.entity.purchase.PurchaseOrderInvoice;
import com.muzhi.minierp.entity.purchase.PurchaseOrderItem;
import com.muzhi.minierp.entity.purchase.PurchaseOrder;
import com.muzhi.minierp.entity.purchase.PurchaseOrderReceipt;
import com.muzhi.minierp.entity.purchase.PurchaseOrderRevision;
import com.muzhi.minierp.entity.purchase.Supplier;
import com.muzhi.minierp.entity.sales.SalesOrder;
import com.muzhi.minierp.entity.sales.SalesOrderProblem;
import com.muzhi.minierp.entity.sales.SalesOrderProblemRevision;
import com.muzhi.minierp.entity.system.SysUser;
import com.muzhi.minierp.entity.team.Agent;
import com.muzhi.minierp.entity.team.Salesperson;
import com.muzhi.minierp.enums.DefaultRoleEnum;
import com.muzhi.minierp.enums.HttpStatus;
import com.muzhi.minierp.enums.PaymentEnum;
import com.muzhi.minierp.enums.ProblemEnum;
import com.muzhi.minierp.enums.PurchaseEnum;
import com.muzhi.minierp.enums.PersonnelEnum;
import com.muzhi.minierp.enums.ReimbursementEnum;
import com.muzhi.minierp.enums.TeamEnum;
import com.muzhi.minierp.mapper.finance.SalesOrderCostMapper;
import com.muzhi.minierp.mapper.finance.PaymentOrderMapper;
import com.muzhi.minierp.mapper.finance.ReimbursementOrderMapper;
import com.muzhi.minierp.mapper.purchase.PurchaseOrderInvoiceMapper;
import com.muzhi.minierp.mapper.purchase.PurchaseOrderItemMapper;
import com.muzhi.minierp.mapper.purchase.PurchaseOrderMapper;
import com.muzhi.minierp.mapper.purchase.PurchaseOrderReceiptMapper;
import com.muzhi.minierp.mapper.purchase.PurchaseOrderRevisionMapper;
import com.muzhi.minierp.mapper.purchase.SupplierMapper;
import com.muzhi.minierp.mapper.sales.SalesOrderMapper;
import com.muzhi.minierp.mapper.sales.SalesOrderProblemMapper;
import com.muzhi.minierp.mapper.sales.SalesOrderProblemRevisionMapper;
import com.muzhi.minierp.mapper.system.SysUserMapper;
import com.muzhi.minierp.mapper.team.AgentMapper;
import com.muzhi.minierp.mapper.team.SalespersonMapper;
import com.muzhi.minierp.model.UserPrincipal;
import com.muzhi.minierp.model.finance.PaymentNetStats;
import com.muzhi.minierp.model.finance.PersonnelPayoutSource;
import com.muzhi.minierp.service.finance.PersonnelPayoutSupport;
import com.muzhi.minierp.model.purchase.PurchaseChangeItemSnapshot;
import com.muzhi.minierp.model.purchase.PurchaseChangeSnapshot;
import com.muzhi.minierp.model.purchase.PurchaseFinancialSummary;
import com.muzhi.minierp.model.purchase.PurchaseLockContext;
import com.muzhi.minierp.security.SecurityUtils;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.finance.PaymentOrderVO;
import com.muzhi.minierp.vo.purchase.OrderPurchaseBlockerVO;
import com.muzhi.minierp.vo.purchase.OrderPurchaseItemSummaryVO;
import com.muzhi.minierp.vo.purchase.OrderPurchaseSummaryVO;
import com.muzhi.minierp.vo.purchase.PurchaseOrderRevisionVO;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * <p>
 * F2 采购至付款共用能力：统一锁顺序、角色与对象权限、银行敏感信息裁剪、
 * 资金实付净额聚合、按阶段自动生成供应商付款单及订单侧完结门槛评估。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Component
@RequiredArgsConstructor
public class PurchaseSupport {

    public static final String SUPPLIER_QUERY_AUTHORITY = "purchase-manager:supplier:query";

    public static final String PAYABLE_QUERY_AUTHORITY = "finance-manager:payment-order:payable-query";

    public static final String PAYMENT_QUERY_AUTHORITY = "finance-manager:payment-order:query";

    public static final String ORDER_QUERY_ALL_AUTHORITY = "sales-manager:sales-order:query-all";

    private final SalesOrderMapper salesOrderMapper;

    private final PurchaseOrderMapper purchaseOrderMapper;

    private final PurchaseOrderRevisionMapper purchaseOrderRevisionMapper;

    private final PurchaseOrderItemMapper purchaseOrderItemMapper;

    private final ReimbursementOrderMapper reimbursementOrderMapper;

    private final PaymentOrderMapper paymentOrderMapper;

    private final PurchaseOrderReceiptMapper purchaseOrderReceiptMapper;

    private final PurchaseOrderInvoiceMapper purchaseOrderInvoiceMapper;

    private final SupplierMapper supplierMapper;

    private final SalesOrderCostMapper salesOrderCostMapper;

    private final SysUserMapper sysUserMapper;

    private final SalespersonMapper salespersonMapper;

    private final AgentMapper agentMapper;

    private final IPurchaseChangeService purchaseChangeService;

    private final PersonnelPayoutSupport personnelPayoutSupport;

    private final SalesOrderProblemMapper salesOrderProblemMapper;

    private final SalesOrderProblemRevisionMapper salesOrderProblemRevisionMapper;

    /**
     * 获取当前登录用户，未登录抛出拒绝访问。
     */
    public UserPrincipal requireUser() {
        UserPrincipal user = SecurityUtils.getCurrentUser();
        if (user == null || user.getId() == null) {
            throw new AccessDeniedException(HttpStatus.UNAUTHORIZED.getI18nCode());
        }
        return user;
    }

    /**
     * 当前身份是否拥有查看供应商收款账户明细的授权。
     */
    public boolean canReadSupplierBankDetails() {
        return SecurityUtils.isFinanceRole()
                || SecurityUtils.hasAuthority(SUPPLIER_QUERY_AUTHORITY)
                || SecurityUtils.hasAuthority(PAYABLE_QUERY_AUTHORITY)
                || SecurityUtils.hasAuthority(PAYMENT_QUERY_AUTHORITY);
    }

    /**
     * 当前身份是否拥有查看指定员工个人收款账户明细的授权（仅财务/管理员或员工本人）。
     */
    public boolean canReadEmployeeBankDetails(Long employeeId) {
        if (SecurityUtils.isFinanceRole()) {
            return true;
        }
        UserPrincipal user = SecurityUtils.getCurrentUser();
        return user != null && employeeId != null && Objects.equals(user.getId(), employeeId);
    }

    /**
     * 当前身份是否可查看全部销售订单（与 SalesOrderServiceImpl 保持一致）。
     */
    public boolean canReadAllOrders() {
        return SecurityUtils.isFinanceRole() && SecurityUtils.hasAuthority(ORDER_QUERY_ALL_AUTHORITY);
    }

    /**
     * 读取当前启用销售员档案 ID；无有效销售员身份返回空。
     */
    public Long currentEnabledSalespersonId() {
        UserPrincipal user = this.requireUser();
        if (user.getSalespersonIdentity() == null) {
            return null;
        }
        Salesperson profile = salespersonMapper.selectById(user.getSalespersonIdentity().getId());
        if (profile == null || !user.getId().equals(profile.getUserId())
                || !TeamEnum.Status.ENABLED.getCode().equals(profile.getStatus())) {
            return null;
        }
        return profile.getId();
    }

    /**
     * 读取当前启用代理档案 ID；无有效代理身份返回空。
     */
    public Long currentEnabledAgentId() {
        UserPrincipal user = this.requireUser();
        if (user.getAgentIdentity() == null) {
            return null;
        }
        Agent profile = agentMapper.selectById(user.getAgentIdentity().getId());
        if (profile == null || !user.getId().equals(profile.getUserId())
                || !TeamEnum.Status.ENABLED.getCode().equals(profile.getStatus())) {
            return null;
        }
        return profile.getId();
    }

    /**
     * 校验当前身份能否查看指定采购单：财务/管理员看全部，采购人看本人，销售看本人订单关联采购。
     */
    public boolean isPurchaseReadable(PurchaseOrder order) {
        if (order == null) {
            return false;
        }
        if (SecurityUtils.isFinanceRole()) {
            return true;
        }
        UserPrincipal user = this.requireUser();
        if (user.getId().equals(order.getCreateUser())) {
            return true;
        }
        if (SecurityUtils.currentRole() == DefaultRoleEnum.SALES && order.getOrderId() != null) {
            Long salespersonId = this.currentEnabledSalespersonId();
            if (salespersonId != null) {
                SalesOrder salesOrder = salesOrderMapper.selectById(order.getOrderId());
                return salesOrder != null && salespersonId.equals(salesOrder.getSalespersonId());
            }
        }
        return false;
    }

    /**
     * 要求采购单存在且在当前身份可见范围内，越权统一返回不存在避免泄露。
     */
    public PurchaseOrder requireReadablePurchase(Long purchaseOrderId) {
        PurchaseOrder order = purchaseOrderMapper.selectById(purchaseOrderId);
        Assert.isNull(order, "purchase.order.not-found", "采购单不存在或已删除");
        boolean readable = this.isPurchaseReadable(order);
        Assert.isTrue(!readable, "purchase.order.not-found", "采购单不存在或已删除");
        return order;
    }

    /**
     * 校验维护权限：仅本单采购人、财务或管理员可维护；仅有关联查看权的销售返回 403。
     */
    public void requireMaintainable(PurchaseOrder order) {
        boolean readable = this.isPurchaseReadable(order);
        Assert.isTrue(!readable, "purchase.order.not-found", "采购单不存在或已删除");
        if (SecurityUtils.isFinanceRole()) {
            return;
        }
        UserPrincipal user = this.requireUser();
        if (!user.getId().equals(order.getCreateUser())) {
            throw new AccessDeniedException(HttpStatus.FORBIDDEN.getI18nCode());
        }
    }

    /**
     * 按权限裁剪审批版本中的供应商敏感收款资料。
     */
    public void maskRevisionBankIfNeeded(PurchaseOrderRevisionVO view) {
        if (view == null || this.canReadSupplierBankDetails()) {
            return;
        }
        view.setAccountName(null);
        view.setBankName(null);
        view.setAccountNo(null);
    }

    /**
     * 按收款对象类型裁剪付款单中的敏感收款资料：员工个人账户仅财务/管理员或本人可见，供应商账户按供应商/应付/付款授权可见。
     */
    public void maskPaymentBankIfNeeded(PaymentOrderVO view) {
        if (view == null) {
            return;
        }
        boolean employeeStage = PaymentEnum.SourceType.REIMBURSEMENT.getCode().equals(view.getSourceType());
        boolean compensationStage = PaymentEnum.SourceType.COMPENSATION.getCode().equals(view.getSourceType());
        boolean allowed;
        if (employeeStage) {
            allowed = this.canReadEmployeeBankDetails(view.getPayeeId());
        } else if (compensationStage) {
            allowed = SecurityUtils.isFinanceRole()
                    || SecurityUtils.hasAuthority(PAYMENT_QUERY_AUTHORITY)
                    || SecurityUtils.hasAuthority("finance-manager:payment-order:execute");
        } else {
            allowed = this.canReadSupplierBankDetails();
        }
        if (!allowed) {
            view.setAccountName(null);
            view.setBankName(null);
            view.setAccountNo(null);
        }
    }

    /**
     * 按统一全局顺序加锁：sales_order -> purchase_order -> reimbursement_order -> payment_order(ID 升序)。
     */
    public PurchaseLockContext lockPurchaseChain(Long purchaseOrderId) {
        return this.lockPurchaseChain(purchaseOrderId, null);
    }

    /**
     * 按统一全局顺序加锁并在换绑销售订单时按 ID 升序同时锁定新旧销售订单，防止与订单完结形成并发窗口或死锁。
     */
    public PurchaseLockContext lockPurchaseChain(Long purchaseOrderId, Long targetOrderId) {
        PurchaseOrder snapshot = purchaseOrderMapper.selectById(purchaseOrderId);
        Assert.isNull(snapshot, "purchase.order.not-found", "采购单不存在或已删除");
        Set<Long> salesOrderIds = new TreeSet<>();
        if (snapshot.getOrderId() != null) {
            salesOrderIds.add(snapshot.getOrderId());
        }
        if (targetOrderId != null) {
            salesOrderIds.add(targetOrderId);
        }
        Map<Long, SalesOrder> lockedSalesOrders = new HashMap<>();
        for (Long salesOrderId : salesOrderIds) {
            SalesOrder locked = salesOrderMapper.selectForUpdate(salesOrderId);
            if (locked != null) {
                lockedSalesOrders.put(salesOrderId, locked);
            }
        }
        PurchaseOrder lockedOrder = purchaseOrderMapper.selectForUpdate(purchaseOrderId);
        Assert.isNull(lockedOrder, "purchase.order.not-found", "采购单不存在或已删除");
        SalesOrder salesOrder = null;
        if (lockedOrder.getOrderId() != null) {
            salesOrder = lockedSalesOrders.get(lockedOrder.getOrderId());
            if (salesOrder == null) {
                salesOrder = salesOrderMapper.selectForUpdate(lockedOrder.getOrderId());
            }
        }

        PurchaseOrderRevision approved = this.findApprovedRevision(purchaseOrderId);
        PurchaseOrderRevision open = this.findOpenRevision(purchaseOrderId);
        ReimbursementOrder reimbursement = reimbursementOrderMapper.selectActiveByPurchaseOrderForUpdate(purchaseOrderId);
        List<PaymentOrder> payments = paymentOrderMapper.selectByPurchaseOrderForUpdate(purchaseOrderId);
        Map<Long, PaymentNetStats> netStats = this.loadNetStats(
                payments.stream().map(PaymentOrder::getId).toList());

        PurchaseLockContext context = new PurchaseLockContext();
        context.setSalesOrder(salesOrder);
        context.setPurchaseOrder(lockedOrder);
        context.setApprovedRevision(approved);
        context.setOpenRevision(open);
        context.setReimbursement(reimbursement);
        context.setPayments(payments);
        context.setNetStats(netStats);
        return context;
    }

    /**
     * 读取指定采购单当前批准版本。
     */
    public PurchaseOrderRevision findApprovedRevision(Long purchaseOrderId) {
        LambdaQueryWrapper<PurchaseOrderRevision> query = Wrappers.lambdaQuery();
        query.eq(PurchaseOrderRevision::getPurchaseOrderId, purchaseOrderId);
        query.eq(PurchaseOrderRevision::getStatus, PurchaseEnum.RevisionStatus.APPROVED.getCode());
        return purchaseOrderRevisionMapper.selectOne(query);
    }

    /**
     * 读取指定采购单当前未关闭版本（DRAFT 或 PENDING）。
     */
    public PurchaseOrderRevision findOpenRevision(Long purchaseOrderId) {
        LambdaQueryWrapper<PurchaseOrderRevision> query = Wrappers.lambdaQuery();
        query.eq(PurchaseOrderRevision::getPurchaseOrderId, purchaseOrderId);
        query.in(PurchaseOrderRevision::getStatus,
                PurchaseEnum.RevisionStatus.DRAFT.getCode(),
                PurchaseEnum.RevisionStatus.PENDING.getCode());
        return purchaseOrderRevisionMapper.selectOne(query);
    }

    /**
     * 读取指定审批版本的全部采购明细（按展示顺序）。
     */
    public List<PurchaseOrderItem> findRevisionItems(Long revisionId) {
        if (revisionId == null) {
            return List.of();
        }
        LambdaQueryWrapper<PurchaseOrderItem> query = Wrappers.lambdaQuery();
        query.eq(PurchaseOrderItem::getRevisionId, revisionId);
        query.orderByAsc(PurchaseOrderItem::getSortOrder, PurchaseOrderItem::getId);
        return purchaseOrderItemMapper.selectList(query);
    }

    /**
     * 读取指定审批版本的收货验收记录。
     */
    public PurchaseOrderReceipt findReceiptByRevision(Long revisionId) {
        if (revisionId == null) {
            return null;
        }
        LambdaQueryWrapper<PurchaseOrderReceipt> query = Wrappers.lambdaQuery();
        query.eq(PurchaseOrderReceipt::getRevisionId, revisionId);
        return purchaseOrderReceiptMapper.selectOne(query);
    }

    /**
     * 读取指定审批版本的票据记录。
     */
    public PurchaseOrderInvoice findInvoiceByRevision(Long revisionId) {
        if (revisionId == null) {
            return null;
        }
        LambdaQueryWrapper<PurchaseOrderInvoice> query = Wrappers.lambdaQuery();
        query.eq(PurchaseOrderInvoice::getRevisionId, revisionId);
        return purchaseOrderInvoiceMapper.selectOne(query);
    }

    /**
     * 批量加载付款单的资金实付净额、待核对笔数和历史已入账笔数。
     */
    public Map<Long, PaymentNetStats> loadNetStats(Collection<Long> paymentIds) {
        if (paymentIds == null || paymentIds.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = paymentIds.stream().filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        List<PaymentNetStats> rows = paymentOrderMapper.selectNetStats(ids);
        Map<Long, PaymentNetStats> map = new HashMap<>();
        for (PaymentNetStats row : rows) {
            map.put(row.getPaymentId(), row);
        }
        return map;
    }

    /**
     * 批量读取指定采购单的当前批准版本。
     */
    public Map<Long, PurchaseOrderRevision> findApprovedRevisions(Collection<Long> purchaseOrderIds) {
        if (purchaseOrderIds == null || purchaseOrderIds.isEmpty()) {
            return Map.of();
        }
        LambdaQueryWrapper<PurchaseOrderRevision> query = Wrappers.lambdaQuery();
        query.in(PurchaseOrderRevision::getPurchaseOrderId, purchaseOrderIds);
        query.eq(PurchaseOrderRevision::getStatus, PurchaseEnum.RevisionStatus.APPROVED.getCode());
        List<PurchaseOrderRevision> revisions = purchaseOrderRevisionMapper.selectList(query);
        Map<Long, PurchaseOrderRevision> map = new HashMap<>();
        for (PurchaseOrderRevision revision : revisions) {
            map.put(revision.getPurchaseOrderId(), revision);
        }
        return map;
    }

    /**
     * 批量读取指定采购单当前草稿或待审批版本。
     */
    public Map<Long, PurchaseOrderRevision> findOpenRevisions(Collection<Long> purchaseOrderIds) {
        if (purchaseOrderIds == null || purchaseOrderIds.isEmpty()) {
            return Map.of();
        }
        LambdaQueryWrapper<PurchaseOrderRevision> query = Wrappers.lambdaQuery();
        query.in(PurchaseOrderRevision::getPurchaseOrderId, purchaseOrderIds);
        query.in(PurchaseOrderRevision::getStatus,
                PurchaseEnum.RevisionStatus.DRAFT.getCode(),
                PurchaseEnum.RevisionStatus.PENDING.getCode());
        List<PurchaseOrderRevision> revisions = purchaseOrderRevisionMapper.selectList(query);
        Map<Long, PurchaseOrderRevision> map = new HashMap<>();
        for (PurchaseOrderRevision revision : revisions) {
            map.put(revision.getPurchaseOrderId(), revision);
        }
        return map;
    }

    /**
     * 批量读取指定采购单的全部版本，按创建时间倒序返回。
     */
    public List<PurchaseOrderRevision> findRevisionsByOrderIds(Collection<Long> purchaseOrderIds) {
        if (purchaseOrderIds == null || purchaseOrderIds.isEmpty()) {
            return List.of();
        }
        LambdaQueryWrapper<PurchaseOrderRevision> query = Wrappers.lambdaQuery();
        query.in(PurchaseOrderRevision::getPurchaseOrderId, purchaseOrderIds);
        query.orderByDesc(PurchaseOrderRevision::getGmtCreate, PurchaseOrderRevision::getId);
        return purchaseOrderRevisionMapper.selectList(query);
    }

    /**
     * 批量读取指定 ID 的采购审批版本。
     */
    public Map<Long, PurchaseOrderRevision> findRevisionsByIds(Collection<Long> revisionIds) {
        if (revisionIds == null || revisionIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, PurchaseOrderRevision> map = new HashMap<>();
        for (PurchaseOrderRevision revision : purchaseOrderRevisionMapper.selectByIds(revisionIds)) {
            map.put(revision.getId(), revision);
        }
        return map;
    }

    /**
     * 批量读取指定 ID 的采购单。
     */
    public Map<Long, PurchaseOrder> findPurchaseOrdersByIds(Collection<Long> purchaseOrderIds) {
        if (purchaseOrderIds == null || purchaseOrderIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, PurchaseOrder> map = new HashMap<>();
        for (PurchaseOrder order : purchaseOrderMapper.selectByIds(purchaseOrderIds)) {
            map.put(order.getId(), order);
        }
        return map;
    }

    /**
     * 批量读取指定审批版本的收货验收记录。
     */
    public Map<Long, PurchaseOrderReceipt> findReceiptsByRevisionIds(Collection<Long> revisionIds) {
        if (revisionIds == null || revisionIds.isEmpty()) {
            return Map.of();
        }
        LambdaQueryWrapper<PurchaseOrderReceipt> query = Wrappers.lambdaQuery();
        query.in(PurchaseOrderReceipt::getRevisionId, revisionIds);
        List<PurchaseOrderReceipt> receipts = purchaseOrderReceiptMapper.selectList(query);
        Map<Long, PurchaseOrderReceipt> map = new HashMap<>();
        for (PurchaseOrderReceipt receipt : receipts) {
            map.put(receipt.getRevisionId(), receipt);
        }
        return map;
    }

    /**
     * 批量读取指定审批版本的票据记录。
     */
    public Map<Long, PurchaseOrderInvoice> findInvoicesByRevisionIds(Collection<Long> revisionIds) {
        if (revisionIds == null || revisionIds.isEmpty()) {
            return Map.of();
        }
        LambdaQueryWrapper<PurchaseOrderInvoice> query = Wrappers.lambdaQuery();
        query.in(PurchaseOrderInvoice::getRevisionId, revisionIds);
        List<PurchaseOrderInvoice> invoices = purchaseOrderInvoiceMapper.selectList(query);
        Map<Long, PurchaseOrderInvoice> map = new HashMap<>();
        for (PurchaseOrderInvoice invoice : invoices) {
            map.put(invoice.getRevisionId(), invoice);
        }
        return map;
    }

    /**
     * 批量读取指定采购单当前未作废的报销单。
     */
    public Map<Long, ReimbursementOrder> findActiveReimbursementsByPurchaseOrderIds(Collection<Long> purchaseOrderIds) {
        if (purchaseOrderIds == null || purchaseOrderIds.isEmpty()) {
            return Map.of();
        }
        LambdaQueryWrapper<ReimbursementOrder> query = Wrappers.lambdaQuery();
        query.eq(ReimbursementOrder::getSourceType, ReimbursementEnum.SourceType.PURCHASE.getCode());
        query.in(ReimbursementOrder::getSourceId, purchaseOrderIds);
        query.ne(ReimbursementOrder::getStatus, ReimbursementEnum.Status.VOIDED.getCode());
        List<ReimbursementOrder> reimbursements = reimbursementOrderMapper.selectList(query);
        Map<Long, ReimbursementOrder> map = new HashMap<>();
        for (ReimbursementOrder reimbursement : reimbursements) {
            map.put(reimbursement.getSourceId(), reimbursement);
        }
        return map;
    }

    /**
     * 批量读取指定 ID 的报销单。
     */
    public Map<Long, ReimbursementOrder> findReimbursementsByIds(Collection<Long> reimbursementIds) {
        if (reimbursementIds == null || reimbursementIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, ReimbursementOrder> map = new HashMap<>();
        for (ReimbursementOrder reimbursement : reimbursementOrderMapper.selectByIds(reimbursementIds)) {
            map.put(reimbursement.getId(), reimbursement);
        }
        return map;
    }

    /**
     * 批量读取指定采购单关联的全部付款单（含作废历史），按付款单 ID 升序分组。
     */
    public Map<Long, List<PaymentOrder>> findPaymentsByPurchaseOrderIds(Collection<Long> purchaseOrderIds) {
        if (purchaseOrderIds == null || purchaseOrderIds.isEmpty()) {
            return Map.of();
        }
        LambdaQueryWrapper<PaymentOrder> query = Wrappers.lambdaQuery();
        query.in(PaymentOrder::getPurchaseOrderId, purchaseOrderIds);
        query.orderByAsc(PaymentOrder::getId);
        List<PaymentOrder> payments = paymentOrderMapper.selectList(query);
        Map<Long, List<PaymentOrder>> map = new HashMap<>();
        for (PaymentOrder payment : payments) {
            map.computeIfAbsent(payment.getPurchaseOrderId(), key -> new ArrayList<>()).add(payment);
        }
        return map;
    }

    /**
     * 批量读取指定报销单关联的全部员工付款单，按创建时间倒序分组。
     */
    public Map<Long, List<PaymentOrder>> findPaymentsByReimbursementIds(Collection<Long> reimbursementIds) {
        if (reimbursementIds == null || reimbursementIds.isEmpty()) {
            return Map.of();
        }
        LambdaQueryWrapper<PaymentOrder> query = Wrappers.lambdaQuery();
        query.eq(PaymentOrder::getSourceType, PaymentEnum.SourceType.REIMBURSEMENT.getCode());
        query.in(PaymentOrder::getSourceId, reimbursementIds);
        query.orderByDesc(PaymentOrder::getGmtCreate, PaymentOrder::getId);
        List<PaymentOrder> payments = paymentOrderMapper.selectList(query);
        Map<Long, List<PaymentOrder>> map = new HashMap<>();
        for (PaymentOrder payment : payments) {
            map.computeIfAbsent(payment.getSourceId(), key -> new ArrayList<>()).add(payment);
        }
        return map;
    }

    /**
     * 批量读取指定 ID 的销售订单。
     */
    public Map<Long, SalesOrder> findSalesOrdersByIds(Collection<Long> salesOrderIds) {
        if (salesOrderIds == null || salesOrderIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, SalesOrder> map = new HashMap<>();
        for (SalesOrder salesOrder : salesOrderMapper.selectByIds(salesOrderIds)) {
            map.put(salesOrder.getId(), salesOrder);
        }
        return map;
    }

    /**
     * 批量读取指定采购单的已确认订单成本。
     */
    public Map<Long, SalesOrderCost> findSalesOrderCostsByPurchaseOrderIds(Collection<Long> purchaseOrderIds) {
        if (purchaseOrderIds == null || purchaseOrderIds.isEmpty()) {
            return Map.of();
        }
        LambdaQueryWrapper<SalesOrderCost> query = Wrappers.lambdaQuery();
        query.in(SalesOrderCost::getPurchaseOrderId, purchaseOrderIds);
        List<SalesOrderCost> costs = salesOrderCostMapper.selectList(query);
        Map<Long, SalesOrderCost> map = new HashMap<>();
        for (SalesOrderCost cost : costs) {
            map.put(cost.getPurchaseOrderId(), cost);
        }
        return map;
    }

    /**
     * 统一计算单张采购单的应付拆分、计划付款、实际核销、供应商累计已收及核销状态。
     */
    public PurchaseFinancialSummary calculatePurchaseFinancials(PurchaseOrder order, PurchaseOrderRevision approved,
            List<PaymentOrder> payments, Map<Long, PaymentNetStats> netStats) {
        BigDecimal totalAmount = approved == null || approved.getTotalAmount() == null
                ? BigDecimal.ZERO : approved.getTotalAmount();
        BigDecimal advanceAmount = approved == null || approved.getAdvanceAmount() == null
                ? BigDecimal.ZERO : approved.getAdvanceAmount();
        BigDecimal planned = BigDecimal.ZERO;
        BigDecimal paid = BigDecimal.ZERO;
        BigDecimal empReimbursed = BigDecimal.ZERO;
        BigDecimal supDirectPaid = BigDecimal.ZERO;
        boolean hasUnknown = false;
        if (payments != null) {
            for (PaymentOrder payment : payments) {
                if (PurchaseEnum.PaymentStatus.ACTIVE.getCode().equals(payment.getStatus())
                        && payment.getAmount() != null) {
                    planned = planned.add(payment.getAmount());
                }
                PaymentNetStats stat = netStats == null ? null : netStats.get(payment.getId());
                BigDecimal net = stat == null || stat.getNetPaidAmount() == null
                        ? BigDecimal.ZERO : stat.getNetPaidAmount();
                paid = paid.add(net);
                if (PaymentEnum.SourceType.REIMBURSEMENT.getCode().equals(payment.getSourceType())) {
                    empReimbursed = empReimbursed.add(net);
                } else if (PaymentEnum.SourceType.PURCHASE.getCode().equals(payment.getSourceType())) {
                    supDirectPaid = supDirectPaid.add(net);
                }
                if (stat != null && stat.getUnknownCount() != null && stat.getUnknownCount() > 0) {
                    hasUnknown = true;
                }
            }
        }
        BigDecimal unpaid = totalAmount.subtract(paid);
        if (unpaid.signum() < 0) {
            unpaid = BigDecimal.ZERO;
        }
        PurchaseFinancialSummary summary = new PurchaseFinancialSummary();
        summary.setTotalAmount(totalAmount);
        summary.setAdvanceAmount(advanceAmount);
        summary.setDirectAmount(totalAmount.subtract(advanceAmount));
        summary.setPlannedWriteoffAmount(planned);
        summary.setPaidAmount(paid);
        summary.setUnpaidAmount(unpaid);
        summary.setCompanyReimbursedAmount(empReimbursed);
        summary.setCompanyDirectPaidAmount(supDirectPaid);
        summary.setSupplierCumulativeReceived(advanceAmount.add(supDirectPaid));
        summary.setHasUnknownPayment(hasUnknown);
        summary.setWriteoffStatus(this.computeWriteoffStatus(order, approved, paid, hasUnknown));
        return summary;
    }

    /**
     * 读取指定采购当前未作废的报销单。
     */
    public ReimbursementOrder findActiveReimbursement(Long purchaseOrderId) {
        LambdaQueryWrapper<ReimbursementOrder> query = Wrappers.lambdaQuery();
        query.eq(ReimbursementOrder::getSourceType, ReimbursementEnum.SourceType.PURCHASE.getCode());
        query.eq(ReimbursementOrder::getSourceId, purchaseOrderId);
        query.ne(ReimbursementOrder::getStatus, ReimbursementEnum.Status.VOIDED.getCode());
        return reimbursementOrderMapper.selectOne(query);
    }

    /**
     * 读取指定采购单关联的全部统一付款单（按创建顺序）。
     */
    public List<PaymentOrder> loadPaymentsByPurchaseOrder(Long purchaseOrderId) {
        if (purchaseOrderId == null) {
            return List.of();
        }
        LambdaQueryWrapper<PaymentOrder> query = Wrappers.lambdaQuery();
        query.eq(PaymentOrder::getPurchaseOrderId, purchaseOrderId);
        query.orderByAsc(PaymentOrder::getId);
        return paymentOrderMapper.selectList(query);
    }

    /**
     * 读取指定报销单关联的全部员工付款单（按创建时间倒序）。
     */
    public List<PaymentOrder> loadPaymentsByReimbursement(Long reimbursementId) {
        if (reimbursementId == null) {
            return List.of();
        }
        LambdaQueryWrapper<PaymentOrder> query = Wrappers.lambdaQuery();
        query.eq(PaymentOrder::getSourceType, PaymentEnum.SourceType.REIMBURSEMENT.getCode());
        query.eq(PaymentOrder::getSourceId, reimbursementId);
        query.orderByDesc(PaymentOrder::getGmtCreate, PaymentOrder::getId);
        return paymentOrderMapper.selectList(query);
    }

    /**
     * 组装统一付款单展示对象，采购及报销来源统一复用。
     */
    public PaymentOrderVO buildPaymentView(PaymentOrder payment, PurchaseOrder order, PurchaseOrderRevision approved,
            ReimbursementOrder reimbursement, PurchaseOrderReceipt receipt, PurchaseOrderInvoice invoice,
            BigDecimal netPaid, boolean hasUnknown, boolean hasPendingChange) {
        PaymentOrderVO view = BeanConvertUtils.convert(payment, PaymentOrderVO.class);
        if (order != null) {
            view.setPurchaseNumber(order.getPurchaseNumber());
            view.setPayableNumber(order.getPurchaseNumber() == null ? null : "AP-" + order.getPurchaseNumber());
            view.setOrderId(order.getOrderId());
            if (order.getOrderId() != null) {
                SalesOrder salesOrder = salesOrderMapper.selectById(order.getOrderId());
                if (salesOrder != null) {
                    view.setOrderNumber(salesOrder.getOrderNumber());
                }
            }
        }
        if (reimbursement != null) {
            view.setReimbursementNumber(reimbursement.getReimbursementNumber());
        }
        boolean reimbursementSource = PaymentEnum.SourceType.REIMBURSEMENT.getCode()
                .equals(payment.getSourceType());
        boolean purchaseSource = PaymentEnum.SourceType.PURCHASE.getCode().equals(payment.getSourceType());
        if (reimbursementSource && reimbursement != null) {
            view.setSourceNumber(reimbursement.getReimbursementNumber());
            view.setSourceStatus(reimbursement.getStatus());
        } else if (purchaseSource && order != null) {
            view.setSourceNumber(order.getPurchaseNumber());
            String sourceStatus = order.getCancelledAt() != null
                    ? PurchaseEnum.PayableStatus.VOIDED.getCode()
                    : PurchaseEnum.PayableStatus.ACTIVE.getCode();
            view.setSourceStatus(sourceStatus);
        }
        view.setNetPaidAmount(netPaid);
        BigDecimal remaining = payment.getAmount().subtract(netPaid);
        view.setRemainingAmount(remaining.signum() < 0 ? BigDecimal.ZERO : remaining);
        view.setHasUnknownTransaction(hasUnknown);
        view.setHasPendingChange(hasPendingChange);

        boolean purchaseLinked = (reimbursementSource || purchaseSource) && order != null && approved != null;
        String executionStatus;
        String blockReason;
        if (purchaseLinked) {
            executionStatus = this.computePaymentExecutionStatus(
                    payment, netPaid, hasUnknown, hasPendingChange, reimbursement);
            blockReason = this.paymentBlockReason(order, approved, payment, netPaid, hasUnknown,
                    hasPendingChange, reimbursement, receipt, invoice);
        } else if (reimbursementSource || purchaseSource) {
            if (PurchaseEnum.PaymentStatus.VOIDED.getCode().equals(payment.getStatus())) {
                executionStatus = PurchaseEnum.PaymentExecutionStatus.VOIDED.getCode();
                blockReason = "付款单已作废";
            } else {
                executionStatus = this.computePaymentExecutionStatus(
                        payment, netPaid, hasUnknown, false, reimbursement);
                blockReason = order != null ? "采购尚未审批通过" : "付款单来源不存在";
            }
        } else if (PaymentEnum.SourceType.PAYROLL.getCode().equals(payment.getSourceType())
                || PaymentEnum.SourceType.COMMISSION.getCode().equals(payment.getSourceType())) {
            PersonnelPayoutSource source = personnelPayoutSupport.load(payment.getSourceType(),
                    payment.getSourceId());
            boolean voided = PurchaseEnum.PaymentStatus.VOIDED.getCode().equals(payment.getStatus());
            boolean consistent = source != null
                    && PersonnelEnum.Status.APPROVED.getCode().equals(source.getStatus())
                    && payment.getAmount() != null && source.getAmount() != null
                    && payment.getAmount().compareTo(source.getAmount()) == 0
                    && Objects.equals(payment.getPayeeId(), source.getPayeeId())
                    && Objects.equals(payment.getPayeeName(), source.getPayeeName())
                    && Objects.equals(payment.getAccountName(), source.getAccountName())
                    && Objects.equals(payment.getBankName(), source.getBankName())
                    && Objects.equals(payment.getAccountNo(), source.getAccountNo())
                    && StringUtils.isNotBlank(payment.getAccountName())
                    && StringUtils.isNotBlank(payment.getBankName())
                    && StringUtils.isNotBlank(payment.getAccountNo());
            boolean paidFact = source != null
                    && personnelPayoutSupport.existsPaid(payment.getSourceType(), source.getPayoutId());
            if (voided) {
                executionStatus = PurchaseEnum.PaymentExecutionStatus.VOIDED.getCode();
                blockReason = "付款单已作废";
            } else if (hasUnknown) {
                executionStatus = PurchaseEnum.PaymentExecutionStatus.UNKNOWN.getCode();
                blockReason = "存在银行结果待核对记录，请先核实原交易";
            } else if (paidFact || (netPaid != null && payment.getAmount() != null
                    && netPaid.compareTo(payment.getAmount()) >= 0)) {
                executionStatus = PurchaseEnum.PaymentExecutionStatus.PAID.getCode();
                blockReason = paidFact ? "已全额发放，不能重复或分笔支付" : "付款单已付清";
            } else {
                executionStatus = PurchaseEnum.PaymentExecutionStatus.PENDING.getCode();
                if (source == null) {
                    blockReason = "来源发放单不存在";
                } else if (!PersonnelEnum.Status.APPROVED.getCode().equals(source.getStatus())) {
                    blockReason = "来源发放单尚未复核通过";
                } else if (!consistent) {
                    blockReason = "收款对象、收款资料或金额与来源发放单不一致";
                } else {
                    blockReason = null;
                }
            }
            if (source != null) {
                view.setSourceNumber(source.getDocumentNumber());
                view.setSourceStatus(source.getStatus());
                view.setSourceVersion(source.getVersion());
            }
        } else if (PaymentEnum.SourceType.COMPENSATION.getCode().equals(payment.getSourceType())) {
            SalesOrderProblem problem = payment.getSourceId() == null
                    ? null : salesOrderProblemMapper.selectById(payment.getSourceId());
            SalesOrderProblemRevision confirmed = null;
            SalesOrderProblemRevision draft = null;
            BigDecimal problemNetPaid = BigDecimal.ZERO;
            boolean problemUnknown = false;
            if (problem != null) {
                view.setSourceNumber(problem.getProblemNumber());
                view.setProblemNumber(problem.getProblemNumber());
                view.setSourceStatus(problem.getStatus());
                view.setSourceVersion(problem.getVersion());
                SalesOrder salesOrder = salesOrderMapper.selectById(problem.getOrderId());
                if (salesOrder != null) {
                    view.setOrderId(salesOrder.getId());
                    view.setOrderNumber(salesOrder.getOrderNumber());
                }
                LambdaQueryWrapper<SalesOrderProblemRevision> revQuery = Wrappers.lambdaQuery();
                revQuery.eq(SalesOrderProblemRevision::getProblemId, problem.getId());
                revQuery.in(SalesOrderProblemRevision::getStatus,
                        ProblemEnum.RevisionStatus.CONFIRMED.getCode(),
                        ProblemEnum.RevisionStatus.DRAFT.getCode());
                for (SalesOrderProblemRevision rev : salesOrderProblemRevisionMapper.selectList(revQuery)) {
                    if (ProblemEnum.RevisionStatus.CONFIRMED.getCode().equals(rev.getStatus())) {
                        confirmed = rev;
                    } else if (ProblemEnum.RevisionStatus.DRAFT.getCode().equals(rev.getStatus())) {
                        draft = rev;
                    }
                }
                LambdaQueryWrapper<PaymentOrder> peerQuery = Wrappers.lambdaQuery();
                peerQuery.eq(PaymentOrder::getSourceType, PaymentEnum.SourceType.COMPENSATION.getCode());
                peerQuery.eq(PaymentOrder::getSourceId, problem.getId());
                List<PaymentOrder> peers = paymentOrderMapper.selectList(peerQuery);
                Map<Long, PaymentNetStats> peerStats = this.loadNetStats(
                        peers.stream().map(PaymentOrder::getId).toList());
                for (PaymentOrder peer : peers) {
                    PaymentNetStats peerStat = peerStats.get(peer.getId());
                    if (peerStat != null && peerStat.getNetPaidAmount() != null) {
                        problemNetPaid = problemNetPaid.add(peerStat.getNetPaidAmount());
                    }
                    if (peerStat != null && peerStat.getUnknownCount() != null && peerStat.getUnknownCount() > 0) {
                        problemUnknown = true;
                    }
                }
            }
            boolean pendingCompChange = draft != null;
            view.setHasPendingChange(pendingCompChange);
            BigDecimal confirmedComp = confirmed == null || confirmed.getCompensationAmount() == null
                    ? BigDecimal.ZERO : confirmed.getCompensationAmount();
            boolean voided = PurchaseEnum.PaymentStatus.VOIDED.getCode().equals(payment.getStatus());
            if (voided) {
                executionStatus = PurchaseEnum.PaymentExecutionStatus.VOIDED.getCode();
                blockReason = "付款单已作废";
            } else if (hasUnknown) {
                executionStatus = PurchaseEnum.PaymentExecutionStatus.UNKNOWN.getCode();
                blockReason = "存在银行结果待核对记录，请先核实原交易";
            } else if (netPaid.compareTo(payment.getAmount()) >= 0) {
                executionStatus = PurchaseEnum.PaymentExecutionStatus.PAID.getCode();
                blockReason = "付款单已付清";
            } else if (problem == null) {
                executionStatus = PurchaseEnum.PaymentExecutionStatus.PAUSED.getCode();
                blockReason = "来源问题单不存在";
            } else if (pendingCompChange || confirmed == null
                    || ProblemEnum.Status.DRAFT.getCode().equals(problem.getStatus())
                    || ProblemEnum.Status.VOIDED.getCode().equals(problem.getStatus())) {
                executionStatus = PurchaseEnum.PaymentExecutionStatus.PAUSED.getCode();
                blockReason = pendingCompChange ? "问题单存在待确认的财务变更，付款已暂停" : "问题单尚未完成财务确认或已作废";
            } else if (ProblemEnum.Status.CLOSED.getCode().equals(problem.getStatus())) {
                executionStatus = netPaid.signum() > 0
                        ? PurchaseEnum.PaymentExecutionStatus.PARTIAL.getCode()
                        : PurchaseEnum.PaymentExecutionStatus.PENDING.getCode();
                blockReason = "问题单已关闭，不能继续执行付款";
            } else {
                executionStatus = netPaid.signum() > 0
                        ? PurchaseEnum.PaymentExecutionStatus.PARTIAL.getCode()
                        : PurchaseEnum.PaymentExecutionStatus.PENDING.getCode();
                if (problemUnknown) {
                    blockReason = "同问题单存在银行结果待核对的赔付交易，请先核实原交易";
                } else if (confirmedComp.signum() <= 0 || problemNetPaid.compareTo(confirmedComp) >= 0) {
                    blockReason = "问题单确认赔付总额已结清";
                } else if (StringUtils.isBlank(payment.getPayeeName())
                        || StringUtils.isBlank(payment.getAccountName())
                        || StringUtils.isBlank(payment.getBankName())
                        || StringUtils.isBlank(payment.getAccountNo())) {
                    blockReason = "收款资料快照不完整";
                } else {
                    blockReason = null;
                }
            }
        } else {
            executionStatus = this.computeGenericExecutionStatus(payment, netPaid, hasUnknown);
            blockReason = PurchaseEnum.PaymentStatus.VOIDED.getCode().equals(payment.getStatus())
                    ? "付款单已作废" : null;
        }
        view.setExecutionStatus(executionStatus);
        boolean personnelSource = PaymentEnum.SourceType.PAYROLL.getCode().equals(payment.getSourceType())
                || PaymentEnum.SourceType.COMMISSION.getCode().equals(payment.getSourceType());
        boolean compensationSource = PaymentEnum.SourceType.COMPENSATION.getCode().equals(payment.getSourceType());
        view.setExecutable((purchaseLinked || personnelSource || compensationSource) && blockReason == null);
        view.setBlockReason(blockReason);
        this.maskPaymentBankIfNeeded(view);
        return view;
    }

    private String computeGenericExecutionStatus(PaymentOrder payment, BigDecimal net, boolean unknown) {
        if (PurchaseEnum.PaymentStatus.VOIDED.getCode().equals(payment.getStatus())) {
            return PurchaseEnum.PaymentExecutionStatus.VOIDED.getCode();
        }
        if (unknown) {
            return PurchaseEnum.PaymentExecutionStatus.UNKNOWN.getCode();
        }
        if (net.compareTo(payment.getAmount()) >= 0) {
            return PurchaseEnum.PaymentExecutionStatus.PAID.getCode();
        }
        if (net.signum() > 0) {
            return PurchaseEnum.PaymentExecutionStatus.PARTIAL.getCode();
        }
        return PurchaseEnum.PaymentExecutionStatus.PENDING.getCode();
    }

    /**
     * 检查并在满足采购批准条件时自动生成供应商直付阶段付款单（重复调用幂等，不重复建单）。
     */
    public List<PaymentOrder> ensureSupplierStagePayments(PurchaseOrder order, PurchaseOrderRevision approved,
            PurchaseOrderReceipt receipt, PurchaseOrderInvoice invoice, List<PaymentOrder> existingPayments) {
        if (order.getCancelledAt() != null || approved == null) {
            return List.of();
        }
        BigDecimal directAmount = approved.getTotalAmount().subtract(approved.getAdvanceAmount());
        if (directAmount.signum() <= 0) {
            return List.of();
        }
        PurchaseEnum.PaymentTerm term = PurchaseEnum.PaymentTerm.ofCode(approved.getPaymentTerm());
        if (term == null) {
            return List.of();
        }
        boolean invoiceRequired = Boolean.TRUE.equals(approved.getInvoiceRequired());
        boolean receiptAccepted = receipt != null
                && PurchaseEnum.ReceiptStatus.ACCEPTED.getCode().equals(receipt.getStatus());
        boolean invoiceDataOk = invoice != null
                && (PurchaseEnum.InvoiceStatus.WAIT_RECEIPT.getCode().equals(invoice.getStatus())
                || PurchaseEnum.InvoiceStatus.MATCHED.getCode().equals(invoice.getStatus()));
        boolean invoiceMatched = invoice != null
                && PurchaseEnum.InvoiceStatus.MATCHED.getCode().equals(invoice.getStatus());

        List<PaymentOrder> created = new ArrayList<>();
        if (term == PurchaseEnum.PaymentTerm.PREPAID) {
            if (!invoiceRequired || invoiceDataOk) {
                PaymentOrder payment = this.createStageIfAbsent(order, approved, existingPayments,
                        PaymentEnum.PaymentStage.FULL, directAmount);
                if (payment != null) {
                    created.add(payment);
                }
            }
        } else if (term == PurchaseEnum.PaymentTerm.ON_ACCEPTANCE) {
            if (receiptAccepted && (!invoiceRequired || invoiceMatched)) {
                PaymentOrder payment = this.createStageIfAbsent(order, approved, existingPayments,
                        PaymentEnum.PaymentStage.FULL, directAmount);
                if (payment != null) {
                    created.add(payment);
                }
            }
        } else if (term == PurchaseEnum.PaymentTerm.SPLIT) {
            // 订金在采购审批通过后立即满足条件，不等收货也不等票据。
            BigDecimal depositAmount = approved.getDepositAmount();
            if (depositAmount != null && depositAmount.signum() > 0) {
                PaymentOrder deposit = this.createStageIfAbsent(order, approved, existingPayments,
                        PaymentEnum.PaymentStage.DEPOSIT, depositAmount);
                if (deposit != null) {
                    created.add(deposit);
                }
            }
            BigDecimal balanceAmount = directAmount.subtract(depositAmount == null ? BigDecimal.ZERO : depositAmount);
            if (balanceAmount.signum() > 0 && receiptAccepted && (!invoiceRequired || invoiceMatched)) {
                PaymentOrder balance = this.createStageIfAbsent(order, approved, existingPayments,
                        PaymentEnum.PaymentStage.BALANCE, balanceAmount);
                if (balance != null) {
                    created.add(balance);
                }
            }
        }
        return created;
    }

    private PaymentOrder createStageIfAbsent(PurchaseOrder order, PurchaseOrderRevision approved,
            List<PaymentOrder> existingPayments, PaymentEnum.PaymentStage stage, BigDecimal amount) {
        BigDecimal planned = BigDecimal.ZERO;
        for (PaymentOrder existing : existingPayments) {
            if (!PurchaseEnum.PaymentStatus.ACTIVE.getCode().equals(existing.getStatus())) {
                continue;
            }
            planned = planned.add(existing.getAmount());
            boolean sameStage = PaymentEnum.SourceType.PURCHASE.getCode().equals(existing.getSourceType())
                    && stage.getCode().equals(existing.getPaymentStage());
            if (sameStage) {
                return null;
            }
        }
        boolean exceeds = planned.add(amount).compareTo(approved.getTotalAmount()) > 0;
        Assert.isTrue(exceeds, "purchase.payment.planned-exceeds-payable", "各阶段计划付款合计超过供应商应付全额");

        long paymentId = IdWorker.getId();
        PaymentOrder paymentOrder = new PaymentOrder();
        paymentOrder.setId(paymentId);
        paymentOrder.setPaymentNumber("PP-" + paymentId);
        paymentOrder.setSourceType(PaymentEnum.SourceType.PURCHASE.getCode());
        paymentOrder.setSourceId(order.getId());
        paymentOrder.setPurchaseOrderId(order.getId());
        paymentOrder.setRevisionId(approved.getId());
        paymentOrder.setPaymentStage(stage.getCode());
        paymentOrder.setAmount(amount);
        paymentOrder.setPayeeId(approved.getSupplierId());
        paymentOrder.setPayeeName(approved.getSupplierName());
        // 新生成的阶段付款单使用供应商当前有效收款资料，已生成及历史付款单快照不回溯。
        Supplier supplier = supplierMapper.selectById(approved.getSupplierId());
        String accountName = approved.getAccountName();
        String bankName = approved.getBankName();
        String accountNo = approved.getAccountNo();
        if (supplier != null) {
            accountName = StringUtils.defaultIfBlank(supplier.getAccountName(), accountName);
            bankName = StringUtils.defaultIfBlank(supplier.getBankName(), bankName);
            accountNo = StringUtils.defaultIfBlank(supplier.getAccountNo(), accountNo);
        }
        paymentOrder.setAccountName(accountName);
        paymentOrder.setBankName(bankName);
        paymentOrder.setAccountNo(accountNo);
        paymentOrder.setStatus(PurchaseEnum.PaymentStatus.ACTIVE.getCode());
        paymentOrder.setVersion(0);
        paymentOrder.setIsDeleted(false);
        paymentOrderMapper.insert(paymentOrder);
        existingPayments.add(paymentOrder);

        PurchaseChangeSnapshot after = this.snapshotPayment(paymentOrder, BigDecimal.ZERO);
        purchaseChangeService.append(order.getId(), order.getOrderId(), PurchaseEnum.ChangeTarget.PAYMENT,
                paymentOrder.getId(), paymentOrder.getVersion(), PurchaseEnum.ChangeAction.CREATE, null, after, null, null);
        return paymentOrder;
    }

    /**
     * 评估指定销售订单关联的全部采购（含历史取消）进度、已确认成本及完结阻断原因。
     */
    public OrderPurchaseSummaryVO evaluateOrderPurchases(SalesOrder order) {
        LambdaQueryWrapper<PurchaseOrder> orderQuery = Wrappers.lambdaQuery();
        orderQuery.eq(PurchaseOrder::getOrderId, order.getId());
        orderQuery.orderByAsc(PurchaseOrder::getGmtCreate, PurchaseOrder::getId);
        List<PurchaseOrder> purchases = purchaseOrderMapper.selectList(orderQuery);

        LambdaQueryWrapper<SalesOrderCost> costQuery = Wrappers.lambdaQuery();
        costQuery.eq(SalesOrderCost::getOrderId, order.getId());
        costQuery.isNotNull(SalesOrderCost::getPurchaseOrderId);
        List<SalesOrderCost> salesOrderCosts = salesOrderCostMapper.selectList(costQuery);
        Map<Long, SalesOrderCost> costByPurchase = new HashMap<>();
        BigDecimal totalConfirmedCost = BigDecimal.ZERO;
        for (SalesOrderCost cost : salesOrderCosts) {
            costByPurchase.put(cost.getPurchaseOrderId(), cost);
            totalConfirmedCost = totalConfirmedCost.add(cost.getAmount());
        }

        OrderPurchaseSummaryVO summary = new OrderPurchaseSummaryVO();
        summary.setOrderId(order.getId());
        summary.setOrderNumber(order.getOrderNumber());
        summary.setOrderStatus(order.getStatus());
        summary.setTotalConfirmedCostAmount(totalConfirmedCost);

        List<OrderPurchaseBlockerVO> allBlockers = new ArrayList<>();
        List<OrderPurchaseItemSummaryVO> itemSummaries = new ArrayList<>();
        int activeCount = 0;
        int closedCount = 0;
        int cancelledCount = 0;
        BigDecimal totalApproved = BigDecimal.ZERO;
        BigDecimal totalUnapproved = BigDecimal.ZERO;
        BigDecimal totalPaid = BigDecimal.ZERO;
        BigDecimal totalFormalUnpaid = BigDecimal.ZERO;

        List<Long> purchaseOrderIds = purchases.stream().map(PurchaseOrder::getId).toList();
        List<PurchaseOrderRevision> allRevisions = this.findRevisionsByOrderIds(purchaseOrderIds);
        Map<Long, PurchaseOrderRevision> approvedByOrder = new HashMap<>();
        Map<Long, PurchaseOrderRevision> openByOrder = new HashMap<>();
        Map<Long, PurchaseOrderRevision> latestByOrder = new HashMap<>();
        for (PurchaseOrderRevision revision : allRevisions) {
            latestByOrder.putIfAbsent(revision.getPurchaseOrderId(), revision);
            if (PurchaseEnum.RevisionStatus.APPROVED.getCode().equals(revision.getStatus())) {
                approvedByOrder.put(revision.getPurchaseOrderId(), revision);
            } else if (PurchaseEnum.RevisionStatus.DRAFT.getCode().equals(revision.getStatus())
                    || PurchaseEnum.RevisionStatus.PENDING.getCode().equals(revision.getStatus())) {
                openByOrder.put(revision.getPurchaseOrderId(), revision);
            }
        }
        List<Long> approvedRevisionIds = approvedByOrder.values().stream()
                .map(PurchaseOrderRevision::getId).toList();
        Map<Long, PurchaseOrderReceipt> receiptByRevision = this.findReceiptsByRevisionIds(approvedRevisionIds);
        Map<Long, PurchaseOrderInvoice> invoiceByRevision = this.findInvoicesByRevisionIds(approvedRevisionIds);
        Map<Long, List<PaymentOrder>> paymentsByPurchase = this.findPaymentsByPurchaseOrderIds(purchaseOrderIds);
        List<Long> paymentIds = paymentsByPurchase.values().stream()
                .flatMap(List::stream).map(PaymentOrder::getId).toList();
        Map<Long, PaymentNetStats> netStats = this.loadNetStats(paymentIds);

        for (PurchaseOrder purchase : purchases) {
            PurchaseOrderRevision approved = approvedByOrder.get(purchase.getId());
            Long approvedId = approved == null ? null : approved.getId();
            PurchaseOrderReceipt receipt = approvedId == null ? null : receiptByRevision.get(approvedId);
            PurchaseOrderInvoice invoice = approvedId == null ? null : invoiceByRevision.get(approvedId);
            OrderPurchaseItemSummaryVO item = this.buildOrderPurchaseItem(purchase, costByPurchase.get(purchase.getId()),
                    allBlockers, approved, openByOrder.get(purchase.getId()),
                    latestByOrder.get(purchase.getId()),
                    receipt, invoice,
                    paymentsByPurchase.getOrDefault(purchase.getId(), List.of()), netStats);
            itemSummaries.add(item);
            if (Boolean.TRUE.equals(item.getCancelled())) {
                cancelledCount++;
            } else {
                activeCount++;
                if (Boolean.TRUE.equals(item.getClosed())) {
                    closedCount++;
                }
                if (approved != null) {
                    totalApproved = totalApproved.add(item.getTotalAmount());
                    totalPaid = totalPaid.add(item.getPaidAmount());
                    totalFormalUnpaid = totalFormalUnpaid.add(item.getUnpaidAmount());
                } else if (item.getTotalAmount() != null) {
                    totalUnapproved = totalUnapproved.add(item.getTotalAmount());
                }
            }
        }

        BigDecimal totalAmount = totalApproved.add(totalUnapproved);
        summary.setActivePurchaseCount(activeCount);
        summary.setClosedPurchaseCount(closedCount);
        summary.setCancelledPurchaseCount(cancelledCount);
        summary.setTotalAmount(totalAmount);
        summary.setTotalApprovedAmount(totalApproved);
        summary.setTotalUnapprovedAmount(totalUnapproved);
        summary.setTotalPaidAmount(totalPaid);
        summary.setTotalFormalUnpaidAmount(totalFormalUnpaid);
        summary.setCompletable(allBlockers.isEmpty());
        summary.setBlockers(allBlockers);
        summary.setPurchases(itemSummaries);
        return summary;
    }

    private OrderPurchaseItemSummaryVO buildOrderPurchaseItem(PurchaseOrder purchase, SalesOrderCost confirmedCost,
            List<OrderPurchaseBlockerVO> allBlockers, PurchaseOrderRevision approved, PurchaseOrderRevision open,
            PurchaseOrderRevision latest, PurchaseOrderReceipt receipt, PurchaseOrderInvoice invoice,
            List<PaymentOrder> payments, Map<Long, PaymentNetStats> stats) {
        OrderPurchaseItemSummaryVO view = new OrderPurchaseItemSummaryVO();
        view.setPurchaseOrderId(purchase.getId());
        view.setPurchaseNumber(purchase.getPurchaseNumber());
        view.setExternalNumber(purchase.getExternalNumber());
        view.setCreateUser(purchase.getCreateUser());
        view.setPurchaserName(purchase.getPurchaserName());
        boolean cancelled = purchase.getCancelledAt() != null;
        view.setCancelled(cancelled);
        view.setConfirmedCostAmount(confirmedCost == null ? null : confirmedCost.getAmount());

        PurchaseOrderRevision effectiveLatest = approved != null ? approved : (open != null ? open : latest);
        if (effectiveLatest != null) {
            view.setSupplierId(effectiveLatest.getSupplierId());
            view.setSupplierName(effectiveLatest.getSupplierName());
            view.setRevisionStatus(effectiveLatest.getStatus());
            view.setTotalAmount(effectiveLatest.getTotalAmount());
        }
        boolean pendingChange = approved != null && open != null;
        view.setHasPendingChange(pendingChange);

        PurchaseFinancialSummary financials = this.calculatePurchaseFinancials(purchase, approved, payments, stats);
        // 未审批时只展示预计拆分，不产生正式应付和实付。
        if (approved == null && effectiveLatest != null) {
            BigDecimal direct = effectiveLatest.getTotalAmount().subtract(effectiveLatest.getAdvanceAmount());
            view.setAdvanceAmount(effectiveLatest.getAdvanceAmount());
            view.setDirectAmount(direct);
        } else {
            view.setAdvanceAmount(financials.getAdvanceAmount());
            view.setDirectAmount(financials.getDirectAmount());
        }
        BigDecimal paidAmount = approved == null ? BigDecimal.ZERO : financials.getPaidAmount();
        boolean hasUnknown = Boolean.TRUE.equals(financials.getHasUnknownPayment());
        view.setPaidAmount(paidAmount);
        view.setCompanyReimbursedAmount(approved == null ? BigDecimal.ZERO : financials.getCompanyReimbursedAmount());
        view.setCompanyDirectPaidAmount(approved == null ? BigDecimal.ZERO : financials.getCompanyDirectPaidAmount());
        view.setUnpaidAmount(approved == null ? BigDecimal.ZERO : financials.getUnpaidAmount());
        view.setHasUnknownPayment(hasUnknown);
        view.setWriteoffStatus(financials.getWriteoffStatus());

        String receiptStatus = receipt == null ? PurchaseEnum.ReceiptStatus.PENDING.getCode() : receipt.getStatus();
        view.setReceiptStatus(receiptStatus);

        String invoiceStatus = invoice == null ? PurchaseEnum.InvoiceStatus.MISSING.getCode() : invoice.getStatus();
        view.setInvoiceStatus(invoiceStatus);

        if (cancelled) {
            view.setClosed(false);
            view.setBlockers(List.of());
            return view;
        }

        List<String> itemBlockerCodes = new ArrayList<>();
        if (approved == null) {
            this.addBlocker(purchase, PurchaseEnum.OrderCompletionBlocker.UNAPPROVED_PURCHASE, itemBlockerCodes, allBlockers);
        }
        if (pendingChange) {
            this.addBlocker(purchase, PurchaseEnum.OrderCompletionBlocker.PENDING_CHANGE, itemBlockerCodes, allBlockers);
        }
        boolean payableSettled = approved != null && paidAmount.compareTo(approved.getTotalAmount()) >= 0;
        if (approved != null && !payableSettled) {
            this.addBlocker(purchase, PurchaseEnum.OrderCompletionBlocker.UNSETTLED_PAYABLE, itemBlockerCodes, allBlockers);
        }
        if (hasUnknown) {
            this.addBlocker(purchase, PurchaseEnum.OrderCompletionBlocker.UNKNOWN_PAYMENT, itemBlockerCodes, allBlockers);
        }
        if (!PurchaseEnum.ReceiptStatus.ACCEPTED.getCode().equals(receiptStatus)) {
            this.addBlocker(purchase, PurchaseEnum.OrderCompletionBlocker.RECEIPT_NOT_ACCEPTED, itemBlockerCodes, allBlockers);
        }
        if (!PurchaseEnum.InvoiceStatus.MATCHED.getCode().equals(invoiceStatus)) {
            this.addBlocker(purchase, PurchaseEnum.OrderCompletionBlocker.INVOICE_NOT_MATCHED, itemBlockerCodes, allBlockers);
        }
        if (confirmedCost == null) {
            this.addBlocker(purchase, PurchaseEnum.OrderCompletionBlocker.COST_MISSING, itemBlockerCodes, allBlockers);
        } else if (approved != null && confirmedCost.getAmount().compareTo(approved.getTotalAmount()) != 0) {
            this.addBlocker(purchase, PurchaseEnum.OrderCompletionBlocker.COST_AMOUNT_MISMATCH, itemBlockerCodes, allBlockers);
        }
        view.setBlockers(itemBlockerCodes);
        view.setClosed(itemBlockerCodes.isEmpty());
        return view;
    }

    private void addBlocker(PurchaseOrder purchase, PurchaseEnum.OrderCompletionBlocker blocker,
            List<String> codes, List<OrderPurchaseBlockerVO> allBlockers) {
        codes.add(blocker.getCode());
        OrderPurchaseBlockerVO vo = new OrderPurchaseBlockerVO();
        vo.setPurchaseOrderId(purchase.getId());
        vo.setPurchaseNumber(purchase.getPurchaseNumber());
        vo.setCode(blocker.getCode());
        vo.setMessage(blocker.getName());
        allBlockers.add(vo);
    }

    public PurchaseOrderRevision findLatestRevision(Long purchaseOrderId) {
        LambdaQueryWrapper<PurchaseOrderRevision> query = Wrappers.lambdaQuery();
        query.eq(PurchaseOrderRevision::getPurchaseOrderId, purchaseOrderId);
        query.orderByDesc(PurchaseOrderRevision::getGmtCreate, PurchaseOrderRevision::getId);
        query.last("LIMIT 1");
        return purchaseOrderRevisionMapper.selectOne(query);
    }

    public String computeWriteoffStatus(PurchaseOrder order, PurchaseOrderRevision approved,
            BigDecimal paidAmount, boolean hasUnknown) {
        if (order == null || approved == null) {
            return null;
        }
        if (order.getCancelledAt() != null) {
            return PurchaseEnum.PayableWriteoffStatus.VOIDED.getCode();
        }
        if (paidAmount == null || paidAmount.signum() <= 0) {
            return PurchaseEnum.PayableWriteoffStatus.UNPAID.getCode();
        }
        if (paidAmount.compareTo(approved.getTotalAmount()) >= 0 && !hasUnknown) {
            return PurchaseEnum.PayableWriteoffStatus.SETTLED.getCode();
        }
        return PurchaseEnum.PayableWriteoffStatus.PARTIAL.getCode();
    }

    public String computePaymentExecutionStatus(PaymentOrder paymentOrder, BigDecimal netPaid,
            boolean hasUnknown, boolean hasPendingChange, ReimbursementOrder reimbursement) {
        if (PurchaseEnum.PaymentStatus.VOIDED.getCode().equals(paymentOrder.getStatus())) {
            return PurchaseEnum.PaymentExecutionStatus.VOIDED.getCode();
        }
        if (hasUnknown) {
            return PurchaseEnum.PaymentExecutionStatus.UNKNOWN.getCode();
        }
        if (hasPendingChange) {
            return PurchaseEnum.PaymentExecutionStatus.PAUSED.getCode();
        }
        boolean employeeStage = PaymentEnum.SourceType.REIMBURSEMENT.getCode().equals(paymentOrder.getSourceType());
        if (employeeStage && (reimbursement == null
                || !ReimbursementEnum.Status.APPROVED.getCode().equals(reimbursement.getStatus()))) {
            return PurchaseEnum.PaymentExecutionStatus.PAUSED.getCode();
        }
        if (netPaid != null && netPaid.compareTo(paymentOrder.getAmount()) >= 0) {
            return PurchaseEnum.PaymentExecutionStatus.PAID.getCode();
        }
        if (netPaid != null && netPaid.signum() > 0) {
            return PurchaseEnum.PaymentExecutionStatus.PARTIAL.getCode();
        }
        return PurchaseEnum.PaymentExecutionStatus.PENDING.getCode();
    }

    /**
     * 统一按批准版本、最新验收及票据状态判定供应商直付阶段付款条件是否满足。
     * 订金在审批后即满足；先付款见票条件在 WAIT_RECEIPT 或 MATCHED 时满足，无需虚构验收。
     */
    public boolean isSupplierStageConditionMet(PurchaseOrderRevision approved, PaymentEnum.PaymentStage stage,
            PurchaseOrderReceipt receipt, PurchaseOrderInvoice invoice) {
        if (stage == null || !stage.isSupplierStage()) {
            return true;
        }
        if (approved == null) {
            return false;
        }
        PurchaseEnum.PaymentTerm term = PurchaseEnum.PaymentTerm.ofCode(approved.getPaymentTerm());
        if (term == null) {
            return false;
        }
        boolean invoiceRequired = Boolean.TRUE.equals(approved.getInvoiceRequired());
        boolean receiptAccepted = receipt != null
                && PurchaseEnum.ReceiptStatus.ACCEPTED.getCode().equals(receipt.getStatus());
        boolean invoiceDataOk = invoice != null
                && (PurchaseEnum.InvoiceStatus.WAIT_RECEIPT.getCode().equals(invoice.getStatus())
                || PurchaseEnum.InvoiceStatus.MATCHED.getCode().equals(invoice.getStatus()));
        boolean invoiceMatched = invoice != null
                && PurchaseEnum.InvoiceStatus.MATCHED.getCode().equals(invoice.getStatus());
        if (stage == PaymentEnum.PaymentStage.DEPOSIT) {
            return term == PurchaseEnum.PaymentTerm.SPLIT;
        }
        if (stage == PaymentEnum.PaymentStage.BALANCE) {
            return term == PurchaseEnum.PaymentTerm.SPLIT && receiptAccepted && (!invoiceRequired || invoiceMatched);
        }
        if (stage == PaymentEnum.PaymentStage.FULL) {
            if (term == PurchaseEnum.PaymentTerm.PREPAID) {
                return !invoiceRequired || invoiceDataOk;
            }
            if (term == PurchaseEnum.PaymentTerm.ON_ACCEPTANCE) {
                return receiptAccepted && (!invoiceRequired || invoiceMatched);
            }
        }
        return false;
    }

    /**
     * 核对付款单的来源、报销单、批准版本、收款对象、阶段金额与当前批准采购一致。
     */
    public boolean isPaymentTargetConsistent(PurchaseOrderRevision approved, ReimbursementOrder reimbursement,
            PaymentOrder paymentOrder) {
        if (approved == null || paymentOrder == null || paymentOrder.getAmount() == null
                || paymentOrder.getPurchaseOrderId() == null || paymentOrder.getRevisionId() == null) {
            return false;
        }
        if (!Objects.equals(paymentOrder.getPurchaseOrderId(), approved.getPurchaseOrderId())
                || !Objects.equals(paymentOrder.getRevisionId(), approved.getId())) {
            return false;
        }
        if (StringUtils.isBlank(paymentOrder.getAccountName())
                || StringUtils.isBlank(paymentOrder.getBankName())
                || StringUtils.isBlank(paymentOrder.getAccountNo())) {
            return false;
        }
        PaymentEnum.SourceType sourceType = PaymentEnum.SourceType.ofCode(paymentOrder.getSourceType());
        if (sourceType == PaymentEnum.SourceType.REIMBURSEMENT) {
            if (reimbursement == null
                    || paymentOrder.getPaymentStage() != null
                    || !ReimbursementEnum.Type.PURCHASE.getCode().equals(reimbursement.getReimbursementType())
                    || !Objects.equals(paymentOrder.getSourceId(), reimbursement.getId())
                    || !ReimbursementEnum.SourceType.PURCHASE.getCode().equals(reimbursement.getSourceType())
                    || !Objects.equals(reimbursement.getSourceId(), approved.getPurchaseOrderId())
                    || !Objects.equals(reimbursement.getSourceRevisionId(), approved.getId())
                    || !ReimbursementEnum.Status.APPROVED.getCode().equals(reimbursement.getStatus())
                    || !Objects.equals(reimbursement.getEmployeeId(), approved.getEmployeeId())
                    || !Objects.equals(paymentOrder.getPayeeId(), reimbursement.getEmployeeId())
                    || reimbursement.getAmount() == null
                    || reimbursement.getAmount().compareTo(paymentOrder.getAmount()) != 0
                    || approved.getAdvanceAmount() == null
                    || approved.getAdvanceAmount().signum() <= 0
                    || paymentOrder.getAmount().compareTo(approved.getAdvanceAmount()) != 0) {
                return false;
            }
            return true;
        }
        if (sourceType != PaymentEnum.SourceType.PURCHASE
                || !Objects.equals(paymentOrder.getSourceId(), approved.getPurchaseOrderId())
                || !Objects.equals(paymentOrder.getPayeeId(), approved.getSupplierId())) {
            return false;
        }
        PaymentEnum.PaymentStage stage = PaymentEnum.PaymentStage.ofCode(paymentOrder.getPaymentStage());
        if (stage == null || !stage.isSupplierStage()) {
            return false;
        }
        PurchaseEnum.PaymentTerm term = PurchaseEnum.PaymentTerm.ofCode(approved.getPaymentTerm());
        if (term == null) {
            return false;
        }
        BigDecimal direct = approved.getTotalAmount().subtract(approved.getAdvanceAmount());
        if (direct.signum() <= 0) {
            return false;
        }
        if (stage == PaymentEnum.PaymentStage.DEPOSIT) {
            return term == PurchaseEnum.PaymentTerm.SPLIT
                    && approved.getDepositAmount() != null
                    && paymentOrder.getAmount().compareTo(approved.getDepositAmount()) == 0;
        }
        if (stage == PaymentEnum.PaymentStage.BALANCE) {
            BigDecimal deposit = approved.getDepositAmount() == null ? BigDecimal.ZERO : approved.getDepositAmount();
            return term == PurchaseEnum.PaymentTerm.SPLIT
                    && paymentOrder.getAmount().compareTo(direct.subtract(deposit)) == 0;
        }
        if (stage == PaymentEnum.PaymentStage.FULL) {
            return (term == PurchaseEnum.PaymentTerm.PREPAID || term == PurchaseEnum.PaymentTerm.ON_ACCEPTANCE)
                    && paymentOrder.getAmount().compareTo(direct) == 0;
        }
        return false;
    }

    /**
     * 判断付款单当前是否允许发起支付，不可执行时返回原因说明。
     */
    public String paymentBlockReason(PurchaseOrder order, PurchaseOrderRevision approved, PaymentOrder paymentOrder,
            BigDecimal netPaid, boolean hasUnknown, boolean hasPendingChange,
            ReimbursementOrder reimbursement, PurchaseOrderReceipt receipt, PurchaseOrderInvoice invoice) {
        if (order != null && order.getCancelledAt() != null) {
            return "采购单已取消";
        }
        if (!PurchaseEnum.PaymentStatus.ACTIVE.getCode().equals(paymentOrder.getStatus())) {
            return "付款单已作废";
        }
        if (hasUnknown) {
            return "存在银行结果待核对记录，请先核实原交易";
        }
        if (hasPendingChange) {
            return "采购存在待审批变更，下游付款已暂停";
        }
        boolean employeeStage = PaymentEnum.SourceType.REIMBURSEMENT.getCode().equals(paymentOrder.getSourceType());
        if (employeeStage && (reimbursement == null
                || !ReimbursementEnum.Status.APPROVED.getCode().equals(reimbursement.getStatus()))) {
            return "来源报销单尚未核对通过";
        }
        if (!this.isPaymentTargetConsistent(approved, reimbursement, paymentOrder)) {
            return "付款单版本、收款对象或来源与当前批准采购不一致";
        }
        if (!employeeStage) {
            PaymentEnum.PaymentStage stage = PaymentEnum.PaymentStage.ofCode(paymentOrder.getPaymentStage());
            if (!this.isSupplierStageConditionMet(approved, stage, receipt, invoice)) {
                return "当前付款阶段的验收或票据条件未满足";
            }
        }
        BigDecimal paid = netPaid == null ? BigDecimal.ZERO : netPaid;
        if (paid.compareTo(paymentOrder.getAmount()) >= 0) {
            return "付款单已付清";
        }
        return null;
    }

    public PurchaseChangeSnapshot snapshotRevision(PurchaseOrderRevision revision, List<PurchaseOrderItem> items, List<Long> attachmentIds) {
        PurchaseChangeSnapshot snapshot = new PurchaseChangeSnapshot();
        snapshot.setId(revision.getId());
        snapshot.setVersion(revision.getVersion());
        snapshot.setStatus(revision.getStatus());
        snapshot.setRevisionId(revision.getPreviousRevisionId());
        snapshot.setBusinessDate(revision.getBusinessDate());
        snapshot.setCounterpartyId(revision.getSupplierId());
        snapshot.setCounterpartyName(revision.getSupplierName());
        snapshot.setContactName(revision.getContactName());
        snapshot.setContactPhone(revision.getContactPhone());
        snapshot.setAccountName(revision.getAccountName());
        snapshot.setBankName(revision.getBankName());
        snapshot.setAccountNo(revision.getAccountNo());
        snapshot.setTotalAmount(revision.getTotalAmount());
        snapshot.setAdvanceAmount(revision.getAdvanceAmount());
        snapshot.setEmployeeId(revision.getEmployeeId());
        snapshot.setEmployeeName(revision.getEmployeeName());
        snapshot.setOccurredAt(revision.getAdvancedAt());
        snapshot.setPaymentTerm(revision.getPaymentTerm());
        snapshot.setDepositAmount(revision.getDepositAmount());
        snapshot.setInvoiceRequired(revision.getInvoiceRequired());
        snapshot.setReason(revision.getChangeReason() != null ? revision.getChangeReason() : revision.getRejectReason());
        snapshot.setReviewComment(revision.getReviewComment());
        snapshot.setRemark(revision.getRemark());
        snapshot.setAttachmentIds(attachmentIds);
        if (items != null) {
            List<PurchaseChangeItemSnapshot> itemSnapshots = new ArrayList<>();
            for (PurchaseOrderItem item : items) {
                PurchaseChangeItemSnapshot line = new PurchaseChangeItemSnapshot();
                line.setPurchaseItemId(item.getId());
                line.setOrderItemId(item.getOrderItemId());
                line.setSnapshotId(item.getSnapshotId());
                line.setProductName(item.getProductName());
                line.setSpecification(item.getSpecification());
                line.setUnitName(item.getUnitName());
                line.setQuantityScale(item.getQuantityScale());
                line.setQuantity(item.getQuantity());
                line.setUnitPrice(item.getUnitPrice());
                line.setLineAmount(item.getLineAmount());
                itemSnapshots.add(line);
            }
            snapshot.setItems(itemSnapshots);
        }
        return snapshot;
    }

    public PurchaseChangeSnapshot snapshotPayment(PaymentOrder paymentOrder, BigDecimal netPaid) {
        PurchaseChangeSnapshot snapshot = new PurchaseChangeSnapshot();
        snapshot.setId(paymentOrder.getId());
        snapshot.setVersion(paymentOrder.getVersion());
        snapshot.setStatus(paymentOrder.getStatus());
        snapshot.setDocumentNumber(paymentOrder.getPaymentNumber());
        snapshot.setSourceType(paymentOrder.getSourceType());
        snapshot.setRevisionId(paymentOrder.getRevisionId());
        snapshot.setStage(paymentOrder.getPaymentStage());
        snapshot.setTotalAmount(paymentOrder.getAmount());
        snapshot.setPaidAmount(netPaid == null ? BigDecimal.ZERO : netPaid);
        BigDecimal remaining = paymentOrder.getAmount().subtract(snapshot.getPaidAmount());
        snapshot.setRemainingAmount(remaining.signum() < 0 ? BigDecimal.ZERO : remaining);
        snapshot.setCounterpartyId(paymentOrder.getPayeeId());
        snapshot.setCounterpartyName(paymentOrder.getPayeeName());
        snapshot.setAccountName(paymentOrder.getAccountName());
        snapshot.setBankName(paymentOrder.getBankName());
        snapshot.setAccountNo(paymentOrder.getAccountNo());
        return snapshot;
    }

    public Map<Long, String> userNames(Collection<Long> ids) {
        Set<Long> unique = new LinkedHashSet<>();
        if (ids != null) {
            for (Long id : ids) {
                if (id != null) {
                    unique.add(id);
                }
            }
        }
        if (unique.isEmpty()) {
            return Map.of();
        }
        Map<Long, String> map = new HashMap<>();
        for (SysUser user : sysUserMapper.selectByIds(unique)) {
            String name = StringUtils.isNotBlank(user.getRealName()) ? user.getRealName() : user.getUsername();
            map.put(user.getId(), name);
        }
        return map;
    }

    public String userName(Long userId) {
        if (userId == null) {
            return null;
        }
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            return null;
        }
        return StringUtils.isNotBlank(user.getRealName()) ? user.getRealName() : user.getUsername();
    }

    public Set<Long> collectOrderRevisionAttachments(Long purchaseOrderId, IPurchaseAttachmentService attachments) {
        LambdaQueryWrapper<PurchaseOrderRevision> query = Wrappers.lambdaQuery();
        query.eq(PurchaseOrderRevision::getPurchaseOrderId, purchaseOrderId);
        List<PurchaseOrderRevision> revisions = purchaseOrderRevisionMapper.selectList(query);
        Set<Long> allowed = new HashSet<>();
        for (PurchaseOrderRevision rev : revisions) {
            allowed.addAll(attachments.listAttachmentIds(PurchaseEnum.AttachmentTarget.ADVANCE, rev.getId()));
        }
        return allowed;
    }
}
