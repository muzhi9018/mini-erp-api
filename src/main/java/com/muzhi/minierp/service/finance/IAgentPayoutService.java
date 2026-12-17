package com.muzhi.minierp.service.finance;

import com.muzhi.minierp.entity.finance.AgentPayout;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 代理佣金发放单，复核通过后按 COMMISSION 关联统一付款单，零应发无需付款 服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public interface IAgentPayoutService extends IService<AgentPayout> {

}
