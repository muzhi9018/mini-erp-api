package com.muzhi.minierp.enums;

import lombok.Getter;

/**
 * <p>
 * F2 采购至付款业务编码：审批版本、垫付、直付约定、应付、报销、付款阶段、验收、票据及操作历史。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
public interface PurchaseEnum {

    @Getter
    enum RevisionStatus {

        DRAFT("DRAFT", "草稿"),
        PENDING("PENDING", "待审批"),
        REJECTED("REJECTED", "已驳回"),
        APPROVED("APPROVED", "已批准"),
        SUPERSEDED("SUPERSEDED", "已被替代"),
        VOIDED("VOIDED", "已终止");

        private final String code;

        private final String name;

        RevisionStatus(String code, String name) {
            this.code = code;
            this.name = name;
        }

        public static RevisionStatus ofCode(String code) {
            for (RevisionStatus status : values()) {
                if (status.getCode().equals(code)) {
                    return status;
                }
            }
            return null;
        }
    }

    @Getter
    enum PaymentTerm {

        PREPAID("PREPAID", "先付款后收货"),
        ON_ACCEPTANCE("ON_ACCEPTANCE", "验收后付款"),
        SPLIT("SPLIT", "订金加尾款");

        private final String code;

        private final String name;

        PaymentTerm(String code, String name) {
            this.code = code;
            this.name = name;
        }

        public static PaymentTerm ofCode(String code) {
            for (PaymentTerm term : values()) {
                if (term.getCode().equals(code)) {
                    return term;
                }
            }
            return null;
        }
    }

    @Getter
    enum PayableStatus {

        ACTIVE("ACTIVE", "有效"),
        VOIDED("VOIDED", "已终止");

        private final String code;

        private final String name;

        PayableStatus(String code, String name) {
            this.code = code;
            this.name = name;
        }

        public static PayableStatus ofCode(String code) {
            for (PayableStatus status : values()) {
                if (status.getCode().equals(code)) {
                    return status;
                }
            }
            return null;
        }
    }

    @Getter
    enum PayableWriteoffStatus {

        UNPAID("UNPAID", "未核销"),
        PARTIAL("PARTIAL", "部分核销"),
        SETTLED("SETTLED", "已结清"),
        VOIDED("VOIDED", "已作废");

        private final String code;

        private final String name;

        PayableWriteoffStatus(String code, String name) {
            this.code = code;
            this.name = name;
        }

        public static PayableWriteoffStatus ofCode(String code) {
            for (PayableWriteoffStatus status : values()) {
                if (status.getCode().equals(code)) {
                    return status;
                }
            }
            return null;
        }
    }

    @Getter
    enum PaymentStatus {

        ACTIVE("ACTIVE", "有效"),
        VOIDED("VOIDED", "已作废");

        private final String code;

        private final String name;

        PaymentStatus(String code, String name) {
            this.code = code;
            this.name = name;
        }

        public static PaymentStatus ofCode(String code) {
            for (PaymentStatus status : values()) {
                if (status.getCode().equals(code)) {
                    return status;
                }
            }
            return null;
        }
    }

    @Getter
    enum PaymentExecutionStatus {

        PENDING("PENDING", "待执行"),
        PARTIAL("PARTIAL", "部分已支付"),
        PAID("PAID", "已支付"),
        UNKNOWN("UNKNOWN", "结果待核对"),
        PAUSED("PAUSED", "采购变更暂停"),
        VOIDED("VOIDED", "已作废");

        private final String code;

        private final String name;

        PaymentExecutionStatus(String code, String name) {
            this.code = code;
            this.name = name;
        }

        public static PaymentExecutionStatus ofCode(String code) {
            for (PaymentExecutionStatus status : values()) {
                if (status.getCode().equals(code)) {
                    return status;
                }
            }
            return null;
        }
    }

    @Getter
    enum PaymentTab {

        ALL("ALL", "付款汇总"),
        EMPLOYEE("EMPLOYEE", "员工报销"),
        SUPPLIER("SUPPLIER", "供应商付款"),
        COMPENSATION("COMPENSATION", "订单赔付"),
        PAYROLL("PAYROLL", "员工薪资"),
        COMMISSION("COMMISSION", "代理佣金");

        private final String code;

        private final String name;

        PaymentTab(String code, String name) {
            this.code = code;
            this.name = name;
        }

        public static PaymentTab ofCode(String code) {
            for (PaymentTab tab : values()) {
                if (tab.getCode().equals(code)) {
                    return tab;
                }
            }
            return null;
        }
    }

    @Getter
    enum ReceiptStatus {

        PENDING("PENDING", "待收货"),
        EXCEPTION("EXCEPTION", "验收异常"),
        ACCEPTED("ACCEPTED", "验收通过");

        private final String code;

        private final String name;

        ReceiptStatus(String code, String name) {
            this.code = code;
            this.name = name;
        }

        public static ReceiptStatus ofCode(String code) {
            for (ReceiptStatus status : values()) {
                if (status.getCode().equals(code)) {
                    return status;
                }
            }
            return null;
        }
    }

    @Getter
    enum InvoiceStatus {

        MISSING("MISSING", "待补票"),
        PENDING("PENDING", "待核对"),
        WAIT_RECEIPT("WAIT_RECEIPT", "已到票待匹配"),
        MISMATCH("MISMATCH", "差异待处理"),
        MATCHED("MATCHED", "核对完成");

        private final String code;

        private final String name;

        InvoiceStatus(String code, String name) {
            this.code = code;
            this.name = name;
        }

        public static InvoiceStatus ofCode(String code) {
            for (InvoiceStatus status : values()) {
                if (status.getCode().equals(code)) {
                    return status;
                }
            }
            return null;
        }
    }

    @Getter
    enum AttachmentTarget {

        ADVANCE("ADVANCE", "垫付原件"),
        REIMBURSEMENT("REIMBURSEMENT", "报销补正"),
        RECEIPT("RECEIPT", "验收凭证"),
        INVOICE("INVOICE", "票据凭证");

        private final String code;

        private final String name;

        AttachmentTarget(String code, String name) {
            this.code = code;
            this.name = name;
        }

        public static AttachmentTarget ofCode(String code) {
            for (AttachmentTarget target : values()) {
                if (target.getCode().equals(code)) {
                    return target;
                }
            }
            return null;
        }
    }

    @Getter
    enum ChangeTarget {

        SUPPLIER("SUPPLIER", "供应商"),
        PURCHASE_ORDER("PURCHASE_ORDER", "采购单"),
        REVISION("REVISION", "审批版本"),
        PAYABLE("PAYABLE", "供应商应付"),
        REIMBURSEMENT("REIMBURSEMENT", "采购报销"),
        PAYMENT("PAYMENT", "采购付款"),
        RECEIPT("RECEIPT", "收货验收"),
        INVOICE("INVOICE", "采购票据");

        private final String code;

        private final String name;

        ChangeTarget(String code, String name) {
            this.code = code;
            this.name = name;
        }
    }

    @Getter
    enum ChangeAction {

        CREATE("CREATE", "创建"),
        UPDATE("UPDATE", "修改"),
        CHANGE_STATUS("CHANGE_STATUS", "启停状态变更"),
        CREATE_DRAFT("CREATE_DRAFT", "新建草稿"),
        UPDATE_DRAFT("UPDATE_DRAFT", "修改草稿"),
        SUBMIT("SUBMIT", "提交审批"),
        APPROVE("APPROVE", "审批通过"),
        REJECT("REJECT", "审批驳回"),
        CHANGE_SUBMIT("CHANGE_SUBMIT", "提交变更"),
        CHANGE_APPROVE("CHANGE_APPROVE", "变更通过"),
        CHANGE_REJECT("CHANGE_REJECT", "变更驳回"),
        SUPERSEDE("SUPERSEDE", "版本替代"),
        VOID("VOID", "作废终止"),
        UPDATE_EXTERNAL_NUMBER("UPDATE_EXTERNAL_NUMBER", "修改第三方单号"),
        UNLINK_ORDER("UNLINK_ORDER", "解除订单关联"),
        CANCEL("CANCEL", "取消采购"),
        COST_RECONCILE("COST_RECONCILE", "更正采购成本"),
        UPDATE_REVISION("UPDATE_REVISION", "更新应付版本"),
        SUPPLEMENT("SUPPLEMENT", "补正垫付凭证"),
        REOPEN("REOPEN", "重新核对报销"),
        UPDATE_AMOUNT("UPDATE_AMOUNT", "调整阶段额度"),
        SYNC_PAYEE_ACCOUNT("SYNC_PAYEE_ACCOUNT", "同步供应商收款资料"),
        EXECUTE("EXECUTE", "执行支付"),
        RECORD_UNKNOWN("RECORD_UNKNOWN", "登记结果待核对"),
        CONFIRM_SUCCESS("CONFIRM_SUCCESS", "确认原交易成功"),
        CONFIRM_FAILED("CONFIRM_FAILED", "确认原交易未扣款"),
        FUND_REFUND("FUND_REFUND", "资金退款联动"),
        FUND_REVERSE("FUND_REVERSE", "资金冲正联动"),
        FUND_CORRECT("FUND_CORRECT", "资金更正联动"),
        RECORD("RECORD", "登记验收"),
        CARRY_OVER("CARRY_OVER", "承接原核对结果"),
        REGISTER("REGISTER", "登记票据"),
        CHECK("CHECK", "核对票据"),
        REMATCH("REMATCH", "重新三单匹配");

        private final String code;

        private final String name;

        ChangeAction(String code, String name) {
            this.code = code;
            this.name = name;
        }
    }

    @Getter
    enum OrderCompletionBlocker {

        UNAPPROVED_PURCHASE("UNAPPROVED_PURCHASE", "存在未审批通过的关联采购"),
        PENDING_CHANGE("PENDING_CHANGE", "存在待审批的采购变更"),
        UNSETTLED_PAYABLE("UNSETTLED_PAYABLE", "关联采购款项尚未付清"),
        UNKNOWN_PAYMENT("UNKNOWN_PAYMENT", "关联采购存在结果待核对付款"),
        RECEIPT_NOT_ACCEPTED("RECEIPT_NOT_ACCEPTED", "关联采购尚未收货验收通过"),
        INVOICE_NOT_MATCHED("INVOICE_NOT_MATCHED", "关联采购票据尚未核对完成"),
        COST_MISSING("COST_MISSING", "关联采购来源成本尚未确认"),
        COST_AMOUNT_MISMATCH("COST_AMOUNT_MISMATCH", "关联采购已确认成本与当前批准金额不一致");

        private final String code;

        private final String name;

        OrderCompletionBlocker(String code, String name) {
            this.code = code;
            this.name = name;
        }
    }
}
