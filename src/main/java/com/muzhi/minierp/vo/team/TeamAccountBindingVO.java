package com.muzhi.minierp.vo.team;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * <p>
 * 档案与现有系统账号的可选绑定，不包含认证信息。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-02
 */
@Data

public class TeamAccountBindingVO implements Serializable {

    @Serial
    private static final long serialVersionUID = -6990166352662293891L;
    
    /**
     * 绑定账号 ID，显式为空表示解除。
     */
    private Long userId;

    /**
     * 账号名称，仅响应。
     */
    private String username;

    /**
     * 账号状态，仅响应，参见 {@link com.muzhi.minierp.enums.SysUserStatus}。
     */
    private Integer status;

    /**
     * 账号是否存在且启用，仅响应。
     */
    private Boolean available;
}
