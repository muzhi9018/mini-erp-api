package com.muzhi.minierp.service.sales;

import com.muzhi.minierp.entity.sales.SalesOrderProblemLossItem;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 问题单财务版本的损失组成，有已计损来源的明细只作引用，不再扣减经营结果 服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public interface ISalesOrderProblemLossItemService extends IService<SalesOrderProblemLossItem> {

}
