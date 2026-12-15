package com.muzhi.minierp.service.finance.impl;

import com.muzhi.minierp.entity.finance.FundTransaction;
import com.muzhi.minierp.mapper.finance.FundTransactionMapper;
import com.muzhi.minierp.service.finance.IFundTransactionService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 公司 CNY 资金来源及处理结果，仅 POSTED 为资金流水，已入账记录只追加更正 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Service
public class FundTransactionServiceImpl extends ServiceImpl<FundTransactionMapper, FundTransaction> implements IFundTransactionService {

}
