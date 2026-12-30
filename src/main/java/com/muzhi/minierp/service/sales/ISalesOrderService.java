package com.muzhi.minierp.service.sales;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.muzhi.minierp.entity.sales.SalesOrder;
import com.muzhi.minierp.vo.sales.SalesOrderChangeVO;
import com.muzhi.minierp.vo.sales.SalesOrderStatVO;
import com.muzhi.minierp.vo.sales.SalesOrderVO;

/**
 * <p>
 * 正式销售订单，保存归属、下单时代理及比例快照、客户收货、成交与开票结果 服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
public interface ISalesOrderService extends IService<SalesOrder> {

    /**
     * 正式保存订单，直接建单与报价转单按来源读取不同成交内容。
     */
    SalesOrderVO create(SalesOrderVO form);

    /**
     * 按权限和筛选分页查询订单，附带同币种已生效及待审核收款合计。
     */
    IPage<SalesOrderVO> list(SalesOrderVO query, Integer pageNum, Integer pageSize);

    /**
     * 按与订单列表相同的权限和筛选条件汇总各状态及入账进度数量。
     */
    SalesOrderStatVO stat(SalesOrderVO query);

    /**
     * 读取授权范围内的订单详情，系统商品行带出历史快照。
     */
    SalesOrderVO detail(Long id);

    /**
     * 在事务内锁定授权范围内的订单，供收款、成本和完结复核最新状态。
     */
    SalesOrder lockOrder(Long id);

    /**
     * 读取当前账号有权查看的订单，无权或不存在按查无处理。
     */
    SalesOrder requireReadable(Long id);

    /**
     * 按已生效收款重新计算收款中或待完结，已完结订单不降级。
     */
    void refreshPaymentStatus(SalesOrder order);

    /**
     * 返回当前有效销售及代理归属预览。
     */
    SalesOrderVO previewOwnership();

    /**
     * 取消未完结订单并原子作废收款。
     */
    SalesOrderVO cancel(SalesOrderVO form);

    /**
     * 按订单版本维护订单或所属商品行备注。
     */
    SalesOrderVO updateRemark(SalesOrderVO form);

    /**
     * 按当前订单范围查询变更历史。
     */
    IPage<SalesOrderChangeVO> history(Long orderId, Integer pageNum, Integer pageSize);
}
