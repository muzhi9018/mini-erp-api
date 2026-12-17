package com.muzhi.minierp.enums;

import lombok.Getter;

import java.math.BigDecimal;

/**
 * <p>
 * {@code CurrencyEnum}: 币种
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026/11/20 16:13
 */
@Getter
public enum CurrencyEnum {

    /**
     * 人民币
     */
    CNY("人民币", "CNY", "¥"),

    /**
     * 新台币
     */
    TWD("新台币", "TWD", "NT$"),
    ;

    /**
     * 普通金额按 numeric(20,6) 存储，绝对值必须小于 10 的 14 次方。
     */
    public static final BigDecimal AMOUNT_UPPER_EXCLUSIVE = new BigDecimal("100000000000000");

    private final String name;

    private final String code;

    private final String emoji;


    CurrencyEnum(String name, String code, String emoji) {
        this.name = name;
        this.code = code;
        this.emoji = emoji;
    }

    /**
     * 查询合法币种编码，未知编码返回 null。
     */
    public static CurrencyEnum ofCode(String code) {
        for (CurrencyEnum value : CurrencyEnum.values()) {
            if (value.getCode().equals(code)) {
                return value;
            }
        }
        return null;
    }
}
