package com.muzhi.minierp.service.finance;

import com.muzhi.minierp.entity.finance.PurchasePayment;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 采购阶段付款单，报销与供应商直付共用一条应付，分笔执行复用公司资金流水 服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
public interface IPurchasePaymentService extends IService<PurchasePayment> {

}
