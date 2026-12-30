package com.muzhi.minierp.service.sales.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.muzhi.minierp.entity.finance.PaymentOrder;
import com.muzhi.minierp.entity.finance.SalesOrderPayment;
import com.muzhi.minierp.entity.finance.FundTransaction;
import com.muzhi.minierp.entity.finance.SalesOrderCompletion;
import com.muzhi.minierp.entity.finance.SalesOrderPostingFailure;
import com.muzhi.minierp.entity.sales.Quotation;
import com.muzhi.minierp.entity.sales.QuotationItem;
import com.muzhi.minierp.entity.sales.SalesOrder;
import com.muzhi.minierp.entity.sales.SalesOrderItem;
import com.muzhi.minierp.entity.sales.SalesOrderProblem;
import com.muzhi.minierp.entity.sales.SalesOrderProblemRevision;
import com.muzhi.minierp.entity.system.SysUser;
import com.muzhi.minierp.entity.team.Agent;
import com.muzhi.minierp.entity.team.Salesperson;
import com.muzhi.minierp.enums.CurrencyEnum;
import com.muzhi.minierp.enums.DefaultRoleEnum;
import com.muzhi.minierp.enums.FinanceEnum;
import com.muzhi.minierp.enums.OrderEnum;
import com.muzhi.minierp.enums.PaymentEnum;
import com.muzhi.minierp.enums.ProblemEnum;
import com.muzhi.minierp.enums.TeamEnum;
import com.muzhi.minierp.exception.BusinessException;
import com.muzhi.minierp.mapper.finance.PaymentOrderMapper;
import com.muzhi.minierp.mapper.finance.SalesOrderPaymentMapper;
import com.muzhi.minierp.mapper.finance.FundTransactionMapper;
import com.muzhi.minierp.mapper.finance.SalesOrderCompletionMapper;
import com.muzhi.minierp.mapper.finance.SalesOrderPostingFailureMapper;
import com.muzhi.minierp.mapper.sales.QuotationItemMapper;
import com.muzhi.minierp.mapper.sales.QuotationMapper;
import com.muzhi.minierp.mapper.sales.SalesOrderItemMapper;
import com.muzhi.minierp.mapper.sales.SalesOrderMapper;
import com.muzhi.minierp.mapper.sales.SalesOrderProblemMapper;
import com.muzhi.minierp.mapper.sales.SalesOrderProblemRevisionMapper;
import com.muzhi.minierp.mapper.system.SysUserMapper;
import com.muzhi.minierp.mapper.team.AgentMapper;
import com.muzhi.minierp.mapper.team.SalespersonMapper;
import com.muzhi.minierp.model.SalespersonIdentity;
import com.muzhi.minierp.model.UserPrincipal;
import com.muzhi.minierp.model.finance.PaymentNetStats;
import com.muzhi.minierp.model.sales.OrderProblemMetric;
import com.muzhi.minierp.model.sales.SalesOrderChangeSnapshot;
import com.muzhi.minierp.security.SecurityUtils;
import com.muzhi.minierp.service.product.IProductSnapshotService;
import com.muzhi.minierp.service.sales.ISalesOrderService;
import com.muzhi.minierp.service.sales.SalesOrderChangeRecorder;
import com.muzhi.minierp.service.sales.SubmissionHash;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.product.ProductSnapshotVO;
import com.muzhi.minierp.vo.sales.SalesOrderChangeVO;
import com.muzhi.minierp.vo.sales.SalesOrderItemVO;
import com.muzhi.minierp.vo.sales.SalesOrderProblemSummaryVO;
import com.muzhi.minierp.vo.sales.SalesOrderStatVO;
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
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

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
    private static final String QUERY_ALL_AUTHORITY = "sales-manager:sales-order:query-all";

    private final SalesOrderChangeRecorder changes;

    private final QuotationMapper quotationMapper;

    private final QuotationItemMapper quotationItemMapper;

    private final SalesOrderItemMapper salesOrderItemMapper;

    private final SalespersonMapper salespersonMapper;

    private final AgentMapper agentMapper;

    private final SalesOrderPaymentMapper salesOrderPaymentMapper;

    private final SysUserMapper sysUserMapper;

    private final IProductSnapshotService productSnapshotService;

    private final SalesOrderCompletionMapper salesOrderCompletionMapper;

    private final SalesOrderPostingFailureMapper salesOrderPostingFailureMapper;

    private final FundTransactionMapper fundTransactionMapper;

    private final SalesOrderProblemMapper salesOrderProblemMapper;

    private final SalesOrderProblemRevisionMapper salesOrderProblemRevisionMapper;

    private final PaymentOrderMapper paymentOrderMapper;

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public SalesOrderVO create(SalesOrderVO form) {
        SecurityUtils.getCurrentSalesperson();
        UserPrincipal user = SecurityUtils.getCurrentUser();
        Long userId = user.getId();
        super.baseMapper.lockRequest(userId, form.getRequestId());
        String hash = SubmissionHash.digest(form);
        LambdaQueryWrapper<SalesOrder> retry = Wrappers.lambdaQuery();
        retry.eq(SalesOrder::getCreateUser, userId);
        retry.eq(SalesOrder::getRequestId, form.getRequestId());
        SalesOrder previous = super.baseMapper.selectOne(retry);
        if (previous != null) {
            this.checkReadable(previous);
            Assert.isTrue(!hash.equals(previous.getRequestHash()), "order.request-conflict", "该提交标识已用于其他内容");
            return this.detail(previous.getId());
        }

        SalesOrder header = this.ownership();
        header.setRequestId(form.getRequestId());
        header.setRequestHash(hash);
        header.setCreateRoleCode(user.getRoleCode());
        Quotation quotation = form.getQuotationId() == null ? null : this.lockQuotation(form);
        if (quotation != null) {
            header.setQuotationVersion(quotation.getVersion());
        }
        List<SalesOrderItem> items = quotation == null ? this.directItems(form) : this.quotationItems(quotation);
        BigDecimal originalAmount;
        BigDecimal subtotalAmount;
        BigDecimal discountRate;
        BigDecimal discountedAmount;
        BigDecimal total;
        if (quotation == null) {
            originalAmount = this.originalTotalOf(items);
            this.checkAmountRange(originalAmount);
            subtotalAmount = this.totalOf(items);
            this.checkAmountRange(subtotalAmount);
            discountRate = form.getDiscountRate();
            BigDecimal rawDiscounted = form.getDiscountedAmount();
            discountedAmount = rawDiscounted == null ? null : this.roundAmount(rawDiscounted);
            total = this.afterDiscount(subtotalAmount, discountRate, rawDiscounted, 0);
        } else {
            originalAmount = quotation.getOriginalAmount();
            subtotalAmount = quotation.getSubtotalAmount();
            discountRate = quotation.getDiscountRate();
            discountedAmount = quotation.getDiscountedAmount();
            total = quotation.getTotalAmount();
        }
        Assert.isNull(originalAmount, "order.amount-required", "订单总售价不能为空");
        Assert.isNull(subtotalAmount, "order.amount-required", "订单总售价不能为空");
        Assert.isNull(total, "order.amount-required", "订单总售价不能为空");
        this.checkAmountRange(originalAmount);
        this.checkAmountRange(subtotalAmount);
        this.checkAmountRange(total);
        header.setSource(quotation == null ? OrderEnum.Source.DIRECT.getCode() : OrderEnum.Source.QUOTATION.getCode());
        header.setQuotationId(quotation == null ? null : quotation.getId());
        header.setOriginalAmount(originalAmount);
        header.setSubtotalAmount(subtotalAmount);
        header.setDiscountRate(discountRate);
        header.setDiscountedAmount(discountedAmount);
        this.applyContent(header, form, quotation, total);

        LocalDate numberDate = LocalDate.now(ZoneId.of("Asia/Taipei"));
        super.baseMapper.lockDailySequence(numberDate);
        Integer maximum = super.baseMapper.selectMaxDailySequence(numberDate);
        int sequence = SalesOrderServiceImpl.nextSequence(maximum);
        CurrencyEnum currency = CurrencyEnum.ofCode(header.getCurrency());
        header.setOrderNumber(SalesOrderServiceImpl.formatOrderNumber(numberDate, sequence, currency));
        header.setNumberDate(numberDate);
        header.setDailySequence(sequence);
        header.setId(IdWorker.getId());
        header.setVersion(0);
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
     * 预览与正式保存共用归属判断，保存事务持有档案共享锁直到提交。
     */
    private SalesOrder ownership() {
        SalespersonIdentity identity = SecurityUtils.getCurrentSalesperson();
        LambdaQueryWrapper<Salesperson> query = Wrappers.lambdaQuery();
        query.eq(Salesperson::getId, identity.getId());
        query.eq(Salesperson::getUserId, SecurityUtils.getCurrentUser().getId());
        query.last("FOR SHARE");
        Salesperson salesperson = salespersonMapper.selectOne(query);
        Assert.isNull(salesperson, "order.salesperson-not-found", "当前账号未绑定可用的销售员档案");
        boolean disabled = !TeamEnum.Status.ENABLED.getCode().equals(salesperson.getStatus());
        Assert.isTrue(disabled, "order.salesperson-disabled", "销售员档案已停用，不能创建订单");

        SalesOrder header = new SalesOrder();
        this.applyOwnership(header, salesperson);
        return header;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalesOrderVO previewOwnership() {
        SalesOrder header = this.ownership();
        return BeanConvertUtils.convert(header, SalesOrderVO.class);
    }

    /**
     * 正式订单超过三位后继续递增。
     */
    static int nextSequence(Integer maximum) {
        int dailyLimit = Integer.MAX_VALUE;
        Assert.isTrue(maximum != null && maximum >= dailyLimit, "order.number-exhausted", "今日正式订单号已用完");
        return maximum == null ? 1 : maximum + 1;
    }

    /**
     * 按订单币种格式化台北日期和流水号。
     */
    static String formatOrderNumber(LocalDate date, int sequence, CurrencyEnum currency) {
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
            BigDecimal unrounded = item.getUnitPrice().multiply(item.getQuantity());
            BigDecimal original = this.roundAmount(unrounded);
            this.checkAmountRange(original);
            BigDecimal lineRate = input.getDiscountRate();
            BigDecimal rawLineDiscounted = input.getDiscountedAmount();
            BigDecimal lineAmount = this.afterDiscount(original, lineRate, rawLineDiscounted, position);
            item.setOriginalAmount(original);
            item.setDiscountRate(lineRate);
            item.setDiscountedAmount(rawLineDiscounted == null ? null : this.roundAmount(rawLineDiscounted));
            item.setLineAmount(lineAmount);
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
        header.setSalespersonVersion(salesperson.getVersion());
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
        LambdaQueryWrapper<Agent> query = Wrappers.lambdaQuery();
        query.eq(Agent::getId, salesperson.getAgentId());
        query.eq(Agent::getStatus, TeamEnum.Status.ENABLED.getCode());
        query.last("FOR SHARE");
        Agent agent = agentMapper.selectOne(query);
        if (agent == null) {
            return;
        }
        header.setAgentVersion(agent.getVersion());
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
        String customer = converted && form.getCustomerName() == null ? quotation.getCustomerName() : form.getCustomerName();
        header.setCustomerName(StringUtils.trimToNull(customer));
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
        Quotation audit = new Quotation();
        audit.setVersion(quotation.getVersion());
        int updated = quotationMapper.update(audit, update);
        Assert.isTrue(updated != 1, "order.quotation-generated", "该报价已生成订单，请刷新后确认");
    }

    private BigDecimal originalTotalOf(List<SalesOrderItem> items) {
        BigDecimal total = BigDecimal.ZERO;
        for (SalesOrderItem item : items) {
            total = total.add(item.getOriginalAmount());
        }
        return total;
    }

    private BigDecimal totalOf(List<SalesOrderItem> items) {
        BigDecimal total = BigDecimal.ZERO;
        for (SalesOrderItem item : items) {
            total = total.add(item.getLineAmount());
        }
        return total;
    }

    /**
     * 计算优惠后的金额，位置为 0 时表示整单。
     */
    private BigDecimal afterDiscount(BigDecimal before, BigDecimal rate, BigDecimal fixed, int position) {
        if (rate != null) {
            BigDecimal discounted = before.multiply(rate).movePointLeft(2);
            return this.roundAmount(discounted);
        }
        if (fixed == null) {
            return before;
        }
        if (position == 0) {
            Assert.isTrue(fixed.compareTo(before) > 0, "order.discount-exceeds-amount",
                    "整单优惠后金额不能超过整单优惠前金额");
        } else {
            Assert.isTrue(fixed.compareTo(before) > 0, "order.line-discount-exceeds-amount",
                    "第 {0} 行的优惠后金额不能超过该行原价", position);
        }
        return this.roundAmount(fixed);
    }

    /**
     * 数据库金额上界为 14 位整数。
     */
    private void checkAmountRange(BigDecimal amount) {
        boolean overflow = amount.compareTo(CurrencyEnum.AMOUNT_UPPER_EXCLUSIVE) >= 0;
        Assert.isTrue(overflow, "order.amount-overflow", "订单金额超出支持范围");
    }

    @Override
    public IPage<SalesOrderVO> list(SalesOrderVO query, Integer pageNum, Integer pageSize) {
        SalesOrderVO filter = query == null ? new SalesOrderVO() : query;
        boolean readAll = this.canReadAll();
        Long scopeAgentId = null;
        Long scopeSalespersonId = null;
        if (!readAll) {
            if (SecurityUtils.currentRole() == DefaultRoleEnum.AGENT) {
                scopeAgentId = this.currentAgentId();
            } else {
                scopeSalespersonId = this.currentSalespersonId();
            }
        }
        String orderNumber = StringUtils.trimToNull(filter.getOrderNumber());
        String customerName = StringUtils.trimToNull(filter.getCustomerName());
        OffsetDateTime createdFromTime = this.startOfDay(filter.getCreatedFrom());
        OffsetDateTime createdToExclusive = this.nextDayStart(filter.getCreatedTo());
        Page<SalesOrder> page = new Page<>(pageNum, pageSize);
        IPage<SalesOrder> result = super.baseMapper.selectOrderPage(
                page, filter, readAll, scopeSalespersonId, scopeAgentId,
                orderNumber, customerName, createdFromTime, createdToExclusive);
        List<SalesOrderVO> views = new ArrayList<>();
        for (SalesOrder order : result.getRecords()) {
            views.add(this.orderView(order));
        }
        this.applyPaymentTotals(views);
        this.enrichCompletionSummaries(views);
        this.enrichProblemSummaries(views, false);
        Page<SalesOrderVO> viewPage = new Page<>(pageNum, pageSize, result.getTotal());
        viewPage.setRecords(views);
        return viewPage;
    }

    @Override
    public SalesOrderStatVO stat(SalesOrderVO query) {
        SalesOrderVO filter = query == null ? new SalesOrderVO() : query;
        boolean readAll = this.canReadAll();
        Long scopeAgentId = null;
        Long scopeSalespersonId = null;
        if (!readAll) {
            if (SecurityUtils.currentRole() == DefaultRoleEnum.AGENT) {
                scopeAgentId = this.currentAgentId();
            } else {
                scopeSalespersonId = this.currentSalespersonId();
            }
        }
        String orderNumber = StringUtils.trimToNull(filter.getOrderNumber());
        String customerName = StringUtils.trimToNull(filter.getCustomerName());
        OffsetDateTime createdFromTime = this.startOfDay(filter.getCreatedFrom());
        OffsetDateTime createdToExclusive = this.nextDayStart(filter.getCreatedTo());
        SalesOrderStatVO stat = super.baseMapper.selectOrderStat(
                filter, readAll, scopeSalespersonId, scopeAgentId,
                orderNumber, customerName, createdFromTime, createdToExclusive);
        if (stat == null) {
            stat = new SalesOrderStatVO();
            stat.setTotalCount(0L);
            stat.setCancelledCount(0L);
            stat.setReceivingCount(0L);
            stat.setPendingCompletionCount(0L);
            stat.setPendingPostingCount(0L);
            stat.setPostedCount(0L);
        }
        return stat;
    }

    private OffsetDateTime startOfDay(LocalDate date) {
        return date == null ? null : date.atStartOfDay(ZoneId.of("Asia/Taipei")).toOffsetDateTime();
    }

    private OffsetDateTime nextDayStart(LocalDate date) {
        return date == null ? null : date.plusDays(1).atStartOfDay(ZoneId.of("Asia/Taipei")).toOffsetDateTime();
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
        this.enrichCompletionSummaries(views);
        this.enrichProblemSummaries(views, true);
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
        view.setQuotationDiscountRate(order.getDiscountRate());
        view.setQuotationDiscountedAmount(order.getDiscountedAmount());
        Quotation quotation = quotationMapper.selectById(order.getQuotationId());
        if (quotation != null) {
            view.setQuotationNumber(quotation.getQuoteNumber());
            if (view.getQuotationDiscountRate() == null && view.getQuotationDiscountedAmount() == null) {
                view.setQuotationDiscountRate(quotation.getDiscountRate());
                view.setQuotationDiscountedAmount(quotation.getDiscountedAmount());
            }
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
        if (this.canReadAll()) {
            return;
        }
        boolean own = SecurityUtils.currentRole() == DefaultRoleEnum.AGENT
                ? this.currentAgentId().equals(order.getAgentId())
                : this.currentSalespersonId().equals(order.getSalespersonId());
        Assert.isTrue(!own, "order.not-found", "订单不存在或已删除");
    }

    @Override
    public void refreshPaymentStatus(SalesOrder order) {
        boolean completed = OrderEnum.Status.COMPLETED.getCode().equals(order.getStatus());
        if (completed || OrderEnum.Status.CANCELLED.getCode().equals(order.getStatus())) {
            return;
        }
        BigDecimal effective = salesOrderPaymentMapper.selectAmountTotal(order.getId(), OrderEnum.PaymentStatus.EFFECTIVE.getCode());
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
        audit.setVersion(order.getVersion());
        int updated = super.baseMapper.update(audit, update);
        Assert.isTrue(updated != 1, "order.version-conflict", "订单已更新，请刷新后确认");
        order.setVersion(audit.getVersion());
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
        List<SalesOrderPayment> effective = salesOrderPaymentMapper.selectAmountTotals(orderIds,
                OrderEnum.PaymentStatus.EFFECTIVE.getCode());
        List<SalesOrderPayment> pending = salesOrderPaymentMapper.selectAmountTotals(orderIds,
                OrderEnum.PaymentStatus.PENDING.getCode());
        Map<Long, BigDecimal> effectiveMap = SalesOrderServiceImpl.amountMap(effective);
        Map<Long, BigDecimal> pendingMap = SalesOrderServiceImpl.amountMap(pending);
        List<Long> cancelledIds = views.stream()
                .filter(view -> OrderEnum.Status.CANCELLED.getCode().equals(view.getStatus()))
                .map(SalesOrderVO::getId)
                .toList();
        Map<Long, BigDecimal> historical = Map.of();
        if (!cancelledIds.isEmpty()) {
            List<SalesOrderPayment> totals = salesOrderPaymentMapper.selectBeforeCancel(cancelledIds,
                    OrderEnum.PaymentStatus.EFFECTIVE.getCode());
            historical = SalesOrderServiceImpl.amountMap(totals);
        }
        for (SalesOrderVO view : views) {
            if (OrderEnum.Status.CANCELLED.getCode().equals(view.getStatus())) {
                view.setConfirmedBeforeCancel(historical.getOrDefault(view.getId(), BigDecimal.ZERO));
            }
            view.setReceivableAmount(view.getTotalAmount().add(view.getTaxAmount()));
            view.setEffectivePaymentAmount(effectiveMap.getOrDefault(view.getId(), BigDecimal.ZERO));
            view.setPendingPaymentAmount(pendingMap.getOrDefault(view.getId(), BigDecimal.ZERO));
        }
    }

    private static Map<Long, BigDecimal> amountMap(List<SalesOrderPayment> totals) {
        Map<Long, BigDecimal> amounts = new HashMap<>();
        for (SalesOrderPayment total : totals) {
            amounts.put(total.getOrderId(), total.getAmount());
        }
        return amounts;
    }

    private SalesOrderVO orderView(SalesOrder order) {
        SalesOrderVO view = BeanConvertUtils.convert(order, SalesOrderVO.class);
        view.setReceivableAmount(order.getTotalAmount().add(order.getTaxAmount()));
        return view;
    }

    private static BigDecimal scale(BigDecimal value, int scale) {
        return value == null ? null : value.setScale(scale, java.math.RoundingMode.HALF_UP);
    }

    /**
     * 批量补充列表与详情的完结入账进度，避免逐条订单查询完结详情。
     */
    private void enrichCompletionSummaries(List<SalesOrderVO> views) {
        if (views.isEmpty()) {
            return;
        }
        List<Long> orderIds = views.stream().map(SalesOrderVO::getId).toList();
        LambdaQueryWrapper<SalesOrderCompletion> completionQuery = Wrappers.lambdaQuery();
        completionQuery.in(SalesOrderCompletion::getOrderId, orderIds);
        List<SalesOrderCompletion> completions = salesOrderCompletionMapper.selectList(completionQuery);
        Map<Long, SalesOrderCompletion> byOrder = new HashMap<>();
        List<Long> completionIds = new ArrayList<>();
        List<Long> transactionIds = new ArrayList<>();
        for (SalesOrderCompletion completion : completions) {
            byOrder.put(completion.getOrderId(), completion);
            completionIds.add(completion.getId());
            if (completion.getFundTransactionId() != null) {
                transactionIds.add(completion.getFundTransactionId());
            }
        }
        Set<Long> failedCompletions = new HashSet<>();
        if (!completionIds.isEmpty()) {
            LambdaQueryWrapper<SalesOrderPostingFailure> failureQuery = Wrappers.lambdaQuery();
            failureQuery.in(SalesOrderPostingFailure::getCompletionId, completionIds);
            for (SalesOrderPostingFailure failure : salesOrderPostingFailureMapper.selectList(failureQuery)) {
                failedCompletions.add(failure.getCompletionId());
            }
        }
        Map<Long, FundTransaction> transactions = new HashMap<>();
        if (!transactionIds.isEmpty()) {
            for (FundTransaction transaction : fundTransactionMapper.selectByIds(transactionIds)) {
                transactions.put(transaction.getId(), transaction);
            }
        }
        boolean finance = SecurityUtils.isFinanceRole();
        boolean canReviseAuthority = this.hasAuthority("finance-manager:sales-order-completion:revise");
        boolean canPostAuthority = this.hasAuthority("finance-manager:sales-order-completion:post");
        for (SalesOrderVO view : views) {
            SalesOrderCompletion completion = byOrder.get(view.getId());
            if (completion == null) {
                continue;
            }
            view.setCompletionId(completion.getId());
            view.setCompletionVersion(completion.getVersion());
            view.setCompletionTime(completion.getGmtCreate());
            view.setAutoPostAt(completion.getAutoPostAt());
            view.setGrossCommission(SalesOrderServiceImpl.scale(completion.getGrossCommission(), 6));
            view.setSalespersonAmount(SalesOrderServiceImpl.scale(completion.getSalespersonAmount(), 2));
            view.setAgentAmount(SalesOrderServiceImpl.scale(completion.getAgentAmount(), 2));
            view.setFinalProfitAmount(SalesOrderServiceImpl.scale(completion.getFinalProfitAmount(), 2));
            boolean legacy = completion.getAutoPostAt() == null;
            boolean posted = completion.getFundTransactionId() != null;
            view.setPostingStatus(legacy ? FinanceEnum.CompletionPostingStatus.LEGACY.getCode()
                    : (posted ? FinanceEnum.CompletionPostingStatus.POSTED.getCode()
                    : FinanceEnum.CompletionPostingStatus.PENDING_POSTING.getCode()));
            boolean hasFailure = failedCompletions.contains(completion.getId());
            view.setHasPostingFailure(hasFailure);
            boolean pending = !legacy && !posted;
            boolean canPost = finance && pending && canPostAuthority;
            view.setCanPost(canPost);
            view.setCanRetryPosting(canPost && hasFailure);
            view.setCanRevise(finance && pending && canReviseAuthority);
            if (posted && completion.getFundTransactionId() != null) {
                FundTransaction transaction = transactions.get(completion.getFundTransactionId());
                if (transaction != null) {
                    view.setPostedAt(transaction.getPostedAt());
                    boolean auto = FinanceEnum.SYSTEM_ROLE_CODE.equals(transaction.getCreateRoleCode());
                    view.setPostingSource(auto ? FinanceEnum.PostingSource.AUTO.getCode()
                            : FinanceEnum.PostingSource.MANUAL.getCode());
                }
            }
        }
    }

    /**
     * 补充原订单只读问题单摘要、累计有效新增人民币损失与问题处理后经营结果。
     */
    private void enrichProblemSummaries(List<SalesOrderVO> views, boolean includeProblemList) {
        if (views.isEmpty()) {
            return;
        }
        List<Long> orderIds = views.stream().map(SalesOrderVO::getId).toList();
        Map<Long, OrderProblemMetric> metricByOrder = new HashMap<>();
        for (OrderProblemMetric metric : salesOrderProblemMapper.selectOrderMetrics(orderIds)) {
            metricByOrder.put(metric.getOrderId(), metric);
        }
        for (SalesOrderVO view : views) {
            OrderProblemMetric metric = metricByOrder.get(view.getId());
            int count = metric == null || metric.getProblemCount() == null ? 0 : metric.getProblemCount();
            BigDecimal newLoss = metric == null || metric.getEffectiveNewLossAmount() == null
                    ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                    : SalesOrderServiceImpl.scale(metric.getEffectiveNewLossAmount(), 2);
            view.setProblemCount(count);
            view.setEffectiveProblemNewLossAmount(newLoss);
            boolean posted = FinanceEnum.CompletionPostingStatus.POSTED.getCode().equals(view.getPostingStatus());
            if (posted && view.getFinalProfitAmount() != null) {
                view.setAdjustedOperatingResult(SalesOrderServiceImpl.scale(
                        view.getFinalProfitAmount().subtract(newLoss), 2));
            } else {
                view.setAdjustedOperatingResult(null);
            }
        }
        if (!includeProblemList || views.size() != 1) {
            return;
        }
        SalesOrderVO detail = views.get(0);
        LambdaQueryWrapper<SalesOrderProblem> problemQuery = Wrappers.lambdaQuery();
        problemQuery.eq(SalesOrderProblem::getOrderId, detail.getId());
        problemQuery.orderByDesc(SalesOrderProblem::getGmtCreate, SalesOrderProblem::getId);
        List<SalesOrderProblem> problems = salesOrderProblemMapper.selectList(problemQuery);
        if (problems.isEmpty()) {
            detail.setProblems(List.of());
            return;
        }
        List<Long> problemIds = problems.stream().map(SalesOrderProblem::getId).toList();
        LambdaQueryWrapper<SalesOrderProblemRevision> revQuery = Wrappers.lambdaQuery();
        revQuery.in(SalesOrderProblemRevision::getProblemId, problemIds);
        revQuery.in(SalesOrderProblemRevision::getStatus,
                ProblemEnum.RevisionStatus.CONFIRMED.getCode(), ProblemEnum.RevisionStatus.DRAFT.getCode());
        Map<Long, SalesOrderProblemRevision> confirmedByProblem = new HashMap<>();
        Map<Long, SalesOrderProblemRevision> draftByProblem = new HashMap<>();
        for (SalesOrderProblemRevision rev : salesOrderProblemRevisionMapper.selectList(revQuery)) {
            if (ProblemEnum.RevisionStatus.CONFIRMED.getCode().equals(rev.getStatus())) {
                confirmedByProblem.put(rev.getProblemId(), rev);
            } else if (ProblemEnum.RevisionStatus.DRAFT.getCode().equals(rev.getStatus())) {
                draftByProblem.put(rev.getProblemId(), rev);
            }
        }
        LambdaQueryWrapper<PaymentOrder> payQuery = Wrappers.lambdaQuery();
        payQuery.eq(PaymentOrder::getSourceType, PaymentEnum.SourceType.COMPENSATION.getCode());
        payQuery.in(PaymentOrder::getSourceId, problemIds);
        List<PaymentOrder> compPayments = paymentOrderMapper.selectList(payQuery);
        Map<Long, List<PaymentOrder>> paymentsByProblem = new HashMap<>();
        for (PaymentOrder p : compPayments) {
            paymentsByProblem.computeIfAbsent(p.getSourceId(), k -> new ArrayList<>()).add(p);
        }
        Map<Long, PaymentNetStats> statsByPayment = new HashMap<>();
        if (!compPayments.isEmpty()) {
            List<Long> paymentIds = compPayments.stream().map(PaymentOrder::getId).toList();
            for (PaymentNetStats stat : paymentOrderMapper.selectNetStats(paymentIds)) {
                statsByPayment.put(stat.getPaymentId(), stat);
            }
        }
        List<SalesOrderProblemSummaryVO> summaries = new ArrayList<>();
        for (SalesOrderProblem problem : problems) {
            SalesOrderProblemRevision confirmed = confirmedByProblem.get(problem.getId());
            SalesOrderProblemRevision draft = draftByProblem.get(problem.getId());
            SalesOrderProblemSummaryVO item = new SalesOrderProblemSummaryVO();
            item.setId(problem.getId());
            item.setProblemNumber(problem.getProblemNumber());
            item.setTitle(problem.getTitle());
            item.setProblemType(problem.getProblemType());
            item.setDiscoveredDate(problem.getDiscoveredDate());
            item.setStatus(problem.getStatus());
            item.setOriginalLossAmount(SalesOrderServiceImpl.scale(problem.getOriginalLossAmount(), 2));
            item.setGmtCreate(problem.getGmtCreate());
            if (confirmed != null && draft != null) {
                item.setFinanceConfirmStatus(ProblemEnum.FinanceConfirmStatus.CHANGE_PENDING.getCode());
            } else if (confirmed != null) {
                item.setFinanceConfirmStatus(ProblemEnum.FinanceConfirmStatus.CONFIRMED.getCode());
            } else {
                item.setFinanceConfirmStatus(ProblemEnum.FinanceConfirmStatus.UNCONFIRMED.getCode());
            }
            BigDecimal compTotal = BigDecimal.ZERO;
            BigDecimal dedTotal = BigDecimal.ZERO;
            if (confirmed != null) {
                item.setConfirmedLossAmount(SalesOrderServiceImpl.scale(confirmed.getLossAmount(), 2));
                item.setNewLossAmount(SalesOrderServiceImpl.scale(confirmed.getNewLossAmount(), 2));
                compTotal = confirmed.getCompensationAmount() == null ? BigDecimal.ZERO : confirmed.getCompensationAmount();
                dedTotal = confirmed.getDeductionAmount() == null ? BigDecimal.ZERO : confirmed.getDeductionAmount();
            }
            item.setConfirmedCompensationAmount(SalesOrderServiceImpl.scale(compTotal, 2));
            item.setDeductionAmount(SalesOrderServiceImpl.scale(dedTotal, 2));
            item.setDeductionStatus(dedTotal.signum() > 0
                    ? ProblemEnum.DeductionStatus.PENDING.getCode()
                    : ProblemEnum.DeductionStatus.NONE.getCode());
            BigDecimal paid = BigDecimal.ZERO;
            boolean unknown = false;
            for (PaymentOrder p : paymentsByProblem.getOrDefault(problem.getId(), List.of())) {
                PaymentNetStats st = statsByPayment.get(p.getId());
                if (st != null && st.getNetPaidAmount() != null) {
                    paid = paid.add(st.getNetPaidAmount());
                }
                if (st != null && st.getUnknownCount() != null && st.getUnknownCount() > 0) {
                    unknown = true;
                }
            }
            BigDecimal remaining = compTotal.subtract(paid);
            if (remaining.signum() < 0) {
                remaining = BigDecimal.ZERO;
            }
            item.setPaidCompensationAmount(SalesOrderServiceImpl.scale(paid, 2));
            item.setRemainingCompensationAmount(SalesOrderServiceImpl.scale(remaining, 2));
            if (unknown) {
                item.setCompensationProgress(ProblemEnum.CompensationProgress.UNKNOWN.getCode());
            } else if (compTotal.signum() <= 0) {
                item.setCompensationProgress(ProblemEnum.CompensationProgress.NO_COMPENSATION.getCode());
            } else if (paid.compareTo(compTotal) >= 0) {
                item.setCompensationProgress(ProblemEnum.CompensationProgress.PAID.getCode());
            } else if (paid.signum() > 0) {
                item.setCompensationProgress(ProblemEnum.CompensationProgress.PARTIAL.getCode());
            } else {
                item.setCompensationProgress(ProblemEnum.CompensationProgress.PENDING.getCode());
            }
            summaries.add(item);
        }
        detail.setProblems(summaries);
    }

    /**
     * 系统商品行批量读取冻结快照，手动录入行只使用本单保存的文本。
     */
    private List<SalesOrderItemVO> readItems(Long orderId) {
        LambdaQueryWrapper<SalesOrderItem> query = Wrappers.lambdaQuery();
        query.eq(SalesOrderItem::getOrderId, orderId);
        query.orderByAsc(SalesOrderItem::getSortOrder, SalesOrderItem::getId);
        List<SalesOrderItem> items = salesOrderItemMapper.selectList(query);
        if (items.isEmpty()) {
            return List.of();
        }
        List<Long> snapshotIds = items.stream()
                .map(SalesOrderItem::getSnapshotId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, ProductSnapshotVO> snapshots = snapshotIds.isEmpty()
                ? Map.of()
                : productSnapshotService.readForDocuments(snapshotIds);
        List<SalesOrderItemVO> views = new ArrayList<>();
        for (SalesOrderItem item : items) {
            SalesOrderItemVO view = BeanConvertUtils.convert(item, SalesOrderItemVO.class);
            if (item.getSnapshotId() != null) {
                ProductSnapshotVO snapshot = snapshots.get(item.getSnapshotId());
                Assert.isNull(snapshot, "product.snapshot.not-found", "商品快照不存在");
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

    private boolean canReadAll() {
        return SecurityUtils.isFinanceRole() && this.hasAuthority(QUERY_ALL_AUTHORITY);
    }

    private Long currentAgentId() {
        Long id = SecurityUtils.getCurrentAgent().getId();
        Agent agent = agentMapper.selectById(id);
        Long userId = SecurityUtils.getCurrentUser().getId();
        if (agent == null || !userId.equals(agent.getUserId()) || !TeamEnum.Status.ENABLED.getCode().equals(agent.getStatus())) {
            throw new AccessDeniedException("order.not-found");
        }
        return id;
    }

    private Long currentSalespersonId() {
        Long id = SecurityUtils.getCurrentSalesperson().getId();
        Salesperson profile = salespersonMapper.selectById(id);
        Long userId = SecurityUtils.getCurrentUser().getId();
        if (profile == null || !userId.equals(profile.getUserId()) || !TeamEnum.Status.ENABLED.getCode().equals(profile.getStatus())) {
            throw new AccessDeniedException("order.not-found");
        }
        return id;
    }

    private SalesOrder lockForMaintenance(SalesOrderVO form) {
        if (!SecurityUtils.isFinanceRole() && SecurityUtils.currentRole() != DefaultRoleEnum.SALES) {
            throw new AccessDeniedException("order.not-found");
        }
        return this.lockOrder(form.getId());
    }

    private void checkVersion(SalesOrder order, SalesOrderVO form) {
        boolean stale = !order.getVersion().equals(form.getVersion());
        Assert.isTrue(stale, "order.version-conflict", "订单已更新，请刷新后确认");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalesOrderVO cancel(SalesOrderVO form) {
        SalesOrder order = this.lockForMaintenance(form);
        if (OrderEnum.Status.CANCELLED.getCode().equals(order.getStatus())) {
            return this.detail(order.getId());
        }
        this.checkVersion(order, form);
        boolean open = OrderEnum.Status.RECEIVING.getCode().equals(order.getStatus())
                || OrderEnum.Status.PENDING_COMPLETION.getCode().equals(order.getStatus());
        Assert.isTrue(!open, "order.closed", "订单已取消或完结，不能执行此操作");
        UserPrincipal user = SecurityUtils.getCurrentUser();
        SalesOrder patch = new SalesOrder();
        patch.setId(order.getId());
        patch.setVersion(order.getVersion());
        patch.setStatusBeforeCancel(order.getStatus());
        patch.setStatus(OrderEnum.Status.CANCELLED.getCode());
        patch.setCancelReason(form.getCancelReason().strip());
        patch.setCancelledBy(user.getId());
        patch.setCancelRoleCode(user.getRoleCode());
        patch.setCancelledAt(OffsetDateTime.now());
        int updated = super.baseMapper.updateById(patch);
        Assert.isTrue(updated != 1, "order.version-conflict", "订单已更新，请刷新后确认");
        SalesOrderChangeSnapshot before = SalesOrderChangeSnapshot.ofCancelBefore(order.getStatus());
        SalesOrderChangeSnapshot after = SalesOrderChangeSnapshot.ofCancelAfter(patch);
        changes.append(order.getId(), OrderEnum.ChangeTarget.ORDER, order.getId(), patch.getVersion(),
                OrderEnum.ChangeAction.CANCEL, before, after);
        this.voidPayments(order.getId());
        return this.detail(order.getId());
    }

    /**
     * 订单行锁串行化收款写入，作废只改变状态并保留审核和凭证。
     */
    private void voidPayments(Long orderId) {
        LambdaQueryWrapper<SalesOrderPayment> query = Wrappers.lambdaQuery();
        query.eq(SalesOrderPayment::getOrderId, orderId);
        List<SalesOrderPayment> payments = salesOrderPaymentMapper.selectList(query);
        for (SalesOrderPayment payment : payments) {
            SalesOrderChangeSnapshot before = changes.snapshot(payment);
            SalesOrderPayment patch = new SalesOrderPayment();
            patch.setId(payment.getId());
            patch.setVersion(payment.getVersion());
            patch.setStatusBeforeVoid(payment.getStatus());
            patch.setStatus(OrderEnum.PaymentStatus.VOIDED.getCode());
            int updated = salesOrderPaymentMapper.updateById(patch);
            Assert.isTrue(updated != 1, "order.payment.version-conflict", "收款已更新，请重新核对后审核");
            SalesOrderPayment saved = salesOrderPaymentMapper.selectById(payment.getId());
            changes.payment(saved, OrderEnum.ChangeAction.VOID, before);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalesOrderVO updateRemark(SalesOrderVO form) {
        SalesOrder order = this.lockForMaintenance(form);
        this.checkVersion(order, form);
        String remark = StringUtils.defaultIfEmpty(form.getRemark(), null);
        boolean headerChanged = form.getRemark() != null && !Objects.equals(order.getRemark(), remark);
        List<SalesOrderItemVO> lines = form.getItems() == null ? List.of() : form.getItems();
        Map<Long, SalesOrderItem> changed = new HashMap<>();
        if (!lines.isEmpty()) {
            List<Long> ids = lines.stream().map(SalesOrderItemVO::getId).toList();
            LambdaQueryWrapper<SalesOrderItem> query = Wrappers.lambdaQuery();
            query.eq(SalesOrderItem::getOrderId, order.getId());
            query.in(SalesOrderItem::getId, ids);
            List<SalesOrderItem> stored = salesOrderItemMapper.selectList(query);
            Assert.isTrue(stored.size() != lines.size(), "order.not-found", "订单不存在或已删除");
            for (SalesOrderItem item : stored) {
                changed.put(item.getId(), item);
            }
            for (SalesOrderItemVO line : lines) {
                SalesOrderItem old = changed.get(line.getId());
                if (Objects.equals(old.getRemark(), line.getRemark())) {
                    changed.remove(line.getId());
                }
            }
        }
        if (!headerChanged && changed.isEmpty()) {
            return this.detail(order.getId());
        }

        LambdaUpdateWrapper<SalesOrder> update = Wrappers.lambdaUpdate();
        update.eq(SalesOrder::getId, order.getId());
        if (headerChanged) {
            update.set(SalesOrder::getRemark, remark);
        }
        SalesOrder patch = new SalesOrder();
        patch.setVersion(order.getVersion());
        int updated = super.baseMapper.update(patch, update);
        Assert.isTrue(updated != 1, "order.version-conflict", "订单已更新，请刷新后确认");
        if (headerChanged) {
            this.recordRemark(OrderEnum.ChangeTarget.ORDER, patch.getVersion(), order.getId(), order.getId(), order.getRemark(), remark);
        }
        for (SalesOrderItemVO line : lines) {
            SalesOrderItem old = changed.get(line.getId());
            if (old == null) {
                continue;
            }
            LambdaUpdateWrapper<SalesOrderItem> itemUpdate = Wrappers.lambdaUpdate();
            itemUpdate.eq(SalesOrderItem::getOrderId, order.getId());
            itemUpdate.eq(SalesOrderItem::getId, line.getId());
            itemUpdate.set(SalesOrderItem::getRemark, line.getRemark());
            SalesOrderItem audit = new SalesOrderItem();
            int affected = salesOrderItemMapper.update(audit, itemUpdate);
            Assert.isTrue(affected != 1, "order.not-found", "订单不存在或已删除");
            this.recordRemark(OrderEnum.ChangeTarget.ORDER_ITEM, patch.getVersion(), order.getId(), line.getId(), old.getRemark(), line.getRemark());
        }
        return this.detail(order.getId());
    }

    private void recordRemark(OrderEnum.ChangeTarget target, Integer version, Long orderId, Long targetId,
            String previous, String current) {
        SalesOrderChangeSnapshot before = SalesOrderChangeSnapshot.ofRemark(previous);
        SalesOrderChangeSnapshot after = SalesOrderChangeSnapshot.ofRemark(current);
        changes.append(orderId, target, targetId, version, OrderEnum.ChangeAction.UPDATE_REMARK, before, after);
    }

    @Override
    public IPage<SalesOrderChangeVO> history(Long orderId, Integer pageNum, Integer pageSize) {
        this.requireReadable(orderId);
        IPage<SalesOrderChangeVO> result = changes.history(orderId, pageNum, pageSize);
        List<SalesOrderChangeVO> records = result.getRecords();
        if (records == null || records.isEmpty()) {
            return result;
        }
        Set<Long> userIds = new HashSet<>();
        for (SalesOrderChangeVO item : records) {
            if (item.createUser() != null) {
                userIds.add(item.createUser());
            }
        }
        if (userIds.isEmpty()) {
            return result;
        }
        Map<Long, String> names = new HashMap<>();
        List<SysUser> users = sysUserMapper.selectByIds(userIds);
        for (SysUser user : users) {
            String name = StringUtils.isNotBlank(user.getRealName())
                    ? user.getRealName() : user.getUsername();
            names.put(user.getId(), name);
        }
        return result.convert(item -> item.withCreatorName(names.get(item.createUser())));
    }
}
