package com.muzhi.minierp.vo.finance;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * <p>
 * 销售工资发放单列表及统计查询参数，发放月对外固定使用 YYYY-MM。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-18
 */
@Getter
@Setter
@ToString
public class SalesPayrollQueryVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 7128930471283904115L;

    /**
     * 发放月 YYYY-MM，可选。
     */
    private String payoutMonth;

    /**
     * 销售员档案 ID，可选。
     */
    private Long salespersonId;

    /**
     * 销售员名称关键字，可选。
     */
    private String salespersonName;

    /**
     * 工资发放单号关键字，可选。
     */
    private String payrollNumber;

    /**
     * 关联订单号关键字，可选。
     */
    private String orderNumber;

    /**
     * 核对复核状态，可选，参见 {@link com.muzhi.minierp.enums.PersonnelEnum.Status}。
     */
    private String status;

    /**
     * 派生实付进度，可选，参见 {@link com.muzhi.minierp.enums.PersonnelEnum.PaymentState}。
     */
    private String paymentState;

    /**
     * 派生实付进度筛选，可选。
     */
    private String paymentStateFilter;
}
