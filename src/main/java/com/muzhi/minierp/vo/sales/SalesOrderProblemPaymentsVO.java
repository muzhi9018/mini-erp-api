package com.muzhi.minierp.vo.sales;

import com.muzhi.minierp.vo.finance.FundTransactionVO;
import com.muzhi.minierp.vo.finance.PaymentOrderVO;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * <p>
 * 问题单关联赔付付款单、实付记录及异常进度汇总视图。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-18
 */
@Getter
@Setter
@ToString
public class SalesOrderProblemPaymentsVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 8192736451029384732L;

    private Long problemId;

    private String problemNumber;

    private Long orderId;

    private String orderNumber;

    private String status;

    private String financeConfirmStatus;

    private String compensationProgress;

    private BigDecimal confirmedCompensationAmount;

    private BigDecimal scheduledCompensationAmount;

    private BigDecimal unexecutedScheduledAmount;

    private BigDecimal paidCompensationAmount;

    private BigDecimal remainingCompensationAmount;

    private BigDecimal schedulableCompensationAmount;

    private Boolean hasUnknownTransaction;

    private Boolean canArrangePayment;

    private String arrangeBlockReason;

    private List<PaymentOrderVO> payments;

    private List<FundTransactionVO> transactions;
}
