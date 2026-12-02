package com.muzhi.minierp.vo.team;

import com.alibaba.fastjson2.annotation.JSONType;
import com.muzhi.minierp.entity.team.Agent;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * <p>
 * 代理档案视图，复用实体字段并扩展账号绑定与关联数量。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-02
 */
@Data
@EqualsAndHashCode(callSuper = true)
@JSONType(ignores = {"isDeleted", "userId"})
public class AgentVO extends Agent {

    @Serial
    private static final long serialVersionUID = -2123122060263953494L;

    /**
     * 可选账号绑定；更新省略时保留，提交空 userId 时解除。
     */
    private TeamAccountBindingVO accountBinding;

    /**
     * 当前关联销售员数，包括停用销售员，仅响应。
     */
    private Long salespersonCount;
}
