package com.muzhi.minierp.vo.sales;

import com.muzhi.minierp.entity.sales.SalesOrderProblem;
import com.muzhi.minierp.vo.finance.FundTransactionVO;
import com.muzhi.minierp.vo.finance.PaymentOrderVO;
import com.muzhi.minierp.vo.system.AttachmentVO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * <p>
 * 销售订单问题单创建、编辑、补充说明、列表及详情共用展示对象。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-18
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = SalesOrderProblem.class)
public class SalesOrderProblemVO extends SalesOrderProblem {

    @Serial
    private static final long serialVersionUID = 8192736451029384729L;

    /**
     * 人工提交幂等键。
     */
    private UUID requestId;

    /**
     * 新建时是否直接进入处理中（false 或空为草稿，true 为处理中）。
     */
    private Boolean submit;

    /**
     * 提交的附件 ID 顺序列表。
     */
    private List<Long> attachmentIds;

    /**
     * 附件列表（详情返回，含临时授权预览地址）。
     */
    private List<AttachmentVO> attachments;

    /**
     * 未财务确认前的草稿财务字段：待确认损失总额 CNY。
     */
    private BigDecimal lossAmount;

    /**
     * 未财务确认前的草稿财务字段：待确认新增损失 CNY。
     */
    private BigDecimal newLossAmount;

    /**
     * 未财务确认前的草稿财务字段：损失组成说明。
     */
    private String lossRemark;

    /**
     * 未财务确认前的草稿财务字段：损失组成明细。
     */
    private List<SalesOrderProblemLossItemVO> lossItems;

    /**
     * 未财务确认前的草稿财务字段：待确认赔付总额 CNY。
     */
    private BigDecimal compensationAmount;

    /**
     * 未财务确认前的草稿财务字段：赔付说明。
     */
    private String compensationRemark;

    /**
     * 未财务确认前的草稿财务字段：例外拟扣金额 CNY。
     */
    private BigDecimal deductionAmount;

    /**
     * 未财务确认前的草稿财务字段：例外拟扣原因。
     */
    private String deductionReason;

    /**
     * 未财务确认前的草稿财务字段：例外拟扣依据。
     */
    private String deductionBasis;

    /**
     * 原订单编号。
     */
    private String orderNumber;

    /**
     * 原订单客户名称。
     */
    private String customerName;

    /**
     * 原订单联系人。
     */
    private String contactName;

    /**
     * 原订单冻结销售员 ID。
     */
    private Long salespersonId;

    /**
     * 原订单冻结销售员姓名。
     */
    private String salespersonName;

    /**
     * 原订单冻结代理 ID。
     */
    private Long agentId;

    /**
     * 原订单冻结代理姓名。
     */
    private String agentName;

    /**
     * 原订单销售币种（CNY / TWD）。
     */
    private String orderCurrency;

    /**
     * 原订单状态。
     */
    private String orderStatus;

    /**
     * 原订单总售价（不含税，原币）。
     */
    private BigDecimal orderTotalAmount;

    /**
     * 原订单税金（原币）。
     */
    private BigDecimal orderTaxAmount;

    /**
     * 原订单应收（原币）。
     */
    private BigDecimal orderReceivableAmount;

    /**
     * 创建人显示名称。
     */
    private String creatorName;

    /**
     * 派生财务确认进度，参见 {@link com.muzhi.minierp.enums.ProblemEnum.FinanceConfirmStatus}。
     */
    private String financeConfirmStatus;

    /**
     * 派生赔付执行进度，参见 {@link com.muzhi.minierp.enums.ProblemEnum.CompensationProgress}。
     */
    private String compensationProgress;

    /**
     * 派生例外扣成进度，参见 {@link com.muzhi.minierp.enums.ProblemEnum.DeductionStatus}。
     */
    private String deductionStatus;

    /**
     * 原订单是否已因首次财务确认而锁定不可更换。
     */
    private Boolean orderLocked;

    /**
     * 当前生效财务版本确认损失总额 CNY（未确认时为空）。
     */
    private BigDecimal confirmedLossAmount;

    /**
     * 当前生效财务版本新增人民币计损额 CNY（未确认时为空）。
     */
    private BigDecimal confirmedNewLossAmount;

    /**
     * 当前生效财务版本确认赔付总额 CNY（未确认时为 0）。
     */
    private BigDecimal confirmedCompensationAmount;

    /**
     * 当前生效财务版本例外拟扣金额 CNY（未确认时为 0）。
     */
    private BigDecimal confirmedDeductionAmount;

    /**
     * 计划公司承担金额（确认损失减例外拟扣金额），未确认时为空。
     */
    private BigDecimal plannedCompanyBearAmount;

    /**
     * 当前有效付款单安排总额 CNY。
     */
    private BigDecimal scheduledCompensationAmount;

    /**
     * 当前有效付款单已安排未执行金额 CNY。
     */
    private BigDecimal unexecutedScheduledAmount;

    /**
     * 有效已付赔付净额 CNY。
     */
    private BigDecimal paidCompensationAmount;

    /**
     * 剩余待付赔付金额 CNY（确认赔付总额减有效已付净额）。
     */
    private BigDecimal remainingCompensationAmount;

    /**
     * 当前尚可新安排的赔付额度 CNY（扣除有效已付与已有未执行占用）。
     */
    private BigDecimal schedulableCompensationAmount;

    /**
     * 是否存在结果待核对的赔付交易。
     */
    private Boolean hasUnknownTransaction;

    /**
     * 原订单是否已完成 F3 正式入账。
     */
    private Boolean orderPosted;

    /**
     * 原订单已入账公司最终利润 CNY（未入账为空）。
     */
    private BigDecimal orderOriginalFinalProfit;

    /**
     * 原订单所有未作废问题单当前有效新增人民币损失合计 CNY。
     */
    private BigDecimal orderTotalEffectiveNewLoss;

    /**
     * 问题处理后经营结果（原已入账公司最终利润减累计有效新增人民币损失；未入账为空）。
     */
    private BigDecimal orderAdjustedOperatingResult;

    /**
     * 原订单销售提成可扣总额（已正式入账的冻结销售净提成，未入账为空）。
     */
    private BigDecimal salesCommissionTotal;

    /**
     * 同订单其他未作废问题单已确认占用的扣成额度。
     */
    private BigDecimal salesCommissionUsedByOthers;

    /**
     * 本问题单当前剩余可扣销售提成额度。
     */
    private BigDecimal salesCommissionAvailable;

    /**
     * 原订单是否具备有效可扣销售提成依据。
     */
    private Boolean salesCommissionDeductible;

    /**
     * 当前生效财务版本（详情返回）。
     */
    private SalesOrderProblemRevisionVO confirmedRevision;

    /**
     * 当前待确认财务版本（草稿或变更待确认时返回）。
     */
    private SalesOrderProblemRevisionVO draftRevision;

    /**
     * 关联赔付付款单列表（详情返回，敏感收款资料按权限脱敏）。
     */
    private List<PaymentOrderVO> payments;

    /**
     * 关联公司资金流水记录（仅授权角色详情返回，余额按余额权限裁剪）。
     */
    private List<FundTransactionVO> transactions;

    private Boolean canEdit;

    private Boolean canStartProcessing;

    private Boolean canSupplement;

    private Boolean canConfirm;

    private Boolean canSubmitChange;

    private Boolean canReconfirm;

    private Boolean canArrangePayment;

    private Boolean canClose;

    private List<String> closeBlockReasons;

    private Boolean canVoid;

    private String voidBlockReason;
}
