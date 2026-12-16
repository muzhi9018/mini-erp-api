package com.muzhi.minierp.vo.finance;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * 单个公司账户的启账及当前账面余额。
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Data
public class CompanyAccountBalanceVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 3929455193684264239L;

    /**
     * 公司账户 ID
     */
    private Long accountId;

    /**
     * 账户名称
     */
    private String title;

    /**
     * 公司银行账号
     */
    private String accountNo;

    /**
     * 开户户名
     */
    private String accountName;

    /**
     * 账户用途，参见 {@link com.muzhi.minierp.enums.FinanceEnum.AccountPurpose}
     */
    private String purpose;

    /**
     * 启停状态，参见 {@link com.muzhi.minierp.enums.OrderEnum.ConfigStatus}
     */
    private String status;

    /**
     * 是否已启账
     */
    private Boolean opened;

    /**
     * 启账截止时点，未启账为空
     */
    private OffsetDateTime cutoffAt;

    /**
     * 核定或调整后的期初余额，未启账为空
     */
    private BigDecimal openingBalance;

    /**
     * 当前账面余额，未启账为空
     */
    private BigDecimal bookBalance;

    /**
     * 当前已入账的最大账户序号，无流水为 0
     */
    private Long accountSequence;
}
