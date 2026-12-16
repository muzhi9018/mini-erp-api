package com.muzhi.minierp.vo.finance;

import com.muzhi.minierp.entity.finance.CompanyAccountOpening;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 公司账户启账确认及启账信息查询共用模型。
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = CompanyAccountOpening.class, convertGenerate = false)
public class CompanyAccountOpeningVO extends CompanyAccountOpening {

    @Serial
    private static final long serialVersionUID = 5422084535186201317L;

    /**
     * 是否已启账，未启账且无期初记录时为 false
     */
    private Boolean opened;
}
