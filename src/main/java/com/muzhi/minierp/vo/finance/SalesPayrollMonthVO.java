package com.muzhi.minierp.vo.finance;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * <p>
 * 销售工资月度生成结果、缺失人员及失败记录汇总。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
@ToString
public class SalesPayrollMonthVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 7128930471283904111L;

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
     * 已生成的正常工资单列表。
     */
    private List<SalesPayrollVO> generated;

    /**
     * 尚未生成正常工资单的销售员及失败原因。
     */
    private List<PersonnelPayoutMissingVO> missing;

    /**
     * 该发放月失败记录，按时间倒序。
     */
    private List<PersonnelPayoutChangeVO> failures;

    /**
     * 当前角色是否可触发手动补缺生成。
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
