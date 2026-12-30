package com.muzhi.minierp.enums;

import lombok.Getter;

/**
 * <p>
 * 订单、收款、成本与完结的业务编码。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
public interface OrderEnum {

    @Getter
    enum Source {

        /**
         * 直接创建
         */
        DIRECT("DIRECT", "直接创建"),

        /**
         * 报价转入
         */
        QUOTATION("QUOTATION", "报价转入");

        private final String code;

        private final String name;

        Source(String code, String name) {
            this.code = code;
            this.name = name;
        }
    }

    @Getter
    enum Status {

        /**
         * 收款中
         */
        RECEIVING("RECEIVING", "收款中"),

        /**
         * 收齐待完结
         */
        PENDING_COMPLETION("PENDING_COMPLETION", "待完结"),

        /**
         * 财务已完结
         */
        COMPLETED("COMPLETED", "已完结"),

        /**
         * 已取消
         */
        CANCELLED("CANCELLED", "已取消");

        private final String code;

        private final String name;

        Status(String code, String name) {
            this.code = code;
            this.name = name;
        }

        /**
         * 未知状态返回空，不回退为收款中。
         */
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
    enum PaymentMethod {

        /**
         * 订金加尾款
         */
        DEPOSIT_BALANCE("DEPOSIT_BALANCE", "订金加尾款"),

        /**
         * 全款
         */
        FULL("FULL", "全款"),

        /**
         * 货到付款
         */
        CASH_ON_DELIVERY("CASH_ON_DELIVERY", "货到付款");

        private final String code;

        private final String name;

        PaymentMethod(String code, String name) {
            this.code = code;
            this.name = name;
        }

        /**
         * 未知付款方式返回空。
         */
        public static PaymentMethod ofCode(String code) {
            for (PaymentMethod method : values()) {
                if (method.getCode().equals(code)) {
                    return method;
                }
            }
            return null;
        }
    }

    @Getter
    enum PaymentCategory {

        /**
         * 订金
         */
        DEPOSIT("DEPOSIT", "订金"),

        /**
         * 尾款
         */
        BALANCE("BALANCE", "尾款"),

        /**
         * 全款收款
         */
        FULL("FULL", "全款"),

        /**
         * 货到付款收款
         */
        CASH_ON_DELIVERY("CASH_ON_DELIVERY", "货到付款");

        private final String code;

        private final String name;

        PaymentCategory(String code, String name) {
            this.code = code;
            this.name = name;
        }

        /**
         * 未知收款分类返回空。
         */
        public static PaymentCategory ofCode(String code) {
            for (PaymentCategory category : values()) {
                if (category.getCode().equals(code)) {
                    return category;
                }
            }
            return null;
        }

        /**
         * 收款分类必须匹配订单付款方式，订金和尾款只用于订金加尾款。
         */
        public static boolean allowed(PaymentMethod method, PaymentCategory category) {
            if (method == null || category == null) {
                return false;
            }
            return switch (method) {
                case DEPOSIT_BALANCE -> category == DEPOSIT || category == BALANCE;
                case FULL -> category == FULL;
                case CASH_ON_DELIVERY -> category == CASH_ON_DELIVERY;
            };
        }
    }

    @Getter
    enum PaymentSource {

        /**
         * 销售录入，需财务审核
         */
        SALESPERSON("SALESPERSON", "销售录入"),

        /**
         * 财务录入，保存即生效
         */
        FINANCE("FINANCE", "财务录入");

        private final String code;

        private final String name;

        PaymentSource(String code, String name) {
            this.code = code;
            this.name = name;
        }
    }

    @Getter
    enum PaymentStatus {

        /**
         * 待审核，不计入收齐
         */
        PENDING("PENDING", "待审核"),

        /**
         * 已生效，计入收齐
         */
        EFFECTIVE("EFFECTIVE", "已生效"),

        /**
         * 已驳回，不计入收齐
         */
        REJECTED("REJECTED", "已驳回"),

        /**
         * 订单取消后作废
         */
        VOIDED("VOIDED", "已作废");

        private final String code;

        private final String name;

        PaymentStatus(String code, String name) {
            this.code = code;
            this.name = name;
        }

        /**
         * 未知状态返回空。
         */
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
    enum InvoiceType {

        /**
         * 不开票，税金为 0
         */
        NONE("NONE", "不开票"),

        /**
         * 按税金点计算
         */
        TAX_RATE("TAX_RATE", "按税金点"),

        /**
         * 直接填写税额
         */
        TAX_AMOUNT("TAX_AMOUNT", "直接税额");

        private final String code;

        private final String name;

        InvoiceType(String code, String name) {
            this.code = code;
            this.name = name;
        }

        /**
         * 未知开票方式返回空。
         */
        public static InvoiceType ofCode(String code) {
            for (InvoiceType type : values()) {
                if (type.getCode().equals(code)) {
                    return type;
                }
            }
            return null;
        }
    }

    @Getter
    enum ItemSource {

        /**
         * 系统商品，使用商品快照
         */
        SKU("SKU", "系统商品"),

        /**
         * 手动录入，不关联商品档案
         */
        MANUAL("MANUAL", "手动录入");

        private final String code;

        private final String name;

        ItemSource(String code, String name) {
            this.code = code;
            this.name = name;
        }
    }

    @Getter
    enum CostSource {

        /**
         * 人工录入的成本
         */
        MANUAL("MANUAL", "人工录入"),

        /**
         * 采购完成自动归集
         */
        PURCHASE("PURCHASE", "采购完成");

        private final String code;

        private final String name;

        CostSource(String code, String name) {
            this.code = code;
            this.name = name;
        }

        /**
         * 未知来源返回空。
         */
        public static CostSource ofCode(String code) {
            for (CostSource source : values()) {
                if (source.getCode().equals(code)) {
                    return source;
                }
            }
            return null;
        }
    }

    @Getter
    enum ReferenceRateSource {

        /**
         * 财务手填参考汇率
         */
        MANUAL("MANUAL", "手填参考汇率"),

        /**
         * 按结算金额除以订单总售价推导
         */
        DERIVED("DERIVED", "自动推导"),

        /**
         * 总售价为 0 或无法推导
         */
        NOT_APPLICABLE("NOT_APPLICABLE", "不适用");

        private final String code;

        private final String name;

        ReferenceRateSource(String code, String name) {
            this.code = code;
            this.name = name;
        }
    }

    @Getter
    enum ConfigStatus {

        /**
         * 启用，可用于新单据
         */
        ENABLED("ENABLED", "启用"),

        /**
         * 停用，仅禁止新增选用
         */
        DISABLED("DISABLED", "停用");

        private final String code;

        private final String name;

        ConfigStatus(String code, String name) {
            this.code = code;
            this.name = name;
        }

        /**
         * 未知状态返回空，不回退为启用。
         */
        public static ConfigStatus ofCode(String code) {
            for (ConfigStatus status : values()) {
                if (status.getCode().equals(code)) {
                    return status;
                }
            }
            return null;
        }
    }

    /**
     * 订单变更对象
     */
    @Getter
    enum ChangeTarget {

        ORDER("ORDER", "订单"),
        ORDER_ITEM("ORDER_ITEM", "商品行"),
        PAYMENT("PAYMENT", "客户收款"),
        COMPLETION("COMPLETION", "完结记录");

        private final String code;

        private final String name;

        ChangeTarget(String code, String name) {
            this.code = code;
            this.name = name;
        }
    }

    /**
     * 订单变更操作
     */
    @Getter
    enum ChangeAction {

        UPDATE_REMARK("UPDATE_REMARK", "修改备注"),
        CANCEL("CANCEL", "取消订单"),
        CREATE("CREATE", "登记收款或补正"),
        UPDATE("UPDATE", "修改收款"),
        APPROVE("APPROVE", "通过"),
        REJECT("REJECT", "驳回"),
        VOID("VOID", "作废收款"),
        REVISE("REVISE", "入账前修订");

        private final String code;

        private final String name;

        ChangeAction(String code, String name) {
            this.code = code;
            this.name = name;
        }
    }

    /**
     * 订单列表入账状态筛选口径
     */
    @Getter
    enum PostingFilter {

        /**
         * 已完结待入账
         */
        PENDING_POSTING("PENDING_POSTING", "已完结待入账"),

        /**
         * 待入账且存在入账失败记录
         */
        FAILED("FAILED", "入账失败待重试"),

        /**
         * 已入账
         */
        POSTED("POSTED", "已入账");

        private final String code;

        private final String name;

        PostingFilter(String code, String name) {
            this.code = code;
            this.name = name;
        }

        /**
         * 未知筛选值返回空。
         */
        public static PostingFilter ofCode(String code) {
            for (PostingFilter filter : values()) {
                if (filter.getCode().equals(code)) {
                    return filter;
                }
            }
            return null;
        }
    }
}
