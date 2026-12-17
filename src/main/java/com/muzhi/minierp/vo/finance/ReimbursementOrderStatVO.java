package com.muzhi.minierp.vo.finance;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * <p>
 * 报销单统计结果，只把已实际支付给员工的净额计为已报销金额。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString
public class ReimbursementOrderStatVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 8192736451829374601L;

    /**
     * 筛选范围内非作废报销总额。
     */
    private BigDecimal totalAmount;

    /**
     * 筛选范围内公司已实际支付给员工的净额合计。
     */
    private BigDecimal reimbursedAmount;

    /**
     * 待财务报销核对笔数。
     */
    private Long pendingCount;

    /**
     * 已驳回待补正笔数。
     */
    private Long rejectedCount;

    /**
     * 筛选范围内总笔数。
     */
    private Long totalCount;
}
