package com.muzhi.minierp.service.sales;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.muzhi.minierp.entity.sales.SalesOrderProblemChange;
import com.muzhi.minierp.enums.ProblemEnum;
import com.muzhi.minierp.model.sales.ProblemChangeSnapshot;
import com.muzhi.minierp.vo.sales.SalesOrderProblemChangeVO;

import java.util.UUID;

/**
 * <p>
 * 问题单操作历史与幂等请求校验服务类。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public interface ISalesOrderProblemChangeService extends IService<SalesOrderProblemChange> {

    /**
     * 锁定当前账号与请求键并校验幂等重放，同键不同内容直接拒绝。
     */
    SalesOrderProblemChange lockAndCheckRequest(UUID requestId, String requestHash);

    /**
     * 按问题单新版本追加一条不可覆盖的操作历史。
     */
    SalesOrderProblemChange append(Long problemId, Integer problemVersion, Long revisionId,
            ProblemEnum.ChangeAction action, ProblemChangeSnapshot beforeData, ProblemChangeSnapshot afterData,
            UUID requestId, String requestHash);

    /**
     * 分页查询指定问题单的操作历史，按权限决定是否展示收款银行资料。
     */
    IPage<SalesOrderProblemChangeVO> listByProblem(Long problemId, Integer pageNum, Integer pageSize,
            boolean includeBankDetails);

    /**
     * 分页查询与指定赔付付款单相关的问题单操作及实付留痕。
     */
    IPage<SalesOrderProblemChange> listByPayment(Long problemId, Long paymentOrderId, Integer pageNum, Integer pageSize);
}
