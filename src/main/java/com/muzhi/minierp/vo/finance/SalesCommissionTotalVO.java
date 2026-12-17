package com.muzhi.minierp.vo.finance;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * <p>
 * F4 读取用销售员按月汇总，直接相加逐单最终两位销售净提成。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
public class SalesCommissionTotalVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 6123890412390841999L;

    /**
     * 冻结销售员 ID
     */
    private Long salespersonId;

    /**
     * 冻结销售员名称
     */
    private String salespersonName;

    /**
     * 该销售员在该完结月份的正式入账订单数
     */
    private Long orderCount;

    /**
     * 逐单最终两位销售净提成合计
     */
    private BigDecimal amount;
}
