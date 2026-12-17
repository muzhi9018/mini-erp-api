package com.muzhi.minierp.service.finance;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.muzhi.minierp.vo.finance.AgentCommissionStatVO;
import com.muzhi.minierp.vo.finance.AgentCommissionTotalVO;
import com.muzhi.minierp.vo.finance.AgentCommissionVO;
import com.muzhi.minierp.vo.finance.CommissionQueryVO;
import com.muzhi.minierp.vo.finance.SalesCommissionStatVO;
import com.muzhi.minierp.vo.finance.SalesCommissionTotalVO;
import com.muzhi.minierp.vo.finance.SalesCommissionVO;

import java.time.YearMonth;
import java.util.List;

/**
 * <p>
 * 销售提成、代理佣金独立查询及 F4 月度发放读取能力，仅读取已正式入账冻结结果。
 * 销售与代理双身份数据范围、跨月归属及列表/汇总/明细一致筛选独立于完结写入，
 * 因此保留为只读查询服务，不承载完结写入、资金记账或利润重算。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public interface ICommissionQueryService {

    /**
     * 按当前角色数据范围分页查询已正式入账的销售提成明细。
     */
    IPage<SalesCommissionVO> salesPage(CommissionQueryVO query, Integer pageNum, Integer pageSize);

    /**
     * 按与列表一致的筛选及数据范围汇总销售提成，金额取全部筛选结果。
     */
    SalesCommissionStatVO salesStat(CommissionQueryVO query);

    /**
     * 按当前角色数据范围读取销售提成明细及成本依据。
     */
    SalesCommissionVO salesDetail(Long completionId);

    /**
     * 按当前角色数据范围分页查询已正式入账且有冻结代理的代理佣金明细。
     */
    IPage<AgentCommissionVO> agentPage(CommissionQueryVO query, Integer pageNum, Integer pageSize);

    /**
     * 按与列表一致的筛选及数据范围汇总代理佣金，金额取全部筛选结果。
     */
    AgentCommissionStatVO agentStat(CommissionQueryVO query);

    /**
     * 按当前角色数据范围读取代理佣金明细及成本依据。
     */
    AgentCommissionVO agentDetail(Long completionId);

    /**
     * 按完结月份检查是否仍有 F3 有效待入账记录，历史完结记录不计入。
     */
    boolean hasPendingPosting(YearMonth completionMonth);

    /**
     * 读取指定完结月份全部已入账的销售提成逐单来源。
     */
    List<SalesCommissionVO> listFormalSales(YearMonth completionMonth);

    /**
     * 读取指定完结月份全部已入账的代理佣金逐单来源，无有效代理订单不返回。
     */
    List<AgentCommissionVO> listFormalAgentCommissions(YearMonth completionMonth);

    /**
     * 按冻结销售员汇总指定完结月份逐单最终两位销售净提成。
     */
    List<SalesCommissionTotalVO> summarizeSalesBySalesperson(YearMonth completionMonth);

    /**
     * 按冻结代理汇总指定完结月份逐单最终两位代理佣金。
     */
    List<AgentCommissionTotalVO> summarizeAgentByAgent(YearMonth completionMonth);
}
