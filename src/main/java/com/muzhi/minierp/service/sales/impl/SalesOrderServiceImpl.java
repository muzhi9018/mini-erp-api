package com.muzhi.minierp.service.sales.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.muzhi.minierp.entity.finance.OrderPayment;
import com.muzhi.minierp.entity.sales.Quotation;
import com.muzhi.minierp.entity.sales.QuotationItem;
import com.muzhi.minierp.entity.sales.SalesOrder;
import com.muzhi.minierp.entity.sales.SalesOrderItem;
import com.muzhi.minierp.entity.system.SysUser;
import com.muzhi.minierp.entity.team.Agent;
import com.muzhi.minierp.entity.team.Salesperson;
import com.muzhi.minierp.enums.CurrencyEnum;
import com.muzhi.minierp.enums.OrderEnum;
import com.muzhi.minierp.enums.TeamEnum;
import com.muzhi.minierp.exception.BusinessException;
import com.muzhi.minierp.mapper.finance.OrderPaymentMapper;
import com.muzhi.minierp.mapper.sales.QuotationItemMapper;
import com.muzhi.minierp.mapper.sales.QuotationMapper;
import com.muzhi.minierp.mapper.sales.SalesOrderItemMapper;
import com.muzhi.minierp.mapper.sales.SalesOrderMapper;
import com.muzhi.minierp.mapper.system.SysUserMapper;
import com.muzhi.minierp.mapper.team.AgentMapper;
import com.muzhi.minierp.mapper.team.SalespersonMapper;
import com.muzhi.minierp.model.SalespersonIdentity;
import com.muzhi.minierp.model.UserPrincipal;
import com.muzhi.minierp.security.SecurityUtils;
import com.muzhi.minierp.service.product.IProductSnapshotService;
import com.muzhi.minierp.service.sales.ISalesOrderService;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.product.ProductSnapshotVO;
import com.muzhi.minierp.vo.sales.SalesOrderItemVO;
import com.muzhi.minierp.vo.sales.SalesOrderVO;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * 订单正式取号、成交内容冻结、归属快照及权限范围服务。
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
@Service
@RequiredArgsConstructor
public class SalesOrderServiceImpl extends ServiceImpl<SalesOrderMapper, SalesOrder> implements ISalesOrderService {


    /**
     * 全量订单查询权限，未授权时按销售员本人范围查询。
     */
    private static final String QUERY_ALL_AUTHORITY = "sales-manager:order:query-all";

    private final QuotationMapper quotationMapper;

    private final QuotationItemMapper quotationItemMapper;

    private final SalesOrderItemMapper salesOrderItemMapper;

    private final SalespersonMapper salespersonMapper;

    private final AgentMapper agentMapper;

    private final OrderPaymentMapper orderPaymentMapper;

    private final SysUserMapper sysUserMapper;

    private final IProductSnapshotService productSnapshotService;

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public SalesOrderVO create(SalesOrderVO form) {
        SalespersonIdentity identity = SecurityUtils.getCurrentSalesperson();
        Salesperson salesperson = salespersonMapper.selectById(identity.getId());
        Assert.isNull(salesperson, "order.salesperson-not-found", "当前账号未绑定可用的销售员档案");
        boolean disabled = !TeamEnum.Status.ENABLED.getCode().equals(salesperson.getStatus());
        Assert.isTrue(disabled, "order.salesperson-disabled", "销售员档案已停用，不能创建订单");

        Quotation quotation = form.getQuotationId() == null ? null : this.lockQuotation(form);
        List<SalesOrderItem> items = quotation == null ? this.directItems(form) : this.quotationItems(quotation);
        BigDecimal total = quotation == null ? this.totalOf(items) : quotation.getTotalAmount();
        Assert.isNull(total, "order.amount-required", "订单总售价不能为空");

        SalesOrder header = new SalesOrder();
        this.applyOwnership(header, salesperson);
        header.setSource(quotation == null ? OrderEnum.Source.DIRECT.getCode() : OrderEnum.Source.QUOTATION.getCode());
        header.setQuotationId(quotation == null ? null : quotation.getId());
        this.applyContent(header, form, quotation, total);

        LocalDate numberDate = LocalDate.now();
        super.baseMapper.lockDailySequence(numberDate);
        Integer maximum = super.baseMapper.selectMaxDailySequence(numberDate);
        short sequence = SalesOrderServiceImpl.nextSequence(maximum);
        CurrencyEnum currency = CurrencyEnum.ofCode(header.getCurrency());
        header.setOrderNumber(SalesOrderServiceImpl.formatOrderNumber(numberDate, sequence, currency));
        header.setNumberDate(numberDate);
        header.setDailySequence(sequence);
        header.setId(IdWorker.getId());
        header.setIsDeleted(false);
        try {
            super.baseMapper.insert(header);
        } catch (DuplicateKeyException e) {
            if (quotation != null) {
                throw new BusinessException("order.quotation-generated", "该报价已生成订单，请刷新后确认", e);
            }
            throw e;
        }
        for (SalesOrderItem item : items) {
            item.setId(IdWorker.getId());
            item.setOrderId(header.getId());
            item.setIsDeleted(false);
            salesOrderItemMapper.insert(item);
        }
        if (quotation != null) {
            this.markQuotationGenerated(quotation);
        }
        return this.detail(header.getId());
    }

    /**
     * 编号日行锁取得后计算下一个流水，两种币种共用每日 1～999。
     */
    private static short nextSequence(Integer maximum) {
        int dailyLimit = 999;
        Assert.isTrue(maximum != null && maximum >= dailyLimit, "order.number-exhausted", "今日正式订单号已用完");
        return maximum == null ? 1 : (short) (maximum + 1);
    }

    /**
     * 按订单币种格式化台北日期和流水号。
     */
    static String formatOrderNumber(LocalDate date, short sequence, CurrencyEnum currency) {
        if (currency == CurrencyEnum.TWD) {
            int republicYear = date.getYear() - 1911;
            return String.format(Locale.ROOT, "SO-%d%02d%02d-%03d", republicYear,
                    date.getMonthValue(), date.getDayOfMonth(), sequence);
        }
        return String.format(Locale.ROOT, "SO-%04d%02d%02d-%03d", date.getYear(),
                date.getMonthValue(), date.getDayOfMonth(), sequence);
    }

    /**
     * 报价转单先锁定报价并核对归属、转单状态和版本。
     */
    private Quotation lockQuotation(SalesOrderVO form) {
        Quotation quotation = quotationMapper.selectForUpdate(form.getQuotationId());
        Assert.isNull(quotation, "order.quotation-not-found", "报价不存在或已删除");
        UserPrincipal user = SecurityUtils.getCurrentUser();
        boolean notOwner = user == null || !user.getId().equals(quotation.getOwnerUserId());
        Assert.isTrue(notOwner, "order.quotation-not-found", "报价不存在或已删除");
        Assert.isTrue(Boolean.TRUE.equals(quotation.getOrderGenerated()), "order.quotation-generated",
                "该报价已生成订单，请刷新后确认");
        boolean versionConflict = !Objects.equals(quotation.getVersion(), form.getQuotationVersion());
        Assert.isTrue(versionConflict, "order.quotation-version-conflict", "报价已更新，请重新读取后确认");
        return quotation;
    }

    /**
     * 直接建单逐行冻结当前商品快照或保存手动录入内容。
     */
    private List<SalesOrderItem> directItems(SalesOrderVO form) {
        List<SalesOrderItemVO> inputs = form.getItems();
        List<SalesOrderItem> items = new ArrayList<>();
        for (int index = 0; index < inputs.size(); index++) {
            int position = index + 1;
            SalesOrderItemVO input = inputs.get(index);
            SalesOrderItem item = new SalesOrderItem();
            item.setSortOrder(index);
            item.setRemark(input.getRemark());
            item.setQuantity(input.getQuantity().stripTrailingZeros());
            item.setUnitPrice(input.getUnitPrice());
            if (input.getSkuId() != null) {
                ProductSnapshotVO snapshot = productSnapshotService.getOrCreate(
                        input.getSkuId(), input.getProductVersion(), input.getSkuVersion());
                int quantityScale = snapshot.getQuantityScale() == null ? 0 : snapshot.getQuantityScale();
                boolean scaleExceeded = item.getQuantity().stripTrailingZeros().scale() > quantityScale;
                Assert.isTrue(scaleExceeded, "order.quantity-scale",
                        "第 {0} 行的数量最多支持 {1} 位小数", position, quantityScale);
                item.setItemSource(OrderEnum.ItemSource.SKU.getCode());
                item.setSnapshotId(snapshot.getId());
            } else {
                item.setItemSource(OrderEnum.ItemSource.MANUAL.getCode());
                item.setProductName(input.getProductName().strip());
                item.setSpecification(input.getSpecification());
                item.setUnitName(input.getUnitName());
            }
            BigDecimal original = this.roundAmount(item.getUnitPrice().multiply(item.getQuantity()));
            item.setOriginalAmount(original);
            item.setLineAmount(original);
            items.add(item);
        }
        return items;
    }

    /**
     * 报价转单完整沿用原快照、数量和两级优惠，不按当前参考价重算。
     */
    private List<SalesOrderItem> quotationItems(Quotation quotation) {
        LambdaQueryWrapper<QuotationItem> query = Wrappers.lambdaQuery();
        query.eq(QuotationItem::getQuotationId, quotation.getId());
        query.orderByAsc(QuotationItem::getSortOrder, QuotationItem::getId);
        List<QuotationItem> sourceItems = quotationItemMapper.selectList(query);
        Assert.isEmpty(sourceItems, "order.quotation-empty", "来源报价没有商品明细");
        List<SalesOrderItem> items = new ArrayList<>();
        int sortOrder = 0;
        for (QuotationItem source : sourceItems) {
            SalesOrderItem item = new SalesOrderItem();
            item.setItemSource(OrderEnum.ItemSource.SKU.getCode());
            item.setSnapshotId(source.getSnapshotId());
            item.setQuotationItemId(source.getId());
            item.setQuantity(source.getQuantity());
            item.setUnitPrice(source.getUnitPrice());
            item.setOriginalAmount(source.getOriginalAmount());
            item.setDiscountRate(source.getDiscountRate());
            item.setDiscountedAmount(source.getDiscountedAmount());
            item.setLineAmount(source.getLineAmount());
            item.setRemark(source.getRemark());
            item.setSortOrder(sortOrder);
            items.add(item);
            sortOrder++;
        }
        return items;
    }

    /**
     * 冻结下单时的销售员、代理及三个比例快照，无代理时三项代理字段同时为空。
     */
    private void applyOwnership(SalesOrder header, Salesperson salesperson) {
        header.setSalespersonId(salesperson.getId());
        header.setSalespersonName(salesperson.getName());
        Assert.isNull(salesperson.getCommissionRate(), "order.commission-missing", "销售员提成比例缺失，请先维护销售员档案");
        header.setSalespersonCommissionRate(salesperson.getCommissionRate());
        if (salesperson.getAgentId() == null) {
            header.setAgentId(null);
            header.setAgentName(null);
            header.setAgentCommissionShareRate(null);
            header.setAgentProfitShareRate(null);
            return;
        }
        Agent agent = agentMapper.selectById(salesperson.getAgentId());
        Assert.isNull(agent, "order.agent-not-found", "下单代理档案不存在");
        boolean rateMissing = salesperson.getAgentCommissionShareRate() == null
                || salesperson.getAgentProfitShareRate() == null;
        Assert.isTrue(rateMissing, "order.agent-rate-missing", "代理分配比例缺失，请先维护销售员档案");
        header.setAgentId(agent.getId());
        header.setAgentName(agent.getName());
        header.setAgentCommissionShareRate(salesperson.getAgentCommissionShareRate());
        header.setAgentProfitShareRate(salesperson.getAgentProfitShareRate());
    }

    /**
     * 写入订单本单资料并计算税金和初始状态，报价转单的币种与售价以报价为准。
     */
    private void applyContent(SalesOrder header, SalesOrderVO form, Quotation quotation, BigDecimal total) {
        boolean converted = quotation != null;
        header.setCustomerName(form.getCustomerName().strip());
        // 报价转单时请求未提交的客户、收货和备注沿用原报价，提交值用于核对修正。
        header.setContactName(converted && form.getContactName() == null
                ? quotation.getContactName() : form.getContactName());
        header.setContactPhone(converted && form.getContactPhone() == null
                ? quotation.getContactPhone() : form.getContactPhone());
        header.setShippingRecipient(form.getShippingRecipient());
        header.setShippingPhone(form.getShippingPhone());
        header.setShippingAddress(converted && form.getShippingAddress() == null
                ? quotation.getShippingAddress() : form.getShippingAddress());
        header.setRemark(converted && form.getRemark() == null ? quotation.getRemark() : form.getRemark());
        header.setPaymentMethod(form.getPaymentMethod());
        header.setCurrency(quotation == null ? form.getCurrency() : quotation.getCurrency());
        header.setTotalAmount(total);

        OrderEnum.InvoiceType invoiceType = form.getInvoiceType() == null
                ? OrderEnum.InvoiceType.NONE
                : OrderEnum.InvoiceType.ofCode(form.getInvoiceType());
        Assert.isNull(invoiceType, "order.invoice-type-invalid", "开票方式必须为不开票、按税金点或直接税额");
        header.setInvoiceType(invoiceType.getCode());
        if (invoiceType == OrderEnum.InvoiceType.TAX_RATE) {
            header.setTaxRate(form.getTaxRate());
        } else {
            header.setTaxRate(null);
        }
        BigDecimal taxAmount = SalesOrderServiceImpl.taxAmount(
                invoiceType, total, form.getTaxRate(), form.getTaxAmount());
        header.setTaxAmount(taxAmount);

        BigDecimal receivable = total.add(taxAmount);
        OrderEnum.Status status = receivable.signum() <= 0
                ? OrderEnum.Status.PENDING_COMPLETION
                : OrderEnum.Status.RECEIVING;
        header.setStatus(status.getCode());
    }

    /**
     * 不开票税金为 0；按税金点使用订单币种四舍五入至两位；直接税额沿用填写值。
     */
    static BigDecimal taxAmount(OrderEnum.InvoiceType type, BigDecimal total, BigDecimal rate, BigDecimal amount) {
        return switch (type) {
            case NONE -> BigDecimal.ZERO;
            case TAX_RATE -> total.multiply(rate).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            case TAX_AMOUNT -> amount;
        };
    }

    /**
     * 报价、订单和转单状态在同一事务提交，唯一索引兜底并发重复建单。
     */
    private void markQuotationGenerated(Quotation quotation) {
        LambdaUpdateWrapper<Quotation> update = Wrappers.lambdaUpdate();
        update.eq(Quotation::getId, quotation.getId());
        update.eq(Quotation::getOrderGenerated, false);
        update.set(Quotation::getOrderGenerated, true);
        update.set(Quotation::getVersion, Math.incrementExact(quotation.getVersion()));
        Quotation audit = new Quotation();
        int updated = quotationMapper.update(audit, update);
        Assert.isTrue(updated != 1, "order.quotation-generated", "该报价已生成订单，请刷新后确认");
    }

    private BigDecimal totalOf(List<SalesOrderItem> items) {
        BigDecimal total = BigDecimal.ZERO;
        for (SalesOrderItem item : items) {
            total = total.add(item.getLineAmount());
        }
        return total;
    }

    @Override
    public IPage<SalesOrderVO> list(SalesOrderVO query, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<SalesOrder> criteria = Wrappers.lambdaQuery();
        if (!this.hasAuthority(QUERY_ALL_AUTHORITY)) {
            SalespersonIdentity identity = SecurityUtils.getCurrentSalesperson();
            criteria.eq(SalesOrder::getSalespersonId, identity.getId());
        }
        String orderNumber = StringUtils.trimToNull(query.getOrderNumber());
        if (orderNumber != null) {
            criteria.like(SalesOrder::getOrderNumber, orderNumber);
        }
        String customerName = StringUtils.trimToNull(query.getCustomerName());
        if (customerName != null) {
            criteria.like(SalesOrder::getCustomerName, customerName);
        }
        criteria.eq(query.getStatus() != null, SalesOrder::getStatus, query.getStatus());
        criteria.eq(query.getCurrency() != null, SalesOrder::getCurrency, query.getCurrency());
        criteria.eq(query.getPaymentMethod() != null, SalesOrder::getPaymentMethod, query.getPaymentMethod());
        criteria.eq(query.getSalespersonId() != null, SalesOrder::getSalespersonId, query.getSalespersonId());
        criteria.eq(query.getAgentId() != null, SalesOrder::getAgentId, query.getAgentId());
        if (query.getCreatedFrom() != null) {
            OffsetDateTime from = query.getCreatedFrom().atStartOfDay(ZoneId.systemDefault()).toOffsetDateTime();
            criteria.ge(SalesOrder::getGmtCreate, from);
        }
        if (query.getCreatedTo() != null) {
            LocalDate nextDay = query.getCreatedTo().plusDays(1);
            OffsetDateTime until = nextDay.atStartOfDay(ZoneId.systemDefault()).toOffsetDateTime();
            criteria.lt(SalesOrder::getGmtCreate, until);
        }
        criteria.orderByDesc(SalesOrder::getGmtCreate, SalesOrder::getId);
        Page<SalesOrder> page = new Page<>(pageNum, pageSize);
        Page<SalesOrder> result = super.baseMapper.selectPage(page, criteria);
        List<SalesOrderVO> views = new ArrayList<>();
        for (SalesOrder order : result.getRecords()) {
            views.add(this.orderView(order));
        }
        this.applyPaymentTotals(views);
        Page<SalesOrderVO> viewPage = new Page<>(pageNum, pageSize, result.getTotal());
        viewPage.setRecords(views);
        return viewPage;
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public SalesOrderVO detail(Long id) {
        SalesOrder header = this.requireReadable(id);
        SalesOrderVO view = this.orderView(header);
        view.setItems(this.readItems(id));
        view.setCreatorName(this.creatorName(header.getCreateUser()));
        this.applyQuotationNumber(view, header);
        List<SalesOrderVO> views = List.of(view);
        this.applyPaymentTotals(views);
        return view;
    }

    private String creatorName(Long userId) {
        if (userId == null) {
            return null;
        }
        SysUser user = sysUserMapper.selectById(userId);
        return user == null ? null : user.getUsername();
    }

    private void applyQuotationNumber(SalesOrderVO view, SalesOrder order) {
        if (order.getQuotationId() == null) {
            return;
        }
        Quotation quotation = quotationMapper.selectById(order.getQuotationId());
        if (quotation != null) {
            view.setQuotationNumber(quotation.getQuoteNumber());
        }
    }

    @Override
    public SalesOrder lockOrder(Long id) {
        SalesOrder order = super.baseMapper.selectForUpdate(id);
        Assert.isNull(order, "order.not-found", "订单不存在或已删除");
        this.checkReadable(order);
        return order;
    }

    @Override
    public SalesOrder requireReadable(Long id) {
        SalesOrder order = super.baseMapper.selectById(id);
        Assert.isNull(order, "order.not-found", "订单不存在或已删除");
        this.checkReadable(order);
        return order;
    }

    private void checkReadable(SalesOrder order) {
        if (this.hasAuthority(QUERY_ALL_AUTHORITY)) {
            return;
        }
        SalespersonIdentity identity = SecurityUtils.getCurrentSalesperson();
        boolean own = identity.getId().equals(order.getSalespersonId());
        Assert.isTrue(!own, "order.not-found", "订单不存在或已删除");
    }

    @Override
    public void refreshPaymentStatus(SalesOrder order) {
        boolean completed = OrderEnum.Status.COMPLETED.getCode().equals(order.getStatus());
        if (completed) {
            return;
        }
        BigDecimal effective = orderPaymentMapper.selectAmountTotal(order.getId(), OrderEnum.PaymentStatus.EFFECTIVE.getCode());
        BigDecimal received = effective == null ? BigDecimal.ZERO : effective;
        BigDecimal receivable = order.getTotalAmount().add(order.getTaxAmount());
        OrderEnum.Status target = received.compareTo(receivable) >= 0
                ? OrderEnum.Status.PENDING_COMPLETION
                : OrderEnum.Status.RECEIVING;
        if (target.getCode().equals(order.getStatus())) {
            return;
        }
        LambdaUpdateWrapper<SalesOrder> update = Wrappers.lambdaUpdate();
        update.eq(SalesOrder::getId, order.getId());
        update.set(SalesOrder::getStatus, target.getCode());
        SalesOrder audit = new SalesOrder();
        super.baseMapper.update(audit, update);
        order.setStatus(target.getCode());
    }

    /**
     * 列表一次读取整页订单的已生效与待审核收款合计。
     */
    private void applyPaymentTotals(List<SalesOrderVO> views) {
        if (views.isEmpty()) {
            return;
        }
        List<Long> orderIds = views.stream().map(SalesOrderVO::getId).toList();
        List<OrderPayment> effective = orderPaymentMapper.selectAmountTotals(orderIds,
                OrderEnum.PaymentStatus.EFFECTIVE.getCode());
        List<OrderPayment> pending = orderPaymentMapper.selectAmountTotals(orderIds,
                OrderEnum.PaymentStatus.PENDING.getCode());
        Map<Long, BigDecimal> effectiveMap = SalesOrderServiceImpl.amountMap(effective);
        Map<Long, BigDecimal> pendingMap = SalesOrderServiceImpl.amountMap(pending);
        for (SalesOrderVO view : views) {
            view.setReceivableAmount(view.getTotalAmount().add(view.getTaxAmount()));
            view.setEffectivePaymentAmount(effectiveMap.getOrDefault(view.getId(), BigDecimal.ZERO));
            view.setPendingPaymentAmount(pendingMap.getOrDefault(view.getId(), BigDecimal.ZERO));
        }
    }

    private static Map<Long, BigDecimal> amountMap(List<OrderPayment> totals) {
        Map<Long, BigDecimal> amounts = new HashMap<>();
        for (OrderPayment total : totals) {
            amounts.put(total.getOrderId(), total.getAmount());
        }
        return amounts;
    }

    private SalesOrderVO orderView(SalesOrder order) {
        SalesOrderVO view = BeanConvertUtils.convert(order, SalesOrderVO.class);
        view.setReceivableAmount(order.getTotalAmount().add(order.getTaxAmount()));
        return view;
    }

    /**
     * 系统商品行读取冻结快照，手动录入行只使用本单保存的文本。
     */
    private List<SalesOrderItemVO> readItems(Long orderId) {
        LambdaQueryWrapper<SalesOrderItem> query = Wrappers.lambdaQuery();
        query.eq(SalesOrderItem::getOrderId, orderId);
        query.orderByAsc(SalesOrderItem::getSortOrder, SalesOrderItem::getId);
        List<SalesOrderItem> items = salesOrderItemMapper.selectList(query);
        List<SalesOrderItemVO> views = new ArrayList<>();
        for (SalesOrderItem item : items) {
            SalesOrderItemVO view = BeanConvertUtils.convert(item, SalesOrderItemVO.class);
            if (item.getSnapshotId() != null) {
                ProductSnapshotVO snapshot = productSnapshotService.readForDocument(item.getSnapshotId());
                view.setSnapshot(snapshot);
                view.setSkuId(snapshot.getSourceSkuId());
            }
            views.add(view);
        }
        return views;
    }

    /**
     * 行金额及订单金额四舍五入至两位，并限制在数据库金额精度内。
     */
    private BigDecimal roundAmount(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }


    private boolean hasAuthority(String authority) {
        UserPrincipal user = SecurityUtils.getCurrentUser();
        if (user == null) {
            throw new AccessDeniedException("order.authentication-required");
        }
        return user.getAuthorities().stream().anyMatch(item -> authority.equals(item.getAuthority()));
    }
}
