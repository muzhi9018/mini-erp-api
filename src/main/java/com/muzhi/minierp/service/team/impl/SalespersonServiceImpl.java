package com.muzhi.minierp.service.team.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.muzhi.minierp.entity.team.*;
import com.muzhi.minierp.entity.system.SysUser;
import com.muzhi.minierp.enums.TeamEnum;
import com.muzhi.minierp.enums.SysUserStatus;
import com.muzhi.minierp.exception.BusinessException;
import com.muzhi.minierp.mapper.team.*;
import com.muzhi.minierp.mapper.system.SysUserMapper;
import com.muzhi.minierp.model.UserPrincipal;
import com.muzhi.minierp.model.team.TeamProfileSnapshot;
import com.muzhi.minierp.security.SecurityUtils;
import com.muzhi.minierp.service.team.ISalespersonService;
import com.muzhi.minierp.service.team.ITeamProfileChangeService;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.team.*;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

/**
 * <p>
 * 销售员档案维护，配置、账号绑定和版本历史在同一事务提交。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-02
 */
@Service
@RequiredArgsConstructor
public class SalespersonServiceImpl extends ServiceImpl<SalespersonMapper, Salesperson> implements ISalespersonService {

    private final AgentMapper agentMapper;

    private final SysUserMapper sysUserMapper;

    private final ITeamProfileChangeService teamProfileChangeService;

    @Override
    public IPage<SalespersonVO> findByPage(Integer pageNum, Integer pageSize, TeamProfileQueryVO query) {
        IPage<SalespersonVO> page = new Page<>(pageNum, pageSize);
        page = super.baseMapper.findByPage(page, query);
        return page.convert(this::redact);
    }

    @Override
    public SalespersonVO detail(Long id) {
        SalespersonVO profile = super.baseMapper.detail(id);
        Assert.isNull(profile, "team.profile-not-found", "档案不存在或已删除");
        return this.redact(profile);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalespersonVO create(SalespersonVO query) {
        Salesperson profile = new Salesperson();
        Long id = IdWorker.getId();
        profile.setId(id);
        profile.setName(query.getName());
        profile.setPhone(query.getPhone());
        profile.setRemark(query.getRemark());
        profile.setStatus(TeamEnum.Status.ENABLED.getCode());
        profile.setIsDeleted(false);
        profile.setVersion(0);

        this.applyConfiguration(profile, query);
        profile.setBaseSalary(query.getBaseSalary());

        this.applyAccount(profile, query.getAccountBinding());
        try {
            int inserted = super.baseMapper.insert(profile);
            Assert.isTrue(inserted != 1, "team.save-failed", "保存档案失败，请重新查询后重试");
        } catch (DuplicateKeyException e) {
            throw new BusinessException("team.salesperson-account-occupied", "账号已关联其他销售员档案，请先解除原绑定", e);
        }
        TeamProfileSnapshot after = BeanConvertUtils.convert(profile, TeamProfileSnapshot.class);
        teamProfileChangeService.append(TeamEnum.ProfileType.SALESPERSON, TeamEnum.Action.CREATE, null, after);
        SalespersonVO result = new SalespersonVO();
        result.setId(profile.getId());
        result.setVersion(profile.getVersion());
        result.setStatus(profile.getStatus());
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalespersonVO updateProfile(SalespersonVO query) {
        Salesperson profile = this.requireProfile(query.getId(), query.getVersion());
        TeamProfileSnapshot before = BeanConvertUtils.convert(profile, TeamProfileSnapshot.class);
        LambdaUpdateWrapper<Salesperson> update = Wrappers.lambdaUpdate();
        profile.setName(query.getName());
        profile.setPhone(query.getPhone());
        profile.setRemark(query.getRemark());
        update.set(Salesperson::getName, profile.getName());
        update.set(Salesperson::getPhone, profile.getPhone());
        update.set(Salesperson::getRemark, profile.getRemark());

        if (query.hasSalaryChange()) {
            profile.setBaseSalary(query.getBaseSalary());
            update.set(Salesperson::getBaseSalary, profile.getBaseSalary());
        }
        if (query.hasConfiguration()) {
            this.applyConfiguration(profile, query);
            update.set(Salesperson::getCommissionRate, profile.getCommissionRate());
            update.set(Salesperson::getAgentId, profile.getAgentId());
            update.set(Salesperson::getAgentCommissionShareRate, profile.getAgentCommissionShareRate());
            update.set(Salesperson::getAgentProfitShareRate, profile.getAgentProfitShareRate());
        }

        this.applyAccount(profile, query.getAccountBinding());
        if (query.getAccountBinding() != null) {
            update.set(Salesperson::getUserId, profile.getUserId());
        }
        return this.save(profile, before, TeamEnum.Action.UPDATE, update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalespersonVO bindAccount(SalespersonVO query) {
        Salesperson profile = this.requireProfile(query.getId(), query.getVersion());
        TeamProfileSnapshot before = BeanConvertUtils.convert(profile, TeamProfileSnapshot.class);
        this.applyAccount(profile, query.getAccountBinding());
        LambdaUpdateWrapper<Salesperson> update = Wrappers.lambdaUpdate();
        update.set(Salesperson::getUserId, profile.getUserId());
        return this.save(profile, before, TeamEnum.Action.UPDATE, update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalespersonVO changeStatus(SalespersonVO query) {
        Salesperson profile = this.requireProfile(query.getId(), query.getVersion());
        TeamProfileSnapshot before = BeanConvertUtils.convert(profile, TeamProfileSnapshot.class);
        Assert.isTrue(profile.getStatus().equals(query.getStatus()), "team.status-unchanged", "档案已经是目标状态，请重新查询");
        profile.setStatus(query.getStatus());
        TeamEnum.Action action = TeamEnum.Status.ENABLED.getCode().equals(profile.getStatus()) ? TeamEnum.Action.ENABLE : TeamEnum.Action.DISABLE;
        LambdaUpdateWrapper<Salesperson> update = Wrappers.lambdaUpdate();
        update.set(Salesperson::getStatus, profile.getStatus());
        return this.save(profile, before, action, update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalespersonVO updateCommission(SalespersonVO query) {
        Salesperson profile = this.requireProfile(query.getId(), query.getVersion());
        TeamProfileSnapshot before = BeanConvertUtils.convert(profile, TeamProfileSnapshot.class);
        profile.setCommissionRate(query.getCommissionRate());
        LambdaUpdateWrapper<Salesperson> update = Wrappers.lambdaUpdate();
        update.set(Salesperson::getCommissionRate, profile.getCommissionRate());
        return this.save(profile, before, TeamEnum.Action.UPDATE, update);
    }

    private void applyConfiguration(Salesperson profile, SalespersonVO query) {
        Long agentId = query.getAgentId();
        if (agentId != null && !agentId.equals(profile.getAgentId())) {
            LambdaQueryWrapper<Agent> agentQuery = Wrappers.lambdaQuery();
            agentQuery.eq(Agent::getId, agentId);
            agentQuery.last("FOR SHARE");
            Agent agent = agentMapper.selectOne(agentQuery);
            Assert.isTrue(agent == null || !TeamEnum.Status.ENABLED.getCode().equals(agent.getStatus()),
                    "team.agent-unavailable", "代理不存在或已停用，请重新选择");
        }
        profile.setCommissionRate(query.getCommissionRate());
        profile.setAgentId(agentId);
        profile.setAgentCommissionShareRate(query.getAgentCommissionShareRate());
        profile.setAgentProfitShareRate(query.getAgentProfitShareRate());
    }

    private Salesperson requireProfile(Long id, Integer version) {
        Salesperson profile = super.baseMapper.selectById(id);
        Assert.isNull(profile, "team.profile-not-found", "档案不存在或已删除");
        Assert.isTrue(!profile.getVersion().equals(version), "team.version-conflict", "档案已被修改，请重新读取后确认");
        return profile;
    }

    private void applyAccount(Salesperson profile, TeamAccountBindingVO binding) {
        if (binding == null) {
            return;
        }
        Long userId = binding.getUserId();
        if (userId != null && !userId.equals(profile.getUserId())) {
            // 与账号启停、删除互斥，避免可用性检查后绑定到失效账号。
            LambdaQueryWrapper<SysUser> query = Wrappers.lambdaQuery();
            query.select(SysUser::getId, SysUser::getStatus);
            query.eq(SysUser::getId, userId);
            query.last("FOR SHARE");
            SysUser user = sysUserMapper.selectOne(query);
            Assert.isTrue(user == null || !SysUserStatus.isEnabled(user.getStatus()),
                    "team.account-unavailable", "关联账号不存在或已停用，请重新选择");
        }
        profile.setUserId(userId);
    }

    private SalespersonVO save(Salesperson profile, TeamProfileSnapshot before, TeamEnum.Action action,
            LambdaUpdateWrapper<Salesperson> update) {
        update.eq(Salesperson::getId, profile.getId());
        Salesperson audit = new Salesperson();
        audit.setVersion(before.getVersion());
        try {
            int updated = super.baseMapper.update(audit, update);
            Assert.isTrue(updated != 1, "team.version-conflict", "档案已被修改，请重新读取后确认");
        } catch (DuplicateKeyException e) {
            throw new BusinessException("team.salesperson-account-occupied", "账号已关联其他销售员档案，请先解除原绑定", e);
        }
        profile.setVersion(audit.getVersion());
        TeamProfileSnapshot after = BeanConvertUtils.convert(profile, TeamProfileSnapshot.class);
        teamProfileChangeService.append(TeamEnum.ProfileType.SALESPERSON, action, before, after);
        SalespersonVO result = new SalespersonVO();
        result.setId(profile.getId());
        result.setVersion(profile.getVersion());
        result.setStatus(profile.getStatus());
        return result;
    }

    private SalespersonVO redact(SalespersonVO profile) {
        UserPrincipal user = SecurityUtils.getCurrentUser();
        Set<String> permissions = user == null ? Set.of() : AuthorityUtils.authorityListToSet(user.getAuthorities());
//        if (!permissions.contains("team-manager:salesperson:bind-user")) {
//            profile.setAccountBinding(null);
//        }

        profile.setUserId(null);
        if (!permissions.contains("team-manager:salesperson:bind-user")) {
            profile.setAccountBinding(null);
        }
        if (!permissions.contains("team-manager:salesperson:salary-query")) {
            profile.setBaseSalary(null);
        }
        if (!permissions.contains("team-manager:salesperson:commission-query")) {
            profile.setCommissionRate(null);
            profile.setAgentCommissionShareRate(null);
            profile.setAgentProfitShareRate(null);
        }

        return profile;
    }
}
