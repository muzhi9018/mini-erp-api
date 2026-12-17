package com.muzhi.minierp.service.sales;

import com.muzhi.minierp.entity.sales.SalesOrderProblemChange;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 问题单操作历史，登记、财务确认、赔付安排、关闭及作废均按问题单版本追加 服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public interface ISalesOrderProblemChangeService extends IService<SalesOrderProblemChange> {

}
