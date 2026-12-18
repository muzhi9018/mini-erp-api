package com.muzhi.minierp.model.sales;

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
 * 问题单操作历史快照，用于 sales_order_problem_change.before_data 与 after_data。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-18
 */
@Getter
@Setter
@ToString
public class ProblemChangeSnapshot implements Serializable {

    @Serial
    private static final long serialVersionUID = 8192736451029384712L;

    /**
     * 问题单 ID。
     */
    private Long problemId;

    /**
     * 问题单号。
     */
    private String problemNumber;

    /**
     * 原销售订单 ID。
     */
    private Long orderId;

    /**
     * 问题单版本。
     */
    private Integer version;

    /**
     * 问题处理状态。
     */
    private String status;

    /**
     * 派生财务确认状态。
     */
    private String financeConfirmStatus;

    /**
     * 问题标题。
     */
    private String title;

    /**
     * 问题类型编码。
     */
    private String problemType;

    /**
     * 发现日期。
     */
    private LocalDate discoveredDate;

    /**
     * 问题描述。
     */
    private String description;

    /**
     * 产生原因。
     */
    private String cause;

    /**
     * 处理说明。
     */
    private String resolution;

    /**
     * 原币损失金额，空表示未记录。
     */
    private BigDecimal originalLossAmount;

    /**
     * 作废原因。
     */
    private String voidReason;

    /**
     * 附件 ID 顺序列表。
     */
    private List<Long> attachmentIds;

    /**
     * 关联财务版本 ID。
     */
    private Long revisionId;

    /**
     * 财务版本状态。
     */
    private String revisionStatus;

    /**
     * 财务版本乐观锁版本。
     */
    private Integer revisionVersion;

    /**
     * 变更所依据的上一确认版本 ID。
     */
    private Long previousRevisionId;

    /**
     * 确认损失总额 CNY。
     */
    private BigDecimal lossAmount;

    /**
     * 本版本新增计入经营结果的 CNY 损失。
     */
    private BigDecimal newLossAmount;

    /**
     * 损失组成说明。
     */
    private String lossRemark;

    /**
     * 确认赔付总额 CNY。
     */
    private BigDecimal compensationAmount;

    /**
     * 赔付说明。
     */
    private String compensationRemark;

    /**
     * 例外拟扣销售提成 CNY。
     */
    private BigDecimal deductionAmount;

    /**
     * 例外责任销售员 ID。
     */
    private Long deductionSalespersonId;

    /**
     * 例外拟扣原因。
     */
    private String deductionReason;

    /**
     * 例外拟扣依据。
     */
    private String deductionBasis;

    /**
     * 损失组成明细快照。
     */
    private List<ProblemLossItemSnapshot> lossItems;

    /**
     * 重新确认时的损失总额差额（新值减旧值）。
     */
    private BigDecimal lossDelta;

    /**
     * 重新确认时的新增损失差额（新值减旧值）。
     */
    private BigDecimal newLossDelta;

    /**
     * 重新确认时的确认赔付差额（新值减旧值）。
     */
    private BigDecimal compensationDelta;

    /**
     * 重新确认时的例外扣成差额（新值减旧值）。
     */
    private BigDecimal deductionDelta;

    /**
     * 变更原因、操作原因或核实说明。
     */
    private String reason;

    /**
     * 涉及的统一付款单 ID。
     */
    private Long paymentOrderId;

    /**
     * 涉及的统一付款单号。
     */
    private String paymentNumber;

    /**
     * 付款单乐观锁版本。
     */
    private Integer paymentVersion;

    /**
     * 付款单锁定金额。
     */
    private BigDecimal paymentAmount;

    /**
     * 付款单当前实付净额。
     */
    private BigDecimal paymentNetPaid;

    /**
     * 本次动作金额（如实付、待核对、退款或更正金额）。
     */
    private BigDecimal actionAmount;

    /**
     * 问题单累计实付净额。
     */
    private BigDecimal problemNetPaid;

    /**
     * 收款对象名称快照。
     */
    private String payeeName;

    /**
     * 收款户名快照。
     */
    private String accountName;

    /**
     * 开户银行快照。
     */
    private String bankName;

    /**
     * 收款账号快照。
     */
    private String accountNo;

    /**
     * 公司付款账户 ID。
     */
    private Long companyAccountId;

    /**
     * 实际发生时间。
     */
    private OffsetDateTime occurredAt;

    /**
     * 付款执行 ID（fund_transaction.source_id）。
     */
    private Long executionId;

    /**
     * 资金流水 ID。
     */
    private Long fundTransactionId;

    /**
     * 联动释放作废的付款单 ID 列表。
     */
    private List<Long> voidedPaymentIds;

    /**
     * 联动调减金额的赔付付款单前后快照列表。
     */
    private List<ProblemPaymentAdjustmentSnapshot> adjustedPayments;

    /**
     * 是否因资金退款、冲正或更正导致已关闭问题单自动恢复为处理中。
     */
    private Boolean reopenedFromClosed;

    /**
     * 问题单从已关闭恢复为处理中的原因说明。
     */
    private String reopenReason;

    /**
     * 备注说明。
     */
    private String remark;
}
