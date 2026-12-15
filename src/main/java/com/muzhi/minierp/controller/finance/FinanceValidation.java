package com.muzhi.minierp.controller.finance;

import com.muzhi.minierp.enums.OrderEnum;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.vo.finance.CostItemVO;
import com.muzhi.minierp.vo.finance.OrderCompletionVO;
import com.muzhi.minierp.vo.finance.OrderCostVO;
import com.muzhi.minierp.vo.finance.OrderPaymentVO;
import com.muzhi.minierp.vo.finance.PaymentAccountVO;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * <p>
 * 收款账户、成本项、收款、订单成本与完结 HTTP 边界的参数校验。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
public final class FinanceValidation {

    private FinanceValidation() {
    }

    public static void id(Long id) {
        Assert.isTrue(id == null || id <= 0, "order.id-invalid", "业务 ID 必须大于 0");
    }

    public static void version(Long id, Integer version) {
        FinanceValidation.id(id);
        Assert.isTrue(version == null || version < 0 || version == Integer.MAX_VALUE,
                "finance.version-required", "请提交有效的配置版本");
    }

    public static void page(Integer pageNum, Integer pageSize) {
        Assert.isTrue(pageNum == null || pageNum <= 0, "pagination.page-num-invalid", "当前页必须大于0");
        Assert.isTrue(pageSize == null || pageSize <= 0, "pagination.page-size-invalid", "每页数量必须大于0");
    }

    public static void text(String value, int maximum) {
        Assert.isTrue(value != null
                        && (value.codePointCount(0, value.length()) > maximum || value.indexOf(0) >= 0),
                "finance.text-too-long", "文本不能超过 {0} 个字符或包含空字符", maximum);
    }

    public static void status(String status) {
        Assert.isNull(OrderEnum.ConfigStatus.ofCode(status), "finance.status-invalid",
                "状态必须为 ENABLED 或 DISABLED");
    }

    /**
     * 校验收款账户资料，账号与银行代码按文本保存前导零。
     */
    public static void account(PaymentAccountVO form, boolean updating) {
        Assert.isNull(form, "finance.payment-account.form-required", "请提交收款账户资料");
        if (updating) {
            FinanceValidation.version(form.getId(), form.getVersion());
        }
        FinanceValidation.required(form.getTitle(), 128, "finance.payment-account.title-required", "请填写账户标题");
        FinanceValidation.required(form.getAccountNo(), 64, "finance.payment-account.no-required", "请填写收款账号");
        FinanceValidation.required(form.getAccountName(), 128, "finance.payment-account.name-required", "请填写收款账户户名");
        FinanceValidation.required(form.getBankName(), 128, "finance.payment-account.bank-required", "请填写银行名称");
        FinanceValidation.text(form.getBankCode(), 32);
        FinanceValidation.text(form.getBranchName(), 128);
    }

    /**
     * 校验成本项资料，系统采购成本项不可通过普通配置改写。
     */
    public static void costItem(CostItemVO form, boolean updating) {
        Assert.isNull(form, "finance.cost-item.form-required", "请提交成本项资料");
        if (updating) {
            FinanceValidation.version(form.getId(), form.getVersion());
        }
        FinanceValidation.required(form.getName(), 128, "finance.cost-item.name-required", "请填写成本项名称");
        FinanceValidation.text(form.getDescription(), 512);
    }

    /**
     * 校验收款表单，凭证至少一份，金额使用订单币种且最多两位小数。
     */
    public static void payment(OrderPaymentVO form) {
        Assert.isNull(form, "order.payment.form-required", "请提交收款信息");
        FinanceValidation.id(form.getOrderId());
        Assert.isNull(form.getOrderId(), "order.payment.order-required", "请指定所属订单");
        OrderEnum.PaymentCategory category = OrderEnum.PaymentCategory.ofCode(form.getCategory());
        Assert.isNull(category, "order.payment.category-invalid", "收款分类无效");
        FinanceValidation.amount(form.getAmount(), false, "order.payment.amount-invalid",
                "收款金额必须大于 0，最多两位小数");
        FinanceValidation.id(form.getPaymentAccountId());
        Assert.isNull(form.getPaymentAccountId(), "order.payment.account-required", "请选择收款账户");
        FinanceValidation.text(form.getRemark(), 1024);
        if (form.getPreviousPaymentId() != null) {
            FinanceValidation.id(form.getPreviousPaymentId());
        }
        List<Long> attachmentIds = form.getAttachmentIds();
        Assert.isEmpty(attachmentIds, "order.payment.attachments-required", "每笔收款至少上传一份凭证");
        Set<Long> distinct = new HashSet<>();
        for (Long attachmentId : attachmentIds) {
            FinanceValidation.id(attachmentId);
            boolean invalid = attachmentId == null || attachmentId <= 0 || !distinct.add(attachmentId);
            Assert.isTrue(invalid, "order.payment.attachments-required", "收款凭证无效或重复");
        }
    }

    /**
     * 校验待审核列表筛选，status 为空时不限制状态。
     */
    public static void paymentQuery(OrderPaymentVO query) {
        if (query == null) {
            return;
        }
        if (query.getStatus() != null) {
            Assert.isNull(OrderEnum.PaymentStatus.ofCode(query.getStatus()), "order.payment.status-invalid",
                    "收款状态无效");
        }
        FinanceValidation.text(query.getOrderNumber(), 128);
        FinanceValidation.text(query.getCustomerName(), 256);
        FinanceValidation.text(query.getRecorderName(), 128);
    }

    public static void reject(OrderPaymentVO reference) {
        FinanceValidation.review(reference);
        String reason = reference.getRejectReason();
        boolean missing = reason == null || reason.isBlank();
        Assert.isTrue(missing, "order.payment.reject-reason-required", "请填写驳回原因");
        FinanceValidation.text(reason, 512);
    }

    /**
     * 通过和驳回均须提交审核时查看的收款版本，避免空版本跳过乐观锁。
     */
    public static void review(OrderPaymentVO reference) {
        Assert.isNull(reference, "order.payment.form-required", "请提交审核结果");
        FinanceValidation.id(reference.getId());
        Integer version = reference.getVersion();
        Assert.isTrue(version == null || version < 0 || version == Integer.MAX_VALUE,
                "order.payment.version-required", "请提交有效的收款版本");
    }

    /**
     * 校验人工成本，金额固定 CNY 且必须大于 0。
     */
    public static void cost(OrderCostVO form) {
        Assert.isNull(form, "order.cost.form-required", "请提交成本信息");
        FinanceValidation.id(form.getOrderId());
        Assert.isNull(form.getOrderId(), "order.cost.order-required", "请指定所属订单");
        FinanceValidation.id(form.getCostItemId());
        Assert.isNull(form.getCostItemId(), "order.cost.item-required", "请选择成本项");
        boolean invalidAmount = form.getAmount() == null || form.getAmount().signum() <= 0;
        Assert.isTrue(invalidAmount, "order.cost.amount-invalid", "成本金额必须大于 0");
        FinanceValidation.amount(form.getAmount(), false, "order.cost.amount-invalid",
                "成本金额必须大于 0，最多两位小数");
        FinanceValidation.text(form.getRemark(), 1024);
    }

    /**
     * 校验完结输入，结算金额允许 0，参考汇率选填且必须为正数。
     */
    public static void completion(OrderCompletionVO form) {
        Assert.isNull(form, "order.completion.form-required", "请提交完结信息");
        FinanceValidation.id(form.getOrderId());
        Assert.isNull(form.getOrderId(), "order.completion.order-required", "请指定所属订单");
        BigDecimal settlement = form.getSettlementAmount();
        boolean invalidSettlement = settlement == null || settlement.signum() < 0
                || settlement.compareTo(FinanceValidation.amountUpperExclusive()) >= 0
                || settlement.stripTrailingZeros().scale() > 2;
        Assert.isTrue(invalidSettlement, "order.completion.settlement-invalid",
                "不含税结算金额不能为负，最多两位小数");
        BigDecimal rate = form.getReferenceRate();
        boolean invalidRate = rate != null && (rate.signum() <= 0
                || rate.compareTo(new BigDecimal("100000000000000")) >= 0
                || rate.stripTrailingZeros().scale() > 6);
        Assert.isTrue(invalidRate, "order.completion.rate-invalid", "参考汇率必须为正数，最多六位小数");
    }

    /**
     * 正式完结必须回传预览版本，不能跳过财务数据变化确认。
     */
    public static void completionConfirmation(OrderCompletionVO form) {
        FinanceValidation.completion(form);
        String previewVersion = form.getPreviewVersion();
        boolean invalid = previewVersion == null || !previewVersion.matches("[0-9a-f]{32}");
        Assert.isTrue(invalid, "order.completion.preview-required", "请先预览并确认完结结果");
    }

    /**
     * 两位小数金额校验，非负或正数由调用方补充检查。
     */
    private static void amount(BigDecimal amount, boolean allowZero, String code, String message) {
        Assert.isNull(amount, code, message);
        boolean invalid = allowZero ? amount.signum() < 0 : amount.signum() <= 0;
        Assert.isTrue(invalid, code, message);
        boolean overflow = amount.compareTo(FinanceValidation.amountUpperExclusive()) >= 0
                || amount.stripTrailingZeros().scale() > 2;
        Assert.isTrue(overflow, code, message);
    }

    private static void required(String value, int maximum, String code, String message) {
        boolean missing = value == null || value.isBlank();
        Assert.isTrue(missing, code, message);
        FinanceValidation.text(value, maximum);
    }

    private static BigDecimal amountUpperExclusive() {
        return new BigDecimal("1000000000000000000");
    }
}
