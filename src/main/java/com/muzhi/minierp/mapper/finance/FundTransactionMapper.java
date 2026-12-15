package com.muzhi.minierp.mapper.finance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.muzhi.minierp.entity.finance.FundTransaction;

/**
 * <p>
 * 公司 CNY 资金来源及处理结果，仅 POSTED 为资金流水，已入账记录只追加更正 Mapper 接口
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
public interface FundTransactionMapper extends BaseMapper<FundTransaction> {

}
