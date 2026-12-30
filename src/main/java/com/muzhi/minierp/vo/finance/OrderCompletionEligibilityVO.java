package com.muzhi.minierp.vo.finance;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * <p>
 * 订单完结资格及阻断明细，供前端在预览前提示并定位具体业务记录。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
public class OrderCompletionEligibilityVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 8123904512390451239L;

    /**
     * 销售订单 ID
     */
    private Long orderId;

    /**
     * 销售订单号
     */
    private String orderNumber;

    /**
     * 订单当前状态，参见 {@link com.muzhi.minierp.enums.OrderEnum.Status}
     */
    private String orderStatus;

    /**
     * 当前订单的待审核收款笔数（无待审或订单已终态时为 0）
     */
    private Integer pendingPaymentCount;

    /**
     * 当前订单的待审核收款原币金额合计（无待审或订单已终态时为 0）
     */
    private BigDecimal pendingPaymentAmount;

    /**
     * 当前是否满足全部完结条件
     */
    private Boolean completable;

    /**
     * 全部阻断项，为空表示可完结
     */
    private List<OrderCompletionBlockerVO> blockers;
}
