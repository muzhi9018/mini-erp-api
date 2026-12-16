package com.muzhi.minierp.model.finance;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * <p>
 * 期初余额留痕调整参数，发生时间固定取原启账截止时点。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Getter
@Setter
public class OpeningAdjustmentPosting {

    /**
     * 公司 CNY 账户 ID。
     */
    private Long accountId;

    /**
     * 有符号调整金额，正数增加、负数减少，不能为零。
     */
    private BigDecimal amount;

    /**
     * 调整依据及原因。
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

    /**
     * 调整依据附件 ID，按提交顺序关联。
     */
    private List<Long> attachmentIds;
}
