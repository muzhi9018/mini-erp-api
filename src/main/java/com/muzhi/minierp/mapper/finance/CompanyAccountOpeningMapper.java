package com.muzhi.minierp.mapper.finance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.muzhi.minierp.entity.finance.CompanyAccountOpening;
import com.muzhi.minierp.model.finance.AccountPostingState;
import com.muzhi.minierp.model.finance.AccountReconciliationState;
import org.apache.ibatis.annotations.Param;

import java.time.OffsetDateTime;

/**
 * <p>
 * 每个公司账户仅一次确认期初，未确认时无记录，后续差额单独记账 Mapper 接口
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
public interface CompanyAccountOpeningMapper extends BaseMapper<CompanyAccountOpening> {

    /**
     * 锁定账户后读取期初、启账截止时点及最后一笔已入账流水余额。
     */
    AccountPostingState selectPostingState(@Param("accountId") Long accountId);

    /**
     * 读取指定核对时点的期初、当前最大流水序号及同期账面余额。
     */
    AccountReconciliationState selectReconciliationState(@Param("accountId") Long accountId,
            @Param("checkedAt") OffsetDateTime checkedAt);
}
