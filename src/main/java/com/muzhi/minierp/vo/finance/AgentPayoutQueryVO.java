package com.muzhi.minierp.vo.finance;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * <p>
 * 代理佣金发放单列表及统计查询参数，发放月对外固定使用 YYYY-MM。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-18
 */
@Getter
@Setter
@ToString
public class AgentPayoutQueryVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 7128930471283904116L;

    /**
     * 发放月 YYYY-MM，可选。
     */
    private String payoutMonth;

    /**
     * 代理档案 ID，可选。
     */
    private Long agentId;

    /**
     * 代理名称关键字，可选。
     */
    private String agentName;

    /**
     * 佣金发放单号关键字，可选。
     */
    private String payoutNumber;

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
