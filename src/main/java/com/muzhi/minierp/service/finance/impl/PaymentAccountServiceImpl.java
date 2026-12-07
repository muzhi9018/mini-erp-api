package com.muzhi.minierp.service.finance.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.muzhi.minierp.entity.finance.PaymentAccount;
import com.muzhi.minierp.enums.OrderEnum;
import com.muzhi.minierp.mapper.finance.PaymentAccountMapper;
import com.muzhi.minierp.service.finance.IPaymentAccountService;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.finance.PaymentAccountVO;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * <p>
 * 收款账户配置维护，编辑和启停不重写历史收款中的账户快照。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
@Service
@RequiredArgsConstructor
public class PaymentAccountServiceImpl extends ServiceImpl<PaymentAccountMapper, PaymentAccount>
        implements IPaymentAccountService {

    @Override
    public IPage<PaymentAccountVO> listByPage(PaymentAccountVO query, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<PaymentAccount> criteria = Wrappers.lambdaQuery();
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
        criteria.eq(query.getStatus() != null, PaymentAccount::getStatus, query.getStatus());
        criteria.orderByDesc(PaymentAccount::getGmtModified, PaymentAccount::getId);
        Page<PaymentAccount> page = new Page<>(pageNum, pageSize);
        Page<PaymentAccount> result = super.baseMapper.selectPage(page, criteria);
        return result.convert(account -> BeanConvertUtils.convert(account, PaymentAccountVO.class));
    }

    @Override
    public List<PaymentAccountVO> options() {
        LambdaQueryWrapper<PaymentAccount> query = Wrappers.lambdaQuery();
        query.eq(PaymentAccount::getStatus, OrderEnum.ConfigStatus.ENABLED.getCode());
        query.orderByAsc(PaymentAccount::getTitle, PaymentAccount::getId);
        List<PaymentAccount> accounts = super.baseMapper.selectList(query);
        return BeanConvertUtils.mapList(accounts, PaymentAccountVO.class);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaymentAccountVO create(PaymentAccountVO form) {
        PaymentAccount account = new PaymentAccount();
        account.setId(IdWorker.getId());
        this.applyFields(account, form);
        account.setStatus(OrderEnum.ConfigStatus.ENABLED.getCode());
        account.setVersion(0L);
        account.setIsDeleted(false);
        super.baseMapper.insert(account);
        return BeanConvertUtils.convert(account, PaymentAccountVO.class);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaymentAccountVO update(PaymentAccountVO form) {
        PaymentAccount account = this.requireAccount(form.getId(), form.getVersion());
        this.applyFields(account, form);
        this.saveVersioned(account);
        return BeanConvertUtils.convert(this.load(account.getId()), PaymentAccountVO.class);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaymentAccountVO changeStatus(PaymentAccountVO form) {
        PaymentAccount account = this.requireAccount(form.getId(), form.getVersion());
        boolean unchanged = Objects.equals(account.getStatus(), form.getStatus());
        Assert.isTrue(unchanged, "finance.payment-account.status-unchanged", "账户已是目标状态，请重新读取后确认");
        account.setStatus(form.getStatus());
        this.saveVersioned(account);
        return BeanConvertUtils.convert(this.load(account.getId()), PaymentAccountVO.class);
    }

    private PaymentAccount requireAccount(Long id, Long version) {
        PaymentAccount account = this.load(id);
        boolean conflict = !Objects.equals(account.getVersion(), version);
        Assert.isTrue(conflict, "finance.payment-account.version-conflict", "配置已更新，请重新读取后确认");
        return account;
    }

    private PaymentAccount load(Long id) {
        PaymentAccount account = super.baseMapper.selectById(id);
        Assert.isNull(account, "finance.payment-account.not-found", "收款账户不存在或已删除");
        return account;
    }

    private void applyFields(PaymentAccount account, PaymentAccountVO form) {
        account.setTitle(form.getTitle().strip());
        account.setAccountNo(form.getAccountNo().strip());
        account.setAccountName(form.getAccountName().strip());
        account.setBankCode(StringUtils.trimToNull(form.getBankCode()));
        account.setBankName(form.getBankName().strip());
        account.setBranchName(StringUtils.trimToNull(form.getBranchName()));
    }

    /**
     * 以期望版本作为更新条件，避免并发编辑覆盖他人提交。
     */
    private void saveVersioned(PaymentAccount account) {
        LambdaUpdateWrapper<PaymentAccount> update = Wrappers.lambdaUpdate();
        update.eq(PaymentAccount::getId, account.getId());
        update.eq(PaymentAccount::getVersion, account.getVersion());
        update.set(PaymentAccount::getTitle, account.getTitle());
        update.set(PaymentAccount::getAccountNo, account.getAccountNo());
        update.set(PaymentAccount::getAccountName, account.getAccountName());
        update.set(PaymentAccount::getBankCode, account.getBankCode());
        update.set(PaymentAccount::getBankName, account.getBankName());
        update.set(PaymentAccount::getBranchName, account.getBranchName());
        update.set(PaymentAccount::getStatus, account.getStatus());
        update.set(PaymentAccount::getVersion, Math.incrementExact(account.getVersion()));
        PaymentAccount audit = new PaymentAccount();
        int updated = super.baseMapper.update(audit, update);
        Assert.isTrue(updated != 1, "finance.payment-account.version-conflict", "配置已更新，请重新读取后确认");
    }
}
