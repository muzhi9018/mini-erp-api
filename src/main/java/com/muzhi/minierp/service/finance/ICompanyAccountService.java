package com.muzhi.minierp.service.finance;

import com.muzhi.minierp.entity.finance.CompanyAccount;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 公司内部人民币资金账户，独立于服务商收款账户 payment_account 服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
public interface ICompanyAccountService extends IService<CompanyAccount> {

}
