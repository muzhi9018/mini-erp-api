package com.muzhi.minierp.service.finance;

import com.muzhi.minierp.entity.finance.PaymentAccount;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 财务维护的收款账户配置，停用后不能用于新收款，历史收款保留当时的账户快照 服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
public interface IPaymentAccountService extends IService<PaymentAccount> {

}
