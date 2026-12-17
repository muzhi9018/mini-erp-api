package com.muzhi.minierp.model.purchase;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * <p>
 * 采购、收货验收或票据历史快照中的明细行结构。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString
public class PurchaseChangeItemSnapshot implements Serializable {

    @Serial
    private static final long serialVersionUID = -3945112084612398711L;

    /**
     * 采购明细 ID。
     */
    private Long purchaseItemId;

    /**
     * 带入时的销售订单行 ID。
     */
    private Long orderItemId;

    /**
     * 带入行对应的商品 SKU 快照 ID。
     */
    private Long snapshotId;

    /**
     * 名称。
     */
    private String productName;

    /**
     * 规格。
     */
    private String specification;

    /**
     * 单位。
     */
    private String unitName;

    /**
     * 允许的小数位。
     */
    private Integer quantityScale;

    /**
     * 数量（采购数量、实收数量或票面数量）。
     */
    private BigDecimal quantity;

    /**
     * 单价。
     */
    private BigDecimal unitPrice;

    /**
     * 行小计。
     */
    private BigDecimal lineAmount;

    /**
     * 规格及质量是否符合（验收快照使用）。
     */
    private Boolean qualityPassed;
}
