package com.muzhi.minierp.service.finance;

import com.muzhi.minierp.entity.finance.OrderPayment;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 订单逐笔收款，保存录入来源、审核结果及当时的收款账户快照，只有已生效记录计入收齐判断 服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
public interface IOrderPaymentService extends IService<OrderPayment> {

}
