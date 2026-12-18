package com.muzhi.minierp.mapper.finance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.muzhi.minierp.entity.finance.AgentPayout;
import com.muzhi.minierp.vo.finance.AgentPayoutVO;
import com.muzhi.minierp.vo.finance.AgentPayoutQueryVO;
import com.muzhi.minierp.vo.finance.PersonnelPayoutStatVO;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * <p>
 * 代理佣金发放单 Mapper 接口。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public interface AgentPayoutMapper extends BaseMapper<AgentPayout> {

    /**
     * 在写事务内锁定单张代理佣金发放单。
     */
    AgentPayout selectForUpdate(@Param("id") Long id);

    /**
     * 按代理和发放月锁定正常佣金发放单。
     */
    AgentPayout selectNormalForUpdate(@Param("agentId") Long agentId,
            @Param("payoutMonth") LocalDate payoutMonth);

    /**
     * 按代理和发放月读取正常佣金发放单。
     */
    AgentPayout selectNormal(@Param("agentId") Long agentId,
            @Param("payoutMonth") LocalDate payoutMonth);

    /**
     * 锁定同一个代理同一发放月的生成过程。
     */
    int lockAgentMonth(@Param("agentId") Long agentId, @Param("payoutMonth") LocalDate payoutMonth);

    /**
     * 按操作人和请求键串行处理人工提交。
     */
    int lockRequest(@Param("userId") Long userId, @Param("requestId") UUID requestId);

    /**
     * 分页查询授权范围内的佣金发放单及派生实付进度。
     */
    IPage<AgentPayoutVO> selectPayoutPage(IPage<AgentPayoutVO> page,
            @Param("query") AgentPayoutQueryVO query,
            @Param("payoutMonth") LocalDate payoutMonth,
            @Param("scopeAgentId") Long scopeAgentId);

    /**
     * 按与列表一致筛选条件汇总佣金发放单数量和金额。
     */
    PersonnelPayoutStatVO selectPayoutStat(@Param("query") AgentPayoutQueryVO query,
            @Param("payoutMonth") LocalDate payoutMonth,
            @Param("scopeAgentId") Long scopeAgentId);

    /**
     * 读取某发放月正常佣金发放单。
     */
    List<AgentPayout> selectNormalByMonth(@Param("payoutMonth") LocalDate payoutMonth);
}
