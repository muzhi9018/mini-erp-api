package com.muzhi.minierp.service.finance.impl;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.muzhi.minierp.entity.finance.PersonnelPayoutChange;
import com.muzhi.minierp.entity.team.Salesperson;
import com.muzhi.minierp.enums.FinanceEnum;
import com.muzhi.minierp.i18n.I18nContext;
import com.muzhi.minierp.i18n.I18nHelper;
import com.muzhi.minierp.mapper.finance.PersonnelPayoutChangeMapper;
import com.muzhi.minierp.mapper.team.SalespersonMapper;
import com.muzhi.minierp.model.UserPrincipal;
import com.muzhi.minierp.model.finance.PersonnelPayoutSnapshot;
import com.muzhi.minierp.security.SecurityUtils;
import com.muzhi.minierp.service.finance.IPersonnelPayoutChangeService;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.vo.finance.PersonnelPayoutChangeVO;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * <p>
 * 人员发放操作历史及独立失败记录实现，成功历史随主事务提交，失败记录独立提交。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Service
@RequiredArgsConstructor
public class PersonnelPayoutChangeServiceImpl extends ServiceImpl<PersonnelPayoutChangeMapper, PersonnelPayoutChange>
        implements IPersonnelPayoutChangeService {

    private final I18nHelper i18nHelper;

    private final SalespersonMapper salespersonMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PersonnelPayoutChange lockAndCheckRequest(UUID requestId, String requestHash) {
        if (requestId == null) {
            return null;
        }
        UserPrincipal user = SecurityUtils.getCurrentUser();
        Long userId = user == null ? null : user.getId();
        Assert.isNull(userId, "finance.payout.login-required", "请先登录后再提交");
        super.baseMapper.lockRequest(userId, requestId);
        PersonnelPayoutChange existing = super.baseMapper.selectByRequest(userId, requestId);
        if (existing == null) {
            return null;
        }
        boolean conflict = !Objects.equals(existing.getRequestHash(), requestHash);
        Assert.isTrue(conflict, "finance.payout.request-conflict", "该提交标识已用于其他内容");
        return existing;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PersonnelPayoutChange append(String payoutType, LocalDate payoutMonth, Long payeeId, Long payoutId,
            Integer payoutVersion, String action, PersonnelPayoutSnapshot before,
            PersonnelPayoutSnapshot after, UUID requestId, String requestHash) {
        UserPrincipal user = SecurityUtils.getCurrentUser();
        Long userId = user == null ? null : user.getId();
        String roleCode = user == null ? FinanceEnum.SYSTEM_ROLE_CODE : user.getRoleCode();
        PersonnelPayoutChange change = new PersonnelPayoutChange();
        change.setId(IdWorker.getId());
        change.setCreateUser(userId);
        change.setUpdateUser(userId);
        change.setIsDeleted(false);
        change.setPayoutType(payoutType);
        change.setPayoutMonth(payoutMonth);
        change.setPayeeId(payeeId);
        change.setPayoutId(payoutId);
        change.setPayoutVersion(payoutVersion);
        change.setFailureReason(null);
        change.setAction(action);
        change.setOperatorRoleCode(roleCode);
        change.setBeforeData(before);
        change.setAfterData(after == null ? new PersonnelPayoutSnapshot() : after);
        change.setRequestId(requestId);
        change.setRequestHash(requestHash);
        int inserted = super.baseMapper.insert(change);
        Assert.isTrue(inserted != 1, "finance.payout.history-save-failed", "保存人员发放历史失败，请重试");
        return change;
    }

    @Override
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public PersonnelPayoutChange appendFailure(String payoutType, LocalDate payoutMonth, Long payeeId,
            String failureReason, String action, PersonnelPayoutSnapshot after,
            UUID requestId, String requestHash) {
        UserPrincipal user = SecurityUtils.getCurrentUser();
        Long userId = user == null ? null : user.getId();
        String roleCode = user == null ? FinanceEnum.SYSTEM_ROLE_CODE : user.getRoleCode();
        PersonnelPayoutChange change = new PersonnelPayoutChange();
        change.setId(IdWorker.getId());
        change.setCreateUser(userId);
        change.setUpdateUser(userId);
        change.setIsDeleted(false);
        change.setPayoutType(payoutType);
        change.setPayoutMonth(payoutMonth);
        change.setPayeeId(payeeId);
        change.setPayoutId(null);
        change.setPayoutVersion(null);
        change.setFailureReason(failureReason);
        change.setAction(action);
        change.setOperatorRoleCode(roleCode);
        change.setBeforeData(null);
        change.setAfterData(after == null ? new PersonnelPayoutSnapshot() : after);
        change.setRequestId(requestId);
        change.setRequestHash(requestHash);
        try {
            int inserted = super.baseMapper.insert(change);
            Assert.isTrue(inserted != 1, "finance.payout.history-save-failed", "保存人员发放失败记录失败，请重试");
            return change;
        } catch (DuplicateKeyException e) {
            throw e;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public PersonnelPayoutChange appendSystemFailure(String payoutType, LocalDate payoutMonth, Long payeeId,
            String failureReason, String action, PersonnelPayoutSnapshot after) {
        PersonnelPayoutChange change = new PersonnelPayoutChange();
        change.setId(IdWorker.getId());
        change.setCreateUser(null);
        change.setUpdateUser(null);
        change.setIsDeleted(false);
        change.setPayoutType(payoutType);
        change.setPayoutMonth(payoutMonth);
        change.setPayeeId(payeeId);
        change.setPayoutId(null);
        change.setPayoutVersion(null);
        change.setFailureReason(failureReason);
        change.setAction(action);
        change.setOperatorRoleCode(FinanceEnum.SYSTEM_ROLE_CODE);
        change.setBeforeData(null);
        change.setAfterData(after == null ? new PersonnelPayoutSnapshot() : after);
        change.setRequestId(null);
        change.setRequestHash(null);
        int inserted = super.baseMapper.insert(change);
        Assert.isTrue(inserted != 1, "finance.payout.history-save-failed", "保存人员发放失败记录失败，请重试");
        return change;
    }

    @Override
    public boolean hasSystemGenerationFailure(String payoutType, LocalDate payoutMonth) {
        return super.baseMapper.countSystemGenerationFailures(payoutType, payoutMonth) > 0;
    }

    @Override
    public List<PersonnelPayoutChange> listByPayout(String payoutType, Long payoutId) {
        return super.baseMapper.selectByPayout(payoutType, payoutId);
    }

    @Override
    public boolean existsPaid(String payoutType, Long payoutId) {
        if (payoutId == null) {
            return false;
        }
        return super.baseMapper.countPaid(payoutType, payoutId) > 0;
    }

    @Override
    public List<PersonnelPayoutChangeVO> listFailuresByMonth(String payoutType, LocalDate payoutMonth) {
        List<PersonnelPayoutChangeVO> records = super.baseMapper.selectFailuresByMonth(payoutType, payoutMonth);
        this.formatHistoricalFailureMessages(records);
        return records;
    }

    /**
     * 对历史已保存但未替换占位符的失败记录做只读兼容展示，仅在真实业务参数可可靠还原时替换，不改写库中记录。
     */
    private void formatHistoricalFailureMessages(List<PersonnelPayoutChangeVO> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        Set<Long> missingSalarySalespersonIds = new HashSet<>();
        boolean needsCheck = false;
        for (PersonnelPayoutChangeVO record : records) {
            PersonnelPayoutSnapshot snapshot = record.getAfterData();
            String snapshotMessage = snapshot == null ? null : snapshot.getFailureMessage();
            if (!this.hasPlaceholder(record.getFailureReason()) && !this.hasPlaceholder(snapshotMessage)) {
                continue;
            }
            needsCheck = true;
            String code = snapshot == null ? null : snapshot.getFailureCode();
            boolean missingSalary = "finance.payout.base-salary-missing".equals(code);
            boolean noSnapshotName = snapshot == null || StringUtils.isBlank(snapshot.getPayeeName());
            if (missingSalary && noSnapshotName && record.getPayeeId() != null) {
                missingSalarySalespersonIds.add(record.getPayeeId());
            }
        }
        if (!needsCheck) {
            return;
        }
        Map<Long, String> salespersonNames = new HashMap<>();
        if (!missingSalarySalespersonIds.isEmpty()) {
            List<Salesperson> profiles = salespersonMapper.selectByIds(missingSalarySalespersonIds);
            for (Salesperson profile : profiles) {
                if (profile != null && StringUtils.isNotBlank(profile.getName())) {
                    salespersonNames.put(profile.getId(), profile.getName());
                }
            }
        }
        Locale locale = I18nContext.getCurrentLocale().getLocale();
        for (PersonnelPayoutChangeVO record : records) {
            PersonnelPayoutSnapshot snapshot = record.getAfterData();
            String snapshotMessage = snapshot == null ? null : snapshot.getFailureMessage();
            boolean reasonHasPlaceholder = this.hasPlaceholder(record.getFailureReason());
            boolean snapshotHasPlaceholder = this.hasPlaceholder(snapshotMessage);
            if (!reasonHasPlaceholder && !snapshotHasPlaceholder) {
                continue;
            }
            String code = snapshot == null ? null : snapshot.getFailureCode();
            Object[] args = this.resolveHistoricalArgs(record, snapshot, code, salespersonNames);
            if (args == null) {
                continue;
            }
            if (reasonHasPlaceholder) {
                String resolved = i18nHelper.getMessage(code, args, record.getFailureReason(), locale);
                record.setFailureReason(resolved);
            }
            if (snapshotHasPlaceholder) {
                String resolved = i18nHelper.getMessage(code, args, snapshotMessage, locale);
                snapshot.setFailureMessage(resolved);
            }
        }
    }

    private Object[] resolveHistoricalArgs(PersonnelPayoutChangeVO record, PersonnelPayoutSnapshot snapshot,
            String code, Map<Long, String> salespersonNames) {
        if (code == null) {
            return null;
        }
        if ("finance.payout.future-month".equals(code)
                || "finance.payout.manual-generate-not-allowed".equals(code)) {
            if (record.getPayoutMonth() == null) {
                return null;
            }
            return new Object[] { YearMonth.from(record.getPayoutMonth()).toString() };
        }
        if ("finance.payout.completion-month-not-ended".equals(code)
                || "finance.payout.pending-posting".equals(code)) {
            if (record.getPayoutMonth() == null) {
                return null;
            }
            return new Object[] { YearMonth.from(record.getPayoutMonth()).minusMonths(1).toString() };
        }
        if ("finance.payout.base-salary-missing".equals(code)) {
            String name = snapshot == null ? null : StringUtils.trimToNull(snapshot.getPayeeName());
            if (name == null && record.getPayeeId() != null) {
                name = salespersonNames.get(record.getPayeeId());
            }
            if (StringUtils.isBlank(name)) {
                return null;
            }
            return new Object[] { name };
        }
        return null;
    }

    private boolean hasPlaceholder(String text) {
        return text != null && (text.contains("{0}") || text.contains("{1}"));
    }
}
