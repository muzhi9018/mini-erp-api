package com.muzhi.minierp.model.finance;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * <p>
 * 订单提成前利润、销售提成、代理佣金及公司最终利润的统一计算结果。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
public class OrderProfitResult implements Serializable {

    @Serial
    private static final long serialVersionUID = 5123789045612389701L;

    /**
     * 提成前利润 P，两位小数
     */
    private BigDecimal profitAmount;

    /**
     * 非负提成计算基数 B = max(P, 0)，两位小数
     */
    private BigDecimal commissionBase;

    /**
     * 销售原始提成 S，六位小数
     */
    private BigDecimal grossCommission;

    /**
     * 代理从销售提成分配 A1，六位小数
     */
    private BigDecimal agentCommissionShare;

    /**
     * 代理从公司利润分配 A2，六位小数
     */
    private BigDecimal agentProfitShare;

    /**
     * 销售净提成，两位小数
     */
    private BigDecimal salespersonAmount;

    /**
     * 代理佣金合计，两位小数
     */
    private BigDecimal agentAmount;

    /**
     * 公司最终利润，两位小数，允许为负
     */
    private BigDecimal finalProfitAmount;
}
