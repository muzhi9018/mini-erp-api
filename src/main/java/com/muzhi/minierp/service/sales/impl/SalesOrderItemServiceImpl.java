package com.muzhi.minierp.service.sales.impl;

import com.muzhi.minierp.entity.sales.SalesOrderItem;
import com.muzhi.minierp.mapper.sales.SalesOrderItemMapper;
import com.muzhi.minierp.service.sales.ISalesOrderItemService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 订单商品明细，系统 SKU 行使用商品快照，手动录入行只保存本单内容 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
@Service
public class SalesOrderItemServiceImpl extends ServiceImpl<SalesOrderItemMapper, SalesOrderItem> implements ISalesOrderItemService {

}
