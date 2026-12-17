package com.muzhi.minierp.service.finance;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.muzhi.minierp.entity.finance.PaymentOrder;
import com.muzhi.minierp.vo.finance.PaymentOrderExecuteVO;
import com.muzhi.minierp.vo.finance.PaymentOrderStatVO;
import com.muzhi.minierp.vo.finance.PaymentOrderVO;
import com.muzhi.minierp.vo.finance.PurchasePayableStatVO;
import com.muzhi.minierp.vo.finance.PurchasePayableVO;
import com.muzhi.minierp.vo.purchase.PurchaseChangeVO;

/**
 * <p>
 * 统一付款单查询、分笔执行、结果待核对及资金流水回查服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
public interface IPaymentOrderService extends IService<PaymentOrder> {

    /**
     * 分页查询统一付款单，支持来源类型、页签、采购阶段及执行状态筛选。
     */
    IPage<PaymentOrderVO> list(PaymentOrderVO query, Integer pageNum, Integer pageSize);

    /**
     * 按与列表相同的筛选条件统计各执行状态数量与金额。
     */
    PaymentOrderStatVO stat(PaymentOrderVO query);

    /**
     * 读取单张统一付款单详情及全部公司资金执行、退回与更正记录。
     */
    PaymentOrderVO detail(Long id);

    /**
     * 执行付款（支持分笔实付），复用 F1 统一记账，仅实付才扣减余额并核销应付。
     */
    PaymentOrderVO execute(PaymentOrderExecuteVO form);

    /**
     * 登记银行结果待核对交易，不扣减余额，阻止重付、采购变更及采购取消。
     */
    PaymentOrderVO recordUnknown(PaymentOrderExecuteVO form);

    /**
     * 核实银行结果待核对交易实际成功，按原账户、原金额和原发生时间补记一次。
     */
    PaymentOrderVO confirmUnknownSuccess(PaymentOrderExecuteVO form);

    /**
     * 核实银行结果待核对交易未扣款，转为 FAILED 后允许分配新执行 ID 重试。
     */
    PaymentOrderVO confirmUnknownFailed(PaymentOrderExecuteVO form);

    /**
     * 分页查询单张付款单的操作与执行留痕。
     */
    IPage<PurchaseChangeVO> changes(Long paymentId, Integer pageNum, Integer pageSize);

    /**
     * 分页查询采购货款供应商应付聚合列表（采购货款页签）。
     */
    IPage<PurchasePayableVO> listPayables(PurchasePayableVO query, Integer pageNum, Integer pageSize);

    /**
     * 按与应付列表相同筛选条件统计供应商应付金额及未结清笔数。
     */
    PurchasePayableStatVO statPayables(PurchasePayableVO query);

    /**
     * 按采购单 ID 读取供应商应付聚合详情及当前可执行供应商阶段付款单。
     */
    PurchasePayableVO payableDetail(Long purchaseOrderId);
}
