package com.muzhi.minierp.vo.finance;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * <p>
 * 工资或代理佣金发放单按全部筛选结果统计的数量与金额。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
@ToString
public class PersonnelPayoutStatVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 7128930471283904114L;

    private Long totalCount;

    private Long pendingReviewCount;

    private Long approvedCount;

    private Long rejectedCount;

    private Long paidCount;

    private Long unknownCount;

    private Long noPaymentCount;

    private BigDecimal totalAmount;

    private BigDecimal paidAmount;

    private BigDecimal remainingAmount;
}
