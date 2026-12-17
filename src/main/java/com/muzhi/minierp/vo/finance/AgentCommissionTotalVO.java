package com.muzhi.minierp.vo.finance;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * <p>
 * F4 读取用代理按月汇总，直接相加逐单最终两位代理佣金。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
public class AgentCommissionTotalVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 6123890412390841888L;

    /**
     * 冻结代理 ID
     */
    private Long agentId;

    /**
     * 冻结代理名称
     */
    private String agentName;

    /**
     * 该代理在该完结月份的正式入账订单数
     */
    private Long orderCount;

    /**
     * 逐单最终两位代理佣金合计
     */
    private BigDecimal amount;
}
