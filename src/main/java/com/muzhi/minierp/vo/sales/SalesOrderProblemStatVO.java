package com.muzhi.minierp.vo.sales;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * <p>
 * 问题订单列表统计结果，与列表共用筛选与数据权限。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-18
 */
@Getter
@Setter
@ToString
public class SalesOrderProblemStatVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 8192736451029384726L;

    private Long totalCount;

    private Long draftCount;

    private Long processingCount;

    private Long closedCount;

    private Long voidedCount;

    /**
     * 有效确认人民币损失总额 CNY（未作废问题单当前有效版本）。
     */
    private BigDecimal confirmedLossAmount;

    /**
     * 有效新增人民币计损总额 CNY（未作废问题单当前有效版本）。
     */
    private BigDecimal newLossAmount;

    /**
     * 有效确认人民币赔付总额 CNY（未作废问题单当前有效版本）。
     */
    private BigDecimal confirmedCompensationAmount;

    /**
     * 有效已付人民币赔付净额 CNY。
     */
    private BigDecimal paidCompensationAmount;

    /**
     * 剩余待付人民币赔付总额 CNY。
     */
    private BigDecimal remainingCompensationAmount;

    /**
     * 原销售币种损失按币种分别统计，不跨币种汇总。
     */
    private List<CurrencyAmountVO> originalLossByCurrency;
}
