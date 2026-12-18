package com.muzhi.minierp.model.sales;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * <p>
 * 财务变更重新确认联动调整赔付付款单金额的留痕快照。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-18
 */
@Getter
@Setter
@ToString
public class ProblemPaymentAdjustmentSnapshot implements Serializable {

    @Serial
    private static final long serialVersionUID = 8192736451029384719L;

    /**
     * 付款单 ID。
     */
    private Long paymentOrderId;

    /**
     * 付款单号。
     */
    private String paymentNumber;

    /**
     * 调整前付款单版本。
     */
    private Integer beforeVersion;

    /**
     * 调整后付款单版本。
     */
    private Integer afterVersion;

    /**
     * 调整前付款单锁定金额。
     */
    private BigDecimal beforeAmount;

    /**
     * 调整后付款单锁定金额。
     */
    private BigDecimal afterAmount;

    /**
     * 调整时付款单有效实付净额。
     */
    private BigDecimal paymentNetPaid;
}
