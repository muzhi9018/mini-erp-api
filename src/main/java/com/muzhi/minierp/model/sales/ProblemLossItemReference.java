package com.muzhi.minierp.model.sales;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * <p>
 * 某条问题单损失明细被同订单其他有效问题单确认引用的汇总信息。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-18
 */
@Getter
@Setter
@ToString
public class ProblemLossItemReference {

    /**
     * 被引用的来源损失明细 ID。
     */
    private Long sourceItemId;

    /**
     * 其他未作废问题单当前生效版本对该明细的累计引用金额。
     */
    private BigDecimal referencedAmount;

    /**
     * 引用该明细的问题单号列表（顿号分隔）。
     */
    private String referencingProblemNumbers;
}
