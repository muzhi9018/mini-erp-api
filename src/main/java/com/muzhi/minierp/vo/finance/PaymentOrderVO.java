package com.muzhi.minierp.vo.finance;

import com.muzhi.minierp.entity.finance.PaymentOrder;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.List;

/**
 * <p>
 * 统一付款单查询与展示对象，采购归属、批准版本及付款阶段直接来自 payment_order。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = PaymentOrder.class)
public class PaymentOrderVO extends PaymentOrder {

    @Serial
    private static final long serialVersionUID = 7718293645182936412L;

    /**
     * 来源单据编号（报销单号或采购单号）。
     */
    private String sourceNumber;

    /**
     * 来源单据状态（报销状态或采购应付状态）。
     */
    private String sourceStatus;

    /**
     * 关联采购单号。
     */
    private String purchaseNumber;

    /**
     * 供应商应付展示单号（AP-加采购单号）。
     */
    private String payableNumber;

    /**
     * 来源报销单号。
     */
    private String reimbursementNumber;

    /**
     * 来源问题单号（仅订单赔付来源返回）。
     */
    private String problemNumber;

    /**
     * 关联销售订单 ID。
     */
    private Long orderId;

    /**
     * 关联销售订单编号。
     */
    private String orderNumber;

    /**
     * 资金流水实付净额（-SUM(POSTED.amount)，含退回、冲正及重记链）。
     */
    private BigDecimal netPaidAmount;

    /**
     * 当前剩余可付金额（amount - netPaidAmount）。
     */
    private BigDecimal remainingAmount;

    /**
     * 是否存在银行结果待核对交易。
     */
    private Boolean hasUnknownTransaction;

    /**
     * 是否受待审批采购变更暂停。
     */
    private Boolean hasPendingChange;

    /**
     * 派生执行状态，参见 {@link com.muzhi.minierp.enums.PurchaseEnum.PaymentExecutionStatus}。
     */
    private String executionStatus;

    /**
     * 当前状态下是否允许执行支付。
     */
    private Boolean executable;

    /**
     * 不可执行时的原因说明。
     */
    private String blockReason;

    /**
     * 本次执行返回的资金流水 ID。
     */
    private Long latestTransactionId;

    /**
     * 本次执行分配的执行 ID（fund_transaction.source_id）。
     */
    private Long latestExecutionId;

    /**
     * 关联的全部公司资金执行记录（含 POSTED、UNKNOWN、FAILED 及退回/冲正/重记）。
     */
    private List<FundTransactionVO> transactions;

    /**
     * 工资或佣金来源发放单当前版本，仅人员发放来源返回。
     */
    private Integer sourceVersion;

    /**
     * 列表筛选：页签（ALL / EMPLOYEE / SUPPLIER / PAYROLL / COMMISSION）。
     */
    private String tab;

    /**
     * 列表筛选：单号、来源单号或收款对象关键字。
     */
    private String keyword;
}
