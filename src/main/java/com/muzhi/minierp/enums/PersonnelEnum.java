package com.muzhi.minierp.enums;

import lombok.Getter;

/**
 * <p>
 * 人员月度发放、复核、补发及付款回写相关业务编码。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public interface PersonnelEnum {

    @Getter
    enum PayoutType {

        PAYROLL("PAYROLL", "销售工资"),
        COMMISSION("COMMISSION", "代理佣金");

        private final String code;

        private final String name;

        PayoutType(String code, String name) {
            this.code = code;
            this.name = name;
        }

        public static PayoutType ofCode(String code) {
            for (PayoutType type : values()) {
                if (type.getCode().equals(code)) {
                    return type;
                }
            }
            return null;
        }
    }

    @Getter
    enum Status {

        DRAFT("DRAFT", "待核对"),
        PENDING("PENDING", "待复核"),
        REJECTED("REJECTED", "已退回"),
        APPROVED("APPROVED", "已通过");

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

    @Getter
    enum Action {

        GENERATE("GENERATE", "生成发放单"),
        GENERATE_FAILED("GENERATE_FAILED", "生成失败"),
        UPDATE_ACCOUNT("UPDATE_ACCOUNT", "维护收款资料"),
        SUBMIT("SUBMIT", "提交复核"),
        REJECT("REJECT", "复核退回"),
        APPROVE("APPROVE", "复核通过"),
        SUPPLEMENT("SUPPLEMENT", "正向补发"),
        RECORD_UNKNOWN("RECORD_UNKNOWN", "登记结果待核对"),
        CONFIRM_FAILED("CONFIRM_FAILED", "确认原交易未扣款"),
        PAID("PAID", "整单发放成功");

        private final String code;

        private final String name;

        Action(String code, String name) {
            this.code = code;
            this.name = name;
        }

        public static Action ofCode(String code) {
            for (Action action : values()) {
                if (action.getCode().equals(code)) {
                    return action;
                }
            }
            return null;
        }
    }

    /**
     * 发放单实付进度派生状态。
     */
    @Getter
    enum PaymentState {

        NO_PAYMENT("NO_PAYMENT", "无需发放"),
        PENDING("PENDING", "待全额发放"),
        UNKNOWN("UNKNOWN", "结果待核对"),
        PAID("PAID", "已发放");

        private final String code;

        private final String name;

        PaymentState(String code, String name) {
            this.code = code;
            this.name = name;
        }

        public static PaymentState ofCode(String code) {
            for (PaymentState state : values()) {
                if (state.getCode().equals(code)) {
                    return state;
                }
            }
            return null;
        }
    }

    /**
     * 提成或佣金在月度发放中的只读关联状态。
     */
    @Getter
    enum CommissionPayoutState {

        PENDING("PENDING", "待纳入发放"),
        INCLUDED("INCLUDED", "已纳入待发放"),
        PAID("PAID", "已发放");

        private final String code;

        private final String name;

        CommissionPayoutState(String code, String name) {
            this.code = code;
            this.name = name;
        }

        public static CommissionPayoutState ofCode(String code) {
            for (CommissionPayoutState state : values()) {
                if (state.getCode().equals(code)) {
                    return state;
                }
            }
            return null;
        }
    }
}
