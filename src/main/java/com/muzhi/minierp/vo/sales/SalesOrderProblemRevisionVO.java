package com.muzhi.minierp.vo.sales;

import com.muzhi.minierp.entity.sales.SalesOrderProblemRevision;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.List;

/**
 * <p>
 * 问题单财务版本展示对象，包含损失组成明细与计划公司承担金额。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-18
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = SalesOrderProblemRevision.class)
public class SalesOrderProblemRevisionVO extends SalesOrderProblemRevision {

    @Serial
    private static final long serialVersionUID = 8192736451029384723L;

    /**
     * 损失组成明细列表。
     */
    private List<SalesOrderProblemLossItemVO> lossItems;

    /**
     * 计划公司承担金额（确认损失减例外拟扣金额），不代表拟扣已收回。
     */
    private BigDecimal plannedCompanyBearAmount;

    /**
     * 确认人显示名称。
     */
    private String confirmerName;

    /**
     * 创建人显示名称。
     */
    private String creatorName;

    /**
     * 例外责任销售员姓名快照。
     */
    private String deductionSalespersonName;
}
