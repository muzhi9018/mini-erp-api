package com.muzhi.minierp.service.purchase;

import com.muzhi.minierp.entity.sales.SalesOrder;
import com.muzhi.minierp.exception.BusinessException;
import com.muzhi.minierp.mapper.purchase.PurchaseOrderMapper;
import com.muzhi.minierp.vo.purchase.OrderPurchaseBlockerVO;
import com.muzhi.minierp.vo.purchase.OrderPurchaseSummaryVO;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

/**
 * <p>
 * 订单完结前（预览及正式提交）对有效关联采购的锁内闭环校验，
 * 无关联采购、独立采购及按规则取消的无业务采购不阻断完结。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Component
@RequiredArgsConstructor
public class PurchaseCompletionGate {

    private final PurchaseOrderMapper purchaseOrderMapper;

    private final PurchaseSupport support;

    /**
     * 在销售订单已加行锁的前提下，按 ID 升序锁定全部关联采购并核实闭环条件。
     */
    public void verifyCompletable(SalesOrder order) {
        purchaseOrderMapper.selectByOrderIdForUpdate(order.getId());
        OrderPurchaseSummaryVO summary = this.summary(order);
        if (Boolean.TRUE.equals(summary.getCompletable())) {
            return;
        }
        OrderPurchaseBlockerVO first = summary.getBlockers().get(0);
        String number = StringUtils.isNotBlank(first.getPurchaseNumber())
                ? first.getPurchaseNumber()
                : String.valueOf(first.getPurchaseOrderId());
        throw new BusinessException("purchase.order.completion-blocked",
                "关联采购 {0} 尚未闭环，无法完结订单：{1}", null, number, first.getMessage());
    }

    /**
     * 读取当前订单关联采购汇总及阻断项，不改变采购数据。
     */
    public OrderPurchaseSummaryVO summary(SalesOrder order) {
        return support.evaluateOrderPurchases(order);
    }
}
