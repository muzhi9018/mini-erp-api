package com.muzhi.minierp.service.finance;

import com.muzhi.minierp.entity.finance.OrderCompletion;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 订单财务完结记录，保存结算、参考汇率来源及确认时的成本与利润结果，每单唯一且不可覆盖 服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
public interface IOrderCompletionService extends IService<OrderCompletion> {

}
