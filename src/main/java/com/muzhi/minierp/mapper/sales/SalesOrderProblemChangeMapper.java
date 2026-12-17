package com.muzhi.minierp.mapper.sales;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.muzhi.minierp.entity.sales.SalesOrderProblemChange;

/**
 * <p>
 * 问题单操作历史，登记、财务确认、赔付安排、关闭及作废均按问题单版本追加 Mapper 接口
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public interface SalesOrderProblemChangeMapper extends BaseMapper<SalesOrderProblemChange> {

}
