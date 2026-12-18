package com.muzhi.minierp.model.finance;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * <p>
 * 单张付款单基于公司资金流水链聚合的实付净额、待核对笔数和历史已入账笔数。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString
public class PaymentNetStats {

    private Long paymentId;

    /**
     * 该付款单实际执行净额（-SUM(POSTED.amount)）。
     */
    private BigDecimal netPaidAmount;

    /**
     * 处于 UNKNOWN 状态的笔数。
     */
    private Long unknownCount;

    /**
     * 处于 UNKNOWN 状态的金额合计（-SUM(UNKNOWN.amount)）。
     */
    private BigDecimal unknownAmount;

    /**
     * 历史上存在过的 POSTED 记录笔数（用于判断从未实付）。
     */
    private Long postedCount;
}
