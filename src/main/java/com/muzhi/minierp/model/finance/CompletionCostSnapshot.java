package com.muzhi.minierp.model.finance;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * <p>
 * 完结修订历史中的订单成本明细快照，保留来源与金额，不随历史回查重算。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
public class CompletionCostSnapshot implements Serializable {

    @Serial
    private static final long serialVersionUID = 7132458904162390412L;

    /**
     * 成本记录 ID
     */
    private Long id;

    /**
     * 成本项 ID
     */
    private Long costItemId;

    /**
     * 成本项名称快照
     */
    private String costItemName;

    /**
     * 成本来源，参见 {@link com.muzhi.minierp.enums.OrderEnum.CostSource}
     */
    private String source;

    /**
     * 采购来源采购单 ID
     */
    private Long purchaseOrderId;

    /**
     * 成本金额，两位小数
     */
    private BigDecimal amount;

    /**
     * 成本发生时间
     */
    private OffsetDateTime occurredAt;

    /**
     * 成本备注
     */
    private String remark;
}
