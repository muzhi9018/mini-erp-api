package com.muzhi.minierp.mapper.team;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.muzhi.minierp.entity.team.Agent;
import com.muzhi.minierp.vo.team.*;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 * 代理档案 Mapper。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-02
 */
public interface AgentMapper extends BaseMapper<Agent> {

    /**
     * 在生成佣金事务内锁定代理档案。
     */
    Agent selectForUpdate(@Param("id") Long id);

    /**
     * 分页读取明确字段及当前关联展示信息。
     */
    IPage<AgentVO> findByPage(IPage<AgentVO> page, @Param("query") TeamProfileQueryVO query);

    /**
     * 读取未删除的档案详情。
     */
    AgentVO detail(@Param("id") Long id);
}
