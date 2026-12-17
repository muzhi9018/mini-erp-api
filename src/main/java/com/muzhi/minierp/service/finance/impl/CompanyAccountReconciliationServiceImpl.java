package com.muzhi.minierp.service.finance.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.muzhi.minierp.entity.finance.CompanyAccount;
import com.muzhi.minierp.entity.finance.CompanyAccountReconciliation;
import com.muzhi.minierp.enums.CurrencyEnum;
import com.muzhi.minierp.enums.HttpStatus;
import com.muzhi.minierp.mapper.finance.CompanyAccountMapper;
import com.muzhi.minierp.mapper.finance.CompanyAccountOpeningMapper;
import com.muzhi.minierp.mapper.finance.CompanyAccountReconciliationMapper;
import com.muzhi.minierp.model.finance.AccountReconciliationState;
import com.muzhi.minierp.security.SecurityUtils;
import com.muzhi.minierp.service.finance.ICompanyAccountReconciliationService;
import com.muzhi.minierp.service.finance.FundTimePrecision;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.finance.CompanyAccountReconciliationVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * <p>
 * 公司账户时点余额核对预览、保存及历史查询服务，核对不改动账面余额。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Service
@RequiredArgsConstructor
public class CompanyAccountReconciliationServiceImpl extends ServiceImpl<CompanyAccountReconciliationMapper, CompanyAccountReconciliation>
        implements ICompanyAccountReconciliationService {

    private final CompanyAccountMapper companyAccountMapper;

    private final CompanyAccountOpeningMapper companyAccountOpeningMapper;

    @Override
    public CompanyAccountReconciliationVO preview(Long accountId, OffsetDateTime checkedAt, BigDecimal bankBalance) {
        this.requireReconciliationAuthority();
        Assert.isNull(accountId, "finance.reconciliation.account-required", "请指定公司账户");
        Assert.isNull(checkedAt, "finance.reconciliation.checked-at-required", "请填写核对时点");
        checkedAt = FundTimePrecision.toDatabasePrecision(checkedAt);
        if (bankBalance != null) {
            this.validateBankBalance(bankBalance);
        }
        CompanyAccount account = companyAccountMapper.selectById(accountId);
        Assert.isNull(account, "finance.company-account.not-found", "公司账户不存在或已删除");
        AccountReconciliationState state = companyAccountOpeningMapper.selectReconciliationState(accountId, checkedAt);
        Assert.isNull(state, "finance.company-account.not-opened", "公司账户尚未启账，请先确认期初");
        boolean beforeOpening = checkedAt.isBefore(state.getCutoffAt());
        Assert.isTrue(beforeOpening, "finance.reconciliation.checked-at-before-opening", "核对时点不能早于启账截止时点");
        CompanyAccountReconciliationVO view = new CompanyAccountReconciliationVO();
        view.setAccountId(accountId);
        view.setAccountVersion(account.getVersion());
        view.setCheckedAt(checkedAt);
        view.setAccountSequence(state.getAccountSequence());
        view.setBookBalance(state.getBookBalance());
        view.setBankBalance(bankBalance);
        if (bankBalance != null) {
            view.setDifferenceAmount(bankBalance.subtract(state.getBookBalance()));
        }
        return view;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CompanyAccountReconciliationVO save(CompanyAccountReconciliationVO form) {
        SecurityUtils.requireFinanceRole();
        this.requireReconciliationAuthority();
        Assert.isNull(form, "finance.reconciliation.form-required", "请提交余额核对信息");
        Assert.isNull(form.getAccountId(), "finance.reconciliation.account-required", "请指定公司账户");
        Assert.isNull(form.getCheckedAt(), "finance.reconciliation.checked-at-required", "请填写核对时点");
        OffsetDateTime checkedAt = FundTimePrecision.toDatabasePrecision(form.getCheckedAt());
        this.validateBankBalance(form.getBankBalance());
        String remark = form.getRemark() == null ? null : form.getRemark().strip();
        Assert.isEmpty(remark, "finance.reconciliation.remark-required", "请填写差异原因或核对说明");
        CompanyAccount account = companyAccountMapper.selectForUpdate(form.getAccountId());
        Assert.isNull(account, "finance.company-account.not-found", "公司账户不存在或已删除");
        AccountReconciliationState state = companyAccountOpeningMapper.selectReconciliationState(account.getId(),
                checkedAt);
        Assert.isNull(state, "finance.company-account.not-opened", "公司账户尚未启账，请先确认期初");
        boolean beforeOpening = checkedAt.isBefore(state.getCutoffAt());
        Assert.isTrue(beforeOpening, "finance.reconciliation.checked-at-before-opening", "核对时点不能早于启账截止时点");
        CompanyAccountReconciliation record = new CompanyAccountReconciliation();
        record.setId(IdWorker.getId());
        record.setAccountId(account.getId());
        record.setAccountVersion(account.getVersion());
        record.setCheckedAt(checkedAt);
        record.setAccountSequence(state.getAccountSequence());
        record.setBookBalance(state.getBookBalance());
        record.setBankBalance(form.getBankBalance());
        record.setOperatorRoleCode(SecurityUtils.getCurrentUser().getRoleCode());
        record.setRemark(remark);
        record.setIsDeleted(false);
        super.baseMapper.insert(record);
        return this.view(record);
    }

    @Override
    public IPage<CompanyAccountReconciliationVO> list(Long accountId, Integer pageNum, Integer pageSize) {
        this.requireReconciliationAuthority();
        CompanyAccount account = companyAccountMapper.selectById(accountId);
        Assert.isNull(account, "finance.company-account.not-found", "公司账户不存在或已删除");
        LambdaQueryWrapper<CompanyAccountReconciliation> query = Wrappers.lambdaQuery();
        query.eq(CompanyAccountReconciliation::getAccountId, accountId);
        query.orderByDesc(CompanyAccountReconciliation::getCheckedAt, CompanyAccountReconciliation::getId);
        Page<CompanyAccountReconciliation> page = new Page<>(pageNum, pageSize);
        Page<CompanyAccountReconciliation> result = super.baseMapper.selectPage(page, query);
        List<CompanyAccountReconciliationVO> views = new ArrayList<>();
        for (CompanyAccountReconciliation record : result.getRecords()) {
            views.add(this.view(record));
        }
        Page<CompanyAccountReconciliationVO> viewPage = new Page<>(pageNum, pageSize, result.getTotal());
        viewPage.setRecords(views);
        return viewPage;
    }

    private void validateBankBalance(BigDecimal bankBalance) {
        boolean invalid = bankBalance == null || bankBalance.signum() < 0
                || bankBalance.compareTo(CurrencyEnum.AMOUNT_UPPER_EXCLUSIVE) >= 0
                || bankBalance.stripTrailingZeros().scale() > 2;
        Assert.isTrue(invalid, "finance.reconciliation.bank-balance-invalid", "银行余额不能为负，最多两位小数");
    }

    private CompanyAccountReconciliationVO view(CompanyAccountReconciliation record) {
        CompanyAccountReconciliationVO view = BeanConvertUtils.convert(record, CompanyAccountReconciliationVO.class);
        view.setDifferenceAmount(record.getBankBalance().subtract(record.getBookBalance()));
        return view;
    }

    private void requireReconciliationAuthority() {
        if (!SecurityUtils.hasAuthority("finance-manager:company-account:reconciliation")) {
            throw new AccessDeniedException(HttpStatus.FORBIDDEN.getI18nCode());
        }
    }
}
