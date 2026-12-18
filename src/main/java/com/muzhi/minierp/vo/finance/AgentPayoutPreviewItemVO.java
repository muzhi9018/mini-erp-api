package com.muzhi.minierp.vo.finance;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * <p>
 * 代理佣金月度预览中的单个代理结果。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
@ToString
public class AgentPayoutPreviewItemVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 7128930471283904113L;

    /**
     * 代理业务档案 ID。
     */
    private Long agentId;

    /**
     * 冻结代理名称。
     */
    private String agentName;

    /**
     * 归属完结月已入账订单数。
     */
    private Long orderCount;

    /**
     * 逐单最终代理佣金合计。
     */
    private BigDecimal amount;

    /**
     * 已存在正常佣金发放单的金额快照，未生成为空。
     */
    private BigDecimal existingPayoutAmount;

    /**
     * 已存在的正常发放单 ID。
     */
    private Long payoutId;

    /**
     * 已存在的发放单号。
     */
    private String payoutNumber;

    /**
     * 已存在发放单的核对复核状态。
     */
    private String payoutStatus;

    /**
     * 已存在发放单的实付进度。
     */
    private String paymentState;

    /**
     * 是否仍需生成正常发放单。
     */
    private Boolean canGenerate;

    /**
     * 逐单佣金及 A1、A2 依据。
     */
    private List<AgentPayoutItemVO> items;
}
