package com.muzhi.minierp.vo.sales;

import com.muzhi.minierp.entity.sales.SalesOrderProblemLossItem;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * <p>
 * 问题单损失组成明细输入与展示对象。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-18
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = SalesOrderProblemLossItem.class)
public class SalesOrderProblemLossItemVO extends SalesOrderProblemLossItem {

    @Serial
    private static final long serialVersionUID = 8192736451029384722L;

    /**
     * 已计损来源的可读展示标签或来源单号。
     */
    private String sourceLabel;
}
