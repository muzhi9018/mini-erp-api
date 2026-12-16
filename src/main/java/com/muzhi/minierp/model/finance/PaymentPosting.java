package com.muzhi.minierp.model.finance;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * <p>
 * 付款执行、工资发放及代理佣金发放支出入账参数，金额为正数支出额；
 * 业务类型由调用的 Service 方法确定，工资及佣金不允许关联销售订单。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Getter
@Setter
public class PaymentPosting {

    /**
     * 实际执行记录 ID，按业务类型作为唯一来源 ID。
     */
    private Long sourceId;

    /**
     * 付款单、工资单或代理结算单等原业务单号快照。
     */
    private String sourceNumber;

    /**
     * 来源单据明细 ID，可为空。
     */
    private Long sourceDetailId;

    /**
     * 关联销售订单 ID，仅付款执行可选，工资及佣金必须为空。
     */
    private Long orderId;

    /**
     * 往来对象名称快照。
     */
    private String counterparty;

    /**
     * 实际出账的公司 CNY 账户 ID。
     */
    private Long accountId;

    /**
     * 实际支出金额，正数，最多两位小数。
     */
    private BigDecimal amount;

    /**
     * 实际发生时间。
     */
    private OffsetDateTime occurredAt;

    /**
     * 付款、发放原因或来源说明。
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
     * 支出凭证附件 ID，按提交顺序关联。
     */
    private List<Long> attachmentIds;
}
