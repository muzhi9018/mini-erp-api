package com.muzhi.minierp.mapper.finance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.muzhi.minierp.entity.finance.SalesOrderCompletion;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 * 订单财务完结记录，保存结算、参考汇率来源及确认时的成本与利润结果，每单唯一且不可覆盖 Mapper 接口
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
public interface SalesOrderCompletionMapper extends BaseMapper<SalesOrderCompletion> {

    /**
     * 在入账事务内锁定订单完结来源，避免重复登记结算收入。
     */
    SalesOrderCompletion selectForUpdate(@Param("id") Long id);
}
