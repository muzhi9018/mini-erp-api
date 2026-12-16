package com.muzhi.minierp.vo.finance;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 公司 CNY 账户账面余额汇总。
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Data
public class CompanyAccountBalanceSummaryVO implements Serializable {

    @Serial
    private static final long serialVersionUID = -7411160816897103437L;

    /**
     * 已启账账户的账面余额合计
     */
    private BigDecimal totalBalance;

    /**
     * 公司账户总数
     */
    private Integer accountCount;

    /**
     * 已启账账户数
     */
    private Integer openedCount;

    /**
     * 各公司账户启账及当前余额
     */
    private List<CompanyAccountBalanceVO> accounts;
}
