package com.muzhi.minierp.service.finance;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.muzhi.minierp.entity.finance.CompanyAccountReconciliation;
import com.muzhi.minierp.vo.finance.CompanyAccountReconciliationVO;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * <p>
 * 公司账户时点余额核对记录，差额为银行余额减账面余额，核对不改账 服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
public interface ICompanyAccountReconciliationService extends IService<CompanyAccountReconciliation> {

    /**
     * 预览指定时点的同期账面余额，可选计算与银行余额的差额，不保存记录。
     */
    CompanyAccountReconciliationVO preview(Long accountId, OffsetDateTime checkedAt, BigDecimal bankBalance);

    /**
     * 在账户锁内保存核对时点、已见最大流水序号、账面与银行余额及差异说明。
     */
    CompanyAccountReconciliationVO save(CompanyAccountReconciliationVO form);

    /**
     * 分页查询账户历史余额核对记录，按核对时点倒序。
     */
    IPage<CompanyAccountReconciliationVO> list(Long accountId, Integer pageNum, Integer pageSize);
}
