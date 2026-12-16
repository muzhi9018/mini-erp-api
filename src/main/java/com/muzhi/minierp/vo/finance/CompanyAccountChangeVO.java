package com.muzhi.minierp.vo.finance;

import com.muzhi.minierp.entity.finance.CompanyAccountChange;
import com.muzhi.minierp.model.finance.CompanyAccountSnapshot;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 公司账户资料变更历史，补充上一版本的变更前快照。
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = CompanyAccountChange.class, convertGenerate = false)
public class CompanyAccountChangeVO extends CompanyAccountChange {

    @Serial
    private static final long serialVersionUID = -2287838178194323569L;

    /**
     * 变更前完整资料快照，版本 0 创建记录为空
     */
    private CompanyAccountSnapshot beforeData;
}
