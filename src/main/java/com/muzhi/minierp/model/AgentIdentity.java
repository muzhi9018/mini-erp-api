package com.muzhi.minierp.model;

import com.muzhi.minierp.entity.team.Agent;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * <p>
 * {@code AgentIdentity}: 代理身份
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026/12/2 16:30
 */
@Getter
@Setter
@AutoMapper(target = Agent.class, convertGenerate = false)
public class AgentIdentity implements Serializable {

    @Serial
    private static final long serialVersionUID = 5946508308107082149L;

    /**
     * id
     */
    private Long id;

    /**
     * 名称
     */
    private String name;
}
