package com.muzhi.minierp.service.finance.impl;

import com.muzhi.minierp.entity.finance.PaymentAccount;
import com.muzhi.minierp.mapper.finance.PaymentAccountMapper;
import com.muzhi.minierp.service.finance.IPaymentAccountService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 财务维护的收款账户配置，停用后不能用于新收款，历史收款保留当时的账户快照 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
@Service
public class PaymentAccountServiceImpl extends ServiceImpl<PaymentAccountMapper, PaymentAccount> implements IPaymentAccountService {

}
