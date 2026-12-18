package com.muzhi.minierp.service.finance;

import com.baomidou.mybatisplus.extension.service.IService;
import com.muzhi.minierp.entity.finance.PersonnelPayoutChange;
import com.muzhi.minierp.model.finance.PersonnelPayoutSnapshot;
import com.muzhi.minierp.vo.finance.PersonnelPayoutChangeVO;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * <p>
 * 人员发放操作历史及独立失败记录服务，只追加并按操作人请求键幂等。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public interface IPersonnelPayoutChangeService extends IService<PersonnelPayoutChange> {

    /**
     * 在当前事务内按操作人和请求键加锁并回查既有记录，摘要不一致时拒绝。
     */
    PersonnelPayoutChange lockAndCheckRequest(UUID requestId, String requestHash);

    /**
     * 在当前业务事务内追加一条成功操作历史。
     */
    PersonnelPayoutChange append(String payoutType, LocalDate payoutMonth, Long payeeId, Long payoutId,
            Integer payoutVersion, String action, PersonnelPayoutSnapshot before,
            PersonnelPayoutSnapshot after, UUID requestId, String requestHash);

    /**
     * 在独立事务内追加一条失败记录，主事务回滚不影响失败留痕。
     */
    PersonnelPayoutChange appendFailure(String payoutType, LocalDate payoutMonth, Long payeeId,
            String failureReason, String action, PersonnelPayoutSnapshot after,
            UUID requestId, String requestHash);

    /**
     * 在独立事务内追加固定的系统任务失败记录，不受当前登录身份影响。
     */
    PersonnelPayoutChange appendSystemFailure(String payoutType, LocalDate payoutMonth, Long payeeId,
            String failureReason, String action, PersonnelPayoutSnapshot after);

    /**
     * 判断某发放月是否存在系统自动任务失败记录。
     */
    boolean hasSystemGenerationFailure(String payoutType, LocalDate payoutMonth);

    /**
     * 按发放单读取全部历史和回执记录。
     */
    List<PersonnelPayoutChange> listByPayout(String payoutType, Long payoutId);

    /**
     * 判断发放单是否已存在成功实付历史。
     */
    boolean existsPaid(String payoutType, Long payoutId);

    /**
     * 读取某发放月全部失败记录。
     */
    List<PersonnelPayoutChangeVO> listFailuresByMonth(String payoutType, LocalDate payoutMonth);
}
