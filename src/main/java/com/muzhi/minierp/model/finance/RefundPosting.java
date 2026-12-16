package com.muzhi.minierp.model.finance;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * <p>
 * 真实 CNY 退款或退回入账参数，退款方向由原有效流水方向反向确定。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Getter
@Setter
public class RefundPosting {

    /**
     * 被退款的原资金记录 ID。
     */
    private Long originalTransactionId;

    /**
     * 实际退款收付的公司 CNY 账户 ID，为空时沿用原流水账户。
     */
    private Long accountId;

    /**
     * 本次退回金额，正数，最多两位小数。
     */
    private BigDecimal amount;

    /**
     * 实际退款发生时间。
     */
    private OffsetDateTime occurredAt;

    /**
     * 真实退款原因。
     */
    private String reason;

    /**
     * 登记说明或银行回单信息。
     */
    private String remark;

    /**
     * 人工提交幂等键。
     */
    private UUID requestId;

    /**
     * 真实退款凭证附件 ID，至少一份。
     */
    private List<Long> attachmentIds;
}
