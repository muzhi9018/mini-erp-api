package com.muzhi.minierp.vo.purchase;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * <p>
 * 从销售订单带入采购明细的来源项，不带入销售单价。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString
public class PurchaseOrderSourceItemVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 6612839405128394102L;

    /**
     * 销售订单明细 ID。
     */
    private Long orderItemId;

    /**
     * 商品 SKU 快照 ID，手工订单行为空。
     */
    private Long snapshotId;

    /**
     * 商品名称。
     */
    private String productName;

    /**
     * 规格摘要。
     */
    private String specification;

    /**
     * 单位名称。
     */
    private String unitName;

    /**
     * 来源允许的小数位，手工行固定为 2。
     */
    private Integer quantityScale;

    /**
     * 销售订单数量（仅参考，采购可独立调整）。
     */
    private BigDecimal orderQuantity;
}
