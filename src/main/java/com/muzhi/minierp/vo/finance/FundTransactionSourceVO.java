package com.muzhi.minierp.vo.finance;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 资金流水来源单据及关联销售订单回查结果。
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Data
public class FundTransactionSourceVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 6126286869921466047L;

    /**
     * 资金记录 ID
     */
    private Long transactionId;

    /**
     * 资金类型，参见 {@link com.muzhi.minierp.enums.FinanceEnum.TransactionType}
     */
    private String transactionType;

    /**
     * 来源业务 ID
     */
    private Long sourceId;

    /**
     * 来源业务单号快照
     */
    private String sourceNumber;

    /**
     * 来源单据明细 ID
     */
    private Long sourceDetailId;

    /**
     * 关联销售订单 ID
     */
    private Long orderId;

    /**
     * 关联销售订单号，订单不存在或无权回查时拒绝整体返回
     */
    private String orderNumber;

    /**
     * 关联订单客户名称
     */
    private String customerName;

    /**
     * 关联订单状态，参见 {@link com.muzhi.minierp.enums.OrderEnum.Status}
     */
    private String orderStatus;

    /**
     * 关联订单币种
     */
    private String orderCurrency;

    /**
     * 往来对象名称快照
     */
    private String counterparty;

    /**
     * 退款、冲正及重记关联的原资金记录 ID
     */
    private Long originalTransactionId;

    /**
     * 关联问题订单 ID（仅问题订单赔付流水返回）
     */
    private Long problemId;

    /**
     * 关联问题订单号（仅问题订单赔付流水返回）
     */
    private String problemNumber;
}
