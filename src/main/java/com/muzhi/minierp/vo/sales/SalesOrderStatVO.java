package com.muzhi.minierp.vo.sales;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * <p>
 * 订单列表 KPI 统计结果，与订单列表共用筛选条件及数据权限。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-25
 */
@Getter
@Setter
@ToString
public class SalesOrderStatVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 7419283650148293617L;

    /**
     * 订单总数
     */
    private Long totalCount;

    /**
     * 已取消订单数
     */
    private Long cancelledCount;

    /**
     * 收款中订单数
     */
    private Long receivingCount;

    /**
     * 待完结订单数
     */
    private Long pendingCompletionCount;

    /**
     * 已完结待入账订单数
     */
    private Long pendingPostingCount;

    /**
     * 已入账订单数
     */
    private Long postedCount;
}
