package com.muzhi.minierp.service.finance.impl;

import com.muzhi.minierp.entity.finance.CompanyAccount;
import com.muzhi.minierp.mapper.finance.CompanyAccountMapper;
import com.muzhi.minierp.service.finance.ICompanyAccountService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 公司内部人民币资金账户，独立于服务商收款账户 payment_account 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Service
public class CompanyAccountServiceImpl extends ServiceImpl<CompanyAccountMapper, CompanyAccount> implements ICompanyAccountService {

}
