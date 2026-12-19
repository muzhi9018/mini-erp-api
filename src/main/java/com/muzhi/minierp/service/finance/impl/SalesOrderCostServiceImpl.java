package com.muzhi.minierp.service.finance.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.muzhi.minierp.entity.finance.CostItem;
import com.muzhi.minierp.entity.finance.SalesOrderCost;
import com.muzhi.minierp.entity.sales.SalesOrder;
import com.muzhi.minierp.entity.system.SysUser;
import com.muzhi.minierp.enums.CurrencyEnum;
import com.muzhi.minierp.enums.OrderEnum;
import com.muzhi.minierp.i18n.I18nContext;
import com.muzhi.minierp.i18n.I18nHelper;
import com.muzhi.minierp.mapper.finance.CostItemMapper;
import com.muzhi.minierp.mapper.finance.SalesOrderCostMapper;
import com.muzhi.minierp.mapper.system.SysUserMapper;
import com.muzhi.minierp.model.finance.OrderCostSummary;
import com.muzhi.minierp.security.SecurityUtils;
import com.muzhi.minierp.service.finance.FundTimePrecision;
import com.muzhi.minierp.service.finance.ISalesOrderCostService;
import com.muzhi.minierp.service.sales.ISalesOrderService;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.finance.SalesOrderCostVO;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * <p>
 * 订单成本录入、汇总及修订维护，金额固定 CNY，只归集利润计算，不生成公司付款。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
@Service
@RequiredArgsConstructor
public class SalesOrderCostServiceImpl extends ServiceImpl<SalesOrderCostMapper, SalesOrderCost> implements ISalesOrderCostService {

    private final ISalesOrderService salesOrderService;

    private final CostItemMapper costItemMapper;

    private final SysUserMapper sysUserMapper;

    private final I18nHelper i18nHelper;

    @Override
    public List<SalesOrderCostVO> findByOrder(Long orderId) {
        salesOrderService.requireReadable(orderId);
        LambdaQueryWrapper<SalesOrderCost> query = Wrappers.lambdaQuery();
        query.eq(SalesOrderCost::getOrderId, orderId);
        query.orderByDesc(SalesOrderCost::getGmtCreate, SalesOrderCost::getId);
        List<SalesOrderCost> costs = super.baseMapper.selectList(query);
        List<SalesOrderCostVO> views = this.toDisplayViews(costs);
        this.enrichCreatorNames(views);
        return views;
    }

    @Override
    public List<SalesOrderCostVO> toDisplayViews(List<SalesOrderCost> costs) {
        List<SalesOrderCostVO> views = BeanConvertUtils.mapList(costs, SalesOrderCostVO.class);
        Locale locale = I18nContext.getCurrentLocale().getLocale();
        String systemName = i18nHelper.getMessage("finance.cost-item.system-purchase.name",
                "采购成本", locale);
        String prefix = "采购单 ";
        String suffix = " 验收通过自动归集";
        for (SalesOrderCostVO view : views) {
            if (!OrderEnum.CostSource.PURCHASE.getCode().equals(view.getSource())) {
                continue;
            }
            view.setCostItemName(systemName);
            String remark = view.getRemark();
            boolean autoRemark = remark != null && remark.startsWith(prefix) && remark.endsWith(suffix)
                    && remark.length() > prefix.length() + suffix.length();
            if (autoRemark) {
                String purchaseNumber = remark.substring(prefix.length(), remark.length() - suffix.length());
                Object[] args = {purchaseNumber};
                String localized = i18nHelper.getMessage("finance.order-cost.purchase-auto-remark",
                        args, remark, locale);
                view.setRemark(localized);
            }
        }
        return views;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalesOrderCostVO create(SalesOrderCostVO form) {
        SecurityUtils.requireFinanceRole();
        SalesOrder order = salesOrderService.lockOrder(form.getOrderId());
        boolean completed = OrderEnum.Status.COMPLETED.getCode().equals(order.getStatus());
        Assert.isTrue(completed || OrderEnum.Status.CANCELLED.getCode().equals(order.getStatus()),
                "order.closed", "订单已取消或完结，不能执行此操作");

        CostItem item = costItemMapper.selectById(form.getCostItemId());
        Assert.isNull(item, "order.cost.item-unavailable", "成本项不存在或已停用");
        boolean enabled = OrderEnum.ConfigStatus.ENABLED.getCode().equals(item.getStatus());
        boolean manual = OrderEnum.CostSource.MANUAL.getCode().equals(item.getSource());
        Assert.isTrue(!enabled || !manual, "order.cost.item-unavailable", "成本项不存在或已停用");

        SalesOrderCost cost = new SalesOrderCost();
        cost.setId(IdWorker.getId());
        cost.setCreateRoleCode(SecurityUtils.getCurrentUser().getRoleCode());
        cost.setOrderId(order.getId());
        cost.setCostItemId(item.getId());
        cost.setCostItemName(item.getName());
        cost.setSource(OrderEnum.CostSource.MANUAL.getCode());
        cost.setAmount(form.getAmount());
        cost.setOccurredAt(form.getOccurredAt() == null ? OffsetDateTime.now() : form.getOccurredAt());
        cost.setRemark(form.getRemark());
        cost.setIsDeleted(false);
        super.baseMapper.insert(cost);
        SalesOrderCostVO view = BeanConvertUtils.convert(cost, SalesOrderCostVO.class);
        view.setCreatorName(this.userName(cost.getCreateUser()));
        return view;
    }

    @Override
    public List<SalesOrderCost> listEffectiveCosts(Long orderId) {
        LambdaQueryWrapper<SalesOrderCost> query = Wrappers.lambdaQuery();
        query.eq(SalesOrderCost::getOrderId, orderId);
        query.orderByAsc(SalesOrderCost::getId);
        return super.baseMapper.selectList(query);
    }

    @Override
    public OrderCostSummary summarizeCosts(Long orderId) {
        List<SalesOrderCost> costs = this.listEffectiveCosts(orderId);
        return this.summarize(costs);
    }

    @Override
    public OrderCostSummary summarize(List<SalesOrderCost> costs) {
        BigDecimal purchase = BigDecimal.ZERO;
        BigDecimal other = BigDecimal.ZERO;
        for (SalesOrderCost cost : costs) {
            if (OrderEnum.CostSource.PURCHASE.getCode().equals(cost.getSource())) {
                purchase = purchase.add(cost.getAmount());
            } else {
                other = other.add(cost.getAmount());
            }
        }
        purchase = purchase.setScale(2, RoundingMode.HALF_UP);
        other = other.setScale(2, RoundingMode.HALF_UP);
        OrderCostSummary summary = new OrderCostSummary();
        summary.setPurchaseCostAmount(purchase);
        summary.setOtherCostAmount(other);
        summary.setTotalCostAmount(purchase.add(other));
        summary.setCosts(costs);
        return summary;
    }

    @Override
    public List<SalesOrderCost> resolveRevisionCosts(Long orderId, List<SalesOrderCost> currentCosts,
            List<SalesOrderCostVO> manualCosts) {
        List<SalesOrderCost> candidate = new ArrayList<>(this.purchaseCosts(currentCosts));
        if (manualCosts == null) {
            candidate.addAll(this.manualCostMap(currentCosts).values());
            return candidate;
        }
        candidate.addAll(this.targetManualCosts(orderId, currentCosts, manualCosts));
        return candidate;
    }

    @Override
    public void applyManualCosts(Long orderId, List<SalesOrderCost> currentCosts,
            List<SalesOrderCostVO> manualCosts) {
        if (manualCosts == null) {
            return;
        }
        Map<Long, SalesOrderCost> existingManual = this.manualCostMap(currentCosts);
        List<SalesOrderCost> targetManual = this.targetManualCosts(orderId, currentCosts, manualCosts);
        Set<Long> kept = new HashSet<>();
        for (SalesOrderCost cost : targetManual) {
            if (cost.getId() != null) {
                kept.add(cost.getId());
            }
        }
        for (Long id : existingManual.keySet()) {
            if (!kept.contains(id)) {
                super.baseMapper.deleteById(id);
            }
        }
        for (SalesOrderCost cost : targetManual) {
            if (cost.getId() == null) {
                cost.setId(IdWorker.getId());
                cost.setIsDeleted(false);
                super.baseMapper.insert(cost);
                continue;
            }
            LambdaUpdateWrapper<SalesOrderCost> update = Wrappers.lambdaUpdate();
            update.eq(SalesOrderCost::getId, cost.getId());
            update.eq(SalesOrderCost::getOrderId, orderId);
            update.eq(SalesOrderCost::getSource, OrderEnum.CostSource.MANUAL.getCode());
            update.set(SalesOrderCost::getCostItemId, cost.getCostItemId());
            update.set(SalesOrderCost::getCostItemName, cost.getCostItemName());
            update.set(SalesOrderCost::getAmount, cost.getAmount());
            update.set(SalesOrderCost::getOccurredAt, cost.getOccurredAt());
            update.set(SalesOrderCost::getRemark, cost.getRemark());
            SalesOrderCost audit = new SalesOrderCost();
            int updated = super.baseMapper.update(audit, update);
            Assert.isTrue(updated != 1, "order.completion.manual-cost-not-found",
                    "人工成本记录不存在或不可修订");
        }
    }

    private List<SalesOrderCost> purchaseCosts(List<SalesOrderCost> costs) {
        List<SalesOrderCost> result = new ArrayList<>();
        for (SalesOrderCost cost : costs) {
            if (OrderEnum.CostSource.PURCHASE.getCode().equals(cost.getSource())) {
                result.add(cost);
            }
        }
        return result;
    }

    private Map<Long, SalesOrderCost> manualCostMap(List<SalesOrderCost> costs) {
        Map<Long, SalesOrderCost> result = new LinkedHashMap<>();
        for (SalesOrderCost cost : costs) {
            if (!OrderEnum.CostSource.PURCHASE.getCode().equals(cost.getSource())) {
                result.put(cost.getId(), cost);
            }
        }
        return result;
    }

    private List<SalesOrderCost> targetManualCosts(Long orderId, List<SalesOrderCost> currentCosts,
            List<SalesOrderCostVO> inputs) {
        Map<Long, SalesOrderCost> existingManual = this.manualCostMap(currentCosts);
        List<SalesOrderCost> result = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        for (SalesOrderCostVO input : inputs) {
            Assert.isNull(input, "order.completion.manual-cost-invalid", "人工成本明细不能为空");
            SalesOrderCost base = null;
            if (input.getId() != null) {
                base = existingManual.get(input.getId());
                boolean notFound = base == null || !orderId.equals(base.getOrderId());
                Assert.isTrue(notFound, "order.completion.manual-cost-not-found",
                        "人工成本记录不存在或不可修订");
                boolean repeated = !seen.add(input.getId());
                Assert.isTrue(repeated, "order.completion.manual-cost-invalid", "人工成本记录重复");
            }
            Assert.isNull(input.getCostItemId(), "order.completion.manual-cost-invalid", "请选择人工成本项");
            CostItem item = costItemMapper.selectById(input.getCostItemId());
            Assert.isNull(item, "order.completion.manual-cost-item-unavailable", "成本项不存在或已停用");
            boolean changedItem = base == null || !Objects.equals(base.getCostItemId(), item.getId());
            boolean manual = OrderEnum.CostSource.MANUAL.getCode().equals(item.getSource());
            boolean enabled = OrderEnum.ConfigStatus.ENABLED.getCode().equals(item.getStatus());
            boolean unavailable = !manual || (changedItem && !enabled);
            Assert.isTrue(unavailable, "order.completion.manual-cost-item-unavailable",
                    "只能选择启用的人工成本项");
            BigDecimal amount = input.getAmount();
            boolean amountInvalid = amount == null || amount.signum() <= 0
                    || amount.compareTo(CurrencyEnum.AMOUNT_UPPER_EXCLUSIVE) >= 0
                    || amount.stripTrailingZeros().scale() > 2;
            Assert.isTrue(amountInvalid, "order.completion.manual-cost-invalid",
                    "人工成本金额必须大于 0，最多两位小数");
            SalesOrderCost target = new SalesOrderCost();
            if (base != null) {
                target.setId(base.getId());
                target.setCreateUser(base.getCreateUser());
                target.setCreateRoleCode(base.getCreateRoleCode());
            } else {
                target.setCreateRoleCode(SecurityUtils.getCurrentUser().getRoleCode());
            }
            target.setOrderId(orderId);
            target.setCostItemId(item.getId());
            target.setCostItemName(item.getName());
            target.setSource(OrderEnum.CostSource.MANUAL.getCode());
            target.setAmount(amount.setScale(2, RoundingMode.HALF_UP));
            OffsetDateTime occurredAt = input.getOccurredAt();
            if (occurredAt == null) {
                occurredAt = base != null && base.getOccurredAt() != null
                        ? base.getOccurredAt() : OffsetDateTime.now();
            }
            target.setOccurredAt(FundTimePrecision.toDatabasePrecision(occurredAt));
            target.setRemark(StringUtils.trimToNull(input.getRemark()));
            result.add(target);
        }
        return result;
    }

    /**
     * 批量补入录入人显示名称，避免逐条查询。
     */
    private void enrichCreatorNames(List<SalesOrderCostVO> views) {
        List<Long> ids = views.stream().map(SalesOrderCostVO::getCreateUser)
                .filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return;
        }
        Map<Long, String> names = new HashMap<>();
        for (SysUser user : sysUserMapper.selectByIds(ids)) {
            String name = StringUtils.isNotBlank(user.getRealName()) ? user.getRealName() : user.getUsername();
            names.put(user.getId(), name);
        }
        for (SalesOrderCostVO view : views) {
            view.setCreatorName(names.get(view.getCreateUser()));
        }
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
