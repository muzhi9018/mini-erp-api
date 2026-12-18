package com.muzhi.minierp.vo.finance;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * <p>
 * 统一付款单执行支付、登记结果待核对及核实原交易结果的请求对象。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString
public class PaymentOrderExecuteVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 7718293645182936413L;

    /**
     * 付款单 ID。
     */
    private Long paymentId;

    /**
     * 付款单乐观锁版本。
     */
    private Integer version;

    /**
     * 付款公司账户 ID。
     */
    private Long accountId;

    /**
     * 本次实际付款金额（正数，最多两位小数）。
     */
    private BigDecimal amount;

    /**
     * 实际发生时间。
     */
    private OffsetDateTime occurredAt;

    /**
     * 结果待核对或确认未扣款原因。
     */
    private String reason;

    /**
     * 备注说明。
     */
    private String remark;

    /**
     * 银行回单附件 ID 列表（FUND_TRANSACTION_VOUCHER）。
     */
    private List<Long> attachmentIds;

    /**
     * 人工提交幂等键。
     */
    private UUID requestId;

    /**
     * 核实结果待核对记录时的资金记录 ID。
     */
    private Long transactionId;

    /**
     * 核实结果待核对记录时的资金记录乐观锁版本。
     */
    private Integer transactionVersion;

    /**
     * 工资或佣金来源发放单的当前乐观锁版本，仅人员发放来源必填。
     */
    private Integer sourceVersion;
}
