package com.muzhi.minierp.vo.finance;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * <p>
 * 完结资格阻断项，支持定位收款、订单或具体关联采购记录。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
public class OrderCompletionBlockerVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 5123890491238904512L;

    /**
     * 阻断类型：ORDER、PAYMENT、PURCHASE
     */
    private String type;

    /**
     * 阻断原因编码
     */
    private String code;

    /**
     * 可展示的阻断说明
     */
    private String message;

    /**
     * 关联采购单 ID
     */
    private Long purchaseOrderId;

    /**
     * 关联采购单号
     */
    private String purchaseNumber;
}
