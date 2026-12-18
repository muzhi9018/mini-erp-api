package com.muzhi.minierp.service.sales.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.muzhi.minierp.entity.sales.SalesOrderProblemRevision;
import com.muzhi.minierp.entity.system.SysUser;
import com.muzhi.minierp.enums.ProblemEnum;
import com.muzhi.minierp.mapper.sales.SalesOrderProblemRevisionMapper;
import com.muzhi.minierp.mapper.system.SysUserMapper;
import com.muzhi.minierp.service.sales.ISalesOrderProblemLossItemService;
import com.muzhi.minierp.service.sales.ISalesOrderProblemRevisionService;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.sales.SalesOrderProblemLossItemVO;
import com.muzhi.minierp.vo.sales.SalesOrderProblemRevisionVO;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * <p>
 * 问题单财务版本查询、版本锁定与展示组装服务实现。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Service
@RequiredArgsConstructor
public class SalesOrderProblemRevisionServiceImpl
        extends ServiceImpl<SalesOrderProblemRevisionMapper, SalesOrderProblemRevision>
        implements ISalesOrderProblemRevisionService {

    private final ISalesOrderProblemLossItemService lossItemService;

    private final SysUserMapper sysUserMapper;

    @Override
    public List<SalesOrderProblemRevision> lockByProblem(Long problemId) {
        return super.baseMapper.selectByProblemForUpdate(problemId);
    }

    @Override
    public Map<Long, SalesOrderProblemRevision> findConfirmedByProblemIds(Collection<Long> problemIds) {
        return this.findByProblemIdsAndStatus(problemIds, ProblemEnum.RevisionStatus.CONFIRMED.getCode());
    }

    @Override
    public Map<Long, SalesOrderProblemRevision> findDraftByProblemIds(Collection<Long> problemIds) {
        return this.findByProblemIdsAndStatus(problemIds, ProblemEnum.RevisionStatus.DRAFT.getCode());
    }

    @Override
    public Map<Long, Boolean> findEverConfirmedByProblemIds(Collection<Long> problemIds) {
        if (problemIds == null || problemIds.isEmpty()) {
            return Map.of();
        }
        LambdaQueryWrapper<SalesOrderProblemRevision> query = Wrappers.lambdaQuery();
        query.in(SalesOrderProblemRevision::getProblemId, problemIds);
        query.isNotNull(SalesOrderProblemRevision::getConfirmedAt);
        List<SalesOrderProblemRevision> rows = super.baseMapper.selectList(query);
        Map<Long, Boolean> map = new HashMap<>();
        for (SalesOrderProblemRevision row : rows) {
            map.put(row.getProblemId(), Boolean.TRUE);
        }
        return map;
    }

    @Override
    public List<SalesOrderProblemRevisionVO> listViewsByProblem(Long problemId, String salespersonName) {
        LambdaQueryWrapper<SalesOrderProblemRevision> query = Wrappers.lambdaQuery();
        query.eq(SalesOrderProblemRevision::getProblemId, problemId);
        query.orderByDesc(SalesOrderProblemRevision::getGmtCreate, SalesOrderProblemRevision::getId);
        List<SalesOrderProblemRevision> revisions = super.baseMapper.selectList(query);
        if (revisions.isEmpty()) {
            return List.of();
        }
        List<Long> revIds = revisions.stream().map(SalesOrderProblemRevision::getId).toList();
        Map<Long, List<SalesOrderProblemLossItemVO>> itemsByRev = lossItemService.listViewsByRevisions(revIds);
        Map<Long, String> userNames = this.loadUserNames(revisions);
        List<SalesOrderProblemRevisionVO> views = new ArrayList<>();
        for (SalesOrderProblemRevision revision : revisions) {
            views.add(this.toView(revision, itemsByRev.getOrDefault(revision.getId(), List.of()),
                    userNames, salespersonName));
        }
        return views;
    }

    @Override
    public SalesOrderProblemRevisionVO buildView(SalesOrderProblemRevision revision, String salespersonName) {
        if (revision == null) {
            return null;
        }
        Map<Long, List<SalesOrderProblemLossItemVO>> itemsByRev =
                lossItemService.listViewsByRevisions(List.of(revision.getId()));
        Map<Long, String> userNames = this.loadUserNames(List.of(revision));
        return this.toView(revision, itemsByRev.getOrDefault(revision.getId(), List.of()),
                userNames, salespersonName);
    }

    private Map<Long, SalesOrderProblemRevision> findByProblemIdsAndStatus(Collection<Long> problemIds, String status) {
        if (problemIds == null || problemIds.isEmpty()) {
            return Map.of();
        }
        LambdaQueryWrapper<SalesOrderProblemRevision> query = Wrappers.lambdaQuery();
        query.in(SalesOrderProblemRevision::getProblemId, problemIds);
        query.eq(SalesOrderProblemRevision::getStatus, status);
        List<SalesOrderProblemRevision> rows = super.baseMapper.selectList(query);
        Map<Long, SalesOrderProblemRevision> map = new HashMap<>();
        for (SalesOrderProblemRevision row : rows) {
            map.put(row.getProblemId(), row);
        }
        return map;
    }

    private SalesOrderProblemRevisionVO toView(SalesOrderProblemRevision revision,
            List<SalesOrderProblemLossItemVO> items, Map<Long, String> userNames, String salespersonName) {
        SalesOrderProblemRevisionVO view = BeanConvertUtils.convert(revision, SalesOrderProblemRevisionVO.class);
        view.setLossAmount(this.scale2(revision.getLossAmount()));
        view.setNewLossAmount(this.scale2(revision.getNewLossAmount()));
        view.setCompensationAmount(this.scale2(revision.getCompensationAmount()));
        view.setDeductionAmount(this.scale2(revision.getDeductionAmount()));
        if (revision.getLossAmount() != null) {
            BigDecimal deduction = revision.getDeductionAmount() == null ? BigDecimal.ZERO : revision.getDeductionAmount();
            view.setPlannedCompanyBearAmount(this.scale2(revision.getLossAmount().subtract(deduction)));
        }
        view.setLossItems(items);
        view.setConfirmerName(userNames.get(revision.getConfirmedBy()));
        view.setCreatorName(userNames.get(revision.getCreateUser()));
        if (revision.getDeductionSalespersonId() != null) {
            view.setDeductionSalespersonName(salespersonName);
        }
        return view;
    }

    private BigDecimal scale2(BigDecimal value) {
        return value == null ? null : value.setScale(2, RoundingMode.HALF_UP);
    }

    private Map<Long, String> loadUserNames(List<SalesOrderProblemRevision> revisions) {
        Set<Long> ids = new LinkedHashSet<>();
        for (SalesOrderProblemRevision revision : revisions) {
            if (revision.getConfirmedBy() != null) {
                ids.add(revision.getConfirmedBy());
            }
            if (revision.getCreateUser() != null) {
                ids.add(revision.getCreateUser());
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
