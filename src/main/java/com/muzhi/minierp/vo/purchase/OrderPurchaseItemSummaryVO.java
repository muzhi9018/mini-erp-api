package com.muzhi.minierp.vo.purchase;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * <p>
 * 订单侧展示的单条关联采购进度、成本及阻断摘要。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString
public class OrderPurchaseItemSummaryVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 5192837461928374101L;

    private Long purchaseOrderId;

    private String purchaseNumber;

    private String externalNumber;

    /**
     * 采购单创建人（采购人）系统用户 ID，用于判断维护归属。
     */
    private Long createUser;

    /**
     * 创建采购单时保存的采购人姓名快照。
     */
    private String purchaserName;

    private Long supplierId;

    private String supplierName;

    private String revisionStatus;

    private Boolean hasPendingChange;

    private BigDecimal totalAmount;

    /**
     * 当前有效版本（已批准优先，否则最新待审/草稿/驳回版本）的员工垫付金额（CNY）。
     */
    private BigDecimal advanceAmount;

    /**
     * 当前有效版本的公司直付供应商金额（totalAmount - advanceAmount）。
     */
    private BigDecimal directAmount;

    private BigDecimal paidAmount;

    /**
     * 公司实际已付员工报销净额（统计 REIMBURSEMENT 来源付款单实付净额），未审批采购为 0。
     */
    private BigDecimal companyReimbursedAmount;

    /**
     * 公司实际直付供应商净额（统计 PURCHASE 来源付款单实付净额），未审批采购为 0。
     */
    private BigDecimal companyDirectPaidAmount;

    /**
     * 正式剩余未付金额，未审批采购固定返回 0，不计入正式应付。
     */
    private BigDecimal unpaidAmount;

    private String writeoffStatus;

    private String receiptStatus;

    private String invoiceStatus;

    private BigDecimal confirmedCostAmount;

    private Boolean hasUnknownPayment;

    private Boolean closed;

    private Boolean cancelled;

    private List<String> blockers;
}
