package com.muzhi.minierp.model.finance;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * <p>
 * 销售工资单与代理佣金发放单在付款及历史快照中共用的发放来源快照。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
public class PersonnelPayoutSource {

    private String payoutType;

    private Long payoutId;

    private String documentNumber;

    private LocalDate payoutMonth;

    private String status;

    private Long payeeId;

    private String payeeName;

    private BigDecimal amount;

    private BigDecimal baseSalary;

    private BigDecimal commissionAmount;

    private String accountName;

    private String bankName;

    private String accountNo;

    private Integer version;

    private Long originalId;

    private String supplementReason;

    private OffsetDateTime submittedAt;

    private Long reviewedBy;

    private String reviewRoleCode;

    private OffsetDateTime reviewedAt;

    private String rejectReason;
}
