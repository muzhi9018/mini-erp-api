package com.muzhi.minierp.model.finance;

import com.muzhi.minierp.entity.finance.SalesOrderCost;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * <p>
 * 订单已确认成本汇总，采购来源与人工来源分开合计，采购金额不重复计入其他成本。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
public class OrderCostSummary implements Serializable {

    @Serial
    private static final long serialVersionUID = 7132459081234098123L;

    /**
     * 采购来源成本合计，两位小数
     */
    private BigDecimal purchaseCostAmount;

    /**
     * 人工等其他来源成本合计，两位小数
     */
    private BigDecimal otherCostAmount;

    /**
     * 全部订单成本合计，两位小数
     */
    private BigDecimal totalCostAmount;

    /**
     * 参与汇总的成本明细
     */
    private List<SalesOrderCost> costs;
}
