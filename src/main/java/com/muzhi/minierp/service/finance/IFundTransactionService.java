package com.muzhi.minierp.service.finance;

import com.muzhi.minierp.entity.finance.FundTransaction;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 公司 CNY 资金来源及处理结果，仅 POSTED 为资金流水，已入账记录只追加更正 服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
public interface IFundTransactionService extends IService<FundTransaction> {

}
