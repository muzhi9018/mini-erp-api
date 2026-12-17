package com.muzhi.minierp.service.finance.impl;

import com.muzhi.minierp.entity.finance.SalesPayrollItem;
import com.muzhi.minierp.mapper.finance.SalesPayrollItemMapper;
import com.muzhi.minierp.service.finance.ISalesPayrollItemService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 销售员工资逐单来源，按已入账的完结记录归集，正向差额另行留痕 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Service
public class SalesPayrollItemServiceImpl extends ServiceImpl<SalesPayrollItemMapper, SalesPayrollItem> implements ISalesPayrollItemService {

}
