package com.muzhi.minierp.vo.purchase;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * <p>
 * 供应商收款资料变更同步预览结果。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString
public class SupplierSyncPreviewVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 4192837461092837461L;

    private Long supplierId;

    private Integer supplierVersion;

    /**
     * 本次修改是否改变收款户名、开户银行或收款账号。
     */
    private Boolean paymentAccountChanged;

    private String oldAccountName;

    private String oldBankName;

    private String oldAccountNo;

    private String newAccountName;

    private String newBankName;

    private String newAccountNo;

    /**
     * 可同步的有效、从未实付且无待核对结果的供应商付款单。
     */
    private List<SupplierPaymentSyncTargetVO> affectedPayments;
}
