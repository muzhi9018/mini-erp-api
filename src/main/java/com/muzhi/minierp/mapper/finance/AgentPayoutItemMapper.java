package com.muzhi.minierp.mapper.finance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.muzhi.minierp.entity.finance.AgentPayoutItem;
import com.muzhi.minierp.vo.finance.AgentPayoutItemVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * 代理佣金逐单来源 Mapper 接口。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public interface AgentPayoutItemMapper extends BaseMapper<AgentPayoutItem> {

    /**
     * 锁定原佣金明细，供正向补发核对已发与在途补发。
     */
    AgentPayoutItem selectForUpdate(@Param("id") Long id);

    /**
     * 读取佣金发放单逐单来源及冻结 A1、A2 与最终合计。
     */
    List<AgentPayoutItemVO> selectViewsByPayoutId(@Param("payoutId") Long payoutId);
}
