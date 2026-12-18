package com.muzhi.minierp.vo.finance;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * <p>
 * 月度结果中尚未生成发放单的人员及可回查失败原因。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
@ToString
public class PersonnelPayoutMissingVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 7128930471283904110L;

    /**
     * 销售员或代理业务档案 ID。
     */
    private Long payeeId;

    /**
     * 姓名快照或当前姓名。
     */
    private String payeeName;

    /**
     * 档案状态。
     */
    private String profileStatus;

    /**
     * 基本工资配置，仅销售工资缺失展示；null 表示未配置。
     */
    private BigDecimal baseSalary;

    /**
     * 缺失原因编码。
     */
    private String reasonCode;

    /**
     * 缺失原因说明。
     */
    private String reasonMessage;

    /**
     * 最近一次失败时间。
     */
    private OffsetDateTime lastFailureAt;

    /**
     * 最近一次失败原因。
     */
    private String lastFailureReason;

    /**
     * 最近一次操作人或任务。
     */
    private String lastOperatorName;

    /**
     * 最近一次操作角色，自动任务为 SYSTEM。
     */
    private String lastOperatorRoleCode;
}
