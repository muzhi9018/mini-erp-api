package com.muzhi.minierp.model.finance;

import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * <p>
 * 订单实际 CNY 结算入账参数，金额、订单和来源单号均由完结记录确定。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Getter
@Setter
public class OrderSettlementPosting {

    /**
     * 订单完结记录 ID，作为 ORDER_SETTLEMENT 的唯一来源 ID。
     */
    private Long completionId;

    /**
     * 实际到账的公司 CNY 账户 ID。
     */
    private Long accountId;

    /**
     * 实际 CNY 结算发生时间。
     */
    private OffsetDateTime occurredAt;

    /**
     * 入账说明或依据。
     */
    private String reason;

    /**
     * 登记说明或银行回单信息。
     */
    private String remark;

    /**
     * 人工提交幂等键，自动任务为空。
     */
    private UUID requestId;

    /**
     * 结算凭证附件 ID，按提交顺序关联。
     */
    private List<Long> attachmentIds;
}
