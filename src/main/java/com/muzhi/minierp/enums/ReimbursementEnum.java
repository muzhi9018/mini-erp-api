package com.muzhi.minierp.enums;

import lombok.Getter;

/**
 * <p>
 * 报销单业务编码：费用类别、来源业务类型及核对状态。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
public interface ReimbursementEnum {

    @Getter
    enum Type {

        PURCHASE("PURCHASE", "采购报销");

        private final String code;

        private final String name;

        Type(String code, String name) {
            this.code = code;
            this.name = name;
        }

        public static Type ofCode(String code) {
            for (Type type : values()) {
                if (type.getCode().equals(code)) {
                    return type;
                }
            }
            return null;
        }
    }

    @Getter
    enum SourceType {

        PURCHASE("PURCHASE", "采购单");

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
    enum Status {

        PENDING("PENDING", "待核对"),
        REJECTED("REJECTED", "已驳回"),
        APPROVED("APPROVED", "已通过"),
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
}
