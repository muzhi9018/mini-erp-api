package com.muzhi.minierp.model.finance;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * <p>
 * 指定核对时点的期初、已见最大流水序号及同期账面余额。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Getter
@Setter
public class AccountReconciliationState {

    /**
     * 启账截止时点。
     */
    private OffsetDateTime cutoffAt;

    /**
     * 原始期初余额。
     */
    private BigDecimal openingBalance;

    /**
     * 核对时已入账的最大账户序号，无流水为 0。
     */
    private Long accountSequence;

    /**
     * 按实际发生时间计算的同期账面余额。
     */
    private BigDecimal bookBalance;
}
