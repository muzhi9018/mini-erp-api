package com.muzhi.minierp.enums;

import lombok.Getter;

/**
 * <p>
 * 公司资金账户、启账、核对与资金流水的业务编码。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
public interface FinanceEnum {

    /**
     * 自动任务使用的当前角色编码。
     */
    String SYSTEM_ROLE_CODE = "SYSTEM";

    @Getter
    enum AccountPurpose {

        /**
         * 仅收款
         */
        RECEIPT("RECEIPT", "仅收款", true, false),

        /**
         * 仅付款
         */
        PAYMENT("PAYMENT", "仅付款", false, true),

        /**
         * 收支两用
         */
        BOTH("BOTH", "收支两用", true, true);

        private final String code;

        private final String name;

        private final boolean receiptAllowed;

        private final boolean paymentAllowed;

        AccountPurpose(String code, String name, boolean receiptAllowed, boolean paymentAllowed) {
            this.code = code;
            this.name = name;
            this.receiptAllowed = receiptAllowed;
            this.paymentAllowed = paymentAllowed;
        }

        /**
         * 未知用途返回空，不回退为收支两用。
         */
        public static AccountPurpose ofCode(String code) {
            for (AccountPurpose purpose : values()) {
                if (purpose.getCode().equals(code)) {
                    return purpose;
                }
            }
            return null;
        }

        /**
         * 是否允许流入，零金额订单结算按收入方向校验。
         */
        public boolean allowsInflow() {
            return this.receiptAllowed;
        }

        /**
         * 是否允许流出。
         */
        public boolean allowsOutflow() {
            return this.paymentAllowed;
        }
    }

    @Getter
    enum TransactionType {

        /**
         * 订单实际 CNY 结算收入
         */
        ORDER_SETTLEMENT("ORDER_SETTLEMENT", "订单结算", false),

        /**
         * 付款执行支出
         */
        PAYMENT("PAYMENT", "付款执行", true),

        /**
         * 工资发放支出
         */
        PAYROLL("PAYROLL", "工资发放", true),

        /**
         * 代理佣金发放支出
         */
        COMMISSION("COMMISSION", "代理佣金发放", true),

        /**
         * 真实 CNY 退款或退回
         */
        REFUND("REFUND", "真实退款", false),

        /**
         * 期初余额留痕调整
         */
        OPENING_ADJUSTMENT("OPENING_ADJUSTMENT", "期初调整", false),

        /**
         * 记账冲正
         */
        REVERSAL("REVERSAL", "记账冲正", false),

        /**
         * 记账更正重记
         */
        REPLACEMENT("REPLACEMENT", "更正重记", false);

        private final String code;

        private final String name;

        private final boolean expense;

        TransactionType(String code, String name, boolean expense) {
            this.code = code;
            this.name = name;
            this.expense = expense;
        }

        /**
         * 未知类型返回空，不回退为正常流水类型。
         */
        public static TransactionType ofCode(String code) {
            for (TransactionType type : values()) {
                if (type.getCode().equals(code)) {
                    return type;
                }
            }
            return null;
        }

        /**
         * 是否固定为支出方向，金额以负数保存。
         */
        public boolean isExpense() {
            return this.expense;
        }
    }

    @Getter
    enum TransactionStatus {

        /**
         * 银行结果待核对
         */
        UNKNOWN("UNKNOWN", "结果待核对"),

        /**
         * 确认未发生
         */
        FAILED("FAILED", "确认未发生"),

        /**
         * 已入账，属于正式资金流水
         */
        POSTED("POSTED", "已入账");

        private final String code;

        private final String name;

        TransactionStatus(String code, String name) {
            this.code = code;
            this.name = name;
        }

        /**
         * 未知状态返回空，不回退为已入账。
         */
        public static TransactionStatus ofCode(String code) {
            for (TransactionStatus status : values()) {
                if (status.getCode().equals(code)) {
                    return status;
                }
            }
            return null;
        }
    }

    /**
     * 订单完结记录的派生入账状态，不单独持久化订单状态。
     */
    @Getter
    enum CompletionPostingStatus {

        /**
         * 历史完结记录，未启用 F3 独立入账
         */
        LEGACY("LEGACY", "历史完结"),

        /**
         * 已完结，等待手动或到期自动入账
         */
        PENDING_POSTING("PENDING_POSTING", "已完结待入账"),

        /**
         * 已独立入账并冻结正式计提结果
         */
        POSTED("POSTED", "已入账");

        private final String code;

        private final String name;

        CompletionPostingStatus(String code, String name) {
            this.code = code;
            this.name = name;
        }

        /**
         * 未知状态返回空，不回退为待入账。
         */
        public static CompletionPostingStatus ofCode(String code) {
            for (CompletionPostingStatus status : values()) {
                if (status.getCode().equals(code)) {
                    return status;
                }
            }
            return null;
        }
    }

    /**
     * 正式入账来源，按关联收入流水的角色编码派生。
     */
    @Getter
    enum PostingSource {

        /**
         * 当前财务或管理员手动入账
         */
        MANUAL("MANUAL", "手动入账"),

        /**
         * 自动任务使用 SYSTEM 角色入账
         */
        AUTO("AUTO", "自动入账");

        private final String code;

        private final String name;

        PostingSource(String code, String name) {
            this.code = code;
            this.name = name;
        }
    }

    /**
     * F3 正式计提状态，发放状态由 F4 维护，本阶段不伪造。
     */
    @Getter
    enum CommissionStatus {

        /**
         * 已入账并冻结正式计提
         */
        CONFIRMED("CONFIRMED", "已计提");

        private final String code;

        private final String name;

        CommissionStatus(String code, String name) {
            this.code = code;
            this.name = name;
        }
    }
}
