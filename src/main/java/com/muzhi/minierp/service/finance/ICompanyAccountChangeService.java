package com.muzhi.minierp.service.finance;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.muzhi.minierp.entity.finance.CompanyAccount;
import com.muzhi.minierp.entity.finance.CompanyAccountChange;
import com.muzhi.minierp.vo.finance.CompanyAccountChangeVO;

/**
 * <p>
 * 公司账户各版完整资料快照，创建时写第零版，编辑及启停时追加 服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
public interface ICompanyAccountChangeService extends IService<CompanyAccountChange> {

    /**
     * 在账户写事务内追加当前版本的完整资料快照。
     */
    void append(CompanyAccount account);

    /**
     * 按版本倒序查询账户资料变更历史，并补充上一版本的变更前快照。
     */
    IPage<CompanyAccountChangeVO> history(Long accountId, Integer pageNum, Integer pageSize);
}
