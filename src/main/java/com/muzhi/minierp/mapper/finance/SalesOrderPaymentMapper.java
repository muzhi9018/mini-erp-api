package com.muzhi.minierp.mapper.finance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.muzhi.minierp.entity.finance.SalesOrderPayment;
import com.muzhi.minierp.vo.finance.OrderCompletionEligibilityVO;
import com.muzhi.minierp.vo.finance.SalesOrderPaymentVO;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 * <p>
 * 订单逐笔收款，保存录入来源、审核结果及当时的收款账户快照，只有已生效记录计入收齐判断 Mapper 接口
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
public interface SalesOrderPaymentMapper extends BaseMapper<SalesOrderPayment> {

    /**
     * 在审核事务内锁定收款记录，防止重复通过或驳回。
     */
    SalesOrderPayment selectForUpdate(@Param("id") Long id);

    /**
     * 按状态汇总指定订单的收款金额，列表一次读取整页订单的进度。
     */
    List<SalesOrderPayment> selectAmountTotals(@Param("orderIds") List<Long> orderIds, @Param("status") String status);

    /**
     * 汇总单张订单指定状态的收款金额，用于收齐判断。
     */
    BigDecimal selectAmountTotal(@Param("orderId") Long orderId, @Param("status") String status);

    /**
     * 一次汇总完结资格所需的待审核收款笔数和原币金额。
     */
    OrderCompletionEligibilityVO selectPendingPaymentSummary(@Param("orderId") Long orderId,
            @Param("pendingStatus") String pendingStatus);

    /**
     * 财务审核列表，联表带出订单号、客户、订单状态及录入人。
     */
    IPage<SalesOrderPaymentVO> selectReviewPage(IPage<SalesOrderPaymentVO> page, @Param("query") SalesOrderPaymentVO query);

    /**
     * 汇总取消前已生效的历史收款。
     */
    List<SalesOrderPayment> selectBeforeCancel(@Param("orderIds") List<Long> orderIds, @Param("status") String status);
}
