package com.muzhi.minierp.model.purchase;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * <p>
 * 供应商及采购全链路操作历史的 JSONB 业务快照，显式声明各环节涉及字段，避免无类型 Map。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString
public class PurchaseChangeSnapshot implements Serializable {

    @Serial
    private static final long serialVersionUID = 5289711420312095614L;

    /**
     * 主对象 ID。
     */
    private Long id;

    /**
     * 乐观锁版本。
     */
    private Integer version;

    /**
     * 当前状态编码。
     */
    private String status;

    /**
     * 业务单号（采购单号、应付单号、报销单号、付款单号或票据编号）。
     */
    private String documentNumber;

    /**
     * 第三方采购单号。
     */
    private String externalNumber;

    /**
     * 关联销售订单 ID。
     */
    private Long orderId;

    /**
     * 关联销售订单编号。
     */
    private String orderNumber;

    /**
     * 供应商 ID 或收款对象 ID。
     */
    private Long counterpartyId;

    /**
     * 供应商或收款对象名称。
     */
    private String counterpartyName;

    /**
     * 联系人。
     */
    private String contactName;

    /**
     * 联系电话。
     */
    private String contactPhone;

    /**
     * 收款户名。
     */
    private String accountName;

    /**
     * 开户银行。
     */
    private String bankName;

    /**
     * 收款账号（文本保留前导零）。
     */
    private String accountNo;

    /**
     * 供应商收款资料变更时是否选择同步未付款单。
     */
    private Boolean syncUnpaidPayments;

    /**
     * 涉及同步或联动的关联单号列表。
     */
    private List<String> affectedNumbers;

    /**
     * 业务日期、收货日期或开票日期。
     */
    private LocalDate businessDate;

    /**
     * 关联版本 ID 或前序版本 ID。
     */
    private Long revisionId;

    /**
     * 采购总额、票面全额或付款阶段额度。
     */
    private BigDecimal totalAmount;

    /**
     * 员工实际垫付金额。
     */
    private BigDecimal advanceAmount;

    /**
     * 实际垫付员工 ID。
     */
    private Long employeeId;

    /**
     * 实际垫付员工姓名。
     */
    private String employeeName;

    /**
     * 实际垫付时间或资金发生时间。
     */
    private OffsetDateTime occurredAt;

    /**
     * 直付约定编码。
     */
    private String paymentTerm;

    /**
     * 直付订金金额。
     */
    private BigDecimal depositAmount;

    /**
     * 是否要求见票付款。
     */
    private Boolean invoiceRequired;

    /**
     * 付款阶段编码。
     */
    private String stage;

    /**
     * 付款业务来源类型。
     */
    private String sourceType;

    /**
     * 本次执行金额或变更后成本金额。
     */
    private BigDecimal actionAmount;

    /**
     * 操作时已实付净额。
     */
    private BigDecimal paidAmount;

    /**
     * 操作时剩余未付金额。
     */
    private BigDecimal remainingAmount;

    /**
     * 资金账户 ID。
     */
    private Long companyAccountId;

    /**
     * 付款单次执行 ID（fund_transaction.source_id）。
     */
    private Long executionId;

    /**
     * 资金流水记录 ID。
     */
    private Long fundTransactionId;

    /**
     * 发票抬头。
     */
    private String companyName;

    /**
     * 原因或备注说明（驳回、变更、取消、异常、差异、解除关联或更正说明）。
     */
    private String reason;

    /**
     * 审批通过意见。
     */
    private String reviewComment;

    /**
     * 补充备注。
     */
    private String remark;

    /**
     * 关联的附件 ID 列表（按展示顺序，不包含临时访问地址）。
     */
    private List<Long> attachmentIds;

    /**
     * 明细行快照列表。
     */
    private List<PurchaseChangeItemSnapshot> items;
}
