package com.muzhi.minierp.service.finance.impl;

import com.muzhi.minierp.entity.finance.AgentPayout;
import com.muzhi.minierp.mapper.finance.AgentPayoutMapper;
import com.muzhi.minierp.service.finance.IAgentPayoutService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 代理佣金发放单，复核通过后按 COMMISSION 关联统一付款单，零应发无需付款 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Service
public class AgentPayoutServiceImpl extends ServiceImpl<AgentPayoutMapper, AgentPayout> implements IAgentPayoutService {

}
