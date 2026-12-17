package com.muzhi.minierp.mapper.sales;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.muzhi.minierp.entity.sales.SalesOrderProblemLossItem;

/**
 * <p>
 * 问题单财务版本的损失组成，有已计损来源的明细只作引用，不再扣减经营结果 Mapper 接口
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public interface SalesOrderProblemLossItemMapper extends BaseMapper<SalesOrderProblemLossItem> {

}
