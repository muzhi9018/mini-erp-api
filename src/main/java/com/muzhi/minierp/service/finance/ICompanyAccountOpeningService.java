package com.muzhi.minierp.service.finance;

import com.muzhi.minierp.entity.finance.CompanyAccountOpening;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 每个公司账户仅一次确认期初，未确认时无记录，后续差额单独记账 服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
public interface ICompanyAccountOpeningService extends IService<CompanyAccountOpening> {

}
