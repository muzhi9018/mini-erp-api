package com.muzhi.minierp.model.finance;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * <p>
 * 人员发放明细的操作历史快照，显式记录订单来源及冻结应得。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
@ToString
public class PersonnelPayoutItemSnapshot implements Serializable {

    @Serial
    private static final long serialVersionUID = 6128930471283904711L;

    /**
     * 已入账完结记录 ID。
     */
    private Long completionId;

    /**
     * 正向差额关联的原明细 ID，首次归集为空。
     */
    private Long originalItemId;

    /**
     * 本次归集金额。
     */
    private BigDecimal amount;

    /**
     * 订单号。
     */
    private String orderNumber;

    /**
     * 完结前冻结的订单应得金额。
     */
    private BigDecimal entitledAmount;
}
