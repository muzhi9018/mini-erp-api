package com.muzhi.minierp.model.sales;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * <p>
 * 问题单操作历史中记录的损失组成明细快照。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-18
 */
@Getter
@Setter
@ToString
public class ProblemLossItemSnapshot implements Serializable {

    @Serial
    private static final long serialVersionUID = 8192736451029384711L;

    /**
     * 明细主键。
     */
    private Long id;

    /**
     * 费用或损失项目说明。
     */
    private String description;

    /**
     * 人民币金额。
     */
    private BigDecimal amount;

    /**
     * 已计损来源类型，新增损失为空。
     */
    private String sourceType;

    /**
     * 已计损来源主键，新增损失为空。
     */
    private Long sourceId;

    /**
     * 展示顺序。
     */
    private Integer sortOrder;
}
