package com.muzhi.minierp.service.finance;

import com.muzhi.minierp.entity.finance.FundTransaction;
import com.muzhi.minierp.model.finance.CorrectionPosting;
import com.muzhi.minierp.model.finance.FundTransactionCorrection;
import com.muzhi.minierp.model.finance.OpeningAdjustmentPosting;
import com.muzhi.minierp.model.finance.OrderSettlementPosting;
import com.muzhi.minierp.model.finance.PaymentPosting;
import com.muzhi.minierp.model.finance.RefundPosting;
import com.muzhi.minierp.model.finance.UnknownPaymentPosting;

/**
 * <p>
 * 统一资金记账服务，供 F1 业务入口及后续采购付款、订单入账、工资佣金发放和赔付接入。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
public interface IFundPostingService {

    /**
     * 订单实际 CNY 结算收入入账，来源为 sales_order_completion.id，允许零金额。
     */
    FundTransaction postOrderSettlement(OrderSettlementPosting posting);

    /**
     * 付款执行支出入账，金额以负数保存。
     */
    FundTransaction postPayment(PaymentPosting posting);

    /**
     * 工资发放支出入账，业务类型固定为 PAYROLL，金额以负数保存，不允许关联销售订单。
     */
    FundTransaction postPayroll(PaymentPosting posting);

    /**
     * 代理佣金发放支出入账，业务类型固定为 COMMISSION，金额以负数保存，不允许关联销售订单。
     */
    FundTransaction postCommission(PaymentPosting posting);

    /**
     * 期初余额留痕调整，发生时间固定为启账截止时点。
     */
    FundTransaction postOpeningAdjustment(OpeningAdjustmentPosting posting);

    /**
     * 真实 CNY 退款或退回，方向与原有效流水相反，累计不得超过可退金额。
     */
    FundTransaction postRefund(RefundPosting posting);

    /**
     * 记账冲正，只追加等额反向流水，不接受更正重记的账户、金额和发生时间字段。
     */
    FundTransactionCorrection reverse(CorrectionPosting posting);

    /**
     * 记账更正重记，同事务追加等额反向冲正和正确记录。
     */
    FundTransactionCorrection correct(CorrectionPosting posting);

    /**
     * 登记银行结果待核对的原交易，不产生余额变动。
     */
    FundTransaction recordUnknown(UnknownPaymentPosting posting);

    /**
     * 核实原交易成功并按原记录补记一次。
     */
    FundTransaction confirmUnknownSuccess(Long id, Integer version);

    /**
     * 核实原交易未扣款，记录失败且不产生支出。
     */
    FundTransaction confirmUnknownFailed(Long id, Integer version, String reason);
}
