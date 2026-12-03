package com.muzhi.minierp.service.finance.impl;

import com.muzhi.minierp.entity.finance.OrderCost;
import com.muzhi.minierp.mapper.finance.OrderCostMapper;
import com.muzhi.minierp.service.finance.IOrderCostService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 订单已确认成本，人工成本与采购完成后自动归集的采购成本分开记录，均使用 CNY 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
@Service
public class OrderCostServiceImpl extends ServiceImpl<OrderCostMapper, OrderCost> implements IOrderCostService {

}
