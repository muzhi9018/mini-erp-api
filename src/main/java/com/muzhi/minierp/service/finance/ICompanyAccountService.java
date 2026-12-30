package com.muzhi.minierp.service.finance;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.muzhi.minierp.entity.finance.CompanyAccount;
import com.muzhi.minierp.enums.FinanceEnum;
import com.muzhi.minierp.model.finance.AccountPostingState;
import com.muzhi.minierp.model.finance.CompanyAccountSnapshot;
import com.muzhi.minierp.vo.finance.CompanyAccountBalanceSummaryVO;
import com.muzhi.minierp.vo.finance.CompanyAccountBalanceVO;
import com.muzhi.minierp.vo.finance.CompanyAccountVO;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 公司内部人民币资金账户，独立于服务商收款账户 payment_account，
 * 负责账户资料、启停、可用性校验、资料快照及余额查询。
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

    /**
     * 校验公司 CNY 收款账户存在、启用、用途允许收款、已启账并满足资料版本及启账截止时点要求，按需加锁。
     */
    CompanyAccount requireUsableInflowAccount(Long accountId, Integer expectedVersion,
            OffsetDateTime occurredAt, boolean lock);

    /**
     * 按指定版本读取公司账户完整资料快照，供历史记录回查，不读取当前余额。
     */
    CompanyAccountSnapshot snapshot(Long accountId, Integer accountVersion);

    /**
     * 批量读取公司账户各版本快照名称及当前账户名称（版本为空键表示当前名称），供修订历史回填。
     */
    Map<Long, Map<Integer, String>> accountTitleMap(Collection<Long> accountIds);

    /**
     * 按账户 ID 升序锁定公司账户，保持统一资金记账的加锁顺序。
     */
    Map<Long, CompanyAccount> lockAccounts(List<Long> accountIds);

    /**
     * 读取已启账账户的期初、启账截止时点及当前账面状态，未启账时拒绝。
     */
    AccountPostingState requireOpenedState(Long accountId);

    /**
     * 校验已锁定账户处于启用状态，供统一资金记账使用。
     */
    void requireEnabledForPosting(CompanyAccount account);

    /**
     * 校验已锁定账户用途允许指定收付方向，供统一资金记账使用。
     */
    void requirePurposeForPosting(CompanyAccount account, boolean inflow);

    /**
     * 校验资金实际发生时间晚于账户启账截止时点，供统一资金记账使用。
     */
    void requireAfterOpeningForPosting(AccountPostingState state, OffsetDateTime occurredAt);
}
