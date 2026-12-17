package com.muzhi.minierp.service.finance.impl;

import com.muzhi.minierp.entity.finance.SalesPayroll;
import com.muzhi.minierp.mapper.finance.SalesPayrollMapper;
import com.muzhi.minierp.service.finance.ISalesPayrollService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 销售员工资发放单，复核通过后按 PAYROLL 关联统一付款单，零应发无需付款 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Service
public class SalesPayrollServiceImpl extends ServiceImpl<SalesPayrollMapper, SalesPayroll> implements ISalesPayrollService {

}
