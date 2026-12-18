package com.muzhi.minierp.model.sales;

import com.muzhi.minierp.entity.finance.PaymentOrder;
import com.muzhi.minierp.entity.sales.SalesOrder;
import com.muzhi.minierp.entity.sales.SalesOrderProblem;
import com.muzhi.minierp.entity.sales.SalesOrderProblemRevision;
import com.muzhi.minierp.enums.PurchaseEnum;
import com.muzhi.minierp.model.finance.PaymentNetStats;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 写事务内按统一锁顺序持有的问题订单上下文：
 * sales_order -> sales_order_problem -> sales_order_problem_revision -> payment_order(ID 升序)。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-18
 */
@Getter
@Setter
public class ProblemOrderLockContext {

    private SalesOrder salesOrder;

    private SalesOrderProblem problem;

    private SalesOrderProblemRevision confirmedRevision;

    private SalesOrderProblemRevision draftRevision;

    private boolean everConfirmed;

    private List<SalesOrderProblemRevision> revisions;

    private List<PaymentOrder> payments;

    private Map<Long, PaymentNetStats> netStats;

    /**
     * 读取单张付款单当前有效实付净额。
     */
    public BigDecimal netPaidOf(Long paymentId) {
        if (paymentId == null || this.netStats == null) {
            return BigDecimal.ZERO;
        }
        PaymentNetStats stat = this.netStats.get(paymentId);
        return stat == null || stat.getNetPaidAmount() == null ? BigDecimal.ZERO : stat.getNetPaidAmount();
    }

    /**
     * 判断单张付款单是否存在结果待核对交易。
     */
    public boolean hasUnknown(Long paymentId) {
        if (paymentId == null || this.netStats == null) {
            return false;
        }
        PaymentNetStats stat = this.netStats.get(paymentId);
        return stat != null && stat.getUnknownCount() != null && stat.getUnknownCount() > 0;
    }

    /**
     * 读取单张付款单当前结果待核对金额合计。
     */
    public BigDecimal unknownAmountOf(Long paymentId) {
        if (paymentId == null || this.netStats == null) {
            return BigDecimal.ZERO;
        }
        PaymentNetStats stat = this.netStats.get(paymentId);
        return stat == null || stat.getUnknownAmount() == null ? BigDecimal.ZERO : stat.getUnknownAmount();
    }

    /**
     * 读取单张付款单历史已入账笔数。
     */
    public long postedCountOf(Long paymentId) {
        if (paymentId == null || this.netStats == null) {
            return 0L;
        }
        PaymentNetStats stat = this.netStats.get(paymentId);
        return stat == null || stat.getPostedCount() == null ? 0L : stat.getPostedCount();
    }

    /**
     * 计算本问题单全部赔付付款单的结果待核对金额合计。
     */
    public BigDecimal totalUnknownAmount() {
        BigDecimal total = BigDecimal.ZERO;
        if (this.payments == null) {
            return total;
        }
        for (PaymentOrder payment : this.payments) {
            total = total.add(this.unknownAmountOf(payment.getId()));
        }
        return total;
    }

    /**
     * 计算本问题单付款单链路的已占用赔付额度（兼顾已安排、已实付净额及待核对交易）。
     */
    public BigDecimal totalPaymentOccupied() {
        BigDecimal total = BigDecimal.ZERO;
        if (this.payments == null) {
            return total;
        }
        for (PaymentOrder payment : this.payments) {
            BigDecimal paidPlusUnknown = this.netPaidOf(payment.getId()).add(this.unknownAmountOf(payment.getId()));
            if (PurchaseEnum.PaymentStatus.ACTIVE.getCode().equals(payment.getStatus())) {
                BigDecimal scheduled = payment.getAmount() == null ? BigDecimal.ZERO : payment.getAmount();
                total = total.add(scheduled.compareTo(paidPlusUnknown) >= 0 ? scheduled : paidPlusUnknown);
            } else if (paidPlusUnknown.signum() > 0) {
                total = total.add(paidPlusUnknown);
            }
        }
        return total;
    }

    /**
     * 计算本问题单全部赔付付款单的累计有效实付净额。
     */
    public BigDecimal totalNetPaid() {
        BigDecimal total = BigDecimal.ZERO;
        if (this.payments == null) {
            return total;
        }
        for (PaymentOrder payment : this.payments) {
            total = total.add(this.netPaidOf(payment.getId()));
        }
        return total;
    }

    /**
     * 判断本问题单是否曾发生过任意有效已入账实付事实（含后续被冲正/退款的原始实付）。
     */
    public boolean hasEverPostedPayment() {
        if (this.payments == null || this.netStats == null) {
            return false;
        }
        for (PaymentOrder payment : this.payments) {
            PaymentNetStats stat = this.netStats.get(payment.getId());
            if (stat != null && ((stat.getPostedCount() != null && stat.getPostedCount() > 0)
                    || (stat.getNetPaidAmount() != null && stat.getNetPaidAmount().signum() > 0))) {
                return true;
            }
        }
        return false;
    }

    /**
     * 判断本问题单是否存在任意结果待核对赔付交易。
     */
    public boolean hasAnyUnknownPayment() {
        if (this.payments == null) {
            return false;
        }
        for (PaymentOrder payment : this.payments) {
            if (this.hasUnknown(payment.getId())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 计算本问题单当前有效付款单已安排未执行占用金额。
     */
    public BigDecimal totalUnexecutedScheduled() {
        BigDecimal total = BigDecimal.ZERO;
        if (this.payments == null) {
            return total;
        }
        for (PaymentOrder payment : this.payments) {
            if (!PurchaseEnum.PaymentStatus.ACTIVE.getCode().equals(payment.getStatus())) {
                continue;
            }
            BigDecimal remaining = payment.getAmount().subtract(this.netPaidOf(payment.getId()));
            if (remaining.signum() > 0) {
                total = total.add(remaining);
            }
        }
        return total;
    }

    /**
     * 计算本问题单当前有效付款单安排总额。
     */
    public BigDecimal totalActiveScheduled() {
        BigDecimal total = BigDecimal.ZERO;
        if (this.payments == null) {
            return total;
        }
        for (PaymentOrder payment : this.payments) {
            if (PurchaseEnum.PaymentStatus.ACTIVE.getCode().equals(payment.getStatus())) {
                total = total.add(payment.getAmount());
            }
        }
        return total;
    }

    /**
     * 计算本问题单当前尚可新安排的赔付额度。
     */
    public BigDecimal schedulableAmount() {
        if (this.confirmedRevision == null || this.confirmedRevision.getCompensationAmount() == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal available = this.confirmedRevision.getCompensationAmount()
                .subtract(this.totalNetPaid())
                .subtract(this.totalUnexecutedScheduled());
        return available.signum() < 0 ? BigDecimal.ZERO : available;
    }

    /**
     * 计算本问题单当前剩余待付金额。
     */
    public BigDecimal remainingCompensationAmount() {
        if (this.confirmedRevision == null || this.confirmedRevision.getCompensationAmount() == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal remaining = this.confirmedRevision.getCompensationAmount().subtract(this.totalNetPaid());
        return remaining.signum() < 0 ? BigDecimal.ZERO : remaining;
    }
}
