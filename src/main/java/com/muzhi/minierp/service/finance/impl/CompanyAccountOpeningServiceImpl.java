package com.muzhi.minierp.service.finance.impl;

import com.muzhi.minierp.entity.finance.CompanyAccountOpening;
import com.muzhi.minierp.mapper.finance.CompanyAccountOpeningMapper;
import com.muzhi.minierp.service.finance.ICompanyAccountOpeningService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 每个公司账户仅一次确认期初，未确认时无记录，后续差额单独记账 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Service
public class CompanyAccountOpeningServiceImpl extends ServiceImpl<CompanyAccountOpeningMapper, CompanyAccountOpening> implements ICompanyAccountOpeningService {

}
