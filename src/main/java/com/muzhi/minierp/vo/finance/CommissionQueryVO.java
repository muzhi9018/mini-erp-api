package com.muzhi.minierp.vo.finance;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * <p>
 * 销售提成与代理佣金列表、汇总共用的筛选条件，分页参数单独传递。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
public class CommissionQueryVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 6123890471290384512L;

    /**
     * 订单号，子串匹配
     */
    private String orderNumber;

    /**
     * 客户名称，子串匹配
     */
    private String customerName;

    /**
     * 冻结销售员 ID
     */
    private Long salespersonId;

    /**
     * 冻结销售员名称，子串匹配
     */
    private String salespersonName;

    /**
     * 冻结代理 ID
     */
    private Long agentId;

    /**
     * 冻结代理名称，子串匹配
     */
    private String agentName;

    /**
     * 完结月份 YYYY-MM，按 Asia/Taipei 解释
     */
    private String completionMonth;

    /**
     * 计划发放月份 YYYY-MM，为完结月份次月
     */
    private String payoutMonth;

    /**
     * 当前阶段仅支持 CONFIRMED（已计提）
     */
    private String commissionStatus;
}
