package com.muzhi.minierp.mapper.finance;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.muzhi.minierp.vo.finance.AgentCommissionStatVO;
import com.muzhi.minierp.vo.finance.AgentCommissionTotalVO;
import com.muzhi.minierp.vo.finance.AgentCommissionVO;
import com.muzhi.minierp.vo.finance.CommissionQueryVO;
import com.muzhi.minierp.vo.finance.SalesCommissionStatVO;
import com.muzhi.minierp.vo.finance.SalesCommissionTotalVO;
import com.muzhi.minierp.vo.finance.SalesCommissionVO;
import org.apache.ibatis.annotations.Param;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * <p>
 * 销售提成与代理佣金查询，仅读取已正式入账冻结的 F3 完结来源。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public interface CommissionQueryMapper {

    IPage<SalesCommissionVO> selectSalesPage(IPage<SalesCommissionVO> page,
            @Param("query") CommissionQueryVO query,
            @Param("start") OffsetDateTime start,
            @Param("end") OffsetDateTime end,
            @Param("scopeSalespersonId") Long scopeSalespersonId);

    List<SalesCommissionVO> selectSalesList(@Param("query") CommissionQueryVO query,
            @Param("start") OffsetDateTime start,
            @Param("end") OffsetDateTime end,
            @Param("scopeSalespersonId") Long scopeSalespersonId);

    SalesCommissionStatVO selectSalesStat(@Param("query") CommissionQueryVO query,
            @Param("start") OffsetDateTime start,
            @Param("end") OffsetDateTime end,
            @Param("scopeSalespersonId") Long scopeSalespersonId);

    SalesCommissionVO selectSalesDetail(@Param("completionId") Long completionId,
            @Param("scopeSalespersonId") Long scopeSalespersonId);

    IPage<AgentCommissionVO> selectAgentPage(IPage<AgentCommissionVO> page,
            @Param("query") CommissionQueryVO query,
            @Param("start") OffsetDateTime start,
            @Param("end") OffsetDateTime end,
            @Param("scopeAgentId") Long scopeAgentId);

    List<AgentCommissionVO> selectAgentList(@Param("query") CommissionQueryVO query,
            @Param("start") OffsetDateTime start,
            @Param("end") OffsetDateTime end,
            @Param("scopeAgentId") Long scopeAgentId);

    AgentCommissionStatVO selectAgentStat(@Param("query") CommissionQueryVO query,
            @Param("start") OffsetDateTime start,
            @Param("end") OffsetDateTime end,
            @Param("scopeAgentId") Long scopeAgentId);

    AgentCommissionVO selectAgentDetail(@Param("completionId") Long completionId,
            @Param("scopeAgentId") Long scopeAgentId);

    List<SalesCommissionTotalVO> selectSalesTotalsByMonth(@Param("start") OffsetDateTime start,
            @Param("end") OffsetDateTime end);

    List<AgentCommissionTotalVO> selectAgentTotalsByMonth(@Param("start") OffsetDateTime start,
            @Param("end") OffsetDateTime end);
}
