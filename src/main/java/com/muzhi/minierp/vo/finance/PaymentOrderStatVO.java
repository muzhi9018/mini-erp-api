package com.muzhi.minierp.vo.finance;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * <p>
 * 按当前筛选条件统计的付款单数量、金额与各执行状态笔数。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString
public class PaymentOrderStatVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 9182736459182736412L;

    private Long totalCount;

    private Long pendingCount;

    private Long partialCount;

    private Long paidCount;

    private Long unknownCount;

    private Long pausedCount;

    private Long voidedCount;

    /**
     * 当前满足执行条件的付款单数量（含可继续分笔支付的部分已支付单）。
     */
    private Long executableCount;

    private Long employeeExecutableCount;

    private Long supplierExecutableCount;

    /**
     * 当前满足执行条件的订单赔付付款单数量（含待执行及可继续分笔的部分已支付单）。
     */
    private Long compensationExecutableCount;

    /**
     * 当前满足整单支付条件的员工薪资付款单数量。
     */
    private Long payrollExecutableCount;

    /**
     * 当前满足整单支付条件的代理佣金付款单数量。
     */
    private Long commissionExecutableCount;

    private BigDecimal lockedAmount;

    private BigDecimal netPaidAmount;

    private BigDecimal remainingAmount;
}
