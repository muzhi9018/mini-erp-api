package com.muzhi.minierp.mapper.finance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.muzhi.minierp.entity.finance.PurchasePayment;

/**
 * <p>
 * 采购阶段付款单，报销与供应商直付共用一条应付，分笔执行复用公司资金流水 Mapper 接口
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
public interface PurchasePaymentMapper extends BaseMapper<PurchasePayment> {

}
