package com.muzhi.minierp.vo.purchase;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * <p>
 * 采购选单的分页销售订单条目及筛选条件。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString
public class PurchaseOrderOptionVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 9182736455129083123L;

    /**
     * 销售订单 ID。
     */
    private Long id;

    /**
     * 销售订单编号。
     */
    private String orderNumber;

    /**
     * 客户名称。
     */
    private String customerName;

    /**
     * 联系人。
     */
    private String contactName;

    /**
     * 销售员 ID。
     */
    private Long salespersonId;

    /**
     * 销售员名称。
     */
    private String salespersonName;

    /**
     * 订单币种。
     */
    private String currency;

    /**
     * 订单状态。
     */
    private String status;

    /**
     * 订单总售价。
     */
    private BigDecimal totalAmount;

    /**
     * 当前已关联的有效采购单数量。
     */
    private Integer activePurchaseCount;

    /**
     * 创建时间。
     */
    private OffsetDateTime gmtCreate;

    /**
     * 查询关键字（订单号、客户、联系人或商品名称）。
     */
    private String keyword;
}
