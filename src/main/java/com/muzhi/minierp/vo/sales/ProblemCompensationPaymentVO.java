package com.muzhi.minierp.vo.sales;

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
 * 问题单安排赔付付款单与线下已付补记共用请求对象。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-18
 */
@Getter
@Setter
@ToString
public class ProblemCompensationPaymentVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 8192736451029384731L;

    /**
     * 问题单 ID。
     */
    private Long problemId;

    /**
     * 问题单乐观锁版本。
     */
    private Integer problemVersion;

    /**
     * 人工提交幂等键。
     */
    private UUID requestId;

    /**
     * 手填收款对象名称。
     */
    private String payeeName;

    /**
     * 手填收款户名。
     */
    private String accountName;

    /**
     * 手填开户银行。
     */
    private String bankName;

    /**
     * 手填收款账号（字符串保存并保留前导零）。
     */
    private String accountNo;

    /**
     * 本次人民币赔付金额（CNY，大于 0，最多两位小数）。
     */
    private BigDecimal amount;

    /**
     * 线下补记时的真实公司 CNY 付款账户 ID（仅线下补记必填）。
     */
    private Long accountId;

    /**
     * 线下补记时的实际付款时间（仅线下补记必填）。
     */
    private OffsetDateTime occurredAt;

    /**
     * 线下补记时的银行回单附件 ID 列表（FUND_TRANSACTION_VOUCHER，仅线下补记必填）。
     */
    private List<Long> attachmentIds;

    /**
     * 备注说明。
     */
    private String remark;
}
