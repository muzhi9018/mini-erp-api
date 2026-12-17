package com.muzhi.minierp.service.finance.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.muzhi.minierp.entity.finance.SalesOrderCompletion;
import com.muzhi.minierp.entity.finance.SalesOrderCost;
import com.muzhi.minierp.entity.finance.SalesOrderPayment;
import com.muzhi.minierp.entity.sales.SalesOrder;
import com.muzhi.minierp.entity.system.SysUser;
import com.muzhi.minierp.enums.CurrencyEnum;
import com.muzhi.minierp.enums.OrderEnum;
import com.muzhi.minierp.exception.BusinessException;
import com.muzhi.minierp.mapper.finance.SalesOrderCompletionMapper;
import com.muzhi.minierp.mapper.finance.SalesOrderCostMapper;
import com.muzhi.minierp.mapper.finance.SalesOrderPaymentMapper;
import com.muzhi.minierp.mapper.sales.SalesOrderMapper;
import com.muzhi.minierp.mapper.system.SysUserMapper;
import com.muzhi.minierp.security.SecurityUtils;
import com.muzhi.minierp.service.finance.ISalesOrderCompletionService;
import com.muzhi.minierp.service.purchase.PurchaseCompletionGate;
import com.muzhi.minierp.service.sales.ISalesOrderService;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.finance.SalesOrderCompletionVO;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;

/**
 * 财务完结预览与提交，结算、成本快照和利润在同一事务落库。
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
@Service
@RequiredArgsConstructor
public class SalesOrderCompletionServiceImpl extends ServiceImpl<SalesOrderCompletionMapper, SalesOrderCompletion> implements ISalesOrderCompletionService {

    private final ISalesOrderService salesOrderService;

    private final SalesOrderPaymentMapper salesOrderPaymentMapper;

    private final SalesOrderCostMapper salesOrderCostMapper;

    private final SalesOrderMapper salesOrderMapper;

    private final SysUserMapper sysUserMapper;

    private final PurchaseCompletionGate purchaseCompletionGate;

    @Override
    public SalesOrderCompletionVO detail(Long orderId) {
        SalesOrder order = salesOrderService.requireReadable(orderId);
        LambdaQueryWrapper<SalesOrderCompletion> query = Wrappers.lambdaQuery();
        query.eq(SalesOrderCompletion::getOrderId, orderId);
        SalesOrderCompletion completion = super.baseMapper.selectOne(query);
        if (completion == null) {
            return null;
        }
        SalesOrderCompletionVO view = BeanConvertUtils.convert(completion, SalesOrderCompletionVO.class);
        view.setReferenceDifferenceAmount(this.difference(order, completion.getSettlementAmount(),
                completion.getReferenceRate()));
        view.setCreatorName(this.userName(completion.getCreateUser()));
        return view;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalesOrderCompletionVO preview(SalesOrderCompletionVO form) {
        SecurityUtils.requireFinanceRole();
        SalesOrder order = salesOrderService.lockOrder(form.getOrderId());
        this.checkCompletable(order);
        return this.evaluate(order, form);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalesOrderCompletionVO complete(SalesOrderCompletionVO form) {
        SecurityUtils.requireFinanceRole();
        SalesOrder order = salesOrderService.lockOrder(form.getOrderId());
        this.checkCompletable(order);
        LambdaQueryWrapper<SalesOrderCompletion> query = Wrappers.lambdaQuery();
        query.eq(SalesOrderCompletion::getOrderId, order.getId());
        boolean completed = super.baseMapper.exists(query);
        Assert.isTrue(completed, "order.completion.exists", "该订单已完结，不能重复提交");

        SalesOrderCompletionVO evaluated = this.evaluate(order, form);
        boolean changed = !Objects.equals(form.getPreviewVersion(), evaluated.getPreviewVersion());
        Assert.isTrue(changed, "order.completion.preview-changed", "成本或收款已变化，请重新预览并确认完结结果");
        SalesOrderCompletion completion = BeanConvertUtils.convert(evaluated, SalesOrderCompletion.class);
        String roleCode = SecurityUtils.getCurrentUser().getRoleCode();
        completion.setCreateRoleCode(roleCode);
        evaluated.setCreateRoleCode(roleCode);
        completion.setId(IdWorker.getId());
        completion.setIsDeleted(false);
        try {
            super.baseMapper.insert(completion);
        } catch (DuplicateKeyException e) {
            throw new BusinessException("order.completion.exists", "该订单已完结，不能重复提交", e);
        }

        LambdaUpdateWrapper<SalesOrder> update = Wrappers.lambdaUpdate();
        update.eq(SalesOrder::getId, order.getId());
        update.set(SalesOrder::getStatus, OrderEnum.Status.COMPLETED.getCode());
        SalesOrder audit = new SalesOrder();
        audit.setVersion(order.getVersion());
        int updated = salesOrderMapper.update(audit, update);
        Assert.isTrue(updated != 1, "order.completion.save-failed", "保存完结结果失败，请刷新后确认");
        evaluated.setId(completion.getId());
        evaluated.setGmtCreate(completion.getGmtCreate());
        evaluated.setCreatorName(this.userName(completion.getCreateUser()));
        return evaluated;
    }

    /**
     * 只有收齐进入待完结的订单可以预览或提交完结。
     */
    private void checkCompletable(SalesOrder order) {
        boolean pending = OrderEnum.Status.PENDING_COMPLETION.getCode().equals(order.getStatus());
        Assert.isTrue(!pending, "order.completion.not-pending", "只有待完结订单可以执行财务完结");
        LambdaQueryWrapper<SalesOrderPayment> query = Wrappers.lambdaQuery();
        query.eq(SalesOrderPayment::getOrderId, order.getId());
        query.eq(SalesOrderPayment::getStatus, OrderEnum.PaymentStatus.PENDING.getCode());
        boolean pendingReview = salesOrderPaymentMapper.exists(query);
        Assert.isTrue(pendingReview, "order.pending-review", "仍有待审核收款，不能完结");
        purchaseCompletionGate.verifyCompletable(order);
    }

    /**
     * 汇总采购与其他成本，按订单总售价推导参考汇率并计算 CNY 利润。
     */
    private SalesOrderCompletionVO evaluate(SalesOrder order, SalesOrderCompletionVO form) {
        LambdaQueryWrapper<SalesOrderCost> costQuery = Wrappers.lambdaQuery();
        costQuery.eq(SalesOrderCost::getOrderId, order.getId());
        List<SalesOrderCost> costs = salesOrderCostMapper.selectList(costQuery);
        BigDecimal purchase = BigDecimal.ZERO;
        BigDecimal other = BigDecimal.ZERO;
        for (SalesOrderCost cost : costs) {
            if (OrderEnum.CostSource.PURCHASE.getCode().equals(cost.getSource())) {
                purchase = purchase.add(cost.getAmount());
            } else {
                other = other.add(cost.getAmount());
            }
        }
        BigDecimal totalCost = purchase.add(other);
        boolean overflow = totalCost.compareTo(CurrencyEnum.AMOUNT_UPPER_EXCLUSIVE) >= 0;
        Assert.isTrue(overflow, "order.amount-overflow", "订单金额超出支持范围");
        BigDecimal settlement = form.getSettlementAmount();
        BigDecimal rate = form.getReferenceRate();
        OrderEnum.ReferenceRateSource rateSource;
        if (rate != null) {
            rateSource = OrderEnum.ReferenceRateSource.MANUAL;
        } else {
            rate = SalesOrderCompletionServiceImpl.deriveReferenceRate(settlement, order.getTotalAmount());
            rateSource = rate == null
                    ? OrderEnum.ReferenceRateSource.NOT_APPLICABLE
                    : OrderEnum.ReferenceRateSource.DERIVED;
        }

        SalesOrderCompletionVO result = new SalesOrderCompletionVO();
        result.setOrderId(order.getId());
        result.setOrderAmount(order.getTotalAmount());
        result.setSettlementAmount(settlement);
        result.setReferenceRate(rate);
        result.setReferenceRateSource(rateSource.getCode());
        result.setPurchaseCostAmount(purchase);
        result.setOtherCostAmount(other);
        result.setTotalCostAmount(totalCost);
        result.setProfitAmount(settlement.subtract(totalCost).setScale(2, RoundingMode.HALF_UP));
        result.setReferenceDifferenceAmount(this.difference(order, settlement, rate));
        String previewVersion = salesOrderMapper.selectFinanceVersion(order.getId());
        result.setPreviewVersion(previewVersion);
        return result;
    }

    /**
     * 总售价大于 0 且推导结果为正时保存六位小数参考汇率，否则记录为不适用。
     */
    static BigDecimal deriveReferenceRate(BigDecimal settlement, BigDecimal totalAmount) {
        if (totalAmount == null || totalAmount.signum() <= 0) {
            return null;
        }
        BigDecimal rate = settlement.divide(totalAmount, 6, RoundingMode.HALF_UP);
        // 数据库要求可保存的参考汇率必须为正，零结算额按不适用记录。
        return rate.signum() > 0 ? rate : null;
    }

    /**
     * 手填参考汇率与手填结算金额可能不完全相符，仅展示差异，不覆盖任何一项。
     */
    private BigDecimal difference(SalesOrder order, BigDecimal settlement, BigDecimal rate) {
        if (rate == null) {
            return null;
        }
        BigDecimal converted = order.getTotalAmount().multiply(rate).setScale(2, RoundingMode.HALF_UP);
        return settlement.subtract(converted);
    }

    private String userName(Long userId) {
        if (userId == null) {
            return null;
        }
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            return null;
        }
        return StringUtils.isNotBlank(user.getRealName()) ? user.getRealName() : user.getUsername();
    }
}
