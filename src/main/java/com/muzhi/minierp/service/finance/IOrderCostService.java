package com.muzhi.minierp.service.finance;

import com.baomidou.mybatisplus.extension.service.IService;
import com.muzhi.minierp.entity.finance.OrderCost;
import com.muzhi.minierp.vo.finance.OrderCostVO;

import java.util.List;

/**
 * <p>
 * 订单已确认成本，人工成本与采购完成后自动归集的采购成本分开记录，均使用 CNY 服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
public interface IOrderCostService extends IService<OrderCost> {

    /**
     * 读取订单已确认成本，采购成本与其他成本分开返回。
     */
    List<OrderCostVO> findByOrder(Long orderId);

    /**
     * 新增人工成本，只能选择启用的人工成本项。
     */
    OrderCostVO create(OrderCostVO form);
}
