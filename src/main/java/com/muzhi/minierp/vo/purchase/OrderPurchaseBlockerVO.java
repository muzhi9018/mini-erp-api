package com.muzhi.minierp.vo.purchase;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * <p>
 * 关联采购导致销售订单无法完结的具体阻断项。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString
public class OrderPurchaseBlockerVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 8192736419283746192L;

    private Long purchaseOrderId;

    private String purchaseNumber;

    /**
     * 阻断原因编码，参见 {@link com.muzhi.minierp.enums.PurchaseEnum.OrderCompletionBlocker}。
     */
    private String code;

    /**
     * 阻断原因中文说明。
     */
    private String message;
}
