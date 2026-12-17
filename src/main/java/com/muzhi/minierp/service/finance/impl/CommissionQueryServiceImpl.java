package com.muzhi.minierp.service.finance.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.muzhi.minierp.entity.finance.SalesOrderCost;
import com.muzhi.minierp.entity.team.Agent;
import com.muzhi.minierp.entity.team.Salesperson;
import com.muzhi.minierp.enums.DefaultRoleEnum;
import com.muzhi.minierp.enums.FinanceEnum;
import com.muzhi.minierp.enums.HttpStatus;
import com.muzhi.minierp.enums.TeamEnum;
import com.muzhi.minierp.exception.BusinessException;
import com.muzhi.minierp.mapper.finance.CommissionQueryMapper;
import com.muzhi.minierp.mapper.finance.SalesOrderCompletionMapper;
import com.muzhi.minierp.mapper.team.AgentMapper;
import com.muzhi.minierp.mapper.team.SalespersonMapper;
import com.muzhi.minierp.security.SecurityUtils;
import com.muzhi.minierp.service.finance.ICommissionQueryService;
import com.muzhi.minierp.service.finance.ISalesOrderCostService;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.finance.AgentCommissionStatVO;
import com.muzhi.minierp.vo.finance.AgentCommissionTotalVO;
import com.muzhi.minierp.vo.finance.AgentCommissionVO;
import com.muzhi.minierp.vo.finance.CommissionQueryVO;
import com.muzhi.minierp.vo.finance.SalesCommissionStatVO;
import com.muzhi.minierp.vo.finance.SalesCommissionTotalVO;
import com.muzhi.minierp.vo.finance.SalesCommissionVO;
import com.muzhi.minierp.vo.finance.SalesOrderCostVO;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;

/**
 * <p>
 * 销售提成与代理佣金独立查询实现，使用同一 SQL 筛选口径保证列表、汇总及明细范围一致。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Service
@RequiredArgsConstructor
public class CommissionQueryServiceImpl implements ICommissionQueryService {

    private final CommissionQueryMapper commissionQueryMapper;

    private final SalesOrderCompletionMapper salesOrderCompletionMapper;

    private final ISalesOrderCostService salesOrderCostService;

    private final SalespersonMapper salespersonMapper;

    private final AgentMapper agentMapper;

    @Override
    public IPage<SalesCommissionVO> salesPage(CommissionQueryVO query, Integer pageNum, Integer pageSize) {
        Long scopeSalespersonId = this.salesScope();
        CommissionQueryVO criteria = this.normalize(query);
        OffsetDateTime[] range = this.range(criteria);
        Page<SalesCommissionVO> page = new Page<>(pageNum, pageSize);
        IPage<SalesCommissionVO> result = commissionQueryMapper.selectSalesPage(page, criteria, range[0], range[1],
                scopeSalespersonId);
        result.getRecords().forEach(this::normalizeSales);
        return result;
    }

    @Override
    public SalesCommissionStatVO salesStat(CommissionQueryVO query) {
        Long scopeSalespersonId = this.salesScope();
        CommissionQueryVO criteria = this.normalize(query);
        OffsetDateTime[] range = this.range(criteria);
        SalesCommissionStatVO stat = commissionQueryMapper.selectSalesStat(criteria, range[0], range[1],
                scopeSalespersonId);
        if (stat == null) {
            stat = new SalesCommissionStatVO();
            stat.setCount(0L);
            stat.setProfitAmount(BigDecimal.ZERO);
            stat.setCommissionBase(BigDecimal.ZERO);
            stat.setGrossCommission(BigDecimal.ZERO);
            stat.setAgentCommissionShare(BigDecimal.ZERO);
            stat.setSalespersonAmount(BigDecimal.ZERO);
        }
        stat.setProfitAmount(CommissionQueryServiceImpl.two(stat.getProfitAmount()));
        stat.setCommissionBase(CommissionQueryServiceImpl.two(stat.getCommissionBase()));
        stat.setGrossCommission(CommissionQueryServiceImpl.six(stat.getGrossCommission()));
        stat.setAgentCommissionShare(CommissionQueryServiceImpl.six(stat.getAgentCommissionShare()));
        stat.setSalespersonAmount(CommissionQueryServiceImpl.two(stat.getSalespersonAmount()));
        return stat;
    }

    @Override
    public SalesCommissionVO salesDetail(Long completionId) {
        Long scopeSalespersonId = this.salesScope();
        SalesCommissionVO view = commissionQueryMapper.selectSalesDetail(completionId, scopeSalespersonId);
        Assert.isNull(view, "finance.commission.not-found", "提成记录不存在或无权查看");
        this.normalizeSales(view);
        this.fillCosts(view);
        return view;
    }

    @Override
    public IPage<AgentCommissionVO> agentPage(CommissionQueryVO query, Integer pageNum, Integer pageSize) {
        Long scopeAgentId = this.agentScope();
        CommissionQueryVO criteria = this.normalize(query);
        OffsetDateTime[] range = this.range(criteria);
        Page<AgentCommissionVO> page = new Page<>(pageNum, pageSize);
        IPage<AgentCommissionVO> result = commissionQueryMapper.selectAgentPage(page, criteria, range[0], range[1],
                scopeAgentId);
        result.getRecords().forEach(this::normalizeSales);
        return result;
    }

    @Override
    public AgentCommissionStatVO agentStat(CommissionQueryVO query) {
        Long scopeAgentId = this.agentScope();
        CommissionQueryVO criteria = this.normalize(query);
        OffsetDateTime[] range = this.range(criteria);
        AgentCommissionStatVO stat = commissionQueryMapper.selectAgentStat(criteria, range[0], range[1],
                scopeAgentId);
        if (stat == null) {
            stat = new AgentCommissionStatVO();
            stat.setCount(0L);
            stat.setAgentCommissionShare(BigDecimal.ZERO);
            stat.setAgentProfitShare(BigDecimal.ZERO);
            stat.setAgentAmount(BigDecimal.ZERO);
        }
        stat.setAgentCommissionShare(CommissionQueryServiceImpl.six(stat.getAgentCommissionShare()));
        stat.setAgentProfitShare(CommissionQueryServiceImpl.six(stat.getAgentProfitShare()));
        stat.setAgentAmount(CommissionQueryServiceImpl.two(stat.getAgentAmount()));
        return stat;
    }

    @Override
    public AgentCommissionVO agentDetail(Long completionId) {
        Long scopeAgentId = this.agentScope();
        AgentCommissionVO view = commissionQueryMapper.selectAgentDetail(completionId, scopeAgentId);
        Assert.isNull(view, "finance.commission.not-found", "佣金记录不存在或无权查看");
        this.normalizeSales(view);
        this.fillCosts(view);
        return view;
    }

    @Override
    public boolean hasPendingPosting(YearMonth completionMonth) {
        OffsetDateTime[] range = CommissionQueryServiceImpl.monthRange(completionMonth);
        return salesOrderCompletionMapper.countPendingInRange(range[0], range[1]) > 0;
    }

    @Override
    public List<SalesCommissionVO> listFormalSales(YearMonth completionMonth) {
        OffsetDateTime[] range = CommissionQueryServiceImpl.monthRange(completionMonth);
        CommissionQueryVO query = new CommissionQueryVO();
        List<SalesCommissionVO> records = commissionQueryMapper.selectSalesList(query, range[0], range[1], null);
        records.forEach(this::normalizeSales);
        return records;
    }

    @Override
    public List<AgentCommissionVO> listFormalAgentCommissions(YearMonth completionMonth) {
        OffsetDateTime[] range = CommissionQueryServiceImpl.monthRange(completionMonth);
        CommissionQueryVO query = new CommissionQueryVO();
        List<AgentCommissionVO> records = commissionQueryMapper.selectAgentList(query, range[0], range[1], null);
        records.forEach(this::normalizeSales);
        return records;
    }

    @Override
    public List<SalesCommissionTotalVO> summarizeSalesBySalesperson(YearMonth completionMonth) {
        OffsetDateTime[] range = CommissionQueryServiceImpl.monthRange(completionMonth);
        List<SalesCommissionTotalVO> totals = commissionQueryMapper.selectSalesTotalsByMonth(range[0], range[1]);
        for (SalesCommissionTotalVO total : totals) {
            total.setAmount(CommissionQueryServiceImpl.two(total.getAmount()));
        }
        return totals;
    }

    @Override
    public List<AgentCommissionTotalVO> summarizeAgentByAgent(YearMonth completionMonth) {
        OffsetDateTime[] range = CommissionQueryServiceImpl.monthRange(completionMonth);
        List<AgentCommissionTotalVO> totals = commissionQueryMapper.selectAgentTotalsByMonth(range[0], range[1]);
        for (AgentCommissionTotalVO total : totals) {
            total.setAmount(CommissionQueryServiceImpl.two(total.getAmount()));
        }
        return totals;
    }

    private Long salesScope() {
        Assert.isTrue(!SecurityUtils.hasAuthority("finance-manager:sales-commission:query"),
                "finance.commission.permission-denied", "无权查询销售提成");
        DefaultRoleEnum role = SecurityUtils.currentRole();
        if (role == DefaultRoleEnum.FINANCE || role == DefaultRoleEnum.ADMIN
                || role == DefaultRoleEnum.SUPER_ADMIN) {
            return null;
        }
        if (role != DefaultRoleEnum.SALES) {
            throw new AccessDeniedException(HttpStatus.FORBIDDEN.getI18nCode());
        }
        Long salespersonId = SecurityUtils.getCurrentSalesperson().getId();
        Salesperson profile = salespersonMapper.selectById(salespersonId);
        Long userId = SecurityUtils.getCurrentUser().getId();
        boolean valid = profile != null && userId.equals(profile.getUserId())
                && TeamEnum.Status.ENABLED.getCode().equals(profile.getStatus());
        if (!valid) {
            throw new AccessDeniedException(HttpStatus.FORBIDDEN.getI18nCode());
        }
        return salespersonId;
    }

    private Long agentScope() {
        Assert.isTrue(!SecurityUtils.hasAuthority("finance-manager:agent-commission:query"),
                "finance.commission.permission-denied", "无权查询代理佣金");
        DefaultRoleEnum role = SecurityUtils.currentRole();
        if (role == DefaultRoleEnum.FINANCE || role == DefaultRoleEnum.ADMIN
                || role == DefaultRoleEnum.SUPER_ADMIN) {
            return null;
        }
        if (role != DefaultRoleEnum.AGENT) {
            throw new AccessDeniedException(HttpStatus.FORBIDDEN.getI18nCode());
        }
        Long agentId = SecurityUtils.getCurrentAgent().getId();
        Agent agent = agentMapper.selectById(agentId);
        Long userId = SecurityUtils.getCurrentUser().getId();
        boolean valid = agent != null && userId.equals(agent.getUserId())
                && TeamEnum.Status.ENABLED.getCode().equals(agent.getStatus());
        if (!valid) {
            throw new AccessDeniedException(HttpStatus.FORBIDDEN.getI18nCode());
        }
        return agentId;
    }

    private CommissionQueryVO normalize(CommissionQueryVO query) {
        CommissionQueryVO criteria = new CommissionQueryVO();
        if (query == null) {
            return criteria;
        }
        criteria.setOrderNumber(StringUtils.trimToNull(query.getOrderNumber()));
        criteria.setCustomerName(StringUtils.trimToNull(query.getCustomerName()));
        criteria.setSalespersonId(query.getSalespersonId());
        criteria.setSalespersonName(StringUtils.trimToNull(query.getSalespersonName()));
        criteria.setAgentId(query.getAgentId());
        criteria.setAgentName(StringUtils.trimToNull(query.getAgentName()));
        criteria.setCompletionMonth(StringUtils.trimToNull(query.getCompletionMonth()));
        criteria.setPayoutMonth(StringUtils.trimToNull(query.getPayoutMonth()));
        criteria.setCommissionStatus(StringUtils.trimToNull(query.getCommissionStatus()));
        if (criteria.getCommissionStatus() != null) {
            boolean supported = FinanceEnum.CommissionStatus.CONFIRMED.getCode()
                    .equals(criteria.getCommissionStatus());
            Assert.isTrue(!supported, "finance.commission.status-invalid",
                    "当前阶段仅支持查询已计提的正式佣金");
        }
        return criteria;
    }

    private OffsetDateTime[] range(CommissionQueryVO query) {
        OffsetDateTime start = null;
        OffsetDateTime end = null;
        if (query.getCompletionMonth() != null) {
            OffsetDateTime[] completionRange = CommissionQueryServiceImpl.monthRange(
                    this.parseMonth(query.getCompletionMonth()));
            start = completionRange[0];
            end = completionRange[1];
        }
        if (query.getPayoutMonth() != null) {
            YearMonth completionMonth = this.parseMonth(query.getPayoutMonth()).minusMonths(1);
            OffsetDateTime[] payoutRange = CommissionQueryServiceImpl.monthRange(completionMonth);
            if (start == null) {
                start = payoutRange[0];
                end = payoutRange[1];
            } else {
                start = start.isAfter(payoutRange[0]) ? start : payoutRange[0];
                end = end.isBefore(payoutRange[1]) ? end : payoutRange[1];
            }
        }
        return new OffsetDateTime[] {start, end};
    }

    private YearMonth parseMonth(String value) {
        try {
            return YearMonth.parse(value);
        } catch (RuntimeException e) {
            throw new BusinessException("finance.commission.month-invalid", "月份格式必须为 YYYY-MM");
        }
    }

    private static OffsetDateTime[] monthRange(YearMonth month) {
        Assert.isNull(month, "finance.commission.month-invalid", "请指定有效的完结月份");
        ZoneId zone = ZoneId.of("Asia/Taipei");
        OffsetDateTime start = month.atDay(1).atStartOfDay(zone).toOffsetDateTime();
        OffsetDateTime end = month.plusMonths(1).atDay(1).atStartOfDay(zone).toOffsetDateTime();
        return new OffsetDateTime[] {start, end};
    }

    private void fillCosts(SalesCommissionVO view) {
        List<SalesOrderCost> costs = salesOrderCostService.listEffectiveCosts(view.getOrderId());
        view.setCosts(BeanConvertUtils.mapList(costs, SalesOrderCostVO.class));
    }

    private void normalizeSales(SalesCommissionVO view) {
        if (view == null) {
            return;
        }
        view.setOrderAmount(CommissionQueryServiceImpl.two(view.getOrderAmount()));
        view.setSettlementAmount(CommissionQueryServiceImpl.two(view.getSettlementAmount()));
        view.setPurchaseCostAmount(CommissionQueryServiceImpl.two(view.getPurchaseCostAmount()));
        view.setOtherCostAmount(CommissionQueryServiceImpl.two(view.getOtherCostAmount()));
        view.setTotalCostAmount(CommissionQueryServiceImpl.two(view.getTotalCostAmount()));
        view.setProfitAmount(CommissionQueryServiceImpl.two(view.getProfitAmount()));
        view.setCommissionBase(CommissionQueryServiceImpl.two(view.getCommissionBase()));
        view.setSalespersonCommissionRate(CommissionQueryServiceImpl.two(view.getSalespersonCommissionRate()));
        view.setAgentCommissionShareRate(CommissionQueryServiceImpl.two(view.getAgentCommissionShareRate()));
        view.setAgentProfitShareRate(CommissionQueryServiceImpl.two(view.getAgentProfitShareRate()));
        view.setGrossCommission(CommissionQueryServiceImpl.six(view.getGrossCommission()));
        view.setAgentCommissionShare(CommissionQueryServiceImpl.six(view.getAgentCommissionShare()));
        view.setAgentProfitShare(CommissionQueryServiceImpl.six(view.getAgentProfitShare()));
        view.setSalespersonAmount(CommissionQueryServiceImpl.two(view.getSalespersonAmount()));
        view.setAgentAmount(CommissionQueryServiceImpl.two(view.getAgentAmount()));
        view.setFinalProfitAmount(CommissionQueryServiceImpl.two(view.getFinalProfitAmount()));
    }

    private static BigDecimal two(BigDecimal value) {
        return value == null ? null : value.setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal six(BigDecimal value) {
        return value == null ? null : value.setScale(6, RoundingMode.HALF_UP);
    }
}
