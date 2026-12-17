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
 * 订单侧展示的单条关联采购进度、成本及阻断摘要。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString
public class OrderPurchaseItemSummaryVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 5192837461928374101L;

    private Long purchaseOrderId;

    private String purchaseNumber;

    private String externalNumber;

    private Long supplierId;

    private String supplierName;

    private String revisionStatus;

    private Boolean hasPendingChange;

    private BigDecimal totalAmount;

    private BigDecimal paidAmount;

    private BigDecimal unpaidAmount;

    private String writeoffStatus;

    private String receiptStatus;

    private String invoiceStatus;

    private BigDecimal confirmedCostAmount;

    private Boolean hasUnknownPayment;

    private Boolean closed;

    private Boolean cancelled;

    private List<String> blockers;
}
