package com.muzhi.minierp.vo.finance;

import com.muzhi.minierp.entity.finance.CompanyAccount;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * 公司 CNY 资金账户新增、修改、启停、列表及详情共用模型。
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = CompanyAccount.class, convertGenerate = false)
public class CompanyAccountVO extends CompanyAccount {

    @Serial
    private static final long serialVersionUID = 7421988647338901320L;

    /**
     * 是否已确认期初，未启账为 false，与期初余额为零明确区分
     */
    private Boolean opened;

    /**
     * 启账截止时点，未启账为空
     */
    private OffsetDateTime cutoffAt;

    /**
     * 核定或调整后的期初余额，未启账为空
     */
    private BigDecimal openingBalance;

    /**
     * 当前账面余额，仅具有余额查询权限时返回，未启账时为空
     */
    private BigDecimal bookBalance;
}
