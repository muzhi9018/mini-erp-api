package com.muzhi.minierp.service.finance;

import com.baomidou.mybatisplus.extension.service.IService;
import com.muzhi.minierp.entity.finance.SalesOrderCompletion;
import com.muzhi.minierp.vo.finance.SalesOrderCompletionVO;

/**
 * <p>
 * 订单财务完结记录，保存结算、参考汇率来源及确认时的成本与利润结果，每单唯一且不可覆盖 服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
public interface ISalesOrderCompletionService extends IService<SalesOrderCompletion> {

    /**
     * 读取订单完结记录，未完结时返回空。
     */
    SalesOrderCompletionVO detail(Long orderId);

    /**
     * 在订单行锁内预览结算结果及成本、收款版本，不保存。
     */
    SalesOrderCompletionVO preview(SalesOrderCompletionVO form);

    /**
     * 校验预览版本后确认完结，同时保存结算、成本快照、利润和订单状态。
     */
    SalesOrderCompletionVO complete(SalesOrderCompletionVO form);
}
