package com.muzhi.minierp.service.finance.impl;

import com.muzhi.minierp.entity.finance.CompanyAccountReconciliation;
import com.muzhi.minierp.mapper.finance.CompanyAccountReconciliationMapper;
import com.muzhi.minierp.service.finance.ICompanyAccountReconciliationService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 公司账户时点余额核对记录，差额为银行余额减账面余额，核对不改账 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Service
public class CompanyAccountReconciliationServiceImpl extends ServiceImpl<CompanyAccountReconciliationMapper, CompanyAccountReconciliation> implements ICompanyAccountReconciliationService {

}
