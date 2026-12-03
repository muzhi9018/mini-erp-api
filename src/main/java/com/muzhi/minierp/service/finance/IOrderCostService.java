package com.muzhi.minierp.service.finance;

import com.muzhi.minierp.entity.finance.OrderCost;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 订单已确认成本，人工成本与采购完成后自动归集的采购成本分开记录，均使用 CNY 服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
public interface IOrderCostService extends IService<OrderCost> {

}
