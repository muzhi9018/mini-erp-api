package com.muzhi.minierp.vo.finance;

import com.muzhi.minierp.entity.finance.AgentPayoutItem;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * <p>
 * 代理佣金逐单来源及回执视图，分别展示冻结的 A1、A2 与最终合计。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = AgentPayoutItem.class)
public class AgentPayoutItemVO extends AgentPayoutItem {

    @Serial
    private static final long serialVersionUID = 7128930471283904104L;

    /**
     * 销售订单 ID。
     */
    private Long orderId;

    /**
     * 销售订单号。
     */
    private String orderNumber;

    /**
     * 客户名称。
     */
    private String customerName;

    /**
     * 关联销售员名称快照。
     */
    private String salespersonName;

    /**
     * 财务完结时间。
     */
    private OffsetDateTime completionTime;

    /**
     * 实际入账时间。
     */
    private OffsetDateTime postedAt;

    /**
     * 完结月份 YYYY-MM。
     */
    private String completionMonth;

    /**
     * 代理从销售提成转分的 A1，六位小数。
     */
    private BigDecimal agentCommissionShare;

    /**
     * 代理从公司利润分配的 A2，六位小数。
     */
    private BigDecimal agentProfitShare;

    /**
     * 该订单冻结的代理佣金最终合计。
     */
    private BigDecimal entitledAmount;

    /**
     * 本明细对应的已实付回执金额，所属发放单未成功发放时为 0。
     */
    private BigDecimal paidAmount;
}
