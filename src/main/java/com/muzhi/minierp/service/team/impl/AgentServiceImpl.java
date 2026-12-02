package com.muzhi.minierp.service.team.impl;

import com.muzhi.minierp.entity.team.Agent;
import com.muzhi.minierp.mapper.team.AgentMapper;
import com.muzhi.minierp.service.team.IAgentService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 代理独立业务档案，不维护统一分配比例，首版仅启停不删除 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-02
 */
@Service
public class AgentServiceImpl extends ServiceImpl<AgentMapper, Agent> implements IAgentService {

}
