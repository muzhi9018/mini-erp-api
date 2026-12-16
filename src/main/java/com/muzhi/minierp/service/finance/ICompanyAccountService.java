package com.muzhi.minierp.service.finance;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.muzhi.minierp.entity.finance.CompanyAccount;
import com.muzhi.minierp.enums.FinanceEnum;
import com.muzhi.minierp.vo.finance.CompanyAccountBalanceSummaryVO;
import com.muzhi.minierp.vo.finance.CompanyAccountBalanceVO;
import com.muzhi.minierp.vo.finance.CompanyAccountVO;

import java.util.List;

/**
 * <p>
 * 公司内部人民币资金账户，独立于服务商收款账户 payment_account 服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
public interface ICompanyAccountService extends IService<CompanyAccount> {

    /**
     * 分页查询公司账户资料及启账状态，按余额查询权限决定是否返回当前账面余额。
     */
    IPage<CompanyAccountVO> listByPage(CompanyAccountVO query, Integer pageNum, Integer pageSize);

    /**
     * 读取公司账户详情、启账状态及授权可见的当前账面余额。
     */
    CompanyAccountVO detail(Long id);

    /**
     * 读取指定收付用途下启用且已启账的可选账户。
     */
    List<CompanyAccountVO> options(FinanceEnum.AccountPurpose purpose);

    /**
     * 新增启用且已启账状态为未启账的公司 CNY 账户，写入第零版资料快照。
     */
    CompanyAccountVO create(CompanyAccountVO form);

    /**
     * 按期望版本修改账户资料，写入新版本完整快照。
     */
    CompanyAccountVO update(CompanyAccountVO form);

    /**
     * 按期望版本启用或停用账户，写入新版本完整快照。
     */
    CompanyAccountVO changeStatus(CompanyAccountVO form);

    /**
     * 读取单个账户当前账面余额，未启账时明确返回未启账状态。
     */
    CompanyAccountBalanceVO balance(Long accountId);

    /**
     * 汇总全部未删除公司账户的账面余额。
     */
    CompanyAccountBalanceSummaryVO balanceSummary();
}
