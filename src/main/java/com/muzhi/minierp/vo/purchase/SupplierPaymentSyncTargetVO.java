package com.muzhi.minierp.vo.purchase;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * <p>
 * 供应商收款资料变更时受影响的未付款单及版本校验对象。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString
public class SupplierPaymentSyncTargetVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 2975421801342651092L;

    /**
     * 统一付款单 ID。
     */
    private Long paymentId;

    /**
     * 付款单乐观锁版本。
     */
    private Integer version;

    /**
     * 付款单号。
     */
    private String paymentNumber;

    /**
     * 所属采购单 ID。
     */
    private Long purchaseOrderId;

    /**
     * 所属采购单号。
     */
    private String purchaseNumber;

    /**
     * 采购直付阶段编码。
     */
    private String paymentStage;

    /**
     * 本阶段锁定金额。
     */
    private BigDecimal amount;

    /**
     * 当前收款户名快照。
     */
    private String accountName;

    /**
     * 当前开户银行快照。
     */
    private String bankName;

    /**
     * 当前收款账号快照。
     */
    private String accountNo;
}
