package com.muzhi.minierp.mapper.finance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.muzhi.minierp.entity.finance.SalesPayroll;

/**
 * <p>
 * 销售员工资发放单，复核通过后按 PAYROLL 关联统一付款单，零应发无需付款 Mapper 接口
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public interface SalesPayrollMapper extends BaseMapper<SalesPayroll> {

}
