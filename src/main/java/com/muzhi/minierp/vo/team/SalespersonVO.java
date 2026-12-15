package com.muzhi.minierp.vo.team;

import com.muzhi.minierp.entity.team.Salesperson;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * <p>
 * 销售员档案视图，复用实体业务字段并扩展关联展示信息。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-02
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SalespersonVO extends Salesperson {

    @Serial
    private static final long serialVersionUID = -4360298111753654100L;

    /**
     * 可选账号绑定；更新省略时保留，提交空 userId 时解除。
     */
    private TeamAccountBindingVO accountBinding;

    /**
     * 当前代理名称，仅响应。
     */
    private String agentName;

    /**
     * 当前代理状态，仅响应，参见 {@link com.muzhi.minierp.enums.TeamEnum.Status}。
     */
    private String agentStatus;

    /**
     * 是否提交了提成或代理配置，全部为空表示保留原配置。
     */
    public boolean hasConfiguration() {
        return this.getCommissionRate() != null || this.getAgentId() != null
                || this.getAgentCommissionShareRate() != null || this.getAgentProfitShareRate() != null;
    }

    /**
     * 显式清空基本工资，普通编辑省略工资或传空均保留原值。
     */
    private Boolean clearBaseSalary;

    /**
     * 工资配置权限独立于比例维护权限。
     */
    public boolean hasSalaryChange() {
        return this.getBaseSalary() != null || Boolean.TRUE.equals(this.clearBaseSalary);
    }
}
