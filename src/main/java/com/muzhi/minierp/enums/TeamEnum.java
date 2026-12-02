package com.muzhi.minierp.enums;

import lombok.Getter;

/**
 * <p>
 * 销售员与代理档案的状态与审计编码。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-02
 */
public interface TeamEnum {

    @Getter
    enum Status {
        ENABLED("ENABLED", "启用"),
        DISABLED("DISABLED", "停用");

        /**
         * 持久化编码。
         */
        private final String code;

        /**
         * 中文名称。
         */
        private final String name;

        Status(String code, String name) {
            this.code = code;
            this.name = name;
        }

        /**
         * 未知状态返回空，不回退为启用。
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
    enum ProfileType {
        SALESPERSON("SALESPERSON", "销售员"),
        AGENT("AGENT", "代理");

        /**
         * 持久化编码。
         */
        private final String code;

        /**
         * 中文名称。
         */
        private final String name;

        ProfileType(String code, String name) {
            this.code = code;
            this.name = name;
        }
    }

    @Getter
    enum Action {
        CREATE("CREATE", "新增"),
        UPDATE("UPDATE", "编辑"),
        ENABLE("ENABLE", "启用"),
        DISABLE("DISABLE", "停用");

        /**
         * 持久化编码。
         */
        private final String code;

        /**
         * 中文名称。
         */
        private final String name;

        Action(String code, String name) {
            this.code = code;
            this.name = name;
        }
    }
}
