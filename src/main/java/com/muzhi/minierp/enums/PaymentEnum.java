package com.muzhi.minierp.enums;

import lombok.Getter;

/**
 * <p>
 * 统一付款单的业务来源编码及采购直付阶段，当前仅实现员工报销与采购直付两类来源。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
public interface PaymentEnum {

    @Getter
    enum SourceType {

        REIMBURSEMENT("REIMBURSEMENT", "员工报销"),
        PURCHASE("PURCHASE", "采购直付"),
        COMPENSATION("COMPENSATION", "问题订单赔付"),
        PAYROLL("PAYROLL", "员工薪资"),
        COMMISSION("COMMISSION", "代理佣金");

        private final String code;

        private final String name;

        SourceType(String code, String name) {
            this.code = code;
            this.name = name;
        }

        public static SourceType ofCode(String code) {
            for (SourceType type : values()) {
                if (type.getCode().equals(code)) {
                    return type;
                }
            }
            return null;
        }
    }

    @Getter
    enum PaymentStage {

        FULL("FULL", "供应商全款"),
        DEPOSIT("DEPOSIT", "供应商订金"),
        BALANCE("BALANCE", "供应商尾款");

        private final String code;

        private final String name;

        PaymentStage(String code, String name) {
            this.code = code;
            this.name = name;
        }

        public static PaymentStage ofCode(String code) {
            for (PaymentStage stage : values()) {
                if (stage.getCode().equals(code)) {
                    return stage;
                }
            }
            return null;
        }

        public boolean isSupplierStage() {
            return this == FULL || this == DEPOSIT || this == BALANCE;
        }
    }
}
