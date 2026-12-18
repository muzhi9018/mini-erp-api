package com.muzhi.minierp.service.sales.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.muzhi.minierp.entity.sales.SalesOrderProblemChange;
import com.muzhi.minierp.entity.system.SysUser;
import com.muzhi.minierp.enums.ProblemEnum;
import com.muzhi.minierp.mapper.sales.SalesOrderProblemChangeMapper;
import com.muzhi.minierp.mapper.sales.SalesOrderProblemMapper;
import com.muzhi.minierp.mapper.system.SysUserMapper;
import com.muzhi.minierp.model.UserPrincipal;
import com.muzhi.minierp.model.sales.ProblemChangeSnapshot;
import com.muzhi.minierp.security.SecurityUtils;
import com.muzhi.minierp.service.sales.ISalesOrderProblemChangeService;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.sales.SalesOrderProblemChangeVO;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * <p>
 * 问题单操作历史追加、幂等请求校验与分页回查服务实现。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Service
@RequiredArgsConstructor
public class SalesOrderProblemChangeServiceImpl
        extends ServiceImpl<SalesOrderProblemChangeMapper, SalesOrderProblemChange>
        implements ISalesOrderProblemChangeService {

    private final SalesOrderProblemMapper salesOrderProblemMapper;

    private final SysUserMapper sysUserMapper;

    @Override
    public SalesOrderProblemChange lockAndCheckRequest(UUID requestId, String requestHash) {
        if (requestId == null) {
            return null;
        }
        UserPrincipal user = SecurityUtils.getCurrentUser();
        Assert.isNull(user, "order.authentication-required", "请先登录后再操作");
        salesOrderProblemMapper.lockRequest(user.getId(), requestId);
        SalesOrderProblemChange existing = super.baseMapper.selectByRequest(user.getId(), requestId);
        if (existing == null) {
            return null;
        }
        boolean hashConflict = !Objects.equals(existing.getRequestHash(), requestHash);
        Assert.isTrue(hashConflict, "order.problem.request-conflict", "该提交标识已用于其他内容，请刷新后重新提交");
        return existing;
    }

    @Override
    public SalesOrderProblemChange append(Long problemId, Integer problemVersion, Long revisionId,
            ProblemEnum.ChangeAction action, ProblemChangeSnapshot beforeData, ProblemChangeSnapshot afterData,
            UUID requestId, String requestHash) {
        UserPrincipal user = SecurityUtils.getCurrentUser();
        Assert.isNull(user, "order.authentication-required", "请先登录后再操作");
        SalesOrderProblemChange change = new SalesOrderProblemChange();
        change.setId(IdWorker.getId());
        change.setCreateUser(user.getId());
        change.setUpdateUser(user.getId());
        change.setIsDeleted(false);
        change.setProblemId(problemId);
        change.setProblemVersion(problemVersion);
        change.setRevisionId(revisionId);
        change.setAction(action.getCode());
        change.setOperatorRoleCode(user.getRoleCode());
        change.setBeforeData(beforeData);
        change.setAfterData(afterData);
        change.setRequestId(requestId);
        change.setRequestHash(requestId == null ? null : requestHash);
        int inserted = super.baseMapper.insert(change);
        Assert.isTrue(inserted != 1, "order.problem.history-save-failed", "保存问题单操作历史失败，请重试");
        return change;
    }

    @Override
    public IPage<SalesOrderProblemChangeVO> listByProblem(Long problemId, Integer pageNum, Integer pageSize,
            boolean includeBankDetails) {
        LambdaQueryWrapper<SalesOrderProblemChange> query = Wrappers.lambdaQuery();
        query.eq(SalesOrderProblemChange::getProblemId, problemId);
        query.orderByDesc(SalesOrderProblemChange::getGmtCreate, SalesOrderProblemChange::getId);
        Page<SalesOrderProblemChange> page = new Page<>(pageNum, pageSize);
        super.baseMapper.selectPage(page, query);
        List<SalesOrderProblemChange> records = page.getRecords();
        Map<Long, String> userNames = this.loadUserNames(records);
        List<SalesOrderProblemChangeVO> views = new ArrayList<>();
        for (SalesOrderProblemChange record : records) {
            SalesOrderProblemChangeVO view = BeanConvertUtils.convert(record, SalesOrderProblemChangeVO.class);
            view.setOperatorName(userNames.get(record.getCreateUser()));
            if (!includeBankDetails) {
                this.maskBank(view.getBeforeData());
                this.maskBank(view.getAfterData());
            }
            views.add(view);
        }
        Page<SalesOrderProblemChangeVO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(views);
        return result;
    }

    @Override
    public IPage<SalesOrderProblemChange> listByPayment(Long problemId, Long paymentOrderId,
            Integer pageNum, Integer pageSize) {
        Page<SalesOrderProblemChange> page = new Page<>(pageNum, pageSize);
        return super.baseMapper.selectPageByPayment(page, problemId, paymentOrderId);
    }

    private void maskBank(ProblemChangeSnapshot snapshot) {
        if (snapshot == null) {
            return;
        }
        snapshot.setAccountName(null);
        snapshot.setBankName(null);
        snapshot.setAccountNo(null);
    }

    private Map<Long, String> loadUserNames(List<SalesOrderProblemChange> records) {
        Set<Long> ids = new LinkedHashSet<>();
        for (SalesOrderProblemChange record : records) {
            if (record.getCreateUser() != null) {
                ids.add(record.getCreateUser());
            }
        }
        if (ids.isEmpty()) {
            return Map.of();
        }
        Map<Long, String> names = new HashMap<>();
        for (SysUser user : sysUserMapper.selectByIds(ids)) {
            String display = StringUtils.isNotBlank(user.getRealName()) ? user.getRealName() : user.getUsername();
            names.put(user.getId(), display);
        }
        return names;
    }
}
