package com.muzhi.minierp.service.sales;

import com.muzhi.minierp.entity.sales.SalesOrderProblem;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 销售订单问题单，一张原订单可关联多张问题单，处理进度与财务确认、实付分别读取 服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public interface ISalesOrderProblemService extends IService<SalesOrderProblem> {

}
