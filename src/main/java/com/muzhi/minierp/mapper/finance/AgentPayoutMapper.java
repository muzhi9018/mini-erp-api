package com.muzhi.minierp.mapper.finance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.muzhi.minierp.entity.finance.AgentPayout;

/**
 * <p>
 * 代理佣金发放单，复核通过后按 COMMISSION 关联统一付款单，零应发无需付款 Mapper 接口
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public interface AgentPayoutMapper extends BaseMapper<AgentPayout> {

}
