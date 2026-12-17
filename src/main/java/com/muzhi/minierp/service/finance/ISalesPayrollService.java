package com.muzhi.minierp.service.finance;

import com.muzhi.minierp.entity.finance.SalesPayroll;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 销售员工资发放单，复核通过后按 PAYROLL 关联统一付款单，零应发无需付款 服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public interface ISalesPayrollService extends IService<SalesPayroll> {

}
