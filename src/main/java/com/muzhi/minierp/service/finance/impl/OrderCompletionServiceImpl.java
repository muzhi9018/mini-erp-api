package com.muzhi.minierp.service.finance.impl;

import com.muzhi.minierp.entity.finance.OrderCompletion;
import com.muzhi.minierp.mapper.finance.OrderCompletionMapper;
import com.muzhi.minierp.service.finance.IOrderCompletionService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 订单财务完结记录，保存结算、参考汇率来源及确认时的成本与利润结果，每单唯一且不可覆盖 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
@Service
public class OrderCompletionServiceImpl extends ServiceImpl<OrderCompletionMapper, OrderCompletion> implements IOrderCompletionService {

}
