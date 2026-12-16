package com.muzhi.minierp.service.finance.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.muzhi.minierp.entity.finance.CompanyAccount;
import com.muzhi.minierp.entity.finance.CompanyAccountChange;
import com.muzhi.minierp.enums.HttpStatus;
import com.muzhi.minierp.mapper.finance.CompanyAccountChangeMapper;
import com.muzhi.minierp.model.finance.CompanyAccountSnapshot;
import com.muzhi.minierp.security.SecurityUtils;
import com.muzhi.minierp.service.finance.ICompanyAccountChangeService;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.finance.CompanyAccountChangeVO;
import org.springframework.stereotype.Service;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * <p>
 * 公司账户各版完整资料快照，创建时写第零版，编辑及启停时追加 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Service
public class CompanyAccountChangeServiceImpl extends ServiceImpl<CompanyAccountChangeMapper, CompanyAccountChange>
        implements ICompanyAccountChangeService {

    @Override
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void append(CompanyAccount account) {
        CompanyAccountSnapshot snapshot = BeanConvertUtils.convert(account, CompanyAccountSnapshot.class);
        CompanyAccountChange change = new CompanyAccountChange();
        change.setAccountId(account.getId());
        change.setAccountVersion(account.getVersion());
        change.setOperatorRoleCode(SecurityUtils.getCurrentUser().getRoleCode());
        change.setAfterData(snapshot);
        change.setIsDeleted(false);
        int inserted = super.baseMapper.insert(change);
        Assert.isTrue(inserted != 1, "finance.company-account.change-save-failed", "保存账户资料历史失败，请重试");
    }

    @Override
    public IPage<CompanyAccountChangeVO> history(Long accountId, Integer pageNum, Integer pageSize) {
        if (!SecurityUtils.hasAuthority("finance-manager:company-account:query")) {
            throw new AccessDeniedException(HttpStatus.FORBIDDEN.getI18nCode());
        }
        LambdaQueryWrapper<CompanyAccountChange> query = Wrappers.lambdaQuery();
        query.eq(CompanyAccountChange::getAccountId, accountId);
        query.orderByDesc(CompanyAccountChange::getAccountVersion);
        Page<CompanyAccountChange> page = new Page<>(pageNum, pageSize);
        Page<CompanyAccountChange> result = super.baseMapper.selectPage(page, query);
        List<CompanyAccountChange> records = result.getRecords();
        Map<Integer, CompanyAccountSnapshot> previous = this.previousSnapshots(accountId, records);
        List<CompanyAccountChangeVO> views = new ArrayList<>();
        for (CompanyAccountChange record : records) {
            CompanyAccountChangeVO view = BeanConvertUtils.convert(record, CompanyAccountChangeVO.class);
            view.setBeforeData(previous.get(record.getAccountVersion() - 1));
            views.add(view);
        }
        Page<CompanyAccountChangeVO> viewPage = new Page<>(pageNum, pageSize, result.getTotal());
        viewPage.setRecords(views);
        return viewPage;
    }

    /**
     * 一次读取整页记录的前一版本快照，避免逐条查询。
     */
    private Map<Integer, CompanyAccountSnapshot> previousSnapshots(Long accountId,
            List<CompanyAccountChange> records) {
        Set<Integer> versions = new HashSet<>();
        for (CompanyAccountChange record : records) {
            if (record.getAccountVersion() != null && record.getAccountVersion() > 0) {
                versions.add(record.getAccountVersion() - 1);
            }
        }
        Map<Integer, CompanyAccountSnapshot> previous = new HashMap<>();
        if (versions.isEmpty()) {
            return previous;
        }
        LambdaQueryWrapper<CompanyAccountChange> query = Wrappers.lambdaQuery();
        query.eq(CompanyAccountChange::getAccountId, accountId);
        query.in(CompanyAccountChange::getAccountVersion, versions);
        List<CompanyAccountChange> candidates = super.baseMapper.selectList(query);
        for (CompanyAccountChange candidate : candidates) {
            previous.put(candidate.getAccountVersion(), candidate.getAfterData());
        }
        return previous;
    }
}
