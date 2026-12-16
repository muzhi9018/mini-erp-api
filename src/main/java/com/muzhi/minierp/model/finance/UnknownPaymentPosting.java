package com.muzhi.minierp.model.finance;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * <p>
 * 正常支出交易银行结果待核对登记参数，用于记录结果不明的原交易，不产生余额变动。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
public class UnknownPaymentPosting {

    /**
     * 业务支出类型：PAYMENT、PAYROLL 或 COMMISSION。
     */
    private String transactionType;

    /**
     * 类型内唯一的实际执行记录 ID。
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
     * 原交易对应的公司 CNY 账户 ID。
     */
    private Long accountId;

    /**
     * 原交易支出金额，正数，最多两位小数。
     */
    private BigDecimal amount;

    /**
     * 原交易实际发生时间。
     */
    private OffsetDateTime occurredAt;

    /**
     * 结果待核对原因或原始执行信息。
     */
    private String reason;

    /**
     * 登记说明或银行回执信息。
     */
    private String remark;

    /**
     * 银行回执或核对依据附件 ID，按提交顺序关联。
     */
    private List<Long> attachmentIds;
}
