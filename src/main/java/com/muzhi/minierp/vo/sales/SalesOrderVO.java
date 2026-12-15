package com.muzhi.minierp.vo.sales;

import com.muzhi.minierp.entity.sales.SalesOrder;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 订单创建、列表和详情共用模型，服务端按操作白名单处理可写字段。
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = SalesOrder.class, convertGenerate = false)
public class SalesOrderVO extends SalesOrder {

    @Serial
    private static final long serialVersionUID = 6218334856957083392L;

    /**
     * 有序商品明细
     */
    private List<SalesOrderItemVO> items;

    /**
     * 列表创建起始日期，包含边界
     */
    private LocalDate createdFrom;

    /**
     * 列表创建结束日期，包含边界
     */
    private LocalDate createdTo;

    /**
     * 订单应收，等于总售价加税金，读取时计算
     */
    private BigDecimal receivableAmount;

    /**
     * 创建订单的登录账号名称，读取详情时补充
     */
    private String creatorName;

    /**
     * 报价转入时的正式报价单号，读取详情时补充
     */
    private String quotationNumber;

    /**
     * 同币种已生效收款合计，读取时计算
     */
    private BigDecimal effectivePaymentAmount;

    /**
     * 同币种待审核收款合计，读取时计算
     */
    private BigDecimal pendingPaymentAmount;

    /**
     * 取消前已确认收款，不计入当前生效合计。
     */
    private BigDecimal confirmedBeforeCancel;

    /**
     * 来源报价整单优惠比例。
     */
    private BigDecimal quotationDiscountRate;

    /**
     * 来源报价整单优惠后金额。
     */
    private BigDecimal quotationDiscountedAmount;
}
