package com.muzhi.minierp.vo.finance;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * <p>
 * 代理佣金全量筛选口径汇总，合计取逐单最终两位代理佣金。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
public class AgentCommissionStatVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 7123890412390841239L;

    /**
     * 符合条件的正式入账订单数
     */
    private Long count;

    /**
     * 代理从销售提成转分 A1 合计，六位小数
     */
    private BigDecimal agentCommissionShare;

    /**
     * 代理从公司利润分配 A2 合计，六位小数
     */
    private BigDecimal agentProfitShare;

    /**
     * 逐单最终两位代理佣金合计
     */
    private BigDecimal agentAmount;
}
