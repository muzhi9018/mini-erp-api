package com.muzhi.minierp.service.finance.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.muzhi.minierp.entity.finance.CompanyAccount;
import com.muzhi.minierp.entity.finance.CompanyAccountOpening;
import com.muzhi.minierp.enums.CurrencyEnum;
import com.muzhi.minierp.enums.HttpStatus;
import com.muzhi.minierp.exception.BusinessException;
import com.muzhi.minierp.mapper.finance.CompanyAccountMapper;
import com.muzhi.minierp.mapper.finance.CompanyAccountOpeningMapper;
import com.muzhi.minierp.security.SecurityUtils;
import com.muzhi.minierp.service.finance.ICompanyAccountOpeningService;
import com.muzhi.minierp.service.finance.FundTimePrecision;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.finance.CompanyAccountOpeningVO;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * <p>
 * 公司账户期初确认与启账信息查询服务。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Service
@RequiredArgsConstructor
public class CompanyAccountOpeningServiceImpl extends ServiceImpl<CompanyAccountOpeningMapper, CompanyAccountOpening>
        implements ICompanyAccountOpeningService {

    private final CompanyAccountMapper companyAccountMapper;

    @Override
    public CompanyAccountOpeningVO detail(Long accountId) {
        boolean allowed = SecurityUtils.hasAuthority("finance-manager:company-account:query")
                || SecurityUtils.hasAuthority("finance-manager:company-account:balance-query");
        if (!allowed) {
            throw new AccessDeniedException(HttpStatus.FORBIDDEN.getI18nCode());
        }
        CompanyAccount account = companyAccountMapper.selectById(accountId);
        Assert.isNull(account, "finance.company-account.not-found", "公司账户不存在或已删除");
        LambdaQueryWrapper<CompanyAccountOpening> query = Wrappers.lambdaQuery();
        query.eq(CompanyAccountOpening::getAccountId, accountId);
        CompanyAccountOpening opening = super.baseMapper.selectOne(query);
        CompanyAccountOpeningVO view = new CompanyAccountOpeningVO();
        view.setAccountId(accountId);
        if (opening == null) {
            view.setOpened(false);
            return view;
        }
        view = BeanConvertUtils.convert(opening, CompanyAccountOpeningVO.class);
        view.setOpened(true);
        this.maskOpeningBalance(view);
        return view;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CompanyAccountOpeningVO confirm(CompanyAccountOpeningVO form) {
        SecurityUtils.requireFinanceRole();
        Assert.isNull(form, "finance.opening.form-required", "请提交启账信息");
        Assert.isNull(form.getAccountId(), "finance.opening.account-required", "请指定公司账户");
        OffsetDateTime cutoffAt = form.getCutoffAt();
        Assert.isNull(cutoffAt, "finance.opening.cutoff-required", "请填写启账截止时点");
        cutoffAt = FundTimePrecision.toDatabasePrecision(cutoffAt);
        BigDecimal openingBalance = form.getOpeningBalance();
        boolean invalidBalance = openingBalance == null || openingBalance.signum() < 0
                || openingBalance.compareTo(CurrencyEnum.AMOUNT_UPPER_EXCLUSIVE) >= 0
                || openingBalance.stripTrailingZeros().scale() > 2;
        Assert.isTrue(invalidBalance, "finance.opening.balance-invalid", "期初余额不能为负，最多两位小数");
        boolean future = cutoffAt.isAfter(OffsetDateTime.now());
        Assert.isTrue(future, "finance.opening.cutoff-future", "启账截止时点不能晚于当前时间");
        CompanyAccount account = companyAccountMapper.selectForUpdate(form.getAccountId());
        Assert.isNull(account, "finance.company-account.not-found", "公司账户不存在或已删除");
        LambdaQueryWrapper<CompanyAccountOpening> query = Wrappers.lambdaQuery();
        query.eq(CompanyAccountOpening::getAccountId, account.getId());
        boolean opened = super.baseMapper.exists(query);
        Assert.isTrue(opened, "finance.opening.already-opened", "该账户已确认期初，不能重复启账");
        CompanyAccountOpening opening = new CompanyAccountOpening();
        opening.setId(IdWorker.getId());
        opening.setAccountId(account.getId());
        opening.setAccountVersion(account.getVersion());
        opening.setCutoffAt(cutoffAt);
        opening.setOpeningBalance(openingBalance);
        opening.setOperatorRoleCode(SecurityUtils.getCurrentUser().getRoleCode());
        opening.setRemark(StringUtils.trimToNull(form.getRemark()));
        opening.setIsDeleted(false);
        try {
            super.baseMapper.insert(opening);
        } catch (DuplicateKeyException e) {
            throw new BusinessException("finance.opening.already-opened", "该账户已确认期初，不能重复启账", e);
        }
        CompanyAccountOpeningVO view = BeanConvertUtils.convert(opening, CompanyAccountOpeningVO.class);
        view.setOpened(true);
        this.maskOpeningBalance(view);
        return view;
    }

    private void maskOpeningBalance(CompanyAccountOpeningVO view) {
        if (!SecurityUtils.hasAuthority("finance-manager:company-account:balance-query")) {
            view.setOpeningBalance(null);
        }
    }
}
