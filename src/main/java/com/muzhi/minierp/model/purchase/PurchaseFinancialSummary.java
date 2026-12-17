package com.muzhi.minierp.model.purchase;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * <p>
 * 单张采购单的统一财务汇总口径：应付拆分、计划付款、实际核销、供应商累计已收及核销状态。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString
public class PurchaseFinancialSummary {

    private BigDecimal totalAmount;

    private BigDecimal advanceAmount;

    private BigDecimal directAmount;

    private BigDecimal plannedWriteoffAmount;

    private BigDecimal paidAmount;

    private BigDecimal unpaidAmount;

    private BigDecimal companyReimbursedAmount;

    private BigDecimal companyDirectPaidAmount;

    private BigDecimal supplierCumulativeReceived;

    private Boolean hasUnknownPayment;

    private String writeoffStatus;
}
