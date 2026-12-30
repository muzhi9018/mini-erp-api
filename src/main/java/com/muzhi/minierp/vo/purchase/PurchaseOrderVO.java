package com.muzhi.minierp.vo.purchase;

import com.muzhi.minierp.entity.purchase.PurchaseOrder;
import com.muzhi.minierp.vo.finance.PaymentOrderVO;
import com.muzhi.minierp.vo.finance.PurchasePayableVO;
import com.muzhi.minierp.vo.finance.ReimbursementOrderVO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * <p>
 * 采购单草稿、提交、审批、变更、取消、解除关联及查询展示对象。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = PurchaseOrder.class)
public class PurchaseOrderVO extends PurchaseOrder {

    @Serial
    private static final long serialVersionUID = 6612983746129384711L;

    // 写入表单字段（草稿保存、首次提交、驳回补正、审批、变更提交及成本更正）

    private Long revisionId;

    private Integer revisionVersion;

    private Long approvedRevisionId;

    private Integer approvedRevisionVersion;

    private String changeReason;

    private LocalDate businessDate;

    private Long supplierId;

    private BigDecimal advanceAmount;

    private Long employeeId;

    private OffsetDateTime advancedAt;

    private String paymentTerm;

    private BigDecimal depositAmount;

    private Boolean invoiceRequired;

    private String remark;

    private List<PurchaseOrderItemVO> items;

    private List<Long> advanceAttachmentIds;

    private UUID requestId;

    private String rejectReason;

    /**
     * 首次审批或变更审批通过时的可选意见。
     */
    private String reviewComment;

    private String costReconcileReason;

    // 列表查询筛选字段

    private String keyword;

    private String orderNumber;

    private String supplierName;

    private String revisionStatus;

    private String receiptStatus;

    private String invoiceStatus;

    private String writeoffStatus;

    private Boolean independentOnly;

    private Boolean includeCancelled;

    private LocalDate createdFrom;

    private LocalDate createdTo;

    // 响应展示字段

    private String orderStatus;

    private Boolean cancelled;

    private Boolean hasPendingChange;

    private Boolean hasUnknownPayment;

    private PurchaseOrderRevisionVO currentRevision;

    private PurchaseOrderRevisionVO openRevision;

    private List<PurchaseOrderRevisionVO> revisions;

    private PurchasePayableVO payable;

    private ReimbursementOrderVO reimbursement;

    private List<PaymentOrderVO> payments;

    private PurchaseOrderReceiptVO receipt;

    private PurchaseOrderInvoiceVO invoice;

    private BigDecimal confirmedCostAmount;

    private Boolean costMatchesApproved;

    private Boolean closed;

    private List<String> completionBlockers;
}
