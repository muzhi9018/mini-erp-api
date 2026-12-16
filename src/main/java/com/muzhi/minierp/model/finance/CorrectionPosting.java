package com.muzhi.minierp.model.finance;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * <p>
 * 记账冲正与更正重记共用参数，冲正只使用原记录、原因、说明和请求键，
 * 更正重记额外使用正确入账的账户、金额和实际发生时间。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Getter
@Setter
public class CorrectionPosting {

    /**
     * 被更正的当前有效资金记录 ID。
     */
    private Long originalTransactionId;

    /**
     * 正确入账的公司 CNY 账户 ID，仅更正重记使用。
     */
    private Long accountId;

    /**
     * 更正后的正数金额，方向沿用原记录，仅更正重记使用。
     */
    private BigDecimal amount;

    /**
     * 核实后的实际发生时间，仅更正重记使用。
     */
    private OffsetDateTime occurredAt;

    /**
     * 更正原因。
     */
    private String reason;

    /**
     * 登记说明。
     */
    private String remark;

    /**
     * 人工提交幂等键。
     */
    private UUID requestId;
}
