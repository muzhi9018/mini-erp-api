package com.muzhi.minierp.service.sales.impl;

import com.muzhi.minierp.entity.sales.SalesOrderProblemChange;
import com.muzhi.minierp.mapper.sales.SalesOrderProblemChangeMapper;
import com.muzhi.minierp.service.sales.ISalesOrderProblemChangeService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 问题单操作历史，登记、财务确认、赔付安排、关闭及作废均按问题单版本追加 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Service
public class SalesOrderProblemChangeServiceImpl extends ServiceImpl<SalesOrderProblemChangeMapper, SalesOrderProblemChange> implements ISalesOrderProblemChangeService {

}
