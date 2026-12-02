package com.muzhi.minierp.vo.team;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * <p>
 * 团队档案共用分页筛选，本人名单仅使用关键字和状态。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-02
 */
@Data
public class TeamProfileQueryVO implements Serializable {

    @Serial
    private static final long serialVersionUID = -3225423375979601900L;

    /**
     * 名称、电话或完整档案 ID。
     */
    private String keyword;

    /**
     * 可选状态，参见 {@link com.muzhi.minierp.enums.TeamEnum.Status}。
     */
    private String status;

    /**
     * 管理列表按是否关联账号筛选，本人名单忽略。
     */
    private Boolean accountBound;

    /**
     * 销售员管理列表可按所属代理筛选；代理列表和本人名单忽略。
     */
    private Long agentId;
}
