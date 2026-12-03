package com.muzhi.minierp.mapper.sales;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.muzhi.minierp.entity.sales.SalesOrderItem;

/**
 * <p>
 * 订单商品明细，系统 SKU 行使用商品快照，手动录入行只保存本单内容 Mapper 接口
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
public interface SalesOrderItemMapper extends BaseMapper<SalesOrderItem> {

}
