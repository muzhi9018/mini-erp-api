package com.muzhi.minierp.vo.finance;

import com.muzhi.minierp.entity.finance.AgentPayout;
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
 * 代理佣金发放单查询、维护、复核及回执视图。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = AgentPayout.class)
public class AgentPayoutVO extends AgentPayout {

    @Serial
    private static final long serialVersionUID = 7128930471283904103L;

    /**
     * 归属完结月份 YYYY-MM，为发放月上一月。
     */
    private String completionMonth;

    /**
     * 计划发放日期，固定为发放月 15 日。
     */
    private String plannedPaymentDate;

    /**
     * 派生实付进度，参见 {@link com.muzhi.minierp.enums.PersonnelEnum.PaymentState}。
     */
    private String paymentState;

    /**
     * 唯一有效付款单 ID。
     */
    private Long paymentOrderId;

    /**
     * 唯一有效付款单号。
     */
    private String paymentNumber;

    /**
     * 已实付净额（仅 POSTED 有效链路）。
     */
    private BigDecimal paidAmount;

    /**
     * 当前剩余未付金额。
     */
    private BigDecimal remainingAmount;

    /**
     * 是否存在银行结果待核对交易。
     */
    private Boolean hasUnknownTransaction;

    /**
     * 复核人显示名称。
     */
    private String reviewerName;

    /**
     * 提交复核人显示名称。
     */
    private String submitterName;

    /**
     * 逐单佣金来源及回执。
     */
    private List<AgentPayoutItemVO> items;

    /**
     * 关联付款单的资金执行、退回及更正记录（详情返回，按权限裁剪余额字段）。
     */
    private List<FundTransactionVO> paymentTransactions;

    /**
     * 当前角色下可执行的操作与阻断原因。
     */
    private Boolean canUpdateAccount;

    private Boolean canSubmit;

    private Boolean canReview;

    private Boolean canPay;

    private String blockReason;

    /**
     * 维护收款资料的人工提交幂等键。
     */
    private UUID requestId;

    /**
     * 列表筛选：关联订单号。
     */
    private String orderNumber;

    /**
     * 列表筛选：实付进度状态。
     */
    private String paymentStateFilter;
}
