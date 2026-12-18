package com.muzhi.minierp.service.finance;

import com.muzhi.minierp.entity.finance.FundTransaction;
import com.muzhi.minierp.entity.finance.PaymentOrder;
import com.muzhi.minierp.entity.purchase.PurchaseOrderRevision;
import com.muzhi.minierp.entity.sales.SalesOrder;
import com.muzhi.minierp.entity.sales.SalesOrderProblem;
import com.muzhi.minierp.entity.sales.SalesOrderProblemLossItem;
import com.muzhi.minierp.entity.sales.SalesOrderProblemRevision;
import com.muzhi.minierp.enums.FinanceEnum;
import com.muzhi.minierp.enums.PaymentEnum;
import com.muzhi.minierp.enums.ProblemEnum;
import com.muzhi.minierp.enums.PurchaseEnum;
import com.muzhi.minierp.mapper.finance.FundTransactionMapper;
import com.muzhi.minierp.mapper.finance.PaymentOrderMapper;
import com.muzhi.minierp.mapper.sales.SalesOrderMapper;
import com.muzhi.minierp.mapper.sales.SalesOrderProblemMapper;
import com.muzhi.minierp.mapper.sales.SalesOrderProblemRevisionMapper;
import com.muzhi.minierp.model.finance.PaymentNetStats;
import com.muzhi.minierp.model.purchase.PurchaseChangeSnapshot;
import com.muzhi.minierp.model.purchase.PurchaseLockContext;
import com.muzhi.minierp.model.sales.ProblemChangeSnapshot;
import com.muzhi.minierp.service.purchase.IPurchaseChangeService;
import com.muzhi.minierp.service.purchase.PurchaseSupport;
import com.muzhi.minierp.service.sales.ISalesOrderProblemChangeService;
import com.muzhi.minierp.service.sales.ISalesOrderProblemLossItemService;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.sales.SalesOrderProblemLossItemVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * F1 退款与记账更正联动采购付款及问题订单赔付来源的锁内守护器：在锁账户之前先按全局顺序锁来源链路、
 * 复核额度上限与待核对状态，并在入账成功后同步付款单、来源版本及留痕。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Component
@RequiredArgsConstructor
public class PurchaseFundGuard {

    private final FundTransactionMapper fundTransactionMapper;

    private final FundTransactionEligibility eligibility;

    private final PaymentOrderMapper paymentOrderMapper;

    private final IPurchaseChangeService changeService;

    private final PurchaseSupport support;

    private final SalesOrderMapper salesOrderMapper;

    private final SalesOrderProblemMapper salesOrderProblemMapper;

    private final SalesOrderProblemRevisionMapper salesOrderProblemRevisionMapper;

    private final ISalesOrderProblemLossItemService problemLossItemService;

    private final ISalesOrderProblemChangeService problemChangeService;

    /**
     * 针对采购付款或问题订单赔付来源的退款前锁定来源链路并校验无待审批或待确认变更。
     */
    public LockedPayment beforeRefund(Long originalTransactionId) {
        return this.lockAndCheck(originalTransactionId, null, false);
    }

    /**
     * 针对采购付款或问题订单赔付来源的冲正前锁定来源链路并校验无待审批/待确认变更及无待核对交易。
     */
    public LockedPayment beforeReverse(Long originalTransactionId) {
        return this.lockAndCheck(originalTransactionId, null, true);
    }

    /**
     * 针对采购付款或问题订单赔付来源的更正重记前锁定来源链路并校验无待核对交易且不突破剩余额度。
     */
    public LockedPayment beforeCorrect(Long originalTransactionId, BigDecimal correctedAmount) {
        return this.lockAndCheck(originalTransactionId, correctedAmount, true);
    }

    /**
     * 在资金退款、冲正或更正落库后递增付款单及来源版本并追加联动留痕。
     */
    public void afterAdjustment(LockedPayment locked, PurchaseEnum.ChangeAction action,
            Long fundTransactionId, BigDecimal actionAmount, String reason) {
        if (locked == null) {
            return;
        }
        PaymentOrder payment = paymentOrderMapper.selectById(locked.payment().getId());
        if (payment == null) {
            return;
        }
        Map<Long, PaymentNetStats> stats = support.loadNetStats(List.of(payment.getId()));
        PaymentNetStats stat = stats.get(payment.getId());
        BigDecimal afterPaid = stat == null || stat.getNetPaidAmount() == null
                ? BigDecimal.ZERO : stat.getNetPaidAmount();

        PaymentOrder patch = new PaymentOrder();
        patch.setId(payment.getId());
        patch.setVersion(payment.getVersion());
        patch.setStatus(payment.getStatus());
        int updated = paymentOrderMapper.updateById(patch);
        Assert.isTrue(updated != 1, "purchase.payment.version-conflict", "付款单已更新，请重新读取后确认");

        PaymentOrder refreshed = paymentOrderMapper.selectById(payment.getId());
        if (locked.problemId() != null) {
            this.afterCompensationAdjustment(locked, refreshed, afterPaid, action, fundTransactionId,
                    actionAmount, reason);
            return;
        }

        PurchaseChangeSnapshot before = support.snapshotPayment(locked.payment(), locked.beforeNetPaid());
        PurchaseChangeSnapshot after = support.snapshotPayment(refreshed, afterPaid);
        after.setActionAmount(actionAmount);
        after.setFundTransactionId(fundTransactionId);
        after.setReason(reason);
        changeService.append(locked.purchaseOrderId(), locked.orderId(), PurchaseEnum.ChangeTarget.PAYMENT,
                refreshed.getId(), refreshed.getVersion(), action, before, after, null, null);
    }

    private void afterCompensationAdjustment(LockedPayment locked, PaymentOrder refreshedPayment,
            BigDecimal afterPaymentPaid, PurchaseEnum.ChangeAction purchaseAction,
            Long fundTransactionId, BigDecimal actionAmount, String reason) {
        SalesOrderProblem problem = salesOrderProblemMapper.selectById(locked.problemId());
        if (problem == null) {
            return;
        }
        List<PaymentOrder> allPayments = paymentOrderMapper.selectBySourceForUpdate(
                PaymentEnum.SourceType.COMPENSATION.getCode(), problem.getId());
        Map<Long, PaymentNetStats> allStats = support.loadNetStats(
                allPayments.stream().map(PaymentOrder::getId).toList());
        BigDecimal afterProblemPaid = BigDecimal.ZERO;
        for (PaymentOrder p : allPayments) {
            PaymentNetStats s = allStats.get(p.getId());
            if (s != null && s.getNetPaidAmount() != null) {
                afterProblemPaid = afterProblemPaid.add(s.getNetPaidAmount());
            }
        }
        SalesOrderProblemRevision confirmed = locked.revisionId() == null
                ? null : salesOrderProblemRevisionMapper.selectById(locked.revisionId());
        BigDecimal confirmedComp = confirmed == null || confirmed.getCompensationAmount() == null
                ? BigDecimal.ZERO : confirmed.getCompensationAmount();
        boolean wasClosed = ProblemEnum.Status.CLOSED.getCode().equals(problem.getStatus());
        boolean needReopen = wasClosed && confirmedComp.signum() > 0
                && afterProblemPaid.compareTo(confirmedComp) < 0;
        String targetStatus = needReopen ? ProblemEnum.Status.PROCESSING.getCode() : problem.getStatus();

        SalesOrderProblem problemPatch = new SalesOrderProblem();
        problemPatch.setId(problem.getId());
        problemPatch.setVersion(problem.getVersion());
        problemPatch.setStatus(targetStatus);
        int problemUpdated = salesOrderProblemMapper.updateById(problemPatch);
        Assert.isTrue(problemUpdated != 1, "order.problem.version-conflict", "问题单已更新，请刷新后确认");
        SalesOrderProblem refreshedProblem = salesOrderProblemMapper.selectById(problem.getId());

        ProblemChangeSnapshot before = new ProblemChangeSnapshot();
        before.setProblemId(problem.getId());
        before.setProblemNumber(problem.getProblemNumber());
        before.setOrderId(problem.getOrderId());
        before.setVersion(problem.getVersion());
        before.setStatus(problem.getStatus());
        before.setRevisionId(locked.revisionId());
        before.setPaymentOrderId(locked.payment().getId());
        before.setPaymentNumber(locked.payment().getPaymentNumber());
        before.setPaymentVersion(locked.payment().getVersion());
        before.setPaymentAmount(locked.payment().getAmount().setScale(2, RoundingMode.HALF_UP));
        before.setPaymentNetPaid(locked.beforeNetPaid().setScale(2, RoundingMode.HALF_UP));
        before.setProblemNetPaid(locked.beforeProblemNetPaid().setScale(2, RoundingMode.HALF_UP));

        ProblemChangeSnapshot after = new ProblemChangeSnapshot();
        after.setProblemId(refreshedProblem.getId());
        after.setProblemNumber(refreshedProblem.getProblemNumber());
        after.setOrderId(refreshedProblem.getOrderId());
        after.setVersion(refreshedProblem.getVersion());
        after.setStatus(refreshedProblem.getStatus());
        after.setRevisionId(locked.revisionId());
        after.setPaymentOrderId(refreshedPayment.getId());
        after.setPaymentNumber(refreshedPayment.getPaymentNumber());
        after.setPaymentVersion(refreshedPayment.getVersion());
        after.setPaymentAmount(refreshedPayment.getAmount().setScale(2, RoundingMode.HALF_UP));
        after.setPaymentNetPaid(afterPaymentPaid.setScale(2, RoundingMode.HALF_UP));
        after.setProblemNetPaid(afterProblemPaid.setScale(2, RoundingMode.HALF_UP));
        after.setActionAmount(actionAmount == null ? null : actionAmount.setScale(2, RoundingMode.HALF_UP));
        after.setFundTransactionId(fundTransactionId);
        after.setReason(reason);
        if (needReopen) {
            after.setReopenedFromClosed(true);
            after.setReopenReason("赔付资金发生退款、冲正或更正后有效已付净额低于确认赔付总额，问题单自动恢复为处理中");
        }

        ProblemEnum.ChangeAction problemAction = switch (purchaseAction) {
            case FUND_REFUND -> ProblemEnum.ChangeAction.FUND_REFUND;
            case FUND_REVERSE -> ProblemEnum.ChangeAction.FUND_REVERSE;
            default -> ProblemEnum.ChangeAction.FUND_CORRECT;
        };
        problemChangeService.append(refreshedProblem.getId(), refreshedProblem.getVersion(),
                locked.revisionId(), problemAction, before, after, null, null);
    }

    private LockedPayment lockAndCheck(Long originalTransactionId, BigDecimal correctedAmount,
            boolean blockWhenUnknown) {
        if (originalTransactionId == null) {
            return null;
        }
        FundTransaction original = fundTransactionMapper.selectById(originalTransactionId);
        if (original == null) {
            return null;
        }
        FundTransaction root = eligibility.resolveRoot(original);
        if (root == null
                || !FinanceEnum.TransactionType.PAYMENT.getCode().equals(root.getTransactionType())
                || root.getSourceDetailId() == null) {
            return null;
        }
        PaymentOrder paymentSnapshot = paymentOrderMapper.selectById(root.getSourceDetailId());
        if (paymentSnapshot == null) {
            return null;
        }
        if (PaymentEnum.SourceType.COMPENSATION.getCode().equals(paymentSnapshot.getSourceType())) {
            return this.lockAndCheckCompensation(paymentSnapshot, original, correctedAmount, blockWhenUnknown);
        }
        if (paymentSnapshot.getPurchaseOrderId() == null) {
            return null;
        }
        PurchaseLockContext ctx = support.lockPurchaseChain(paymentSnapshot.getPurchaseOrderId());
        Assert.isTrue(ctx.hasPendingChange(), "purchase.change.pending-paused",
                "采购存在待审批变更，下游资金操作已暂停");
        if (blockWhenUnknown) {
            Assert.isTrue(ctx.hasUnknownPayment(), "purchase.payment.unknown-pending",
                    "存在银行结果待核对记录，请先核实原交易结果");
        }
        PaymentOrder lockedOrder = null;
        for (PaymentOrder p : ctx.getPayments()) {
            if (paymentSnapshot.getId().equals(p.getId())) {
                lockedOrder = p;
                break;
            }
        }
        Assert.isNull(lockedOrder, "purchase.payment.not-found", "采购付款单不存在");
        BigDecimal beforePaid = ctx.netPaidOf(lockedOrder.getId());

        if (correctedAmount != null && original.getAmount() != null) {
            BigDecimal delta = correctedAmount.subtract(original.getAmount().abs());
            if (delta.signum() > 0) {
                boolean active = PurchaseEnum.PaymentStatus.ACTIVE.getCode().equals(lockedOrder.getStatus());
                Assert.isTrue(!active, "purchase.payment.not-active", "已作废付款单不能调增实付金额");
                BigDecimal stageRemaining = lockedOrder.getAmount().subtract(beforePaid);
                Assert.isTrue(delta.compareTo(stageRemaining) > 0, "purchase.payment.amount-exceeds-stage",
                        "更正后实付金额超过本阶段剩余可付金额 {0}", stageRemaining.setScale(2, RoundingMode.HALF_UP));

                PurchaseOrderRevision approved = ctx.getApprovedRevision();
                if (approved != null) {
                    BigDecimal payablePaid = BigDecimal.ZERO;
                    for (PaymentOrder p : ctx.getPayments()) {
                        payablePaid = payablePaid.add(ctx.netPaidOf(p.getId()));
                    }
                    BigDecimal payableRemaining = approved.getTotalAmount().subtract(payablePaid);
                    Assert.isTrue(delta.compareTo(payableRemaining) > 0, "purchase.payment.amount-exceeds-payable",
                            "更正后实付金额超过供应商应付未核销金额 {0}",
                            payableRemaining.setScale(2, RoundingMode.HALF_UP));
                }
            }
        }
        return new LockedPayment(ctx.getPurchaseOrder().getId(), ctx.getPurchaseOrder().getOrderId(),
                null, null, lockedOrder, beforePaid, BigDecimal.ZERO);
    }

    private LockedPayment lockAndCheckCompensation(PaymentOrder paymentSnapshot, FundTransaction original,
            BigDecimal correctedAmount, boolean blockWhenUnknown) {
        SalesOrderProblem problemSnapshot = salesOrderProblemMapper.selectById(paymentSnapshot.getSourceId());
        Assert.isNull(problemSnapshot, "order.problem.not-found", "问题订单不存在或已删除");
        SalesOrder order = salesOrderMapper.selectForUpdate(problemSnapshot.getOrderId());
        Assert.isNull(order, "order.not-found", "原销售订单不存在或已删除");
        SalesOrderProblem problem = salesOrderProblemMapper.selectForUpdate(problemSnapshot.getId());
        Assert.isNull(problem, "order.problem.not-found", "问题订单不存在或已删除");
        Assert.isTrue(ProblemEnum.Status.VOIDED.getCode().equals(problem.getStatus()),
                "order.problem.already-voided", "该问题单已作废");
        List<SalesOrderProblemRevision> revisions = salesOrderProblemRevisionMapper
                .selectByProblemForUpdate(problem.getId());
        SalesOrderProblemRevision confirmed = null;
        SalesOrderProblemRevision draft = null;
        for (SalesOrderProblemRevision rev : revisions) {
            if (ProblemEnum.RevisionStatus.CONFIRMED.getCode().equals(rev.getStatus())) {
                confirmed = rev;
            } else if (ProblemEnum.RevisionStatus.DRAFT.getCode().equals(rev.getStatus())) {
                draft = rev;
            }
        }
        Assert.isTrue(draft != null, "order.problem.change-pending",
                "问题单存在待确认财务变更，变更确认前暂停资金调整");
        List<PaymentOrder> payments = paymentOrderMapper.selectBySourceForUpdate(
                PaymentEnum.SourceType.COMPENSATION.getCode(), problem.getId());
        Map<Long, PaymentNetStats> stats = support.loadNetStats(
                payments.stream().map(PaymentOrder::getId).toList());
        boolean hasUnknown = false;
        BigDecimal beforeProblemPaid = BigDecimal.ZERO;
        BigDecimal beforeProblemUnknown = BigDecimal.ZERO;
        PaymentOrder lockedPayment = null;
        for (PaymentOrder p : payments) {
            PaymentNetStats st = stats.get(p.getId());
            if (st != null && st.getUnknownCount() != null && st.getUnknownCount() > 0) {
                hasUnknown = true;
            }
            if (st != null && st.getUnknownAmount() != null) {
                beforeProblemUnknown = beforeProblemUnknown.add(st.getUnknownAmount());
            }
            if (st != null && st.getNetPaidAmount() != null) {
                beforeProblemPaid = beforeProblemPaid.add(st.getNetPaidAmount());
            }
            if (paymentSnapshot.getId().equals(p.getId())) {
                lockedPayment = p;
            }
        }
        Assert.isNull(lockedPayment, "purchase.payment.not-found", "付款单不存在");
        if (blockWhenUnknown) {
            Assert.isTrue(hasUnknown, "purchase.payment.unknown-pending",
                    "存在银行结果待核对记录，请先核实原交易结果");
        }
        PaymentNetStats targetStat = stats.get(lockedPayment.getId());
        BigDecimal beforePaymentPaid = targetStat == null || targetStat.getNetPaidAmount() == null
                ? BigDecimal.ZERO : targetStat.getNetPaidAmount();

        if (correctedAmount != null && original.getAmount() != null) {
            BigDecimal delta = correctedAmount.subtract(original.getAmount().abs());
            if (delta.signum() > 0) {
                boolean active = PurchaseEnum.PaymentStatus.ACTIVE.getCode().equals(lockedPayment.getStatus());
                Assert.isTrue(!active, "purchase.payment.not-active", "已作废付款单不能调增实付金额");
                BigDecimal paymentRemaining = lockedPayment.getAmount().subtract(beforePaymentPaid);
                Assert.isTrue(delta.compareTo(paymentRemaining) > 0, "order.problem.payment-exceeds-order",
                        "更正后实付金额超过本付款单剩余可付金额 {0}", paymentRemaining.setScale(2, RoundingMode.HALF_UP));
                Assert.isNull(confirmed, "order.problem.not-confirmed", "来源问题单尚未完成财务确认");
                BigDecimal problemRemaining = confirmed.getCompensationAmount().subtract(beforeProblemPaid);
                Assert.isTrue(delta.compareTo(problemRemaining) > 0, "order.problem.payment-exceeds-confirmed",
                        "更正后实付金额超过问题单剩余待付赔付金额 {0}", problemRemaining.setScale(2, RoundingMode.HALF_UP));
                List<SalesOrderProblemLossItem> items = problemLossItemService.listByRevision(confirmed.getId());
                List<SalesOrderProblemLossItemVO> itemViews = BeanConvertUtils.mapList(
                        items, SalesOrderProblemLossItemVO.class);
                BigDecimal maxCompensable = problemLossItemService.calculateMaxCompensableAmount(
                        problem.getOrderId(), problem.getId(), itemViews);
                BigDecimal projectedPaid = beforeProblemPaid.add(beforeProblemUnknown).add(delta);
                Assert.isTrue(projectedPaid.compareTo(maxCompensable) > 0,
                        "order.problem.compensation-exceeds-compensable",
                        "确认赔付或占用总额超过同源剩余可赔付额度 {0}，已支付或已占用的同源费用不能重复赔付",
                        maxCompensable.setScale(2, RoundingMode.HALF_UP));
            }
        }
        return new LockedPayment(null, problem.getOrderId(), problem.getId(),
                confirmed == null ? null : confirmed.getId(), lockedPayment, beforePaymentPaid, beforeProblemPaid);
    }

    /**
     * 锁内持有的采购付款或赔付付款上下文快照。
     */
    public record LockedPayment(Long purchaseOrderId, Long orderId, Long problemId, Long revisionId,
            PaymentOrder payment, BigDecimal beforeNetPaid, BigDecimal beforeProblemNetPaid) {
    }
}
