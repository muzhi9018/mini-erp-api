package com.muzhi.minierp.mapper.sales;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.muzhi.minierp.entity.sales.SalesOrder;
import com.muzhi.minierp.entity.sales.SalesOrderProblem;
import com.muzhi.minierp.model.sales.OrderProblemMetric;
import com.muzhi.minierp.vo.sales.CurrencyAmountVO;
import com.muzhi.minierp.vo.sales.ProblemOrderOptionVO;
import com.muzhi.minierp.vo.sales.SalesOrderProblemQueryVO;
import com.muzhi.minierp.vo.sales.SalesOrderProblemStatVO;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * <p>
 * 销售订单问题单主表查询、锁与统计聚合 Mapper 接口
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public interface SalesOrderProblemMapper extends BaseMapper<SalesOrderProblem> {

    /**
     * 按操作人与人工请求键加事务级咨询锁，串行化同一幂等键并发提交。
     */
    Integer lockRequest(@Param("userId") Long userId, @Param("requestId") UUID requestId);

    /**
     * 按台北业务日加事务级咨询锁，保证每日问题单号流水唯一递增。
     */
    Integer lockDailySequence(@Param("numberDate") LocalDate numberDate);

    /**
     * 查询指定日期前缀下当前最大问题单号流水。
     */
    Integer selectMaxDailySequence(@Param("prefix") String prefix);

    /**
     * 写事务内锁定单张问题单。
     */
    SalesOrderProblem selectForUpdate(@Param("id") Long id);

    /**
     * 分页查询问题单可关联的原销售订单，覆盖全部订单状态。
     */
    IPage<SalesOrder> selectOrderOptionPage(IPage<SalesOrder> page,
            @Param("query") ProblemOrderOptionVO query,
            @Param("keyword") String keyword,
            @Param("scopeAgentId") Long scopeAgentId,
            @Param("scopeSalespersonId") Long scopeSalespersonId);

    /**
     * 分页查询问题单列表，筛选、权限与派生进度下推至数据库。
     */
    IPage<SalesOrderProblem> selectProblemPage(IPage<SalesOrderProblem> page,
            @Param("query") SalesOrderProblemQueryVO query,
            @Param("finance") boolean finance,
            @Param("scopeSalespersonId") Long scopeSalespersonId,
            @Param("scopeAgentId") Long scopeAgentId);

    /**
     * 按与列表相同筛选与数据权限统计人民币损失、赔付及状态计数。
     */
    SalesOrderProblemStatVO selectProblemStat(
            @Param("query") SalesOrderProblemQueryVO query,
            @Param("finance") boolean finance,
            @Param("scopeSalespersonId") Long scopeSalespersonId,
            @Param("scopeAgentId") Long scopeAgentId);

    /**
     * 按与列表相同筛选与数据权限分币种统计原币损失，禁止跨币种合并。
     */
    List<CurrencyAmountVO> selectOriginalLossStatByCurrency(
            @Param("query") SalesOrderProblemQueryVO query,
            @Param("finance") boolean finance,
            @Param("scopeSalespersonId") Long scopeSalespersonId,
            @Param("scopeAgentId") Long scopeAgentId);

    /**
     * 批量按销售订单聚合未作废问题单数量、有效新增人民币损失及已确认占用扣成额度。
     */
    List<OrderProblemMetric> selectOrderMetrics(@Param("orderIds") List<Long> orderIds);

    /**
     * 查询指定销售订单已被其他未作废问题单当前有效确认版本占用的扣成额度。
     */
    BigDecimal selectOrderUsedDeduction(@Param("orderId") Long orderId,
            @Param("excludeProblemId") Long excludeProblemId);
}
