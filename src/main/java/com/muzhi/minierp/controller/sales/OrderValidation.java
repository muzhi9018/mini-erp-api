package com.muzhi.minierp.controller.sales;

import com.muzhi.minierp.enums.CurrencyEnum;
import com.muzhi.minierp.enums.OrderEnum;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.vo.sales.SalesOrderItemVO;
import com.muzhi.minierp.vo.sales.SalesOrderVO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * <p>
 * 订单 HTTP 边界的分页、文本、金额、开票和商品行校验。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
public final class OrderValidation {

    private OrderValidation() {
    }

    /**
     * 校验业务 ID。
     */
    public static void id(Long id) {
        Assert.isTrue(id == null || id <= 0, "order.id-invalid", "业务 ID 必须大于 0");
    }

    /**
     * 校验分页参数。
     */
    public static void page(Integer pageNum, Integer pageSize) {
        Assert.isTrue(pageNum == null || pageNum <= 0, "pagination.page-num-invalid", "当前页必须大于0");
        Assert.isTrue(pageSize == null || pageSize <= 0, "pagination.page-size-invalid", "每页数量必须大于0");
    }

    /**
     * 校验建单表单，报价转单以报价内容为准，直接建单必须提交商品行。
     */
    public static void create(SalesOrderVO form) {
        Assert.isNull(form, "order.form-required", "请提交订单表单");
        if (form.getQuotationId() != null) {
            OrderValidation.id(form.getQuotationId());
            Assert.isTrue(form.getQuotationVersion() == null || form.getQuotationVersion() < 0,
                    "order.quotation-version-invalid", "请提交有效的报价版本");
        } else {
            List<SalesOrderItemVO> items = form.getItems();
            Assert.isEmpty(items, "order.items-required", "请先选择商品，或手动添加商品信息");
            for (int index = 0; index < items.size(); index++) {
                OrderValidation.item(items.get(index), index + 1);
            }
            OrderValidation.currency(form.getCurrency(), true);
        }
        OrderValidation.text(form.getCustomerName(), 256);
        boolean customerMissing = form.getCustomerName() == null || form.getCustomerName().isBlank();
        Assert.isTrue(customerMissing, "order.customer-required", "请填写客户名称");
        OrderValidation.text(form.getContactName(), 64);
        OrderValidation.text(form.getContactPhone(), 64);
        OrderValidation.text(form.getShippingRecipient(), 64);
        OrderValidation.text(form.getShippingPhone(), 64);
        OrderValidation.text(form.getShippingAddress(), 512);
        OrderValidation.text(form.getRemark(), 1024);
        OrderEnum.PaymentMethod method = OrderEnum.PaymentMethod.ofCode(form.getPaymentMethod());
        Assert.isNull(method, "order.payment-method-invalid", "付款方式必须为订金加尾款、全款或货到付款");
        OrderValidation.invoice(form);
    }

    /**
     * 校验列表筛选与创建日期区间。
     */
    public static void list(SalesOrderVO query) {
        if (query == null) {
            return;
        }
        if (query.getStatus() != null) {
            Assert.isNull(OrderEnum.Status.ofCode(query.getStatus()), "order.status-invalid", "订单状态无效");
        }
        if (query.getPaymentMethod() != null) {
            Assert.isNull(OrderEnum.PaymentMethod.ofCode(query.getPaymentMethod()), "order.payment-method-invalid", "付款方式无效");
        }
        OrderValidation.currency(query.getCurrency(), false);
        if (query.getSalespersonId() != null) {
            OrderValidation.id(query.getSalespersonId());
        }
        if (query.getAgentId() != null) {
            OrderValidation.id(query.getAgentId());
        }
        OrderValidation.text(query.getOrderNumber(), 128);
        OrderValidation.text(query.getCustomerName(), 256);
        LocalDate from = query.getCreatedFrom();
        LocalDate to = query.getCreatedTo();
        Assert.isTrue(from != null && to != null && from.isAfter(to), "order.date-range-invalid", "创建时间范围无效");
    }

    private static void currency(String currency, boolean required) {
        boolean invalid = currency == null ? required : CurrencyEnum.ofCode(currency) == null;
        Assert.isTrue(invalid, "order.currency-invalid", "订单币种必须为 CNY 或 TWD");
    }

    /**
     * 校验开票方式与税金互斥关系，不开票时税金不参与计算。
     */
    private static void invoice(SalesOrderVO form) {
        OrderEnum.InvoiceType type = form.getInvoiceType() == null
                ? OrderEnum.InvoiceType.NONE
                : OrderEnum.InvoiceType.ofCode(form.getInvoiceType());
        Assert.isNull(type, "order.invoice-type-invalid", "开票方式必须为不开票、按税金点或直接税额");
        if (type == OrderEnum.InvoiceType.NONE) {
            Assert.isTrue(form.getTaxRate() != null, "order.tax-rate-invalid", "不开票时不能填写税金点");
            boolean invalidTax = form.getTaxAmount() != null && form.getTaxAmount().signum() != 0;
            Assert.isTrue(invalidTax, "order.tax-amount-invalid", "不开票时税金必须为 0");
            return;
        }
        if (type == OrderEnum.InvoiceType.TAX_RATE) {
            BigDecimal rate = form.getTaxRate();
            boolean invalidRate = rate == null || rate.signum() < 0
                    || rate.compareTo(BigDecimal.valueOf(100)) > 0 || rate.scale() > 2;
            Assert.isTrue(invalidRate, "order.tax-rate-invalid", "税金点必须为 0 至 100，最多两位小数");
            Assert.isTrue(form.getTaxAmount() != null, "order.tax-amount-invalid", "按税金点开票时不能同时填写税额");
            return;
        }
        BigDecimal amount = form.getTaxAmount();
        boolean invalidAmount = amount == null || amount.signum() < 0
                || amount.compareTo(OrderValidation.amountUpperExclusive()) >= 0 || amount.scale() > 2;
        Assert.isTrue(invalidAmount, "order.tax-amount-invalid", "税额必须非负，最多两位小数");
        Assert.isTrue(form.getTaxRate() != null, "order.tax-rate-invalid", "直接税额开票时不能同时填写税金点");
    }

    private static void item(SalesOrderItemVO item, int position) {
        Assert.isNull(item, "order.line-invalid", "第 {0} 行的商品信息无效", position);
        if (item.getSkuId() == null) {
            String name = item.getProductName() == null ? null : item.getProductName().strip();
            Assert.isEmpty(name, "order.line-name-required", "请填写第 {0} 行的商品名称", position);
            OrderValidation.text(item.getProductName(), 256);
            OrderValidation.text(item.getSpecification(), 512);
            OrderValidation.text(item.getUnitName(), 32);
        } else {
            OrderValidation.id(item.getSkuId());
            boolean versionMissing = item.getProductVersion() == null || item.getProductVersion() < 0
                    || item.getSkuVersion() == null || item.getSkuVersion() < 0;
            Assert.isTrue(versionMissing, "order.line-invalid", "第 {0} 行的商品资料不完整，请重新选择", position);
        }
        BigDecimal quantity = item.getQuantity();
        boolean invalidQuantity = quantity == null || quantity.signum() <= 0
                || quantity.compareTo(OrderValidation.numberUpperExclusive()) >= 0
                || quantity.stripTrailingZeros().scale() > 6;
        Assert.isTrue(invalidQuantity, "order.quantity-invalid",
                "第 {0} 行的数量必须大于 0，最多 14 位整数和 6 位小数", position);
        BigDecimal unitPrice = item.getUnitPrice();
        boolean invalidPrice = unitPrice == null || unitPrice.signum() < 0
                || unitPrice.compareTo(OrderValidation.numberUpperExclusive()) >= 0
                || unitPrice.stripTrailingZeros().scale() > 6;
        Assert.isTrue(invalidPrice, "order.unit-price-invalid",
                "第 {0} 行的成交单价必须填写，不能为负，最多 14 位整数和 6 位小数", position);
        OrderValidation.text(item.getRemark(), 1024);
    }

    /**
     * 金额使用两位小数，数量及单价使用六位小数，统一限制在数据库精度内。
     */
    public static BigDecimal numberUpperExclusive() {
        return new BigDecimal("100000000000000");
    }

    public static BigDecimal amountUpperExclusive() {
        return new BigDecimal("1000000000000000000");
    }

    /**
     * 校验文本长度并拒绝空字符，摘要或备注可为空。
     */
    public static void text(String value, int maximum) {
        Assert.isTrue(value != null
                        && (value.codePointCount(0, value.length()) > maximum || value.indexOf(0) >= 0),
                "order.text-too-long", "文本不能超过 {0} 个字符或包含空字符", maximum);
    }
}
