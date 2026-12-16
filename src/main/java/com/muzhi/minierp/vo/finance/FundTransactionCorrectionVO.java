package com.muzhi.minierp.vo.finance;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 记账冲正或更正重记的返回结果。
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Data
public class FundTransactionCorrectionVO implements Serializable {

    @Serial
    private static final long serialVersionUID = -1618643621570721566L;

    /**
     * 冲正记录
     */
    private FundTransactionVO reversal;

    /**
     * 更正重记记录，仅冲正时为空
     */
    private FundTransactionVO replacement;
}
