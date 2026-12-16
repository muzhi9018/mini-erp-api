package com.muzhi.minierp.service.finance.impl;

import com.muzhi.minierp.entity.finance.PurchasePayment;
import com.muzhi.minierp.mapper.finance.PurchasePaymentMapper;
import com.muzhi.minierp.service.finance.IPurchasePaymentService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 采购阶段付款单，报销与供应商直付共用一条应付，分笔执行复用公司资金流水 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Service
public class PurchasePaymentServiceImpl extends ServiceImpl<PurchasePaymentMapper, PurchasePayment> implements IPurchasePaymentService {

}
