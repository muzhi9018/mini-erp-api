package com.muzhi.minierp.vo.finance;

import com.muzhi.minierp.entity.finance.CompanyAccountReconciliation;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * 公司账户余额核对预览、保存及历史查询共用模型。
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = CompanyAccountReconciliation.class, convertGenerate = false)
public class CompanyAccountReconciliationVO extends CompanyAccountReconciliation {

    @Serial
    private static final long serialVersionUID = -6877121104246402536L;

    /**
     * 差额，等于银行余额减同期账面余额，仅读取时计算
     */
    private BigDecimal differenceAmount;
}
