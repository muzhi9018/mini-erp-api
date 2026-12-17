package com.muzhi.minierp.service.finance.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.muzhi.minierp.entity.finance.CostItem;
import com.muzhi.minierp.entity.finance.SalesOrderCost;
import com.muzhi.minierp.entity.sales.SalesOrder;
import com.muzhi.minierp.entity.system.SysUser;
import com.muzhi.minierp.enums.OrderEnum;
import com.muzhi.minierp.mapper.finance.CostItemMapper;
import com.muzhi.minierp.mapper.finance.SalesOrderCostMapper;
import com.muzhi.minierp.mapper.system.SysUserMapper;
import com.muzhi.minierp.security.SecurityUtils;
import com.muzhi.minierp.service.finance.ISalesOrderCostService;
import com.muzhi.minierp.service.sales.ISalesOrderService;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.finance.SalesOrderCostVO;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * <p>
 * 订单人工成本录入，金额固定 CNY，只归集利润计算，不生成公司付款。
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

    @Override
    public List<SalesOrderCostVO> findByOrder(Long orderId) {
        salesOrderService.requireReadable(orderId);
        LambdaQueryWrapper<SalesOrderCost> query = Wrappers.lambdaQuery();
        query.eq(SalesOrderCost::getOrderId, orderId);
        query.orderByDesc(SalesOrderCost::getGmtCreate, SalesOrderCost::getId);
        List<SalesOrderCost> costs = super.baseMapper.selectList(query);
        List<SalesOrderCostVO> views = BeanConvertUtils.mapList(costs, SalesOrderCostVO.class);
        this.enrichCreatorNames(views);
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
