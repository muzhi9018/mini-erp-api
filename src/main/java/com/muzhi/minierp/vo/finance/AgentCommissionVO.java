package com.muzhi.minierp.vo.finance;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * <p>
 * 代理佣金视图，仅返回存在冻结有效代理的已入账完结记录。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AgentCommissionVO extends SalesCommissionVO {

    @Serial
    private static final long serialVersionUID = 8123490812349081234L;

    /**
     * 已纳入的代理佣金发放单 ID（原单或补发单）。
     */
    private Long payoutId;

    /**
     * 已纳入的代理佣金发放单号。
     */
    private String payoutNumber;
}
