package com.muzhi.minierp.vo.sales;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * <p>
 * 原销售订单详情中只读展示的关联问题单摘要。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-18
 */
@Getter
@Setter
@ToString
public class SalesOrderProblemSummaryVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 8192736451029384733L;

    private Long id;

    private String problemNumber;

    private String title;

    private String problemType;

    private LocalDate discoveredDate;

    private String status;

    private String financeConfirmStatus;

    private String compensationProgress;

    private String deductionStatus;

    private BigDecimal originalLossAmount;

    private BigDecimal confirmedLossAmount;

    private BigDecimal newLossAmount;

    private BigDecimal confirmedCompensationAmount;

    private BigDecimal paidCompensationAmount;

    private BigDecimal remainingCompensationAmount;

    private BigDecimal deductionAmount;

    private OffsetDateTime gmtCreate;
}
