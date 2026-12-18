package com.muzhi.minierp.vo.finance;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * <p>
 * 代理佣金月度预览及生成结果，按冻结代理身份与逐单最终佣金汇总。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
@ToString
public class AgentPayoutPreviewVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 7128930471283904112L;

    /**
     * 发放月 YYYY-MM。
     */
    private String payoutMonth;

    /**
     * 归属完结月 YYYY-MM。
     */
    private String completionMonth;

    /**
     * 计划发放日期，固定发放月 15 日。
     */
    private String plannedPaymentDate;

    /**
     * 归属完结月是否仍有待入账记录。
     */
    private Boolean pendingPosting;

    /**
     * 待入账阻断说明，未阻断为空。
     */
    private String pendingPostingMessage;

    /**
     * 按代理归集的预览项（已有发放单时关联原单）。
     */
    private List<AgentPayoutPreviewItemVO> agents;

    /**
     * 该发放月失败记录。
     */
    private List<PersonnelPayoutChangeVO> failures;

    /**
     * 当前财务是否可生成仍缺失的代理发放单。
     */
    private Boolean canGenerate;

    /**
     * 月度生成阻断编码，可生成为空。
     */
    private String blockCode;

    /**
     * 月度生成阻断说明，可生成为空。
     */
    private String blockMessage;
}
