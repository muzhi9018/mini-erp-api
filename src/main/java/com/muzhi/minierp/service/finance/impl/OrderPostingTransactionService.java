package com.muzhi.minierp.service.finance.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.muzhi.minierp.entity.finance.FundTransaction;
import com.muzhi.minierp.entity.finance.SalesOrderCompletion;
import com.muzhi.minierp.entity.sales.SalesOrder;
import com.muzhi.minierp.enums.FinanceEnum;
import com.muzhi.minierp.enums.OrderEnum;
import com.muzhi.minierp.exception.BusinessException;
import com.muzhi.minierp.exception.OrderPostingException;
import com.muzhi.minierp.mapper.finance.FundTransactionMapper;
import com.muzhi.minierp.mapper.finance.SalesOrderCompletionMapper;
import com.muzhi.minierp.mapper.sales.SalesOrderMapper;
import com.muzhi.minierp.model.finance.OrderCostSummary;
import com.muzhi.minierp.model.finance.OrderPostingExecution;
import com.muzhi.minierp.model.finance.OrderProfitResult;
import com.muzhi.minierp.model.finance.OrderSettlementPosting;
import com.muzhi.minierp.service.finance.FundTimePrecision;
import com.muzhi.minierp.service.finance.ICompanyAccountService;
import com.muzhi.minierp.service.finance.IFundPostingService;
import com.muzhi.minierp.service.finance.ISalesOrderCostService;
import com.muzhi.minierp.service.finance.OrderProfitCalculator;
import com.muzhi.minierp.service.purchase.PurchaseCompletionGate;
import com.muzhi.minierp.service.sales.ISalesOrderService;
import com.muzhi.minierp.util.Assert;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Objects;

/**
 * <p>
 * 订单独立入账事务内核：按来源锁、订单、关联采购、完结记录、公司账户顺序加锁，
 * 同一事务生成收入流水、余额变化及冻结计提，异常整体回滚。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Service
@RequiredArgsConstructor
public class OrderPostingTransactionService {

    private final SalesOrderCompletionMapper salesOrderCompletionMapper;

    private final SalesOrderMapper salesOrderMapper;

    private final FundTransactionMapper fundTransactionMapper;

    private final ISalesOrderService salesOrderService;

    private final PurchaseCompletionGate purchaseCompletionGate;

    private final IFundPostingService fundPostingService;

    private final ISalesOrderCostService salesOrderCostService;

    private final ICompanyAccountService companyAccountService;

    /**
     * 执行一次手动或自动入账；已成功时直接返回原完结记录，不重复写账或计提。
     */
    @Transactional(rollbackFor = Exception.class)
    public OrderPostingExecution execute(Long completionId, Integer expectedVersion,
            boolean manual, Long userId, String roleCode) {
        SalesOrderCompletion snapshot = salesOrderCompletionMapper.selectById(completionId);
        Assert.isTrue(snapshot == null, "order.posting.completion-not-found",
                "订单完结记录不存在或已删除");
        fundTransactionMapper.lockSource(FinanceEnum.TransactionType.ORDER_SETTLEMENT.getCode(), completionId);
        SalesOrder order;
        if (manual) {
            order = salesOrderService.lockOrder(snapshot.getOrderId());
        } else {
            order = salesOrderMapper.selectForUpdate(snapshot.getOrderId());
            Assert.isTrue(order == null, "order.posting.order-not-found", "订单不存在或已删除");
        }
        SalesOrderCompletion current = salesOrderCompletionMapper.selectById(completionId);
        Assert.isTrue(current == null, "order.posting.completion-not-found",
                "订单完结记录不存在或已删除");
        if (current.getFundTransactionId() != null) {
            return new OrderPostingExecution(current, true);
        }
        this.validatePending(current, order, expectedVersion, manual);
        try {
            purchaseCompletionGate.verifyCompletable(order);
        } catch (BusinessException e) {
            throw new OrderPostingException(e.getI18nCode(), e.getMessage(), null,
                    false, true, completionId, current.getVersion());
        }
        SalesOrderCompletion completion = salesOrderCompletionMapper.selectForUpdate(completionId);
        Assert.isTrue(completion == null, "order.posting.completion-not-found",
                "订单完结记录不存在或已删除");
        if (completion.getFundTransactionId() != null) {
            return new OrderPostingExecution(completion, true);
        }
        this.validatePending(completion, order, expectedVersion, manual);
        Long accountId = completion.getAccountId();
        String currentVersion = salesOrderMapper.selectFinanceVersion(order.getId(), accountId);
        boolean sourceChanged = completion.getPreviewVersion() == null
                || !completion.getPreviewVersion().equals(currentVersion);
        if (sourceChanged) {
            throw new OrderPostingException("order.posting.source-changed",
                    "完结来源数据已变化，请修订并重新核对后入账", false, true,
                    completionId, completion.getVersion());
        }
        OrderCostSummary costs = salesOrderCostService.summarizeCosts(order.getId());
        OrderProfitResult profit;
        try {
            boolean hasAgent = order.getAgentId() != null;
            profit = OrderProfitCalculator.calculate(completion.getSettlementAmount(),
                    costs.getPurchaseCostAmount(), costs.getOtherCostAmount(),
                    order.getSalespersonCommissionRate(), order.getAgentCommissionShareRate(),
                    order.getAgentProfitShareRate(), hasAgent);
        } catch (BusinessException e) {
            throw new OrderPostingException(e.getI18nCode(), e.getMessage(), e,
                    true, true, completionId, completion.getVersion());
        }
        try {
            Assert.isNull(accountId, "order.completion.account-required", "请选择公司入账账户");
            OffsetDateTime settledAt = completion.getSettledAt();
            Assert.isNull(settledAt, "order.completion.settled-at-required", "请填写实际结算时间");
            OffsetDateTime normalizedSettledAt = FundTimePrecision.toDatabasePrecision(settledAt);
            boolean future = normalizedSettledAt.isAfter(OffsetDateTime.now());
            Assert.isTrue(future, "order.completion.settled-at-future",
                    "实际结算时间不能晚于当前时间");
            companyAccountService.requireUsableInflowAccount(accountId,
                    completion.getAccountVersion(), normalizedSettledAt, true);
        } catch (BusinessException e) {
            throw new OrderPostingException(e.getI18nCode(), e.getMessage(), e,
                    true, true, completionId, completion.getVersion());
        }
        OrderSettlementPosting posting = new OrderSettlementPosting();
        posting.setCompletionId(completion.getId());
        posting.setAccountId(accountId);
        posting.setOccurredAt(FundTimePrecision.toDatabasePrecision(completion.getSettledAt()));
        posting.setReason(completion.getSettlementRemark());
        posting.setAttachmentIds(List.of());
        FundTransaction transaction;
        try {
            transaction = fundPostingService.postOrderSettlement(posting);
        } catch (BusinessException e) {
            throw new OrderPostingException(e.getI18nCode(), e.getMessage(), e,
                    true, true, completionId, completion.getVersion());
        }
        this.verifyTransaction(transaction, completion, order, completionId);
        Integer newVersion = completion.getVersion() + 1;
        LambdaUpdateWrapper<SalesOrderCompletion> update = Wrappers.lambdaUpdate();
        update.eq(SalesOrderCompletion::getId, completion.getId());
        update.eq(SalesOrderCompletion::getVersion, completion.getVersion());
        update.isNotNull(SalesOrderCompletion::getAutoPostAt);
        update.isNull(SalesOrderCompletion::getFundTransactionId);
        update.set(SalesOrderCompletion::getPurchaseCostAmount, costs.getPurchaseCostAmount());
        update.set(SalesOrderCompletion::getOtherCostAmount, costs.getOtherCostAmount());
        update.set(SalesOrderCompletion::getTotalCostAmount, costs.getTotalCostAmount());
        update.set(SalesOrderCompletion::getProfitAmount, profit.getProfitAmount());
        update.set(SalesOrderCompletion::getGrossCommission, profit.getGrossCommission());
        update.set(SalesOrderCompletion::getAgentCommissionShare, profit.getAgentCommissionShare());
        update.set(SalesOrderCompletion::getAgentProfitShare, profit.getAgentProfitShare());
        update.set(SalesOrderCompletion::getSalespersonAmount, profit.getSalespersonAmount());
        update.set(SalesOrderCompletion::getAgentAmount, profit.getAgentAmount());
        update.set(SalesOrderCompletion::getFinalProfitAmount, profit.getFinalProfitAmount());
        update.set(SalesOrderCompletion::getFundTransactionId, transaction.getId());
        update.set(SalesOrderCompletion::getVersion, newVersion);
        SalesOrderCompletion audit = new SalesOrderCompletion();
        int updated = salesOrderCompletionMapper.update(audit, update);
        Assert.isTrue(updated != 1, "order.posting.version-conflict",
                "完结记录已更新，请重新读取后重试");
        SalesOrderCompletion posted = salesOrderCompletionMapper.selectById(completion.getId());
        return new OrderPostingExecution(posted, false);
    }

    private void validatePending(SalesOrderCompletion completion, SalesOrder order,
            Integer expectedVersion, boolean manual) {
        boolean legacy = completion.getAutoPostAt() == null;
        if (legacy) {
            throw new OrderPostingException("order.posting.legacy-not-postable",
                    "历史完结记录不参与独立入账", false, false,
                    completion.getId(), completion.getVersion());
        }
        boolean completed = OrderEnum.Status.COMPLETED.getCode().equals(order.getStatus());
        if (!completed) {
            throw new OrderPostingException("order.posting.order-not-completed",
                    "订单未处于已完结状态，不能入账", false, false,
                    completion.getId(), completion.getVersion());
        }
        if (manual) {
            boolean versionConflict = !Objects.equals(completion.getVersion(), expectedVersion);
            if (versionConflict) {
                throw new OrderPostingException("order.posting.version-conflict",
                        "完结记录已更新，请重新读取后重试", false, false,
                        completion.getId(), completion.getVersion());
            }
        }
    }

    private void verifyTransaction(FundTransaction transaction, SalesOrderCompletion completion,
            SalesOrder order, Long completionId) {
        boolean invalid = transaction == null
                || !FinanceEnum.TransactionType.ORDER_SETTLEMENT.getCode().equals(transaction.getTransactionType())
                || !FinanceEnum.TransactionStatus.POSTED.getCode().equals(transaction.getStatus())
                || !Objects.equals(transaction.getSourceId(), completionId)
                || transaction.getSourceDetailId() != null
                || !Objects.equals(transaction.getOrderId(), order.getId())
                || !Objects.equals(transaction.getAccountId(), completion.getAccountId());
        if (invalid) {
            throw new OrderPostingException("order.posting.transaction-mismatch",
                    "收入流水与完结记录不一致，入账已回滚", true, true,
                    completionId, completion.getVersion());
        }
        BigDecimal amount = transaction.getAmount();
        boolean amountMismatch = amount == null
                || amount.compareTo(completion.getSettlementAmount()) != 0;
        boolean timeMismatch = !FundTimePrecision.sameInstant(transaction.getOccurredAt(),
                completion.getSettledAt());
        if (amountMismatch || timeMismatch) {
            throw new OrderPostingException("order.posting.transaction-mismatch",
                    "收入流水金额或发生时间与完结记录不一致，入账已回滚", true, true,
                    completionId, completion.getVersion());
        }
    }
}
