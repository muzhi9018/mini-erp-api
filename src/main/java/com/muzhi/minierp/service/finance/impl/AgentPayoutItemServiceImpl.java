package com.muzhi.minierp.service.finance.impl;

import com.muzhi.minierp.entity.finance.AgentPayoutItem;
import com.muzhi.minierp.mapper.finance.AgentPayoutItemMapper;
import com.muzhi.minierp.service.finance.IAgentPayoutItemService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 代理佣金逐单来源，按已入账的完结记录归集，正向差额另行留痕 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Service
public class AgentPayoutItemServiceImpl extends ServiceImpl<AgentPayoutItemMapper, AgentPayoutItem> implements IAgentPayoutItemService {

}
