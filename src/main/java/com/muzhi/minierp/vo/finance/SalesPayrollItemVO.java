package com.muzhi.minierp.vo.finance;

import com.muzhi.minierp.entity.finance.SalesPayrollItem;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * <p>
 * 销售工资逐单来源及已回执提成视图。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = SalesPayrollItem.class)
public class SalesPayrollItemVO extends SalesPayrollItem {

    @Serial
    private static final long serialVersionUID = 7128930471283904102L;

    /**
     * 销售订单 ID。
     */
    private Long orderId;

    /**
     * 销售订单号。
     */
    private String orderNumber;

    /**
     * 客户名称。
     */
    private String customerName;

    /**
     * 财务完结时间。
     */
    private OffsetDateTime completionTime;

    /**
     * 实际入账时间。
     */
    private OffsetDateTime postedAt;

    /**
     * 完结月份 YYYY-MM。
     */
    private String completionMonth;

    /**
     * 该订单冻结的销售净提成金额。
     */
    private BigDecimal entitledAmount;

    /**
     * 本明细对应的已实付回执金额，所属发放单未成功发放时为 0。
     */
    private BigDecimal paidAmount;
}
