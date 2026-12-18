package com.muzhi.minierp.vo.sales;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;

/**
 * <p>
 * 问题订单分页列表与统计共用筛选参数对象。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-18
 */
@Getter
@Setter
@ToString
public class SalesOrderProblemQueryVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 8192736451029384725L;

    private String problemNumber;

    private Long orderId;

    private String orderNumber;

    private String customerName;

    private Long salespersonId;

    private String salespersonName;

    private String problemType;

    /**
     * 问题处理状态，参见 {@link com.muzhi.minierp.enums.ProblemEnum.Status}。
     */
    private String status;

    /**
     * 派生财务确认状态，参见 {@link com.muzhi.minierp.enums.ProblemEnum.FinanceConfirmStatus}。
     */
    private String financeConfirmStatus;

    /**
     * 派生赔付进度，参见 {@link com.muzhi.minierp.enums.ProblemEnum.CompensationProgress}。
     */
    private String compensationProgress;

    /**
     * 派生例外扣成进度，参见 {@link com.muzhi.minierp.enums.ProblemEnum.DeductionStatus}。
     */
    private String deductionStatus;

    /**
     * 发现日期起（含当日）。
     */
    private LocalDate discoveredFrom;

    /**
     * 发现日期止（含当日）。
     */
    private LocalDate discoveredTo;
}
