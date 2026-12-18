package com.muzhi.minierp.controller.finance;

import com.muzhi.minierp.enums.CurrencyEnum;
import com.muzhi.minierp.enums.FinanceEnum;
import com.muzhi.minierp.enums.OrderEnum;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.vo.finance.CompanyAccountOpeningVO;
import com.muzhi.minierp.vo.finance.CompanyAccountReconciliationVO;
import com.muzhi.minierp.vo.finance.CompanyAccountVO;
import com.muzhi.minierp.vo.finance.CommissionQueryVO;
import com.muzhi.minierp.vo.finance.CostItemVO;
import com.muzhi.minierp.vo.finance.FundTransactionVO;
import com.muzhi.minierp.vo.finance.OrderPostingVO;
import com.muzhi.minierp.vo.finance.SalesOrderCompletionVO;
import com.muzhi.minierp.vo.finance.SalesOrderCostVO;
import com.muzhi.minierp.vo.finance.SalesOrderPaymentRefundVO;
import com.muzhi.minierp.vo.finance.SalesOrderPaymentVO;
import com.muzhi.minierp.vo.finance.PaymentAccountVO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * <p>
 * 收款账户、成本项、收款、订单成本、完结及提成查询 HTTP 边界的参数校验。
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
    public static void payment(SalesOrderPaymentVO form) {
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
    public static void paymentQuery(SalesOrderPaymentVO query) {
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

    public static void reject(SalesOrderPaymentVO reference) {
        FinanceValidation.review(reference);
        String reason = reference.getRejectReason();
        boolean missing = reason == null || reason.isBlank();
        Assert.isTrue(missing, "order.payment.reject-reason-required", "请填写驳回原因");
        FinanceValidation.text(reason, 512);
    }

    /**
     * 通过和驳回均须提交审核时查看的收款版本，避免空版本跳过乐观锁。
     */
    public static void review(SalesOrderPaymentVO reference) {
        Assert.isNull(reference, "order.payment.form-required", "请提交审核结果");
        FinanceValidation.id(reference.getId());
        Integer version = reference.getVersion();
        Assert.isTrue(version == null || version < 0 || version == Integer.MAX_VALUE,
                "order.payment.version-required", "请提交有效的收款版本");
    }

    /**
     * 校验已生效客户原币收款的服务商侧真实退款核对参数。
     */
    public static void providerRefund(SalesOrderPaymentRefundVO form) {
        Assert.isNull(form, "order.payment.refund-form-required", "请提交服务商侧原币退款核对资料");
        Assert.isNull(form.getRequestId(), "order.request-required", "请提供本次提交的唯一标识");
        FinanceValidation.id(form.getPaymentId());
        if (form.getCurrency() != null && !form.getCurrency().isBlank()) {
            Assert.isNull(CurrencyEnum.ofCode(form.getCurrency().strip()),
                    "order.currency-invalid", "订单币种无效");
        }
        FinanceValidation.amount(form.getAmount(), false, "order.payment.refund-amount-invalid",
                "服务商侧原币退款金额必须大于 0，最多两位小数");
        Assert.isNull(form.getRefundedAt(), "order.payment.refund-time-required", "请填写服务商侧实际退款时间");
        boolean future = form.getRefundedAt().isAfter(OffsetDateTime.now());
        Assert.isTrue(future, "order.payment.refund-time-future", "服务商侧退款时间不能晚于当前时间");
        FinanceValidation.required(form.getReason(), 1024, "order.payment.refund-reason-required",
                "请填写服务商侧真实退款原因及核对依据");
        FinanceValidation.text(form.getRemark(), 1024);
        List<Long> attachmentIds = form.getAttachmentIds();
        Assert.isEmpty(attachmentIds, "order.payment.refund-attachments-required",
                "服务商侧真实退款至少上传一份凭证");
        Set<Long> distinct = new HashSet<>();
        for (Long attachmentId : attachmentIds) {
            boolean invalid = attachmentId == null || attachmentId <= 0 || !distinct.add(attachmentId);
            Assert.isTrue(invalid, "order.payment.refund-attachments-required", "退款核对凭证无效或重复");
        }
    }

    /**
     * 校验人工成本，金额固定 CNY 且必须大于 0。
     */
    public static void cost(SalesOrderCostVO form) {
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
    public static void completion(SalesOrderCompletionVO form) {
        Assert.isNull(form, "order.completion.form-required", "请提交完结信息");
        FinanceValidation.id(form.getOrderId());
        Assert.isNull(form.getOrderId(), "order.completion.order-required", "请指定所属订单");
        FinanceValidation.require(form.getAccountId(), "order.completion.account-required", "请选择公司入账账户");
        Assert.isNull(form.getSettledAt(), "order.completion.settled-at-required", "请填写实际结算时间");
        boolean future = form.getSettledAt() != null && form.getSettledAt().isAfter(OffsetDateTime.now());
        Assert.isTrue(future, "order.completion.settled-at-future", "实际结算时间不能晚于当前时间");
        FinanceValidation.text(form.getSettlementRemark(), 1024);
        FinanceValidation.text(form.getRevisionReason(), 1024);
        BigDecimal settlement = form.getSettlementAmount();
        boolean invalidSettlement = settlement == null || settlement.signum() < 0
                || settlement.compareTo(CurrencyEnum.AMOUNT_UPPER_EXCLUSIVE) >= 0
                || settlement.stripTrailingZeros().scale() > 2;
        Assert.isTrue(invalidSettlement, "order.completion.settlement-invalid",
                "不含税结算金额不能为负，最多两位小数");
        BigDecimal rate = form.getReferenceRate();
        boolean invalidRate = rate != null && (rate.signum() <= 0
                || rate.compareTo(new BigDecimal("100000000000000")) >= 0
                || rate.stripTrailingZeros().scale() > 6);
        Assert.isTrue(invalidRate, "order.completion.rate-invalid", "参考汇率必须为正数，最多六位小数");
        FinanceValidation.completionAttachments(form.getAttachmentIds());
    }

    /**
     * 正式完结必须回传预览版本，不能跳过财务数据变化确认。
     */
    public static void completionConfirmation(SalesOrderCompletionVO form) {
        FinanceValidation.completion(form);
        String previewVersion = form.getPreviewVersion();
        boolean invalid = previewVersion == null || !previewVersion.matches("[0-9a-f]{32}");
        Assert.isTrue(invalid, "order.completion.preview-required", "请先预览并确认完结结果");
    }

    /**
     * 校验入账前修订预览，期望完结版本及可选人工成本清单必须明确。
     */
    public static void completionRevisionPreview(SalesOrderCompletionVO form) {
        FinanceValidation.completion(form);
        FinanceValidation.completionVersion(form.getVersion());
        if (form.getManualCosts() == null) {
            return;
        }
        for (SalesOrderCostVO cost : form.getManualCosts()) {
            Assert.isNull(cost, "order.completion.manual-cost-invalid", "人工成本明细不能为空");
            if (cost.getId() != null) {
                Assert.isTrue(cost.getId() <= 0, "order.completion.manual-cost-invalid",
                        "人工成本记录 ID 无效");
            }
            FinanceValidation.require(cost.getCostItemId(), "order.completion.manual-cost-invalid",
                    "请选择人工成本项");
            FinanceValidation.amount(cost.getAmount(), false, "order.completion.manual-cost-invalid",
                    "人工成本金额必须大于 0，最多两位小数");
            FinanceValidation.text(cost.getRemark(), 1024);
        }
    }

    /**
     * 校验正式修订提交，必须携带修订预览摘要和修订原因。
     */
    public static void completionRevision(SalesOrderCompletionVO form) {
        FinanceValidation.completionRevisionPreview(form);
        String previewVersion = form.getPreviewVersion();
        boolean invalidPreview = previewVersion == null || !previewVersion.matches("[0-9a-f]{32}");
        Assert.isTrue(invalidPreview, "order.completion.preview-required", "请先预览并确认修订结果");
        String reason = form.getRevisionReason();
        boolean missing = reason == null || reason.isBlank();
        Assert.isTrue(missing, "order.completion.revise-reason-required", "请填写修订原因");
    }

    /**
     * 校验手动入账或重试请求，版本必须为有效整数。
     */
    public static void posting(OrderPostingVO form) {
        Assert.isNull(form, "order.posting.form-required", "请提交入账请求");
        FinanceValidation.require(form.getOrderId(), "order.posting.order-required", "请指定所属订单");
        FinanceValidation.completionVersion(form.getVersion());
    }

    /**
     * 校验销售提成与代理佣金查询条件及月份格式。
     */
    public static void commissionQuery(CommissionQueryVO query) {
        if (query == null) {
            return;
        }
        FinanceValidation.text(query.getOrderNumber(), 64);
        FinanceValidation.text(query.getCustomerName(), 256);
        FinanceValidation.text(query.getSalespersonName(), 128);
        FinanceValidation.text(query.getAgentName(), 128);
        FinanceValidation.month(query.getCompletionMonth());
        FinanceValidation.month(query.getPayoutMonth());
        if (query.getCommissionStatus() != null) {
            boolean supported = FinanceEnum.CommissionStatus.CONFIRMED.getCode()
                    .equals(query.getCommissionStatus());
            Assert.isTrue(!supported, "finance.commission.status-invalid",
                    "当前阶段仅支持查询已计提的正式佣金");
        }
        if (query.getSalespersonId() != null) {
            FinanceValidation.require(query.getSalespersonId(), "finance.commission.person-invalid",
                    "人员 ID 必须大于 0");
        }
        if (query.getAgentId() != null) {
            FinanceValidation.require(query.getAgentId(), "finance.commission.person-invalid",
                    "人员 ID 必须大于 0");
        }
    }

    private static void completionVersion(Integer version) {
        boolean invalid = version == null || version < 0 || version == Integer.MAX_VALUE;
        Assert.isTrue(invalid, "order.completion.version-required", "请提交有效的完结记录版本");
    }

    private static void month(String month) {
        if (month == null) {
            return;
        }
        boolean valid = month.matches("\\d{4}-(0[1-9]|1[0-2])");
        Assert.isTrue(!valid, "finance.commission.month-invalid", "月份格式必须为 YYYY-MM");
    }

    private static void completionAttachments(List<Long> attachmentIds) {
        if (attachmentIds == null) {
            return;
        }
        Set<Long> distinct = new HashSet<>();
        for (Long attachmentId : attachmentIds) {
            boolean invalid = attachmentId == null || attachmentId <= 0 || !distinct.add(attachmentId);
            Assert.isTrue(invalid, "order.completion.attachment-invalid", "结算凭证无效或重复");
        }
    }

    /**
     * 校验公司账户资料，币种固定 CNY，账号和银行代码保留前导零。
     */
    public static void companyAccount(CompanyAccountVO form, boolean updating) {
        Assert.isNull(form, "finance.company-account.form-required", "请提交公司账户资料");
        if (updating) {
            FinanceValidation.version(form.getId(), form.getVersion());
        }
        FinanceValidation.required(form.getTitle(), 128, "finance.company-account.title-required",
                "请填写账户名称");
        FinanceValidation.required(form.getAccountNo(), 64, "finance.company-account.no-required",
                "请填写公司收款账号");
        FinanceValidation.required(form.getAccountName(), 128, "finance.company-account.name-required",
                "请填写开户户名");
        FinanceValidation.required(form.getBankName(), 128, "finance.company-account.bank-required",
                "请填写开户银行");
        FinanceValidation.text(form.getBankCode(), 32);
        FinanceValidation.text(form.getBranchName(), 128);
        FinanceValidation.text(form.getRemark(), 1024);
        FinanceEnum.AccountPurpose purpose = FinanceEnum.AccountPurpose.ofCode(form.getPurpose());
        Assert.isNull(purpose, "finance.company-account.purpose-invalid",
                "账户用途必须为仅收款、仅付款或收支两用");
        boolean currencyInvalid = form.getCurrency() != null
                && !CurrencyEnum.CNY.getCode().equals(form.getCurrency());
        Assert.isTrue(currencyInvalid, "finance.company-account.currency-invalid", "公司资金账户币种固定为 CNY");
    }

    /**
     * 校验公司账户列表筛选条件。
     */
    public static void companyAccountQuery(CompanyAccountVO query) {
        if (query == null) {
            return;
        }
        if (query.getPurpose() != null) {
            Assert.isNull(FinanceEnum.AccountPurpose.ofCode(query.getPurpose()),
                    "finance.company-account.purpose-invalid", "账户用途无效");
        }
        if (query.getStatus() != null) {
            FinanceValidation.status(query.getStatus());
        }
        FinanceValidation.text(query.getTitle(), 128);
        FinanceValidation.text(query.getAccountNo(), 64);
        FinanceValidation.text(query.getAccountName(), 128);
        FinanceValidation.text(query.getBankName(), 128);
    }

    /**
     * 校验公司账户启停操作。
     */
    public static void companyAccountStatus(CompanyAccountVO form) {
        Assert.isNull(form, "finance.company-account.form-required", "请提交公司账户资料");
        FinanceValidation.version(form.getId(), form.getVersion());
        FinanceValidation.status(form.getStatus());
    }

    /**
     * 校验期初确认，期初余额允许为零但必须明确填写。
     */
    public static void openingConfirm(CompanyAccountOpeningVO form) {
        Assert.isNull(form, "finance.opening.form-required", "请提交启账信息");
        FinanceValidation.require(form.getAccountId(), "finance.opening.account-required", "请指定公司账户");
        Assert.isNull(form.getCutoffAt(), "finance.opening.cutoff-required", "请填写启账截止时点");
        FinanceValidation.amount(form.getOpeningBalance(), true, "finance.opening.balance-invalid",
                "期初余额不能为负，最多两位小数");
        FinanceValidation.text(form.getRemark(), 1024);
    }

    /**
     * 校验期初余额留痕调整，调整金额为有符号非零值。
     */
    public static void openingAdjust(FundTransactionVO form) {
        Assert.isNull(form, "finance.fund.form-required", "请提交期初调整信息");
        FinanceValidation.requestId(form.getRequestId());
        FinanceValidation.require(form.getAccountId(), "finance.fund.account-required", "请选择公司账户");
        FinanceValidation.signedNonZeroAmount(form.getAmount(), "finance.fund.amount-nonzero-invalid",
                "调整金额不能为零，最多两位小数");
        FinanceValidation.required(form.getReason(), 1024, "finance.fund.reason-required", "请填写调整依据及原因");
        FinanceValidation.text(form.getRemark(), 1024);
        FinanceValidation.attachmentIds(form.getAttachmentIds(), false);
    }

    /**
     * 校验指定时点余额核对预览参数。
     */
    public static void reconciliationPreview(Long accountId, OffsetDateTime checkedAt, BigDecimal bankBalance) {
        FinanceValidation.require(accountId, "finance.reconciliation.account-required", "请指定公司账户");
        Assert.isNull(checkedAt, "finance.reconciliation.checked-at-required", "请填写核对时点");
        if (bankBalance != null) {
            FinanceValidation.amount(bankBalance, true, "finance.reconciliation.bank-balance-invalid",
                    "银行余额不能为负，最多两位小数");
        }
    }

    /**
     * 校验保存余额核对记录，必须填写差异原因或核对说明。
     */
    public static void reconciliationSave(CompanyAccountReconciliationVO form) {
        Assert.isNull(form, "finance.reconciliation.form-required", "请提交余额核对信息");
        FinanceValidation.require(form.getAccountId(), "finance.reconciliation.account-required", "请指定公司账户");
        Assert.isNull(form.getCheckedAt(), "finance.reconciliation.checked-at-required", "请填写核对时点");
        FinanceValidation.amount(form.getBankBalance(), true, "finance.reconciliation.bank-balance-invalid",
                "银行余额不能为负，最多两位小数");
        FinanceValidation.required(form.getRemark(), 1024, "finance.reconciliation.remark-required",
                "请填写差异原因或核对说明");
    }

    /**
     * 校验余额核对历史查询的账户参数。
     */
    public static void reconciliationList(Long accountId) {
        FinanceValidation.require(accountId, "finance.reconciliation.account-required", "请指定公司账户");
    }

    /**
     * 校验正式资金流水列表及统计的共同筛选条件。
     */
    public static void fundTransactionQuery(FundTransactionVO query) {
        if (query == null) {
            return;
        }
        if (query.getTransactionType() != null) {
            Assert.isNull(FinanceEnum.TransactionType.ofCode(query.getTransactionType()),
                    "finance.fund.transaction-type-invalid", "资金类型无效");
        }
        if (query.getAccountId() != null) {
            FinanceValidation.require(query.getAccountId(), "finance.fund.id-invalid", "业务 ID 必须大于 0");
        }
        FinanceValidation.text(query.getLedgerNumber(), 64);
        FinanceValidation.text(query.getSourceNumber(), 64);
        FinanceValidation.text(query.getOrderNumber(), 64);
        FinanceValidation.text(query.getCounterparty(), 128);
        LocalDate occurredFrom = query.getOccurredFrom();
        LocalDate occurredTo = query.getOccurredTo();
        boolean occurredInvalid = occurredFrom != null && occurredTo != null && occurredFrom.isAfter(occurredTo);
        Assert.isTrue(occurredInvalid, "finance.fund.date-range-invalid", "实际发生日期范围无效");
        LocalDate postedFrom = query.getPostedFrom();
        LocalDate postedTo = query.getPostedTo();
        boolean postedInvalid = postedFrom != null && postedTo != null && postedFrom.isAfter(postedTo);
        Assert.isTrue(postedInvalid, "finance.fund.date-range-invalid", "系统入账日期范围无效");
    }

    /**
     * 校验真实退款，至少提交一份凭证且退款金额为正数。
     */
    public static void refund(FundTransactionVO form) {
        Assert.isNull(form, "finance.fund.form-required", "请提交退款信息");
        FinanceValidation.requestId(form.getRequestId());
        FinanceValidation.require(form.getOriginalTransactionId(), "finance.fund.original-required",
                "请指定被退款的原资金记录");
        if (form.getAccountId() != null) {
            FinanceValidation.require(form.getAccountId(), "finance.fund.id-invalid", "业务 ID 必须大于 0");
        }
        FinanceValidation.amount(form.getAmount(), false, "finance.fund.amount-positive-invalid",
                "退款金额必须大于 0，最多两位小数");
        FinanceValidation.occurredAt(form.getOccurredAt());
        FinanceValidation.required(form.getReason(), 1024, "finance.fund.reason-required", "请填写真实退款原因");
        FinanceValidation.text(form.getRemark(), 1024);
        FinanceValidation.attachmentIds(form.getAttachmentIds(), true);
    }

    /**
     * 校验收账冲正参数。
     */
    public static void reverse(FundTransactionVO form) {
        Assert.isNull(form, "finance.fund.form-required", "请提交冲正信息");
        FinanceValidation.requestId(form.getRequestId());
        FinanceValidation.require(form.getOriginalTransactionId(), "finance.fund.original-required",
                "请指定被更正的原资金记录");
        FinanceValidation.required(form.getReason(), 1024, "finance.fund.reason-required", "请填写冲正原因");
        FinanceValidation.text(form.getRemark(), 1024);
    }

    /**
     * 校验记账更正重记参数。
     */
    public static void correct(FundTransactionVO form) {
        Assert.isNull(form, "finance.fund.form-required", "请提交更正信息");
        FinanceValidation.requestId(form.getRequestId());
        FinanceValidation.require(form.getOriginalTransactionId(), "finance.fund.original-required",
                "请指定被更正的原资金记录");
        FinanceValidation.require(form.getAccountId(), "finance.fund.account-required", "请选择公司账户");
        FinanceValidation.amount(form.getAmount(), false, "finance.fund.amount-positive-invalid",
                "更正金额必须大于 0，最多两位小数");
        FinanceValidation.occurredAt(form.getOccurredAt());
        FinanceValidation.required(form.getReason(), 1024, "finance.fund.reason-required", "请填写更正原因");
        FinanceValidation.text(form.getRemark(), 1024);
    }

    /**
     * 校验资金凭证附件关联请求。
     */
    public static void linkAttachments(FundTransactionVO form) {
        Assert.isNull(form, "finance.fund.form-required", "请提交凭证关联信息");
        FinanceValidation.require(form.getId(), "finance.fund.transaction-required", "请指定资金记录");
        FinanceValidation.attachmentIds(form.getAttachmentIds(), true);
    }

    /**
     * 校验必填业务 ID。
     */
    public static void require(Long id, String code, String message) {
        boolean missing = id == null || id <= 0;
        Assert.isTrue(missing, code, message);
    }

    private static void requestId(UUID requestId) {
        Assert.isNull(requestId, "finance.fund.request-required", "请提供本次提交的唯一标识");
    }

    private static void occurredAt(OffsetDateTime occurredAt) {
        Assert.isNull(occurredAt, "finance.fund.occurred-at-required", "请填写实际发生时间");
        boolean future = occurredAt.isAfter(OffsetDateTime.now());
        Assert.isTrue(future, "finance.fund.occurred-at-future", "实际发生时间不能晚于当前时间");
    }

    private static void signedNonZeroAmount(BigDecimal amount, String code, String message) {
        Assert.isNull(amount, code, message);
        boolean invalid = amount.signum() == 0
                || amount.abs().compareTo(CurrencyEnum.AMOUNT_UPPER_EXCLUSIVE) >= 0
                || amount.stripTrailingZeros().scale() > 2;
        Assert.isTrue(invalid, code, message);
    }

    private static void attachmentIds(List<Long> attachmentIds, boolean required) {
        if (required) {
            Assert.isEmpty(attachmentIds, "finance.fund.attachments-required", "请至少提交一份凭证");
        }
        if (attachmentIds == null) {
            return;
        }
        Set<Long> distinct = new HashSet<>();
        for (Long attachmentId : attachmentIds) {
            boolean invalid = attachmentId == null || attachmentId <= 0 || !distinct.add(attachmentId);
            Assert.isTrue(invalid, "finance.fund.attachment-invalid", "凭证附件无效或重复");
        }
    }

    /**
     * 两位小数金额校验，非负或正数由调用方补充检查。
     */
    private static void amount(BigDecimal amount, boolean allowZero, String code, String message) {
        Assert.isNull(amount, code, message);
        boolean invalid = allowZero ? amount.signum() < 0 : amount.signum() <= 0;
        Assert.isTrue(invalid, code, message);
        boolean overflow = amount.compareTo(CurrencyEnum.AMOUNT_UPPER_EXCLUSIVE) >= 0
                || amount.stripTrailingZeros().scale() > 2;
        Assert.isTrue(overflow, code, message);
    }

    private static void required(String value, int maximum, String code, String message) {
        boolean missing = value == null || value.isBlank();
        Assert.isTrue(missing, code, message);
        FinanceValidation.text(value, maximum);
    }
}
