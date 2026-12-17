package com.muzhi.minierp.vo.finance;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * <p>
 * 按当前筛选条件统计的供应商应付全额、核销金额与未结清笔数。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString
public class PurchasePayableStatVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 4192837461829374620L;

    private Long totalCount;

    private Long openCount;

    private Long settledCount;

    private Long voidedCount;

    private BigDecimal totalAmount;

    private BigDecimal plannedAmount;

    private BigDecimal paidAmount;

    private BigDecimal unpaidAmount;

    private BigDecimal companyReimbursedAmount;

    private BigDecimal companyDirectPaidAmount;

    private BigDecimal supplierCumulativeReceived;
}
