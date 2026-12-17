package com.muzhi.minierp.vo.finance;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * <p>
 * 采购货款（供应商应付）聚合查询与展示对象，由已审批采购单、批准版本、统一付款单及资金流水汇总。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString
public class PurchasePayableVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 4192837461829374619L;

    /**
     * 采购单 ID（应付聚合主键）。
     */
    private Long id;

    /**
     * 采购单 ID。
     */
    private Long purchaseOrderId;

    /**
     * 当前批准版本 ID。
     */
    private Long revisionId;

    /**
     * 应付展示单号，沿用 AP-加采购单号。
     */
    private String payableNumber;

    /**
     * 聚合状态：ACTIVE=有效，VOIDED=采购已取消。
     */
    private String status;

    private String purchaseNumber;

    private String externalNumber;

    private Long orderId;

    private String orderNumber;

    private Long supplierId;

    private String supplierName;

    /**
     * 批准采购全额（即供应商应付全额）。
     */
    private BigDecimal totalAmount;

    /**
     * 员工实际垫付金额。
     */
    private BigDecimal advanceAmount;

    /**
     * 公司直付供应商金额。
     */
    private BigDecimal directAmount;

    private String paymentTerm;

    private BigDecimal depositAmount;

    private Boolean invoiceRequired;

    /**
     * 已生成有效付款单的计划核销合计（不包含未生成阶段，也不代表已实付）。
     */
    private BigDecimal plannedWriteoffAmount;

    /**
     * 有效核销金额（同一采购下员工及供应商付款的实际执行净额之和）。
     */
    private BigDecimal paidAmount;

    /**
     * 尚未核销金额（totalAmount - paidAmount）。
     */
    private BigDecimal unpaidAmount;

    /**
     * 公司已实际报销员工净额。
     */
    private BigDecimal companyReimbursedAmount;

    /**
     * 公司已实际直付供应商净额。
     */
    private BigDecimal companyDirectPaidAmount;

    /**
     * 供应商累计已收（员工实际垫付 + 公司已直付供应商，不重复计入公司报销）。
     */
    private BigDecimal supplierCumulativeReceived;

    /**
     * 核销状态：UNPAID / PARTIAL / SETTLED / VOIDED。
     */
    private String writeoffStatus;

    private String receiptStatus;

    private String invoiceStatus;

    private Boolean hasPendingChange;

    private Boolean hasUnknownPayment;

    /**
     * 关联的全部统一付款单（含员工报销与供应商阶段）。
     */
    private List<PaymentOrderVO> payments;

    /**
     * 当前可直接从应付入口发起执行的供应商阶段付款单（绝不包含员工报销付款单）。
     */
    private List<PaymentOrderVO> executableSupplierPayments;

    /**
     * 列表筛选关键字（应付单号或采购单号）。
     */
    private String keyword;
}
