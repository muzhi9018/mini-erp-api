package com.muzhi.minierp.vo.sales;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * <p>
 * 按币种分组的金额统计项，禁止跨币种合并汇总。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-18
 */
@Getter
@Setter
@ToString
public class CurrencyAmountVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 8192736451029384721L;

    /**
     * 币种编码（CNY / TWD）。
     */
    private String currency;

    /**
     * 该币种下已记录金额合计。
     */
    private BigDecimal amount;

    /**
     * 该币种下已记录笔数。
     */
    private Long count;
}
