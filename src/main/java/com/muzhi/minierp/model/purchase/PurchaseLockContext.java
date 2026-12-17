package com.muzhi.minierp.model.purchase;

import com.muzhi.minierp.entity.finance.PaymentOrder;
import com.muzhi.minierp.entity.finance.ReimbursementOrder;
import com.muzhi.minierp.entity.purchase.PurchaseOrder;
import com.muzhi.minierp.entity.purchase.PurchaseOrderRevision;
import com.muzhi.minierp.entity.sales.SalesOrder;
import com.muzhi.minierp.model.finance.PaymentNetStats;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 事务内按统一锁顺序（sales_order -> purchase_order -> reimbursement_order -> payment_order）
 * 持有的采购至付款全链路锁上下文。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
public class PurchaseLockContext {

    private SalesOrder salesOrder;

    private PurchaseOrder purchaseOrder;

    private PurchaseOrderRevision approvedRevision;

    private PurchaseOrderRevision openRevision;

    private ReimbursementOrder reimbursement;

    private List<PaymentOrder> payments;

    private Map<Long, PaymentNetStats> netStats;

    /**
     * 当前采购是否存在待审批变更（已有批准版且存在 PENDING 版本）。
     */
    public boolean hasPendingChange() {
        return this.approvedRevision != null
                && this.openRevision != null
                && "PENDING".equals(this.openRevision.getStatus());
    }

    /**
     * 当前采购任一付款单是否存在银行结果待核对交易。
     */
    public boolean hasUnknownPayment() {
        if (this.payments == null || this.netStats == null) {
            return false;
        }
        for (PaymentOrder payment : this.payments) {
            PaymentNetStats stat = this.netStats.get(payment.getId());
            if (stat != null && stat.getUnknownCount() != null && stat.getUnknownCount() > 0) {
                return true;
            }
        }
        return false;
    }

    /**
     * 计算某张付款单当前实付净额。
     */
    public BigDecimal netPaidOf(Long paymentId) {
        if (this.netStats == null) {
            return BigDecimal.ZERO;
        }
        PaymentNetStats stat = this.netStats.get(paymentId);
        return stat == null || stat.getNetPaidAmount() == null ? BigDecimal.ZERO : stat.getNetPaidAmount();
    }

    /**
     * 某张付款单是否历史上产生过已入账资金流水。
     */
    public boolean hasEverPosted(Long paymentId) {
        if (this.netStats == null) {
            return false;
        }
        PaymentNetStats stat = this.netStats.get(paymentId);
        return stat != null && stat.getPostedCount() != null && stat.getPostedCount() > 0;
    }

    /**
     * 某张付款单是否存在结果待核对交易。
     */
    public boolean hasUnknown(Long paymentId) {
        if (this.netStats == null) {
            return false;
        }
        PaymentNetStats stat = this.netStats.get(paymentId);
        return stat != null && stat.getUnknownCount() != null && stat.getUnknownCount() > 0;
    }
}
