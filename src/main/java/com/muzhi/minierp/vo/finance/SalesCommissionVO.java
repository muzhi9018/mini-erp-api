package com.muzhi.minierp.vo.finance;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * <p>
 * 销售提成及共用计算依据视图，仅返回已正式入账冻结的完结记录。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
public class SalesCommissionVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 7234890123458901234L;

    /**
     * 完结记录 ID
     */
    private Long completionId;

    /**
     * 销售订单 ID
     */
    private Long orderId;

    /**
     * 销售订单号
     */
    private String orderNumber;

    /**
     * 客户名称
     */
    private String customerName;

    /**
     * 订单币种
     */
    private String orderCurrency;

    /**
     * 建单时冻结的销售员 ID
     */
    private Long salespersonId;

    /**
     * 建单时冻结的销售员名称
     */
    private String salespersonName;

    /**
     * 建单时冻结的代理 ID
     */
    private Long agentId;

    /**
     * 建单时冻结的代理名称
     */
    private String agentName;

    /**
     * 财务完结时间
     */
    private OffsetDateTime completionTime;

    /**
     * 完结归属月份 YYYY-MM，按 Asia/Taipei 解释
     */
    private String completionMonth;

    /**
     * 计划发放月份 YYYY-MM，为完结月份次月
     */
    private String payoutMonth;

    /**
     * 关联收入流水实际入账时间
     */
    private OffsetDateTime postedAt;

    /**
     * 入账来源，参见 {@link com.muzhi.minierp.enums.FinanceEnum.PostingSource}
     */
    private String postingSource;

    /**
     * 完结时订单总售价，两位小数
     */
    private BigDecimal orderAmount;

    /**
     * 实际 CNY 结算金额，两位小数
     */
    private BigDecimal settlementAmount;

    /**
     * 采购来源成本合计，两位小数
     */
    private BigDecimal purchaseCostAmount;

    /**
     * 其他来源成本合计，两位小数
     */
    private BigDecimal otherCostAmount;

    /**
     * 全部订单成本合计，两位小数
     */
    private BigDecimal totalCostAmount;

    /**
     * 提成前利润 P，两位小数
     */
    private BigDecimal profitAmount;

    /**
     * 非负提成基数 B，两位小数
     */
    private BigDecimal commissionBase;

    /**
     * 冻结销售员提成比例百分数
     */
    private BigDecimal salespersonCommissionRate;

    /**
     * 冻结代理从销售提成分配比例百分数
     */
    private BigDecimal agentCommissionShareRate;

    /**
     * 冻结代理从公司利润分配比例百分数
     */
    private BigDecimal agentProfitShareRate;

    /**
     * 销售原始提成 S，六位小数
     */
    private BigDecimal grossCommission;

    /**
     * 代理从销售提成分配 A1，六位小数
     */
    private BigDecimal agentCommissionShare;

    /**
     * 代理从公司利润分配 A2，六位小数
     */
    private BigDecimal agentProfitShare;

    /**
     * 销售最终净提成，两位小数
     */
    private BigDecimal salespersonAmount;

    /**
     * 代理最终佣金合计，两位小数
     */
    private BigDecimal agentAmount;

    /**
     * 公司最终利润，两位小数，允许为负
     */
    private BigDecimal finalProfitAmount;

    /**
     * 完结记录版本
     */
    private Integer completionVersion;

    /**
     * 计提状态，参见 {@link com.muzhi.minierp.enums.FinanceEnum.CommissionStatus}
     */
    private String commissionStatus;

    /**
     * 月度发放关联状态：PENDING=待纳入工资，INCLUDED=已纳入待发放，PAID=已发放。
     */
    private String payoutStatus;

    /**
     * 已纳入的销售工资发放单 ID（原单或补发单）。
     */
    private Long payrollId;

    /**
     * 已纳入的销售工资发放单号。
     */
    private String payrollNumber;

    /**
     * 已成功发放的销售提成部分金额，不含基本工资，逐笔来源累加。
     */
    private BigDecimal paidAmount;

    /**
     * 计算依据成本明细，仅明细查询返回
     */
    private List<SalesOrderCostVO> costs;
}
