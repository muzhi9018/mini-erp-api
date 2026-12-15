package com.muzhi.minierp.mapper.finance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.muzhi.minierp.entity.finance.CompanyAccountOpening;

/**
 * <p>
 * 每个公司账户仅一次确认期初，未确认时无记录，后续差额单独记账 Mapper 接口
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
public interface CompanyAccountOpeningMapper extends BaseMapper<CompanyAccountOpening> {

}
