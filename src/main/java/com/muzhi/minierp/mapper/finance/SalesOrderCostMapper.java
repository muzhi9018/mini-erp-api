package com.muzhi.minierp.mapper.finance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.muzhi.minierp.entity.finance.SalesOrderCost;

/**
 * <p>
 * 订单已确认成本，人工成本与采购完成后自动归集的采购成本分开记录，均使用 CNY Mapper 接口
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
public interface SalesOrderCostMapper extends BaseMapper<SalesOrderCost> {

}
