package com.muzhi.minierp.service.finance;

import com.muzhi.minierp.entity.finance.SalesOrderPostingFailure;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.muzhi.minierp.vo.finance.SalesOrderPostingFailureVO;

/**
 * <p>
 * 手动或自动入账失败后独立事务追加失败历史，不产生资金流水，成功结果见原收入流水。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public interface ISalesOrderPostingFailureService extends IService<SalesOrderPostingFailure> {

    /**
     * 在独立事务中追加真实入账失败记录，不随主入账事务回滚。
     */
    void record(Long completionId, Integer completionVersion, Long userId,
            String roleCode, String failureReason);

    /**
     * 按完结记录分页读取失败历史，按时间及 ID 倒序。
     */
    IPage<SalesOrderPostingFailureVO> listByCompletion(Long completionId,
            Integer pageNum, Integer pageSize);

    /**
     * 判断指定完结记录是否存在失败历史。
     */
    boolean existsByCompletion(Long completionId);

    /**
     * 读取指定完结记录最近一次失败。
     */
    SalesOrderPostingFailureVO latestByCompletion(Long completionId);

}
