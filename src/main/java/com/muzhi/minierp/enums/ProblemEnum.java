package com.muzhi.minierp.enums;

import lombok.Getter;

/**
 * <p>
 * F5 销售订单问题单、财务版本、赔付进度、例外扣成与操作历史业务编码。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-18
 */
public interface ProblemEnum {

    /**
     * 问题处理状态，对应 sales_order_problem.status。
     */
    @Getter
    enum Status {

        DRAFT("DRAFT", "草稿"),
        PROCESSING("PROCESSING", "处理中"),
        CLOSED("CLOSED", "已关闭"),
        VOIDED("VOIDED", "已作废");

        private final String code;

        private final String name;

        Status(String code, String name) {
            this.code = code;
            this.name = name;
        }

        public static Status ofCode(String code) {
            for (Status status : values()) {
                if (status.getCode().equals(code)) {
                    return status;
                }
            }
            return null;
        }
    }

    /**
     * 问题单财务版本状态，对应 sales_order_problem_revision.status。
     */
    @Getter
    enum RevisionStatus {

        DRAFT("DRAFT", "待确认"),
        CONFIRMED("CONFIRMED", "当前生效"),
        SUPERSEDED("SUPERSEDED", "已被替代"),
        VOIDED("VOIDED", "已作废");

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

    /**
     * 派生财务确认进度。
     */
    @Getter
    enum FinanceConfirmStatus {

        UNCONFIRMED("UNCONFIRMED", "未确认"),
        CONFIRMED("CONFIRMED", "已确认"),
        CHANGE_PENDING("CHANGE_PENDING", "变更待确认");

        private final String code;

        private final String name;

        FinanceConfirmStatus(String code, String name) {
            this.code = code;
            this.name = name;
        }

        public static FinanceConfirmStatus ofCode(String code) {
            for (FinanceConfirmStatus status : values()) {
                if (status.getCode().equals(code)) {
                    return status;
                }
            }
            return null;
        }
    }

    /**
     * 派生赔付执行进度。
     */
    @Getter
    enum CompensationProgress {

        NO_COMPENSATION("NO_COMPENSATION", "无需赔付"),
        PENDING("PENDING", "待支付"),
        PARTIAL("PARTIAL", "部分已付"),
        PAID("PAID", "已付清"),
        UNKNOWN("UNKNOWN", "结果待核对");

        private final String code;

        private final String name;

        CompensationProgress(String code, String name) {
            this.code = code;
            this.name = name;
        }

        public static CompensationProgress ofCode(String code) {
            for (CompensationProgress progress : values()) {
                if (progress.getCode().equals(code)) {
                    return progress;
                }
            }
            return null;
        }
    }

    /**
     * 派生例外扣成进度，本期仅保留不扣与待处理。
     */
    @Getter
    enum DeductionStatus {

        NONE("NONE", "不扣"),
        PENDING("PENDING", "待处理");

        private final String code;

        private final String name;

        DeductionStatus(String code, String name) {
            this.code = code;
            this.name = name;
        }

        public static DeductionStatus ofCode(String code) {
            for (DeductionStatus status : values()) {
                if (status.getCode().equals(code)) {
                    return status;
                }
            }
            return null;
        }
    }

    /**
     * 问题分类编码。
     */
    @Getter
    enum ProblemType {

        QUALITY("QUALITY", "质量异常"),
        DAMAGE_SHORTAGE("DAMAGE_SHORTAGE", "破损短少"),
        DELAY("DELAY", "交期延误"),
        RESHIPMENT("RESHIPMENT", "售后补发"),
        DISCOUNT("DISCOUNT", "客诉折让"),
        OTHER("OTHER", "其他");

        private final String code;

        private final String name;

        ProblemType(String code, String name) {
            this.code = code;
            this.name = name;
        }

        public static ProblemType ofCode(String code) {
            for (ProblemType type : values()) {
                if (type.getCode().equals(code)) {
                    return type;
                }
            }
            return null;
        }
    }

    /**
     * 已计损明细引用来源类型，对应 sales_order_problem_loss_item.source_type。
     */
    @Getter
    enum LossSourceType {

        ORDER_SETTLEMENT("ORDER_SETTLEMENT", "原订单结算"),
        ORDER_COST("ORDER_COST", "订单成本"),
        PURCHASE_ORDER("PURCHASE_ORDER", "关联采购单"),
        PROBLEM_LOSS_ITEM("PROBLEM_LOSS_ITEM", "其他问题损失明细");

        private final String code;

        private final String name;

        LossSourceType(String code, String name) {
            this.code = code;
            this.name = name;
        }

        public static LossSourceType ofCode(String code) {
            for (LossSourceType type : values()) {
                if (type.getCode().equals(code)) {
                    return type;
                }
            }
            return null;
        }
    }

    /**
     * 问题单操作历史编码，对应 sales_order_problem_change.action。
     */
    @Getter
    enum ChangeAction {

        CREATE_DRAFT("CREATE_DRAFT", "保存草稿"),
        CREATE("CREATE", "新建并进入处理中"),
        UPDATE("UPDATE", "编辑问题单"),
        START_PROCESSING("START_PROCESSING", "开始处理"),
        SUPPLEMENT_RESOLUTION("SUPPLEMENT_RESOLUTION", "补充处理说明及附件"),
        CONFIRM("CONFIRM", "财务确认损失与赔付方案"),
        SUBMIT_CHANGE("SUBMIT_CHANGE", "提交财务变更待确认"),
        RECONFIRM("RECONFIRM", "重新确认财务方案"),
        CLOSE("CLOSE", "关闭问题单"),
        VOID("VOID", "作废问题单"),
        ARRANGE_PAYMENT("ARRANGE_PAYMENT", "安排赔付付款单"),
        OFFLINE_PAYMENT("OFFLINE_PAYMENT", "线下实付补记"),
        EXECUTE_PAYMENT("EXECUTE_PAYMENT", "执行赔付支付"),
        RECORD_UNKNOWN("RECORD_UNKNOWN", "登记赔付结果待核对"),
        CONFIRM_SUCCESS("CONFIRM_SUCCESS", "核实原赔付交易成功"),
        CONFIRM_FAILED("CONFIRM_FAILED", "核实原赔付交易未扣款"),
        FUND_REFUND("FUND_REFUND", "赔付资金退款联动"),
        FUND_REVERSE("FUND_REVERSE", "赔付资金冲正联动"),
        FUND_CORRECT("FUND_CORRECT", "赔付资金更正联动");

        private final String code;

        private final String name;

        ChangeAction(String code, String name) {
            this.code = code;
            this.name = name;
        }
    }
}
