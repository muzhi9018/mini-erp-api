package com.muzhi.minierp.controller.sales;

import com.muzhi.minierp.enums.CurrencyEnum;
import com.muzhi.minierp.enums.OrderEnum;
import com.muzhi.minierp.enums.ProblemEnum;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.vo.sales.ProblemCompensationPaymentVO;
import com.muzhi.minierp.vo.sales.ProblemOrderOptionVO;
import com.muzhi.minierp.vo.sales.SalesOrderProblemActionVO;
import com.muzhi.minierp.vo.sales.SalesOrderProblemConfirmVO;
import com.muzhi.minierp.vo.sales.SalesOrderProblemLossItemVO;
import com.muzhi.minierp.vo.sales.SalesOrderProblemQueryVO;
import com.muzhi.minierp.vo.sales.SalesOrderProblemVO;
import org.apache.commons.lang3.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * <p>
 * F5 问题订单与赔付安排 HTTP 边界入参校验，校验格式、必填、精度与枚举合法性。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-18
 */
public final class ProblemValidation {

    private ProblemValidation() {
    }

    public static void id(Long id) {
        boolean invalid = id == null || id <= 0;
        Assert.isTrue(invalid, "order.problem.id-invalid", "业务 ID 必须大于 0");
    }

    public static void version(Integer version) {
        boolean invalid = version == null || version < 0 || version == Integer.MAX_VALUE;
        Assert.isTrue(invalid, "order.problem.version-required", "请提交有效的记录版本");
    }

    public static void page(Integer pageNum, Integer pageSize) {
        Assert.isTrue(pageNum == null || pageNum <= 0, "pagination.page-num-invalid", "当前页必须大于0");
        Assert.isTrue(pageSize == null || pageSize <= 0, "pagination.page-size-invalid", "每页数量必须大于0");
    }

    public static void requestId(UUID requestId) {
        Assert.isNull(requestId, "order.problem.request-required", "请提供本次提交的唯一标识");
    }

    public static void text(String value, int maximum) {
        boolean invalid = value != null
                && (value.codePointCount(0, value.length()) > maximum || value.indexOf(0) >= 0);
        Assert.isTrue(invalid, "order.problem.text-too-long", "文本不能超过 {0} 个字符或包含空字符", maximum);
    }

    public static void requiredText(String value, int maximum, String code, String message) {
        boolean missing = value == null || value.isBlank();
        Assert.isTrue(missing, code, message);
        ProblemValidation.text(value, maximum);
    }

    public static void query(SalesOrderProblemQueryVO query) {
        if (query == null) {
            return;
        }
        ProblemValidation.text(query.getProblemNumber(), 64);
        ProblemValidation.text(query.getOrderNumber(), 64);
        ProblemValidation.text(query.getCustomerName(), 128);
        ProblemValidation.text(query.getSalespersonName(), 64);
        if (query.getOrderId() != null) {
            ProblemValidation.id(query.getOrderId());
        }
        if (query.getSalespersonId() != null) {
            ProblemValidation.id(query.getSalespersonId());
        }
        if (StringUtils.isNotBlank(query.getProblemType())) {
            Assert.isNull(ProblemEnum.ProblemType.ofCode(query.getProblemType().strip()),
                    "order.problem.type-invalid", "问题类型编码无效");
        }
        if (StringUtils.isNotBlank(query.getStatus())) {
            Assert.isNull(ProblemEnum.Status.ofCode(query.getStatus().strip()),
                    "order.problem.status-invalid", "问题处理状态无效");
        }
        if (StringUtils.isNotBlank(query.getFinanceConfirmStatus())) {
            Assert.isNull(ProblemEnum.FinanceConfirmStatus.ofCode(query.getFinanceConfirmStatus().strip()),
                    "order.problem.status-invalid", "财务确认状态无效");
        }
        if (StringUtils.isNotBlank(query.getCompensationProgress())) {
            Assert.isNull(ProblemEnum.CompensationProgress.ofCode(query.getCompensationProgress().strip()),
                    "order.problem.status-invalid", "赔付进度状态无效");
        }
        if (StringUtils.isNotBlank(query.getDeductionStatus())) {
            Assert.isNull(ProblemEnum.DeductionStatus.ofCode(query.getDeductionStatus().strip()),
                    "order.problem.status-invalid", "例外扣成状态无效");
        }
        LocalDate from = query.getDiscoveredFrom();
        LocalDate to = query.getDiscoveredTo();
        Assert.isTrue(from != null && to != null && from.isAfter(to),
                "order.problem.date-range-invalid", "发现日期范围无效");
    }

    public static void orderOptionQuery(ProblemOrderOptionVO query) {
        if (query == null) {
            return;
        }
        ProblemValidation.text(query.getKeyword(), 128);
        if (query.getSalespersonId() != null) {
            ProblemValidation.id(query.getSalespersonId());
        }
        if (StringUtils.isNotBlank(query.getStatus())) {
            Assert.isNull(OrderEnum.Status.ofCode(query.getStatus().strip()),
                    "order.problem.status-invalid", "订单状态无效");
        }
        if (StringUtils.isNotBlank(query.getCurrency())) {
            Assert.isNull(CurrencyEnum.ofCode(query.getCurrency().strip()),
                    "order.currency-invalid", "订单币种无效");
        }
    }

    public static void saveForm(SalesOrderProblemVO form, boolean updating) {
        Assert.isNull(form, "order.problem.form-required", "请提交问题单资料");
        ProblemValidation.requestId(form.getRequestId());
        if (updating) {
            ProblemValidation.id(form.getId());
            ProblemValidation.version(form.getVersion());
            if (form.getOrderId() != null) {
                ProblemValidation.id(form.getOrderId());
            }
        } else {
            Assert.isNull(form.getOrderId(), "order.problem.order-required", "请选择关联的原销售订单");
            ProblemValidation.id(form.getOrderId());
        }
        ProblemValidation.requiredText(form.getTitle(), 256, "order.problem.title-required", "请填写问题标题");
        if (StringUtils.isNotBlank(form.getProblemType())) {
            Assert.isNull(ProblemEnum.ProblemType.ofCode(form.getProblemType().strip()),
                    "order.problem.type-invalid", "问题类型编码无效");
        }
        Assert.isNull(form.getDiscoveredDate(), "order.problem.discovered-date-required", "请填写发现日期");
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Taipei"));
        Assert.isTrue(form.getDiscoveredDate().isAfter(today),
                "order.problem.discovered-date-future", "发现日期不能晚于今日");
        ProblemValidation.requiredText(form.getDescription(), 4096,
                "order.problem.description-required", "请填写问题描述");
        ProblemValidation.requiredText(form.getCause(), 4096,
                "order.problem.cause-required", "请填写产生原因，未明可填写“待核实”");
        ProblemValidation.text(form.getResolution(), 4096);
        ProblemValidation.optionalNonNegativeAmount(form.getOriginalLossAmount(),
                "order.problem.original-loss-invalid", "原币损失金额不能为负，最多两位小数");
        ProblemValidation.attachmentIds(form.getAttachmentIds(), false);

        // 草稿可选财务字段精度校验
        ProblemValidation.optionalNonNegativeAmount(form.getLossAmount(),
                "order.problem.loss-amount-invalid", "人民币损失金额不能为负，最多两位小数");
        ProblemValidation.optionalNonNegativeAmount(form.getNewLossAmount(),
                "order.problem.new-loss-invalid", "新增人民币损失不能为负，最多两位小数");
        ProblemValidation.optionalNonNegativeAmount(form.getCompensationAmount(),
                "order.problem.compensation-amount-invalid", "赔付金额不能为负，最多两位小数");
        ProblemValidation.optionalNonNegativeAmount(form.getDeductionAmount(),
                "order.problem.deduction-amount-invalid", "例外扣成金额不能为负，最多两位小数");
        ProblemValidation.text(form.getLossRemark(), 1024);
        ProblemValidation.text(form.getCompensationRemark(), 1024);
        ProblemValidation.text(form.getDeductionReason(), 1024);
        ProblemValidation.text(form.getDeductionBasis(), 1024);
        ProblemValidation.lossItems(form.getLossItems());
    }

    public static void supplement(SalesOrderProblemVO form) {
        Assert.isNull(form, "order.problem.form-required", "请提交补充处理资料");
        ProblemValidation.requestId(form.getRequestId());
        ProblemValidation.id(form.getId());
        ProblemValidation.version(form.getVersion());
        boolean nothingProvided = form.getResolution() == null && form.getAttachmentIds() == null;
        Assert.isTrue(nothingProvided, "order.problem.supplement-empty", "请填写处理说明或提交附件");
        ProblemValidation.text(form.getResolution(), 4096);
        ProblemValidation.attachmentIds(form.getAttachmentIds(), false);
    }

    public static void confirm(SalesOrderProblemConfirmVO form, boolean isChange) {
        Assert.isNull(form, "order.problem.form-required", "请提交财务确认方案");
        ProblemValidation.requestId(form.getRequestId());
        ProblemValidation.id(form.getId());
        ProblemValidation.version(form.getVersion());
        if (isChange) {
            ProblemValidation.requiredText(form.getChangeReason(), 1024,
                    "order.problem.change-reason-required", "修改已确认财务方案必须填写变更原因");
        }
        Assert.isNull(form.getLossAmount(), "order.problem.loss-amount-required",
                "财务确认必须明确填写人民币损失金额，0 须显式填写");
        ProblemValidation.nonNegativeAmount(form.getLossAmount(),
                "order.problem.loss-amount-invalid", "人民币损失金额不能为负，最多两位小数");
        ProblemValidation.optionalNonNegativeAmount(form.getNewLossAmount(),
                "order.problem.new-loss-invalid", "新增人民币损失不能为负，最多两位小数");
        if (form.getNewLossAmount() != null) {
            Assert.isTrue(form.getNewLossAmount().compareTo(form.getLossAmount()) > 0,
                    "order.problem.new-loss-exceeds", "新增人民币损失不能超过人民币确认损失");
        }
        ProblemValidation.text(form.getLossRemark(), 1024);
        ProblemValidation.lossItems(form.getLossItems());

        BigDecimal comp = form.getCompensationAmount() == null ? BigDecimal.ZERO : form.getCompensationAmount();
        ProblemValidation.nonNegativeAmount(comp,
                "order.problem.compensation-amount-invalid", "确认赔付总额不能为负，最多两位小数");
        Assert.isTrue(comp.compareTo(form.getLossAmount()) > 0,
                "order.problem.compensation-exceeds-loss", "确认赔付总额不能超过人民币确认损失");
        ProblemValidation.text(form.getCompensationRemark(), 1024);

        BigDecimal deduction = form.getDeductionAmount() == null ? BigDecimal.ZERO : form.getDeductionAmount();
        ProblemValidation.nonNegativeAmount(deduction,
                "order.problem.deduction-amount-invalid", "例外扣成金额不能为负，最多两位小数");
        Assert.isTrue(deduction.compareTo(form.getLossAmount()) > 0,
                "order.problem.deduction-exceeds-loss", "例外扣成金额不能超过人民币确认损失");
        if (deduction.signum() > 0) {
            ProblemValidation.requiredText(form.getDeductionReason(), 1024,
                    "order.problem.deduction-reason-required", "选择例外扣销售提成时必须填写原因");
            ProblemValidation.requiredText(form.getDeductionBasis(), 1024,
                    "order.problem.deduction-basis-required", "选择例外扣销售提成时必须填写依据");
        } else {
            boolean unexpectedDeductionFields = StringUtils.isNotBlank(form.getDeductionReason())
                    || StringUtils.isNotBlank(form.getDeductionBasis());
            Assert.isTrue(unexpectedDeductionFields, "order.problem.deduction-fields-not-allowed",
                    "不扣销售提成时无需填写扣成原因或依据");
        }
        if (form.getConfirmedRevisionVersion() != null) {
            ProblemValidation.version(form.getConfirmedRevisionVersion());
        }
        if (form.getDraftRevisionVersion() != null) {
            ProblemValidation.version(form.getDraftRevisionVersion());
        }
    }

    public static void action(SalesOrderProblemActionVO form, boolean requireReason) {
        Assert.isNull(form, "order.problem.form-required", "请提交操作信息");
        ProblemValidation.requestId(form.getRequestId());
        ProblemValidation.id(form.getId());
        ProblemValidation.version(form.getVersion());
        if (requireReason) {
            ProblemValidation.requiredText(form.getReason(), 1024,
                    "order.problem.void-reason-required", "作废问题单必须填写作废原因");
        }
        if (form.getDraftRevisionId() != null) {
            ProblemValidation.id(form.getDraftRevisionId());
        }
        if (form.getDraftRevisionVersion() != null) {
            ProblemValidation.version(form.getDraftRevisionVersion());
        }
        if (form.getConfirmedRevisionVersion() != null) {
            ProblemValidation.version(form.getConfirmedRevisionVersion());
        }
    }

    public static void compensationPayment(ProblemCompensationPaymentVO form, boolean offline) {
        Assert.isNull(form, "order.problem.form-required", "请提交赔付付款资料");
        ProblemValidation.requestId(form.getRequestId());
        ProblemValidation.id(form.getProblemId());
        ProblemValidation.version(form.getProblemVersion());
        ProblemValidation.requiredText(form.getPayeeName(), 128,
                "order.problem.payee-name-required", "请填写收款对象名称");
        ProblemValidation.requiredText(form.getAccountName(), 128,
                "order.problem.account-name-required", "请填写收款户名");
        ProblemValidation.requiredText(form.getBankName(), 128,
                "order.problem.bank-name-required", "请填写开户银行");
        ProblemValidation.requiredText(form.getAccountNo(), 64,
                "order.problem.account-no-required", "请填写收款账号");
        ProblemValidation.positiveAmount(form.getAmount(),
                "order.problem.compensation-amount-invalid", "本次赔付金额必须大于 0，最多两位小数");
        ProblemValidation.text(form.getRemark(), 1024);
        if (offline) {
            ProblemValidation.id(form.getAccountId());
            Assert.isNull(form.getOccurredAt(), "finance.fund.occurred-at-required", "请填写实际付款时间");
            Assert.isTrue(form.getOccurredAt().isAfter(OffsetDateTime.now()),
                    "finance.fund.occurred-at-future", "实际付款时间不能晚于当前时间");
            ProblemValidation.attachmentIds(form.getAttachmentIds(), true);
        }
    }

    private static void lossItems(List<SalesOrderProblemLossItemVO> items) {
        if (items == null) {
            return;
        }
        for (SalesOrderProblemLossItemVO item : items) {
            Assert.isNull(item, "order.problem.loss-items-required", "损失组成明细不能为空");
            ProblemValidation.requiredText(item.getDescription(), 1024,
                    "order.problem.loss-item-description-required", "损失组成明细说明不能为空");
            ProblemValidation.positiveAmount(item.getAmount(),
                    "order.problem.loss-item-amount-invalid", "损失组成明细金额必须大于 0，最多两位小数");
            String sourceType = StringUtils.trimToNull(item.getSourceType());
            Long sourceId = item.getSourceId();
            if (sourceType != null || sourceId != null) {
                boolean incomplete = sourceType == null || sourceId == null || sourceId <= 0;
                Assert.isTrue(incomplete, "order.problem.loss-source-invalid", "已计损来源类型与来源主键必须成对填写");
                Assert.isNull(ProblemEnum.LossSourceType.ofCode(sourceType),
                        "order.problem.loss-source-invalid", "已计损来源类型无效");
            }
        }
    }

    private static void attachmentIds(List<Long> ids, boolean required) {
        if (required) {
            Assert.isEmpty(ids, "finance.fund.attachments-required", "请至少提交一份有效凭证");
        }
        if (ids == null) {
            return;
        }
        Set<Long> seen = new HashSet<>();
        for (Long id : ids) {
            boolean invalid = id == null || id <= 0 || !seen.add(id);
            Assert.isTrue(invalid, "order.problem.attachment-invalid", "附件无效或重复");
        }
    }

    private static void optionalNonNegativeAmount(BigDecimal value, String code, String message) {
        if (value == null) {
            return;
        }
        ProblemValidation.nonNegativeAmount(value, code, message);
    }

    private static void nonNegativeAmount(BigDecimal value, String code, String message) {
        boolean invalid = value == null || value.signum() < 0
                || value.compareTo(CurrencyEnum.AMOUNT_UPPER_EXCLUSIVE) >= 0
                || value.stripTrailingZeros().scale() > 2;
        Assert.isTrue(invalid, code, message);
    }

    private static void positiveAmount(BigDecimal value, String code, String message) {
        boolean invalid = value == null || value.signum() <= 0
                || value.compareTo(CurrencyEnum.AMOUNT_UPPER_EXCLUSIVE) >= 0
                || value.stripTrailingZeros().scale() > 2;
        Assert.isTrue(invalid, code, message);
    }
}
