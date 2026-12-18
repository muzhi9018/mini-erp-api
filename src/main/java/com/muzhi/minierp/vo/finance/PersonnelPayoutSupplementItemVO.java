package com.muzhi.minierp.vo.finance;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * <p>
 * 正向补发逐单增量请求。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
@ToString
public class PersonnelPayoutSupplementItemVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 7128930471283904108L;

    /**
     * 已正式入账的完结记录 ID。
     */
    private Long completionId;

    /**
     * 已归集来源的正向差额原明细 ID，漏计首次归集为空。
     */
    private Long originalItemId;

    /**
     * 本次补发的正增量金额，最多两位小数。
     */
    private BigDecimal amount;
}
