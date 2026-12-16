package com.muzhi.minierp.vo.finance;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 资金流水按筛选条件的收入、支出、净额及笔数统计。
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Data
public class FundTransactionStatVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 3183893526233426465L;

    /**
     * 收入合计，正数
     */
    private BigDecimal income;

    /**
     * 支出合计，正数金额
     */
    private BigDecimal expense;

    /**
     * 净额，等于收入减支出
     */
    private BigDecimal net;

    /**
     * 流水笔数
     */
    private Long count;
}
