package com.muzhi.minierp.service.sales.impl;

import com.muzhi.minierp.entity.sales.SalesOrderProblem;
import com.muzhi.minierp.mapper.sales.SalesOrderProblemMapper;
import com.muzhi.minierp.service.sales.ISalesOrderProblemService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 销售订单问题单，一张原订单可关联多张问题单，处理进度与财务确认、实付分别读取 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Service
public class SalesOrderProblemServiceImpl extends ServiceImpl<SalesOrderProblemMapper, SalesOrderProblem> implements ISalesOrderProblemService {

}
