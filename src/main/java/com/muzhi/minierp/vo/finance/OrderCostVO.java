package com.muzhi.minierp.vo.finance;

import com.muzhi.minierp.entity.finance.OrderCost;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 订单成本录入及列表共用模型，金额固定 CNY。
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = OrderCost.class, convertGenerate = false)
public class OrderCostVO extends OrderCost {

    @Serial
    private static final long serialVersionUID = -4086183485101194680L;

    /**
     * 录入人显示名称，读取列表时补充
     */
    private String creatorName;
}
