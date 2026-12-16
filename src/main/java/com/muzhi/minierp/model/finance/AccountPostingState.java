package com.muzhi.minierp.model.finance;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * <p>
 * 锁定账户后读取的期初及最后一笔已入账流水状态。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Getter
@Setter
public class AccountPostingState {

    /**
     * 启账记录 ID，用于期初调整来源编号。
     */
    private Long openingId;

    /**
     * 确认的期初余额。
     */
    private BigDecimal openingBalance;

    /**
     * 启账截止时点。
     */
    private OffsetDateTime cutoffAt;

    /**
     * 已入账流水的最大账户序号，无流水为 0。
     */
    private Long lastSequence;

    /**
     * 最后一笔已入账流水的入账后余额，无流水时为 0。
     */
    private BigDecimal balance;
}
