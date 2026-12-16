package com.muzhi.minierp.service.purchase.impl;

import com.muzhi.minierp.entity.purchase.Supplier;
import com.muzhi.minierp.mapper.purchase.SupplierMapper;
import com.muzhi.minierp.service.purchase.ISupplierService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 供应商档案，允许同名或相同收款账号 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Service
public class SupplierServiceImpl extends ServiceImpl<SupplierMapper, Supplier> implements ISupplierService {

}
