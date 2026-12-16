package com.muzhi.minierp.service.finance.impl;

import com.muzhi.minierp.entity.finance.PurchasePayable;
import com.muzhi.minierp.mapper.finance.PurchasePayableMapper;
import com.muzhi.minierp.service.finance.IPurchasePayableService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 每张采购一条全额供应商应付，核销取关联付款的实际净额 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Service
public class PurchasePayableServiceImpl extends ServiceImpl<PurchasePayableMapper, PurchasePayable> implements IPurchasePayableService {

}
