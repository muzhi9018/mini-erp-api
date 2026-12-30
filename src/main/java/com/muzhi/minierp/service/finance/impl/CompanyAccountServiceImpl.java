package com.muzhi.minierp.service.finance.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.muzhi.minierp.entity.finance.CompanyAccount;
import com.muzhi.minierp.entity.finance.CompanyAccountChange;
import com.muzhi.minierp.enums.CurrencyEnum;
import com.muzhi.minierp.enums.FinanceEnum;
import com.muzhi.minierp.enums.HttpStatus;
import com.muzhi.minierp.enums.OrderEnum;
import com.muzhi.minierp.mapper.finance.CompanyAccountChangeMapper;
import com.muzhi.minierp.mapper.finance.CompanyAccountMapper;
import com.muzhi.minierp.mapper.finance.CompanyAccountOpeningMapper;
import com.muzhi.minierp.model.finance.AccountPostingState;
import com.muzhi.minierp.model.finance.CompanyAccountSnapshot;
import com.muzhi.minierp.security.SecurityUtils;
import com.muzhi.minierp.service.finance.ICompanyAccountChangeService;
import com.muzhi.minierp.service.finance.ICompanyAccountService;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.finance.CompanyAccountBalanceSummaryVO;
import com.muzhi.minierp.vo.finance.CompanyAccountBalanceVO;
import com.muzhi.minierp.vo.finance.CompanyAccountVO;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * <p>
 * 公司 CNY 资金账户资料、启停、用途选项及账面余额查询服务。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Service
@RequiredArgsConstructor
public class CompanyAccountServiceImpl extends ServiceImpl<CompanyAccountMapper, CompanyAccount>
        implements ICompanyAccountService {

    private final ICompanyAccountChangeService companyAccountChangeService;

    private final CompanyAccountChangeMapper companyAccountChangeMapper;

    private final CompanyAccountOpeningMapper companyAccountOpeningMapper;

    @Override
    public IPage<CompanyAccountVO> listByPage(CompanyAccountVO query, Integer pageNum, Integer pageSize) {
        this.requireReadAuthority();
        if (query == null) {
            query = new CompanyAccountVO();
        }
        LambdaQueryWrapper<CompanyAccount> criteria = Wrappers.lambdaQuery();
        String title = StringUtils.trimToNull(query.getTitle());
        if (title != null) {
            criteria.apply("title ILIKE CONCAT('%', {0}, '%')", title);
        }
        String accountNo = StringUtils.trimToNull(query.getAccountNo());
        if (accountNo != null) {
            criteria.apply("account_no ILIKE CONCAT('%', {0}, '%')", accountNo);
        }
        String accountName = StringUtils.trimToNull(query.getAccountName());
        if (accountName != null) {
            criteria.apply("account_name ILIKE CONCAT('%', {0}, '%')", accountName);
        }
        String bankName = StringUtils.trimToNull(query.getBankName());
        if (bankName != null) {
            criteria.apply("bank_name ILIKE CONCAT('%', {0}, '%')", bankName);
        }
        criteria.eq(query.getPurpose() != null, CompanyAccount::getPurpose, query.getPurpose());
        criteria.eq(query.getStatus() != null, CompanyAccount::getStatus, query.getStatus());
        if (query.getOpened() != null) {
            String openedExists = "SELECT 1 FROM company_account_opening o "
                    + "WHERE o.account_id = company_account.id AND o.is_deleted = false";
            if (query.getOpened()) {
                criteria.exists(openedExists);
            } else {
                criteria.notExists(openedExists);
            }
        }
        criteria.orderByDesc(CompanyAccount::getGmtModified, CompanyAccount::getId);
        Page<CompanyAccount> page = new Page<>(pageNum, pageSize);
        Page<CompanyAccount> result = super.baseMapper.selectPage(page, criteria);
        List<Long> accountIds = result.getRecords().stream().map(CompanyAccount::getId).toList();
        Map<Long, CompanyAccountBalanceVO> states = this.balanceStates(accountIds);
        boolean includeBalance = this.canViewBalance();
        List<CompanyAccountVO> views = new ArrayList<>();
        for (CompanyAccount account : result.getRecords()) {
            CompanyAccountVO view = BeanConvertUtils.convert(account, CompanyAccountVO.class);
            this.applyBalanceState(view, states.get(account.getId()), includeBalance);
            views.add(view);
        }
        Page<CompanyAccountVO> viewPage = new Page<>(pageNum, pageSize, result.getTotal());
        viewPage.setRecords(views);
        return viewPage;
    }

    @Override
    public CompanyAccountVO detail(Long id) {
        this.requireReadAuthority();
        return this.view(id);
    }

    private CompanyAccountVO view(Long id) {
        CompanyAccount account = this.load(id);
        CompanyAccountVO view = BeanConvertUtils.convert(account, CompanyAccountVO.class);
        List<Long> accountIds = List.of(account.getId());
        Map<Long, CompanyAccountBalanceVO> states = this.balanceStates(accountIds);
        this.applyBalanceState(view, states.get(account.getId()), this.canViewBalance());
        return view;
    }

    @Override
    public List<CompanyAccountVO> options(FinanceEnum.AccountPurpose purpose) {
        boolean allowed = SecurityUtils.hasAuthority("finance-manager:company-account:query")
                || SecurityUtils.hasAuthority("finance-manager:company-account:balance-query")
                || SecurityUtils.hasAuthority("finance-manager:company-account:reconciliation")
                || SecurityUtils.hasAuthority("finance-manager:fund-transaction:query");
        if (!allowed) {
            throw new AccessDeniedException(HttpStatus.FORBIDDEN.getI18nCode());
        }
        Assert.isNull(purpose, "finance.company-account.purpose-invalid", "账户用途必须为仅收款、仅付款或收支两用");
        List<CompanyAccountVO> accounts = super.baseMapper.selectOptions(purpose.getCode());
        boolean profileAllowed = SecurityUtils.hasAuthority("finance-manager:company-account:query");
        List<CompanyAccountVO> views = new ArrayList<>();
        for (CompanyAccountVO account : accounts) {
            if (profileAllowed) {
                account.setCutoffAt(null);
                account.setOpeningBalance(null);
                account.setBookBalance(null);
                views.add(account);
                continue;
            }
            CompanyAccountVO minimal = new CompanyAccountVO();
            minimal.setId(account.getId());
            minimal.setTitle(account.getTitle());
            minimal.setOpened(account.getOpened());
            views.add(minimal);
        }
        return views;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CompanyAccountVO create(CompanyAccountVO form) {
        SecurityUtils.requireFinanceRole();
        CompanyAccount account = new CompanyAccount();
        account.setId(IdWorker.getId());
        this.applyFields(account, form);
        account.setCurrency(CurrencyEnum.CNY.getCode());
        account.setStatus(OrderEnum.ConfigStatus.ENABLED.getCode());
        account.setVersion(0);
        account.setIsDeleted(false);
        super.baseMapper.insert(account);
        companyAccountChangeService.append(account);
        return this.view(account.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CompanyAccountVO update(CompanyAccountVO form) {
        SecurityUtils.requireFinanceRole();
        CompanyAccount account = this.requireVersioned(form.getId(), form.getVersion());
        this.applyFields(account, form);
        this.saveVersioned(account);
        CompanyAccount saved = this.load(account.getId());
        companyAccountChangeService.append(saved);
        return this.view(saved.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CompanyAccountVO changeStatus(CompanyAccountVO form) {
        SecurityUtils.requireFinanceRole();
        CompanyAccount account = this.requireVersioned(form.getId(), form.getVersion());
        OrderEnum.ConfigStatus status = OrderEnum.ConfigStatus.ofCode(form.getStatus());
        Assert.isNull(status, "finance.status-invalid", "状态必须为 ENABLED 或 DISABLED");
        boolean unchanged = Objects.equals(account.getStatus(), status.getCode());
        Assert.isTrue(unchanged, "finance.company-account.status-unchanged", "账户已是目标状态，请重新读取后确认");
        account.setStatus(status.getCode());
        this.saveStatusVersioned(account);
        CompanyAccount saved = this.load(account.getId());
        companyAccountChangeService.append(saved);
        return this.view(saved.getId());
    }

    @Override
    public CompanyAccountBalanceVO balance(Long accountId) {
        this.requireBalanceAuthority();
        CompanyAccount account = this.load(accountId);
        List<Long> accountIds = List.of(account.getId());
        Map<Long, CompanyAccountBalanceVO> states = this.balanceStates(accountIds);
        CompanyAccountBalanceVO state = states.get(account.getId());
        Assert.isNull(state, "finance.company-account.not-found", "公司账户不存在或已删除");
        return state;
    }

    @Override
    public CompanyAccountBalanceSummaryVO balanceSummary() {
        this.requireBalanceAuthority();
        List<CompanyAccountBalanceVO> states = super.baseMapper.selectBalances(null);
        BigDecimal total = BigDecimal.ZERO;
        int openedCount = 0;
        for (CompanyAccountBalanceVO state : states) {
            if (!Boolean.TRUE.equals(state.getOpened())) {
                continue;
            }
            openedCount++;
            if (state.getBookBalance() != null) {
                total = total.add(state.getBookBalance());
            }
        }
        CompanyAccountBalanceSummaryVO summary = new CompanyAccountBalanceSummaryVO();
        summary.setTotalBalance(total);
        summary.setAccountCount(states.size());
        summary.setOpenedCount(openedCount);
        summary.setAccounts(states);
        return summary;
    }

    @Override
    public CompanyAccount requireUsableInflowAccount(Long accountId, Integer expectedVersion,
            OffsetDateTime occurredAt, boolean lock) {
        CompanyAccount account = lock
                ? super.baseMapper.selectForUpdate(accountId)
                : super.baseMapper.selectById(accountId);
        Assert.isNull(account, "finance.company-account.not-found", "公司账户不存在或已删除");
        boolean currencyInvalid = !CurrencyEnum.CNY.getCode().equals(account.getCurrency());
        Assert.isTrue(currencyInvalid, "order.completion.account-currency-invalid",
                "公司入账账户币种必须为 CNY");
        Assert.isTrue(!this.isEnabled(account), "order.completion.account-disabled",
                "公司入账账户已停用，请选择其他账户");
        Assert.isTrue(!this.allowsPurpose(account, true), "order.completion.account-purpose-invalid",
                "公司入账账户用途不允许收款");
        if (expectedVersion != null) {
            boolean versionConflict = !Objects.equals(account.getVersion(), expectedVersion);
            Assert.isTrue(versionConflict, "order.completion.account-version-conflict",
                    "公司账户资料已更新，请重新读取后确认");
        }
        AccountPostingState state = this.requireOpenedState(accountId);
        Assert.isTrue(!this.isAfterOpening(state, occurredAt),
                "order.completion.settled-before-opening",
                "实际结算时间必须晚于公司账户启账截止时点");
        return account;
    }

    @Override
    public CompanyAccountSnapshot snapshot(Long accountId, Integer accountVersion) {
        if (accountId == null || accountVersion == null) {
            return null;
        }
        LambdaQueryWrapper<CompanyAccountChange> query = Wrappers.lambdaQuery();
        query.eq(CompanyAccountChange::getAccountId, accountId);
        query.eq(CompanyAccountChange::getAccountVersion, accountVersion);
        query.last("LIMIT 1");
        CompanyAccountChange change = companyAccountChangeMapper.selectOne(query);
        return change == null ? null : change.getAfterData();
    }

    @Override
    public Map<Long, Map<Integer, String>> accountTitleMap(Collection<Long> accountIds) {
        if (accountIds == null || accountIds.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = accountIds.stream().filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        Map<Long, Map<Integer, String>> result = new HashMap<>();
        LambdaQueryWrapper<CompanyAccountChange> changeQuery = Wrappers.lambdaQuery();
        changeQuery.in(CompanyAccountChange::getAccountId, ids);
        List<CompanyAccountChange> changes = companyAccountChangeMapper.selectList(changeQuery);
        for (CompanyAccountChange change : changes) {
            CompanyAccountSnapshot data = change.getAfterData();
            if (data != null && data.getTitle() != null) {
                result.computeIfAbsent(change.getAccountId(), key -> new HashMap<>())
                        .put(change.getAccountVersion(), data.getTitle());
            }
        }
        List<CompanyAccount> accounts = super.baseMapper.selectByIds(ids);
        for (CompanyAccount account : accounts) {
            if (account.getTitle() != null) {
                result.computeIfAbsent(account.getId(), key -> new HashMap<>())
                        .put(null, account.getTitle());
            }
        }
        return result;
    }

    @Override
    public Map<Long, CompanyAccount> lockAccounts(List<Long> accountIds) {
        List<Long> ordered = accountIds.stream().filter(Objects::nonNull).distinct().sorted().toList();
        Assert.isEmpty(ordered, "finance.fund.account-required", "请选择公司账户");
        Map<Long, CompanyAccount> accounts = new LinkedHashMap<>();
        for (Long accountId : ordered) {
            CompanyAccount account = super.baseMapper.selectForUpdate(accountId);
            Assert.isNull(account, "finance.company-account.not-found", "公司账户不存在或已删除");
            accounts.put(accountId, account);
        }
        return accounts;
    }

    @Override
    public AccountPostingState requireOpenedState(Long accountId) {
        AccountPostingState state = companyAccountOpeningMapper.selectPostingState(accountId);
        Assert.isNull(state, "finance.company-account.not-opened", "公司账户尚未启账，请先确认期初");
        return state;
    }

    @Override
    public void requireEnabledForPosting(CompanyAccount account) {
        Assert.isTrue(!this.isEnabled(account), "finance.fund.account-disabled",
                "公司账户已停用，请选择其他账户");
    }

    @Override
    public void requirePurposeForPosting(CompanyAccount account, boolean inflow) {
        Assert.isTrue(!this.allowsPurpose(account, inflow), "finance.company-account.purpose-mismatch",
                "公司账户用途与本次收付方向不符");
    }

    @Override
    public void requireAfterOpeningForPosting(AccountPostingState state, OffsetDateTime occurredAt) {
        Assert.isTrue(!this.isAfterOpening(state, occurredAt), "finance.fund.occurred-at-before-opening",
                "实际发生时间必须晚于启账截止时点");
    }

    private Map<Long, CompanyAccountBalanceVO> balanceStates(List<Long> accountIds) {
        Map<Long, CompanyAccountBalanceVO> states = new HashMap<>();
        if (accountIds.isEmpty()) {
            return states;
        }
        List<CompanyAccountBalanceVO> balances = super.baseMapper.selectBalances(accountIds);
        for (CompanyAccountBalanceVO balance : balances) {
            states.put(balance.getAccountId(), balance);
        }
        return states;
    }

    private void applyBalanceState(CompanyAccountVO view, CompanyAccountBalanceVO state, boolean includeBalance) {
        if (state == null) {
            view.setOpened(false);
            view.setBookBalance(null);
            return;
        }
        boolean opened = Boolean.TRUE.equals(state.getOpened());
        view.setOpened(opened);
        view.setCutoffAt(state.getCutoffAt());
        view.setOpeningBalance(includeBalance && opened ? state.getOpeningBalance() : null);
        view.setBookBalance(includeBalance && opened ? state.getBookBalance() : null);
    }

    private boolean canViewBalance() {
        return SecurityUtils.hasAuthority("finance-manager:company-account:balance-query");
    }

    private boolean isEnabled(CompanyAccount account) {
        return OrderEnum.ConfigStatus.ENABLED.getCode().equals(account.getStatus());
    }

    private boolean allowsPurpose(CompanyAccount account, boolean inflow) {
        FinanceEnum.AccountPurpose purpose = FinanceEnum.AccountPurpose.ofCode(account.getPurpose());
        return purpose != null && (inflow ? purpose.allowsInflow() : purpose.allowsOutflow());
    }

    private boolean isAfterOpening(AccountPostingState state, OffsetDateTime occurredAt) {
        return occurredAt.isAfter(state.getCutoffAt());
    }

    private void requireReadAuthority() {
        boolean allowed = SecurityUtils.hasAuthority("finance-manager:company-account:query")
                || SecurityUtils.hasAuthority("finance-manager:company-account:balance-query");
        if (!allowed) {
            throw new AccessDeniedException(HttpStatus.FORBIDDEN.getI18nCode());
        }
    }

    private void requireBalanceAuthority() {
        if (!this.canViewBalance()) {
            throw new AccessDeniedException(HttpStatus.FORBIDDEN.getI18nCode());
        }
    }

    private CompanyAccount requireVersioned(Long id, Integer version) {
        CompanyAccount account = this.load(id);
        boolean conflict = !Objects.equals(account.getVersion(), version);
        Assert.isTrue(conflict, "finance.company-account.version-conflict", "账户资料已更新，请重新读取后确认");
        return account;
    }

    private CompanyAccount load(Long id) {
        CompanyAccount account = super.baseMapper.selectById(id);
        Assert.isNull(account, "finance.company-account.not-found", "公司账户不存在或已删除");
        return account;
    }

    private void applyFields(CompanyAccount account, CompanyAccountVO form) {
        Assert.isNull(form, "finance.company-account.form-required", "请提交公司账户资料");
        String title = form.getTitle() == null ? null : form.getTitle().strip();
        String accountNo = form.getAccountNo() == null ? null : form.getAccountNo().strip();
        String accountName = form.getAccountName() == null ? null : form.getAccountName().strip();
        String bankName = form.getBankName() == null ? null : form.getBankName().strip();
        Assert.isEmpty(title, "finance.company-account.title-required", "请填写账户名称");
        Assert.isEmpty(accountNo, "finance.company-account.no-required", "请填写公司收款账号");
        Assert.isEmpty(accountName, "finance.company-account.name-required", "请填写开户户名");
        Assert.isEmpty(bankName, "finance.company-account.bank-required", "请填写开户银行");
        FinanceEnum.AccountPurpose purpose = FinanceEnum.AccountPurpose.ofCode(form.getPurpose());
        Assert.isNull(purpose, "finance.company-account.purpose-invalid", "账户用途必须为仅收款、仅付款或收支两用");
        boolean currencyInvalid = form.getCurrency() != null
                && !CurrencyEnum.CNY.getCode().equals(form.getCurrency());
        Assert.isTrue(currencyInvalid, "finance.company-account.currency-invalid", "公司资金账户币种固定为 CNY");
        account.setTitle(title);
        account.setAccountNo(accountNo);
        account.setAccountName(accountName);
        account.setBankCode(StringUtils.trimToNull(form.getBankCode()));
        account.setBankName(bankName);
        account.setBranchName(StringUtils.trimToNull(form.getBranchName()));
        account.setPurpose(purpose.getCode());
        account.setRemark(StringUtils.trimToNull(form.getRemark()));
    }

    /**
     * 以期望版本作为更新条件，避免并发编辑覆盖他人提交。
     */
    private void saveVersioned(CompanyAccount account) {
        LambdaUpdateWrapper<CompanyAccount> update = Wrappers.lambdaUpdate();
        update.eq(CompanyAccount::getId, account.getId());
        update.set(CompanyAccount::getTitle, account.getTitle());
        update.set(CompanyAccount::getAccountNo, account.getAccountNo());
        update.set(CompanyAccount::getAccountName, account.getAccountName());
        update.set(CompanyAccount::getBankCode, account.getBankCode());
        update.set(CompanyAccount::getBankName, account.getBankName());
        update.set(CompanyAccount::getBranchName, account.getBranchName());
        update.set(CompanyAccount::getPurpose, account.getPurpose());
        update.set(CompanyAccount::getRemark, account.getRemark());
        CompanyAccount audit = new CompanyAccount();
        audit.setVersion(account.getVersion());
        int updated = super.baseMapper.update(audit, update);
        Assert.isTrue(updated != 1, "finance.company-account.version-conflict", "账户资料已更新，请重新读取后确认");
    }

    private void saveStatusVersioned(CompanyAccount account) {
        LambdaUpdateWrapper<CompanyAccount> update = Wrappers.lambdaUpdate();
        update.eq(CompanyAccount::getId, account.getId());
        update.set(CompanyAccount::getStatus, account.getStatus());
        CompanyAccount audit = new CompanyAccount();
        audit.setVersion(account.getVersion());
        int updated = super.baseMapper.update(audit, update);
        Assert.isTrue(updated != 1, "finance.company-account.version-conflict", "账户资料已更新，请重新读取后确认");
    }
}
