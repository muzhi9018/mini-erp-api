package com.muzhi.minierp.model.sales;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * <p>
 * 按销售订单聚合的未作废问题单数量、有效新增人民币损失及已确认占用扣成额度。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-18
 */
@Getter
@Setter
public class OrderProblemMetric {

    private Long orderId;

    private Integer problemCount;

    private BigDecimal effectiveNewLossAmount;

    private BigDecimal usedDeductionAmount;
}
