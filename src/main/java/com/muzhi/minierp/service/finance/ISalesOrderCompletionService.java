package com.muzhi.minierp.service.finance;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.muzhi.minierp.entity.finance.SalesOrderCompletion;
import com.muzhi.minierp.vo.finance.OrderCompletionEligibilityVO;
import com.muzhi.minierp.vo.finance.OrderCompletionRevisionVO;
import com.muzhi.minierp.vo.finance.OrderPostingVO;
import com.muzhi.minierp.vo.finance.SalesOrderCompletionVO;
import com.muzhi.minierp.vo.finance.SalesOrderPostingFailureVO;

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
     * 读取订单完结记录及派生入账状态，未完结时返回空。
     */
    SalesOrderCompletionVO detail(Long orderId);

    /**
     * 读取订单完结资格及全部阻断项，供前端定位收款或关联采购记录。
     */
    OrderCompletionEligibilityVO eligibility(Long orderId);

    /**
     * 在订单行锁内预览结算、账户、成本、利润及提成，不保存任何结果。
     */
    SalesOrderCompletionVO preview(SalesOrderCompletionVO form);

    /**
     * 校验预览版本后确认完结，保存待入账记录，不生成资金流水或正式计提。
     */
    SalesOrderCompletionVO complete(SalesOrderCompletionVO form);

    /**
     * 入账前修订预览，校验记录仍待入账及期望版本，不保存修改。
     */
    SalesOrderCompletionVO revisePreview(SalesOrderCompletionVO form);

    /**
     * 提交入账前修订，锁定订单及完结记录，保存快照及变更历史，不重置原计划入账时间。
     */
    SalesOrderCompletionVO revise(SalesOrderCompletionVO form);

    /**
     * 按财务权限分页查询完结记录入账前修订历史。
     */
    IPage<OrderCompletionRevisionVO> revisionHistory(Long orderId, Integer pageNum, Integer pageSize);

    /**
     * 当前财务或管理员手动入账或失败重试。
     */
    SalesOrderCompletionVO post(OrderPostingVO form);

    /**
     * 扫描到期且未入账的 F3 完结记录，使用 SYSTEM 身份逐笔独立事务处理。
     */
    void postDue();

    /**
     * 按财务权限分页查询完结记录入账失败历史。
     */
    IPage<SalesOrderPostingFailureVO> postingFailures(Long orderId, Integer pageNum, Integer pageSize);
}
