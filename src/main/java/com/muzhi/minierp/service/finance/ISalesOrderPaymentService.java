package com.muzhi.minierp.service.finance;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.muzhi.minierp.entity.finance.SalesOrderPayment;
import com.muzhi.minierp.vo.finance.SalesOrderPaymentVO;

/**
 * <p>
 * 订单逐笔收款，保存录入来源、审核结果及当时的收款账户快照，只有已生效记录计入收齐判断 服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
public interface ISalesOrderPaymentService extends IService<SalesOrderPayment> {

    /**
     * 读取指定订单的全部收款，销售与财务共用同一笔记录。
     */
    IPage<SalesOrderPaymentVO> findByOrder(Long orderId, Integer pageNum, Integer pageSize);

    /**
     * 财务审核列表，按订单号、客户名称、录入人和状态筛选。
     */
    IPage<SalesOrderPaymentVO> reviewPage(SalesOrderPaymentVO query, Integer pageNum, Integer pageSize);

    /**
     * 读取单笔收款详情及凭证。
     */
    SalesOrderPaymentVO detail(Long id);

    /**
     * 录入收款，来源与初始状态由当前账号能力决定。
     */
    SalesOrderPaymentVO create(SalesOrderPaymentVO form);

    /**
     * 财务审核通过待审核收款，只累计一次。
     */
    SalesOrderPaymentVO approve(SalesOrderPaymentVO reference);

    /**
     * 财务驳回待审核收款，保留原因和原提交内容。
     */
    SalesOrderPaymentVO reject(SalesOrderPaymentVO reference);

    /**
     * 按版本修改尚未审核的收款及凭证。
     */
    SalesOrderPaymentVO updatePending(SalesOrderPaymentVO form);
}
