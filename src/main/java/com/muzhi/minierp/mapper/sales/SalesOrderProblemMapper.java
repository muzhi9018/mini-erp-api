package com.muzhi.minierp.mapper.sales;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.muzhi.minierp.entity.sales.SalesOrderProblem;

/**
 * <p>
 * 销售订单问题单，一张原订单可关联多张问题单，处理进度与财务确认、实付分别读取 Mapper 接口
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public interface SalesOrderProblemMapper extends BaseMapper<SalesOrderProblem> {

}
