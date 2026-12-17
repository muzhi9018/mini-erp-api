package com.muzhi.minierp.service.sales.impl;

import com.muzhi.minierp.entity.sales.SalesOrderProblemLossItem;
import com.muzhi.minierp.mapper.sales.SalesOrderProblemLossItemMapper;
import com.muzhi.minierp.service.sales.ISalesOrderProblemLossItemService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 问题单财务版本的损失组成，有已计损来源的明细只作引用，不再扣减经营结果 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Service
public class SalesOrderProblemLossItemServiceImpl extends ServiceImpl<SalesOrderProblemLossItemMapper, SalesOrderProblemLossItem> implements ISalesOrderProblemLossItemService {

}
