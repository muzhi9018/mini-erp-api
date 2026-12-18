package com.muzhi.minierp.vo.sales;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * <p>
 * 问题订单关联原销售订单分页选择器的查询与返回对象，覆盖全部订单状态。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-18
 */
@Getter
@Setter
@ToString
public class ProblemOrderOptionVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 8192736451029384730L;

    /**
     * 订单 ID。
     */
    private Long id;

    /**
     * 订单编号。
     */
    private String orderNumber;

    /**
     * 客户名称。
     */
    private String customerName;

    /**
     * 联系人。
     */
    private String contactName;

    /**
     * 归属销售员 ID（同时用作筛选参数）。
     */
    private Long salespersonId;

    /**
     * 归属销售员姓名。
     */
    private String salespersonName;

    /**
     * 冻结代理 ID。
     */
    private Long agentId;

    /**
     * 冻结代理姓名。
     */
    private String agentName;

    /**
     * 订单销售币种（CNY / TWD，同时用作筛选参数）。
     */
    private String currency;

    /**
     * 订单状态（同时用作筛选参数；不传时查询全部状态）。
     */
    private String status;

    /**
     * 订单总售价（不含税，原币）。
     */
    private BigDecimal totalAmount;

    /**
     * 订单税金（原币）。
     */
    private BigDecimal taxAmount;

    /**
     * 订单应收金额（原币）。
     */
    private BigDecimal receivableAmount;

    /**
     * 已关联的未作废问题单数量。
     */
    private Integer problemCount;

    /**
     * 订单入账状态（未完结为空）。
     */
    private String postingStatus;

    /**
     * 原订单已入账公司最终利润 CNY（未入账为空）。
     */
    private BigDecimal finalProfitAmount;

    /**
     * 该订单已确认问题单累计有效新增人民币损失 CNY。
     */
    private BigDecimal effectiveNewLossAmount;

    /**
     * 问题处理后经营结果 CNY（未入账为空）。
     */
    private BigDecimal adjustedOperatingResult;

    /**
     * 该订单正式入账冻结销售净提成总额 CNY（未入账为空）。
     */
    private BigDecimal salesCommissionTotal;

    /**
     * 该订单其他未作废问题单已确认占用的扣成额度 CNY。
     */
    private BigDecimal salesCommissionUsed;

    /**
     * 该订单当前剩余可扣销售提成额度 CNY。
     */
    private BigDecimal salesCommissionAvailable;

    /**
     * 是否具备有效销售提成可扣条件（已正式入账且剩余可扣额度大于 0）。
     */
    private Boolean salesCommissionDeductible;

    /**
     * 订单创建时间。
     */
    private OffsetDateTime gmtCreate;

    /**
     * 筛选条件：订单号、客户、联系人或商品关键字。
     */
    private String keyword;
}
