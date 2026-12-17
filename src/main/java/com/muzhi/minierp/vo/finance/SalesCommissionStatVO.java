package com.muzhi.minierp.vo.finance;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * <p>
 * 销售提成全量筛选口径汇总，金额取逐单最终两位金额或冻结中间值。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
public class SalesCommissionStatVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 6123890412390841239L;

    /**
     * 符合条件的正式入账订单数
     */
    private Long count;

    /**
     * 提成前利润 P 合计，两位小数
     */
    private BigDecimal profitAmount;

    /**
     * 非负提成基数 B 合计，两位小数
     */
    private BigDecimal commissionBase;

    /**
     * 销售原始提成 S 合计，六位小数
     */
    private BigDecimal grossCommission;

    /**
     * 代理从销售提成转分 A1 合计，六位小数
     */
    private BigDecimal agentCommissionShare;

    /**
     * 逐单最终两位销售净提成合计
     */
    private BigDecimal salespersonAmount;
}
