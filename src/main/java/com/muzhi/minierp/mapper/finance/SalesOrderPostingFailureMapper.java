package com.muzhi.minierp.mapper.finance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.muzhi.minierp.entity.finance.SalesOrderPostingFailure;

/**
 * <p>
 * 手动或自动入账失败后独立追加，不产生资金流水，成功结果见原收入流水 Mapper 接口
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public interface SalesOrderPostingFailureMapper extends BaseMapper<SalesOrderPostingFailure> {

}
