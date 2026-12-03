package com.muzhi.minierp.mapper.finance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.muzhi.minierp.entity.finance.PaymentAccount;

/**
 * <p>
 * 财务维护的收款账户配置，停用后不能用于新收款，历史收款保留当时的账户快照 Mapper 接口
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
public interface PaymentAccountMapper extends BaseMapper<PaymentAccount> {

}
