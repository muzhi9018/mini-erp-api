package com.muzhi.minierp.vo.finance;

import com.muzhi.minierp.entity.finance.ReimbursementOrder;
import com.muzhi.minierp.vo.system.AttachmentVO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * <p>
 * 员工报销核对、补正凭证及列表/详情展示对象。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = ReimbursementOrder.class)
public class ReimbursementOrderVO extends ReimbursementOrder {

    @Serial
    private static final long serialVersionUID = 5192837461829374611L;

    private Long purchaseOrderId;

    private String purchaseNumber;

    private Long orderId;

    private String orderNumber;

    /**
     * 来源批准版本锁定的实际垫付时间。
     */
    private OffsetDateTime advancedAt;

    /**
     * 已实际支付给员工的净额。
     */
    private BigDecimal paidAmount;

    /**
     * 尚未支付给员工的金额。
     */
    private BigDecimal unpaidAmount;

    private Boolean hasPendingChange;

    private Boolean hasUnknownPayment;

    /**
     * 关联的有效员工付款单 ID（核对通过后生成）。
     */
    private Long paymentId;

    private String paymentNumber;

    private String paymentStatus;

    private String executionStatus;

    private Boolean executable;

    /**
     * 员工收款户名（核对通过时确认写入员工付款单快照）。
     */
    private String accountName;

    /**
     * 员工开户银行（核对通过时确认写入员工付款单快照）。
     */
    private String bankName;

    /**
     * 员工收款账号（核对通过时确认写入员工付款单快照，保留前导零）。
     */
    private String accountNo;

    /**
     * 来源采购版本锁定的垫付原件凭证。
     */
    private List<AttachmentVO> advanceAttachments;

    /**
     * 报销补正追加的垫付凭证（不覆盖审批原件）。
     */
    private List<AttachmentVO> supplementAttachments;

    /**
     * 补正提交的附件 ID 列表。
     */
    private List<Long> attachmentIds;

    /**
     * 来源采购的当前票据核对状态（共用同一份票据资料）。
     */
    private String invoiceStatus;

    private String invoiceNumber;

    private String reviewerName;

    /**
     * 关联员工付款单的执行流水（详情接口返回）。
     */
    private List<FundTransactionVO> transactions;

    /**
     * 人工提交幂等键。
     */
    private UUID requestId;

    /**
     * 列表筛选关键字（报销单号或采购单号）。
     */
    private String keyword;
}
