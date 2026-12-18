package com.muzhi.minierp.service.sales;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.muzhi.minierp.entity.sales.SalesOrderProblem;
import com.muzhi.minierp.model.sales.ProblemOrderLockContext;
import com.muzhi.minierp.vo.finance.PaymentOrderVO;
import com.muzhi.minierp.vo.sales.ProblemCompensationPaymentVO;
import com.muzhi.minierp.vo.sales.ProblemOrderOptionVO;
import com.muzhi.minierp.vo.sales.SalesOrderProblemActionVO;
import com.muzhi.minierp.vo.sales.SalesOrderProblemChangeVO;
import com.muzhi.minierp.vo.sales.SalesOrderProblemConfirmVO;
import com.muzhi.minierp.vo.sales.SalesOrderProblemPaymentsVO;
import com.muzhi.minierp.vo.sales.SalesOrderProblemQueryVO;
import com.muzhi.minierp.vo.sales.SalesOrderProblemRevisionVO;
import com.muzhi.minierp.vo.sales.SalesOrderProblemStatVO;
import com.muzhi.minierp.vo.sales.SalesOrderProblemVO;

import java.util.List;

/**
 * <p>
 * 销售订单问题单管理、财务损失确认、版本变更、关闭作废与赔付安排服务类。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public interface ISalesOrderProblemService extends IService<SalesOrderProblem> {

    /**
     * 分页查询问题订单列表。
     */
    IPage<SalesOrderProblemVO> list(SalesOrderProblemQueryVO query, Integer pageNum, Integer pageSize);

    /**
     * 按与列表相同筛选及数据权限统计人民币损失、赔付及原币分币种损失。
     */
    SalesOrderProblemStatVO stat(SalesOrderProblemQueryVO query);

    /**
     * 查询问题订单完整详情。
     */
    SalesOrderProblemVO detail(Long id);

    /**
     * 分页查询问题单可关联的原销售订单（覆盖全部订单状态）。
     */
    IPage<ProblemOrderOptionVO> orderOptions(ProblemOrderOptionVO query, Integer pageNum, Integer pageSize);

    /**
     * 新建问题单（草稿或直接进入处理中）。
     */
    SalesOrderProblemVO create(SalesOrderProblemVO form);

    /**
     * 编辑问题单（首次财务确认前可更换原订单及维护草稿财务字段，确认后锁定原订单）。
     */
    SalesOrderProblemVO update(SalesOrderProblemVO form);

    /**
     * 开始或推进问题处理（DRAFT -> PROCESSING）。
     */
    SalesOrderProblemVO startProcessing(SalesOrderProblemActionVO form);

    /**
     * 补充问题处理说明及附件。
     */
    SalesOrderProblemVO supplement(SalesOrderProblemVO form);

    /**
     * 财务首次确认人民币损失、新增计损、赔付总额及例外扣成决定。
     */
    SalesOrderProblemVO confirm(SalesOrderProblemConfirmVO form);

    /**
     * 已确认后提交或更新财务变更待确认版本，保留原有效确认版本不变。
     */
    SalesOrderProblemVO submitChange(SalesOrderProblemConfirmVO form);

    /**
     * 重新确认待确认财务变更，同一事务将旧版本置为 SUPERSEDED 并使新版本生效。
     */
    SalesOrderProblemVO reconfirm(SalesOrderProblemActionVO form);

    /**
     * 关闭问题单，校验处理说明、财务确认、赔付结清、无待核对、无未确认变更且无待处理扣成。
     */
    SalesOrderProblemVO close(SalesOrderProblemActionVO form);

    /**
     * 作废问题单，校验无实付事实及无待核对交易，同事务退出有效计损并释放未执行付款额度。
     */
    SalesOrderProblemVO voidProblem(SalesOrderProblemActionVO form);

    /**
     * 查询问题单全部财务版本历史（倒序，含损失明细）。
     */
    List<SalesOrderProblemRevisionVO> revisions(Long problemId);

    /**
     * 分页查询问题单操作历史。
     */
    IPage<SalesOrderProblemChangeVO> changes(Long problemId, Integer pageNum, Integer pageSize);

    /**
     * 查询问题单关联赔付付款单、实付记录及异常进度。
     */
    SalesOrderProblemPaymentsVO payments(Long problemId);

    /**
     * 从问题单安排一笔待执行的统一赔付付款单（不扣减公司余额）。
     */
    PaymentOrderVO arrangePayment(ProblemCompensationPaymentVO form);

    /**
     * 补记先线下实际支付的同源人民币赔付，单事务生成付款单并记账一次，不重复生成待付款。
     */
    PaymentOrderVO recordOfflinePayment(ProblemCompensationPaymentVO form);

    /**
     * 按统一全局顺序加锁：sales_order -> sales_order_problem -> revisions -> COMPENSATION payment_orders。
     */
    ProblemOrderLockContext lockProblemChain(Long problemId);

    /**
     * 递增问题单乐观锁版本并返回最新记录（供统一付款执行及资金联动调用）。
     */
    SalesOrderProblem bumpProblemVersion(SalesOrderProblem problem);
}
