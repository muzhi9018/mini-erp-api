package com.muzhi.minierp.mapper.sales;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.muzhi.minierp.entity.sales.SalesOrderProblemChange;
import org.apache.ibatis.annotations.Param;

import java.util.UUID;

/**
 * <p>
 * 问题单操作历史及人工幂等查询 Mapper 接口
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public interface SalesOrderProblemChangeMapper extends BaseMapper<SalesOrderProblemChange> {

    /**
     * 按操作人与请求键查询已有幂等操作记录。
     */
    SalesOrderProblemChange selectByRequest(@Param("userId") Long userId, @Param("requestId") UUID requestId);

    /**
     * 分页查询与指定赔付付款单相关的问题单操作及实付留痕。
     */
    IPage<SalesOrderProblemChange> selectPageByPayment(IPage<SalesOrderProblemChange> page,
            @Param("problemId") Long problemId,
            @Param("paymentOrderId") Long paymentOrderId);
}
