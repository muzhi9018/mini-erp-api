package com.muzhi.minierp.vo.finance;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 原资金记录的真实退款进度及剩余可退金额。
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Data
public class FundTransactionRefundStateVO implements Serializable {

    @Serial
    private static final long serialVersionUID = -8548562307300123140L;

    /**
     * 查询的原资金记录 ID
     */
    private Long transactionId;

    /**
     * 当前有效收付记录 ID，已更正时指向最后一条重记记录
     */
    private Long effectiveTransactionId;

    /**
     * 当前有效收付金额绝对值
     */
    private BigDecimal originalAmount;

    /**
     * 累计真实退款金额
     */
    private BigDecimal refundedAmount;

    /**
     * 剩余可退金额
     */
    private BigDecimal remainingAmount;

    /**
     * 当前是否可办理真实退款
     */
    private Boolean refundable;

    /**
     * 已关联的真实退款记录
     */
    private List<FundTransactionVO> refunds;
}
