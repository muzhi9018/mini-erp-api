package com.muzhi.minierp.mapper.finance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.muzhi.minierp.entity.finance.SalesOrderCompletion;
import org.apache.ibatis.annotations.Param;

import java.time.OffsetDateTime;
import java.util.List;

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

    /**
     * 按订单锁定唯一完结记录，供入账前修订使用。
     */
    SalesOrderCompletion selectByOrderIdForUpdate(@Param("orderId") Long orderId);

    /**
     * 按 ID 游标分批读取到期仍未入账的 F3 完结记录，失败记录不阻塞后续订单。
     */
    List<Long> selectDuePendingIds(@Param("now") OffsetDateTime now,
            @Param("retryBefore") OffsetDateTime retryBefore,
            @Param("afterId") Long afterId,
            @Param("limit") int limit);

    /**
     * 统计指定完结月份区间仍待入账的 F3 记录数，旧完结记录不参与。
     */
    long countPendingInRange(@Param("start") OffsetDateTime start,
            @Param("end") OffsetDateTime end);
}
