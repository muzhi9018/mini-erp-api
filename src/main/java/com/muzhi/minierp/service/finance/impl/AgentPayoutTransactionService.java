package com.muzhi.minierp.service.finance.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.muzhi.minierp.entity.finance.AgentPayout;
import com.muzhi.minierp.entity.finance.AgentPayoutItem;
import com.muzhi.minierp.entity.finance.PersonnelPayoutChange;
import com.muzhi.minierp.entity.team.Agent;
import com.muzhi.minierp.enums.PersonnelEnum;
import com.muzhi.minierp.exception.BusinessException;
import com.muzhi.minierp.mapper.finance.AgentPayoutItemMapper;
import com.muzhi.minierp.mapper.finance.AgentPayoutMapper;
import com.muzhi.minierp.mapper.finance.FundTransactionMapper;
import com.muzhi.minierp.mapper.team.AgentMapper;
import com.muzhi.minierp.model.finance.PersonnelPayoutItemSnapshot;
import com.muzhi.minierp.model.finance.PersonnelPayoutSnapshot;
import com.muzhi.minierp.model.finance.PersonnelPayoutSource;
import com.muzhi.minierp.service.finance.ICommissionQueryService;
import com.muzhi.minierp.service.finance.IPersonnelPayoutChangeService;
import com.muzhi.minierp.service.finance.PersonnelPayoutSupport;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.vo.finance.AgentCommissionVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * <p>
 * 代理月度佣金发放单个人生成事务内核：按请求键、代理、个人月份及完结来源顺序加锁，
 * 不含基本工资，主单、逐单明细与历史日志在同一事务提交，失败整体回滚。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Service
@RequiredArgsConstructor
public class AgentPayoutTransactionService {

    private final AgentPayoutMapper agentPayoutMapper;

    private final AgentPayoutItemMapper agentPayoutItemMapper;

    private final AgentMapper agentMapper;

    private final FundTransactionMapper fundTransactionMapper;

    private final ICommissionQueryService commissionQueryService;

    private final IPersonnelPayoutChangeService changeService;

    private final PersonnelPayoutSupport payoutSupport;

    /**
     * 生成单个代理的正常月度佣金发放单；已存在正常单时返回原单，同请求键重放原结果。
     */
    @Transactional(rollbackFor = Exception.class)
    public AgentPayout generateOne(LocalDate payoutMonth, Long agentId, UUID requestId, String requestHash) {
        PersonnelPayoutChange existingChange = changeService.lockAndCheckRequest(requestId, requestHash);
        if (existingChange != null) {
            if (existingChange.getFailureReason() != null) {
                throw this.replayFailure(existingChange);
            }
            AgentPayout replay = agentPayoutMapper.selectById(existingChange.getPayoutId());
            Assert.isNull(replay, "finance.payout.not-found", "佣金发放单不存在或已删除");
            return replay;
        }
        agentPayoutMapper.lockAgentMonth(agentId, payoutMonth);
        AgentPayout existing = agentPayoutMapper.selectNormal(agentId, payoutMonth);
        if (existing != null) {
            return existing;
        }
        YearMonth completionMonth = YearMonth.from(payoutMonth).minusMonths(1);
        payoutSupport.validateGenerationMonth(YearMonth.from(payoutMonth), false);
        Agent agent = agentMapper.selectForUpdate(agentId);
        Assert.isNull(agent, "finance.payout.payee-not-found", "代理档案不存在或已删除");
        List<AgentCommissionVO> formal = commissionQueryService.listFormalAgentCommissions(completionMonth);
        List<AgentCommissionVO> matched = new ArrayList<>();
        for (AgentCommissionVO record : formal) {
            if (Objects.equals(record.getAgentId(), agentId)) {
                matched.add(record);
            }
        }
        Assert.isEmpty(matched, "finance.payout.agent-no-commission", "该代理在归属完结月没有可结算的正式佣金");
        matched.sort(Comparator.comparing(AgentCommissionVO::getCompletionId));
        List<AgentPayoutItem> newItems = new ArrayList<>();
        List<PersonnelPayoutItemSnapshot> itemSnapshots = new ArrayList<>();
        BigDecimal commission = BigDecimal.ZERO;
        String frozenName = agent.getName();
        for (AgentCommissionVO record : matched) {
            fundTransactionMapper.lockSource("AGENT_PAYOUT_ITEM", record.getCompletionId());
            if (this.firstItemExists(record.getCompletionId())) {
                continue;
            }
            BigDecimal amount = this.two(record.getAgentAmount());
            if (amount == null) {
                throw new BusinessException("finance.payout.commission-missing", "订单正式佣金金额缺失，无法生成佣金单");
            }
            if (record.getAgentName() != null && frozenName == null) {
                frozenName = record.getAgentName();
            }
            AgentPayoutItem item = new AgentPayoutItem();
            item.setId(IdWorker.getId());
            item.setCompletionId(record.getCompletionId());
            item.setOriginalItemId(null);
            item.setAmount(amount);
            item.setIsDeleted(false);
            newItems.add(item);
            commission = commission.add(amount);
            PersonnelPayoutItemSnapshot itemSnapshot = new PersonnelPayoutItemSnapshot();
            itemSnapshot.setCompletionId(record.getCompletionId());
            itemSnapshot.setOriginalItemId(null);
            itemSnapshot.setAmount(amount);
            itemSnapshot.setOrderNumber(record.getOrderNumber());
            itemSnapshot.setEntitledAmount(amount);
            itemSnapshots.add(itemSnapshot);
        }
        AgentPayout payout = new AgentPayout();
        payout.setId(IdWorker.getId());
        payout.setPayoutNumber("AP-" + payout.getId());
        payout.setPayoutMonth(payoutMonth);
        payout.setAgentId(agentId);
        payout.setAgentName(frozenName == null ? "" : frozenName);
        payout.setOriginalPayoutId(null);
        payout.setSupplementReason(null);
        payout.setAmount(commission);
        payout.setStatus(PersonnelEnum.Status.DRAFT.getCode());
        payout.setVersion(0);
        payout.setIsDeleted(false);
        int inserted = agentPayoutMapper.insert(payout);
        Assert.isTrue(inserted != 1, "finance.payout.save-failed", "保存佣金发放单失败，请重试");
        BigDecimal itemSum = BigDecimal.ZERO;
        for (AgentPayoutItem item : newItems) {
            item.setPayoutId(payout.getId());
            int itemInserted = agentPayoutItemMapper.insert(item);
            Assert.isTrue(itemInserted != 1, "finance.payout.save-failed", "保存佣金明细失败，请重试");
            itemSum = itemSum.add(item.getAmount());
        }
        Assert.isTrue(itemSum.compareTo(payout.getAmount()) != 0, "finance.payout.amount-mismatch",
                "佣金单主从金额合计不一致");
        PersonnelPayoutSource source = payoutSupport.load(PersonnelEnum.PayoutType.COMMISSION.getCode(),
                payout.getId());
        PersonnelPayoutSnapshot after = payoutSupport.snapshot(source, itemSnapshots);
        after.setPaymentState(commission.signum() == 0
                ? PersonnelEnum.PaymentState.NO_PAYMENT.getCode() : PersonnelEnum.PaymentState.PENDING.getCode());
        changeService.append(PersonnelEnum.PayoutType.COMMISSION.getCode(), payoutMonth, agentId,
                payout.getId(), payout.getVersion(), PersonnelEnum.Action.GENERATE.getCode(),
                null, after, requestId, requestHash);
        return agentPayoutMapper.selectById(payout.getId());
    }

    private boolean firstItemExists(Long completionId) {
        LambdaQueryWrapper<AgentPayoutItem> query = Wrappers.lambdaQuery();
        query.eq(AgentPayoutItem::getCompletionId, completionId);
        query.isNull(AgentPayoutItem::getOriginalItemId);
        return agentPayoutItemMapper.exists(query);
    }

    private BusinessException replayFailure(PersonnelPayoutChange change) {
        PersonnelPayoutSnapshot snapshot = change.getAfterData();
        String code = snapshot != null && snapshot.getFailureCode() != null
                ? snapshot.getFailureCode() : "finance.payout.generate-failed";
        String message = snapshot != null && snapshot.getFailureMessage() != null
                ? snapshot.getFailureMessage() : change.getFailureReason();
        return new BusinessException(code, message);
    }

    private BigDecimal two(BigDecimal value) {
        return value == null ? null : value.setScale(2, RoundingMode.HALF_UP);
    }
}
