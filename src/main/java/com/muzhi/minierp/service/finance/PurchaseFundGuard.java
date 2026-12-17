package com.muzhi.minierp.service.finance;

import com.muzhi.minierp.entity.finance.FundTransaction;
import com.muzhi.minierp.entity.finance.PaymentOrder;
import com.muzhi.minierp.entity.purchase.PurchaseOrderRevision;
import com.muzhi.minierp.enums.FinanceEnum;
import com.muzhi.minierp.enums.PurchaseEnum;
import com.muzhi.minierp.mapper.finance.FundTransactionMapper;
import com.muzhi.minierp.mapper.finance.PaymentOrderMapper;
import com.muzhi.minierp.model.finance.PaymentNetStats;
import com.muzhi.minierp.model.purchase.PurchaseChangeSnapshot;
import com.muzhi.minierp.model.purchase.PurchaseLockContext;
import com.muzhi.minierp.service.purchase.IPurchaseChangeService;
import com.muzhi.minierp.service.purchase.PurchaseSupport;
import com.muzhi.minierp.util.Assert;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * F1 退款与记账更正联动采购来源的锁内守护器：在锁账户之前先按全局顺序锁采购来源、
 * 复核阶段与应付额度上限，并在入账成功后同步付款单版本及留痕。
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

    /**
     * 针对采购付款来源的退款前锁定采购链路并校验无待审批变更。
     */
    public LockedPayment beforeRefund(Long originalTransactionId) {
        return this.lockAndCheck(originalTransactionId, null, false);
    }

    /**
     * 针对采购付款来源的冲正前锁定采购链路并校验无待审批变更及无待核对交易。
     */
    public LockedPayment beforeReverse(Long originalTransactionId) {
        return this.lockAndCheck(originalTransactionId, null, true);
    }

    /**
     * 针对采购付款来源的更正重记前锁定采购链路并校验无待核对交易且不突破阶段与应付额度。
     */
    public LockedPayment beforeCorrect(Long originalTransactionId, BigDecimal correctedAmount) {
        return this.lockAndCheck(originalTransactionId, correctedAmount, true);
    }

    /**
     * 在资金退款、冲正或更正落库后递增采购付款单版本并追加联动留痕。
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

        PurchaseChangeSnapshot before = support.snapshotPayment(locked.payment(), locked.beforeNetPaid());
        PaymentOrder patch = new PaymentOrder();
        patch.setId(payment.getId());
        patch.setVersion(payment.getVersion());
        patch.setStatus(payment.getStatus());
        int updated = paymentOrderMapper.updateById(patch);
        Assert.isTrue(updated != 1, "purchase.payment.version-conflict", "采购付款单已更新，请重新读取后确认");

        PaymentOrder refreshed = paymentOrderMapper.selectById(payment.getId());
        PurchaseChangeSnapshot after = support.snapshotPayment(refreshed, afterPaid);
        after.setActionAmount(actionAmount);
        after.setFundTransactionId(fundTransactionId);
        after.setReason(reason);
        changeService.append(locked.purchaseOrderId(), locked.orderId(), PurchaseEnum.ChangeTarget.PAYMENT,
                refreshed.getId(), refreshed.getVersion(), action, before, after, null, null);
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
        if (paymentSnapshot == null || paymentSnapshot.getPurchaseOrderId() == null) {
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
                lockedOrder, beforePaid);
    }

    /**
     * 锁内持有的采购付款上下文快照。
     */
    public record LockedPayment(Long purchaseOrderId, Long orderId, PaymentOrder payment,
            BigDecimal beforeNetPaid) {
    }
}
