package com.muzhi.minierp.mapper.sales;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.muzhi.minierp.entity.sales.SalesOrder;
import com.muzhi.minierp.vo.sales.SalesOrderStatVO;
import com.muzhi.minierp.vo.sales.SalesOrderVO;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * <p>
 * 正式销售订单，保存归属、下单时代理及比例快照、客户收货、成交与开票结果 Mapper 接口
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
public interface SalesOrderMapper extends BaseMapper<SalesOrder> {

    /**
     * 在保存事务中获取台北编号日的取号锁。
     */
    int lockDailySequence(@Param("numberDate") LocalDate numberDate);

    /**
     * 取号锁取得后查询已发最大流水，包含逻辑删除的记录。
     */
    Integer selectMaxDailySequence(@Param("numberDate") LocalDate numberDate);

    /**
     * 在写事务内锁定订单，供收款审核、成本维护和财务完结复核最新状态。
     */
    SalesOrder selectForUpdate(@Param("id") Long id);

    /**
     * 在持有订单行锁时读取成本和收款版本，识别预览后的财务数据变化。
     */
    String selectFinanceVersion(@Param("orderId") Long orderId, @Param("accountId") Long accountId);

    /**
     * 按账号和请求键串行处理首次提交与并发重试。
     */
    int lockRequest(@Param("userId") Long userId, @Param("requestId") UUID requestId);

    /**
     * 按数据权限与筛选条件分页查询订单，支持入账状态筛选。
     */
    IPage<SalesOrder> selectOrderPage(
            IPage<SalesOrder> page,
            @Param("query") SalesOrderVO query,
            @Param("readAll") boolean readAll,
            @Param("scopeSalespersonId") Long scopeSalespersonId,
            @Param("scopeAgentId") Long scopeAgentId,
            @Param("orderNumber") String orderNumber,
            @Param("customerName") String customerName,
            @Param("createdFromTime") OffsetDateTime createdFromTime,
            @Param("createdToExclusive") OffsetDateTime createdToExclusive);

    /**
     * 按与订单列表一致的权限与筛选条件单条聚合统计订单 KPI。
     */
    SalesOrderStatVO selectOrderStat(
            @Param("query") SalesOrderVO query,
            @Param("readAll") boolean readAll,
            @Param("scopeSalespersonId") Long scopeSalespersonId,
            @Param("scopeAgentId") Long scopeAgentId,
            @Param("orderNumber") String orderNumber,
            @Param("customerName") String customerName,
            @Param("createdFromTime") OffsetDateTime createdFromTime,
            @Param("createdToExclusive") OffsetDateTime createdToExclusive);
}
