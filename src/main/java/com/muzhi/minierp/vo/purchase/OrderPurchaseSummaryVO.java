package com.muzhi.minierp.vo.purchase;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * <p>
 * 订单侧关联采购汇总视图，用于展示有效关联采购、三项进度、已确认成本及完结阻断原因。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString
public class OrderPurchaseSummaryVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 9182736451928374129L;

    private Long orderId;

    private String orderNumber;

    private String orderStatus;

    /**
     * 当前未取消的有效关联采购数量。
     */
    private Integer activePurchaseCount;

    /**
     * 已整单闭环的关联采购数量。
     */
    private Integer closedPurchaseCount;

    /**
     * 历史已取消的关联采购数量（不参与完结阻断，仅留痕回查）。
     */
    private Integer cancelledPurchaseCount;

    /**
     * 有效关联采购已批准总额合计。
     */
    private BigDecimal totalApprovedAmount;

    /**
     * 有效关联采购已实付净额合计。
     */
    private BigDecimal totalPaidAmount;

    /**
     * 本订单已归集的采购来源成本合计。
     */
    private BigDecimal totalConfirmedCostAmount;

    /**
     * 采购维度是否允许完结（无有效关联采购时为 true）。
     */
    private Boolean completable;

    /**
     * 全部阻断完结的具体原因列表。
     */
    private List<OrderPurchaseBlockerVO> blockers;

    /**
     * 当前仍关联本订单的采购清单（含有效及已取消历史）。
     */
    private List<OrderPurchaseItemSummaryVO> purchases;
}
