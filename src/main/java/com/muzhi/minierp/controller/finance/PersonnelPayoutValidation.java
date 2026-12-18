package com.muzhi.minierp.controller.finance;

import com.muzhi.minierp.enums.CurrencyEnum;
import com.muzhi.minierp.enums.PersonnelEnum;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.vo.finance.AgentPayoutQueryVO;
import com.muzhi.minierp.vo.finance.AgentPayoutVO;
import com.muzhi.minierp.vo.finance.PersonnelPayoutActionVO;
import com.muzhi.minierp.vo.finance.PersonnelPayoutGenerateVO;
import com.muzhi.minierp.vo.finance.PersonnelPayoutSupplementItemVO;
import com.muzhi.minierp.vo.finance.PersonnelPayoutSupplementVO;
import com.muzhi.minierp.vo.finance.SalesPayrollQueryVO;
import com.muzhi.minierp.vo.finance.SalesPayrollVO;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

/**
 * <p>
 * 销售工资与代理佣金发放 HTTP 边界参数校验，拒绝空值、超长、零额、非法枚举和超精度金额。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public final class PersonnelPayoutValidation {

    private PersonnelPayoutValidation() {
    }

    public static void payrollQuery(SalesPayrollQueryVO query, Integer pageNum, Integer pageSize) {
        Assert.isTrue(pageNum == null || pageNum <= 0, "pagination.page-num-invalid", "当前页必须大于0");
        Assert.isTrue(pageSize == null || pageSize <= 0 || pageSize > 100,
                "pagination.page-size-invalid", "每页数量必须大于0且不超过100");
        if (query == null) {
            return;
        }
        PersonnelPayoutValidation.month(query.getPayoutMonth(), false);
        PersonnelPayoutValidation.text(query.getPayrollNumber(), 64);
        PersonnelPayoutValidation.text(query.getSalespersonName(), 128);
        PersonnelPayoutValidation.text(query.getOrderNumber(), 64);
        if (query.getSalespersonId() != null) {
            Assert.isTrue(query.getSalespersonId() <= 0, "finance.payout.person-invalid", "人员 ID 必须大于 0");
        }
        if (query.getStatus() != null) {
            Assert.isNull(PersonnelEnum.Status.ofCode(query.getStatus()), "finance.payout.status-filter-invalid",
                    "工资发放单状态筛选无效");
        }
        if (query.getPaymentState() != null) {
            Assert.isNull(PersonnelEnum.PaymentState.ofCode(query.getPaymentState()),
                    "finance.payout.payment-state-invalid", "实付进度筛选无效");
        }
    }

    public static void agentQuery(AgentPayoutQueryVO query, Integer pageNum, Integer pageSize) {
        Assert.isTrue(pageNum == null || pageNum <= 0, "pagination.page-num-invalid", "当前页必须大于0");
        Assert.isTrue(pageSize == null || pageSize <= 0 || pageSize > 100,
                "pagination.page-size-invalid", "每页数量必须大于0且不超过100");
        if (query == null) {
            return;
        }
        PersonnelPayoutValidation.month(query.getPayoutMonth(), false);
        PersonnelPayoutValidation.text(query.getPayoutNumber(), 64);
        PersonnelPayoutValidation.text(query.getAgentName(), 128);
        PersonnelPayoutValidation.text(query.getOrderNumber(), 64);
        if (query.getAgentId() != null) {
            Assert.isTrue(query.getAgentId() <= 0, "finance.payout.person-invalid", "人员 ID 必须大于 0");
        }
        if (query.getStatus() != null) {
            Assert.isNull(PersonnelEnum.Status.ofCode(query.getStatus()), "finance.payout.status-filter-invalid",
                    "佣金发放单状态筛选无效");
        }
        if (query.getPaymentState() != null) {
            Assert.isNull(PersonnelEnum.PaymentState.ofCode(query.getPaymentState()),
                    "finance.payout.payment-state-invalid", "实付进度筛选无效");
        }
    }

    public static void id(Long id) {
        Assert.isTrue(id == null || id <= 0, "finance.payout.id-invalid", "业务 ID 必须大于 0");
    }

    public static void monthQuery(String payoutMonth) {
        PersonnelPayoutValidation.month(payoutMonth, true);
    }

    public static void generate(PersonnelPayoutGenerateVO form) {
        Assert.isNull(form, "finance.payout.form-required", "请提交生成请求");
        PersonnelPayoutValidation.month(form.getPayoutMonth(), true);
        Assert.isTrue(form.getPayeeId() == null || form.getPayeeId() <= 0, "finance.payout.person-invalid",
                "请指定有效的人员档案 ID");
        Assert.isNull(form.getRequestId(), "finance.payout.request-required", "请提供本次提交的唯一标识");
    }

    public static void action(PersonnelPayoutActionVO form, boolean reject) {
        Assert.isNull(form, "finance.payout.form-required", "请提交操作请求");
        Assert.isTrue(form.getId() == null || form.getId() <= 0, "finance.payout.id-invalid", "业务 ID 必须大于 0");
        PersonnelPayoutValidation.version(form.getVersion());
        Assert.isNull(form.getRequestId(), "finance.payout.request-required", "请提供本次提交的唯一标识");
        if (reject) {
            boolean missing = form.getReason() == null || form.getReason().isBlank();
            Assert.isTrue(missing, "finance.payout.reject-reason-required", "请填写退回原因");
            PersonnelPayoutValidation.text(form.getReason(), 1024);
        }
    }

    public static void payrollAccount(SalesPayrollVO form) {
        Assert.isNull(form, "finance.payout.form-required", "请提交收款资料");
        PersonnelPayoutValidation.accountCommon(form.getId(), form.getVersion(), form.getRequestId());
        PersonnelPayoutValidation.account(form.getAccountName(), form.getBankName(), form.getAccountNo());
    }

    public static void agentAccount(AgentPayoutVO form) {
        Assert.isNull(form, "finance.payout.form-required", "请提交收款资料");
        PersonnelPayoutValidation.accountCommon(form.getId(), form.getVersion(), form.getRequestId());
        PersonnelPayoutValidation.account(form.getAccountName(), form.getBankName(), form.getAccountNo());
    }

    public static void supplement(PersonnelPayoutSupplementVO form) {
        Assert.isNull(form, "finance.payout.form-required", "请提交补发请求");
        Assert.isTrue(form.getOriginalId() == null || form.getOriginalId() <= 0, "finance.payout.id-invalid",
                "请指定原正常发放单");
        Assert.isNull(form.getRequestId(), "finance.payout.request-required", "请提供本次提交的唯一标识");
        boolean reasonMissing = form.getReason() == null || form.getReason().isBlank();
        Assert.isTrue(reasonMissing, "finance.payout.supplement-reason-required", "请填写补发原因及依据");
        PersonnelPayoutValidation.text(form.getReason(), 1024);
        Assert.isEmpty(form.getItems(), "finance.payout.supplement-items-required", "请提交至少一项补发明细");
        Set<Long> completions = new HashSet<>();
        for (PersonnelPayoutSupplementItemVO item : form.getItems()) {
            Assert.isNull(item, "finance.payout.supplement-items-required", "补发明细不能为空");
            Assert.isTrue(item.getCompletionId() == null || item.getCompletionId() <= 0,
                    "finance.payout.id-invalid", "请指定完结来源");
            if (item.getOriginalItemId() != null) {
                Assert.isTrue(item.getOriginalItemId() <= 0, "finance.payout.id-invalid", "原明细 ID 必须大于 0");
            }
            BigDecimal amount = item.getAmount();
            boolean invalidAmount = amount == null || amount.signum() <= 0
                    || amount.compareTo(CurrencyEnum.AMOUNT_UPPER_EXCLUSIVE) >= 0
                    || amount.stripTrailingZeros().scale() > 2;
            Assert.isTrue(invalidAmount, "finance.payout.supplement-amount-invalid",
                    "补发金额必须大于 0，最多两位小数");
            Assert.isTrue(!completions.add(item.getCompletionId()), "finance.payout.supplement-source-duplicate",
                    "同一补发单不能重复包含同一完结来源");
        }
    }

    private static void accountCommon(Long id, Integer version, java.util.UUID requestId) {
        Assert.isTrue(id == null || id <= 0, "finance.payout.id-invalid", "业务 ID 必须大于 0");
        PersonnelPayoutValidation.version(version);
        Assert.isNull(requestId, "finance.payout.request-required", "请提供本次提交的唯一标识");
    }

    private static void account(String accountName, String bankName, String accountNo) {
        boolean nameMissing = accountName == null || accountName.isBlank();
        Assert.isTrue(nameMissing, "finance.payout.account-name-required", "请填写收款户名");
        PersonnelPayoutValidation.text(accountName, 128);
        boolean bankMissing = bankName == null || bankName.isBlank();
        Assert.isTrue(bankMissing, "finance.payout.bank-name-required", "请填写开户银行");
        PersonnelPayoutValidation.text(bankName, 128);
        boolean noMissing = accountNo == null || accountNo.isBlank();
        Assert.isTrue(noMissing, "finance.payout.account-no-required", "请填写收款账号");
        PersonnelPayoutValidation.text(accountNo, 64);
    }

    private static void version(Integer version) {
        boolean invalid = version == null || version < 0 || version == Integer.MAX_VALUE;
        Assert.isTrue(invalid, "finance.payout.version-required", "请提交有效的发放单版本");
    }

    private static void month(String value, boolean required) {
        if (value == null || value.isBlank()) {
            if (required) {
                Assert.isTrue(true, "finance.payout.month-required", "请指定发放月份");
            }
            return;
        }
        boolean valid = value.matches("\\d{4}-(0[1-9]|1[0-2])");
        Assert.isTrue(!valid, "finance.payout.month-invalid", "月份格式必须为 YYYY-MM");
    }

    private static void text(String value, int maximum) {
        boolean invalid = value != null
                && (value.codePointCount(0, value.length()) > maximum || value.indexOf(0) >= 0);
        Assert.isTrue(invalid, "finance.payout.text-too-long", "文本不能超过 {0} 个字符或包含空字符", maximum);
    }
}
