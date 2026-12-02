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
import com.muzhi.minierp.enums.SysUserStatus;
import com.muzhi.minierp.enums.TeamEnum;
import com.muzhi.minierp.exception.BusinessException;
import com.muzhi.minierp.mapper.team.*;
import com.muzhi.minierp.mapper.system.SysUserMapper;
import com.muzhi.minierp.model.UserPrincipal;
import com.muzhi.minierp.model.team.TeamProfileSnapshot;
import com.muzhi.minierp.security.SecurityUtils;
import com.muzhi.minierp.service.team.IAgentService;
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
 * 代理档案维护，配置、账号绑定和版本历史在同一事务提交。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-02
 */
@Service
@RequiredArgsConstructor
public class AgentServiceImpl extends ServiceImpl<AgentMapper, Agent> implements IAgentService {

    private final SalespersonMapper salespersonMapper;

    private final SysUserMapper userMapper;

    private final ITeamProfileChangeService changeService;

    @Override
    public IPage<AgentVO> findByPage(Integer pageNum, Integer pageSize, TeamProfileQueryVO query) {
        IPage<AgentVO> page = new Page<>(pageNum, pageSize);
        page = super.baseMapper.findByPage(page, query);
        return page.convert(this::redact);
    }

    @Override
    public AgentVO detail(Long id) {
        AgentVO profile = super.baseMapper.detail(id);
        Assert.isNull(profile, "team.profile-not-found", "档案不存在或已删除");
        return this.redact(profile);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AgentVO create(AgentVO query) {
        Agent profile = new Agent();
        Long id = IdWorker.getId();
        profile.setId(id);
        profile.setName(query.getName());
        profile.setPhone(query.getPhone());
        profile.setRemark(query.getRemark());
        profile.setStatus(TeamEnum.Status.ENABLED.getCode());
        profile.setIsDeleted(false);
        profile.setVersion(0L);

        this.applyAccount(profile, query.getAccountBinding());
        try {
            int inserted = super.baseMapper.insert(profile);
            Assert.isTrue(inserted != 1, "team.save-failed", "保存档案失败，请重新查询后重试");
        } catch (DuplicateKeyException e) {
            throw new BusinessException("team.agent-account-occupied", "账号已关联其他代理档案，请先解除原绑定", e);
        }
        TeamProfileSnapshot after = BeanConvertUtils.convert(profile, TeamProfileSnapshot.class);
        changeService.append(TeamEnum.ProfileType.AGENT, TeamEnum.Action.CREATE, null, after);
        AgentVO result = new AgentVO();
        result.setId(profile.getId());
        result.setVersion(profile.getVersion());
        result.setStatus(profile.getStatus());
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AgentVO updateProfile(AgentVO query) {
        Agent profile = this.requireProfile(query.getId(), query.getVersion());
        TeamProfileSnapshot before = BeanConvertUtils.convert(profile, TeamProfileSnapshot.class);
        LambdaUpdateWrapper<Agent> update = Wrappers.lambdaUpdate();
        profile.setName(query.getName());
        profile.setPhone(query.getPhone());
        profile.setRemark(query.getRemark());
        update.set(Agent::getName, profile.getName());
        update.set(Agent::getPhone, profile.getPhone());
        update.set(Agent::getRemark, profile.getRemark());

        this.applyAccount(profile, query.getAccountBinding());
        if (query.getAccountBinding() != null) {
            update.set(Agent::getUserId, profile.getUserId());
        }
        return this.save(profile, before, TeamEnum.Action.UPDATE, update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AgentVO bindAccount(AgentVO query) {
        Agent profile = this.requireProfile(query.getId(), query.getVersion());
        TeamProfileSnapshot before = BeanConvertUtils.convert(profile, TeamProfileSnapshot.class);
        this.applyAccount(profile, query.getAccountBinding());
        LambdaUpdateWrapper<Agent> update = Wrappers.lambdaUpdate();
        update.set(Agent::getUserId, profile.getUserId());
        return this.save(profile, before, TeamEnum.Action.UPDATE, update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AgentVO changeStatus(AgentVO query) {
        Agent profile = this.requireProfile(query.getId(), query.getVersion());
        TeamProfileSnapshot before = BeanConvertUtils.convert(profile, TeamProfileSnapshot.class);
        Assert.isTrue(profile.getStatus().equals(query.getStatus()), "team.status-unchanged", "档案已经是目标状态，请重新查询");
        profile.setStatus(query.getStatus());
        TeamEnum.Action action = TeamEnum.Status.ENABLED.getCode().equals(profile.getStatus())
                ? TeamEnum.Action.ENABLE : TeamEnum.Action.DISABLE;
        LambdaUpdateWrapper<Agent> update = Wrappers.lambdaUpdate();
        update.set(Agent::getStatus, profile.getStatus());
        return this.save(profile, before, action, update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public IPage<SalespersonVO> mySalespeople(Integer pageNum, Integer pageSize, TeamProfileQueryVO query) {
        UserPrincipal currentUser = SecurityUtils.getCurrentUser();
        Assert.isNull(currentUser, "http.status.unauthorized", "请先登录");
        // 按账号、代理顺序持锁，与账号改绑后写入代理的顺序一致。
        LambdaQueryWrapper<SysUser> userQuery = Wrappers.lambdaQuery();
        userQuery.select(SysUser::getId, SysUser::getStatus);
        userQuery.eq(SysUser::getId, currentUser.getId());
        userQuery.last("FOR SHARE");
        SysUser user = userMapper.selectOne(userQuery);
        Assert.isTrue(user == null || !SysUserStatus.isEnabled(user.getStatus()),
                "team.current-account-unavailable", "当前账号不可用，无法读取销售员名单");
        LambdaQueryWrapper<Agent> agentQuery = Wrappers.lambdaQuery();
        agentQuery.eq(Agent::getUserId, currentUser.getId());
        agentQuery.last("FOR SHARE");
        Agent agent = super.baseMapper.selectOne(agentQuery);
        Assert.isNull(agent, "team.agent-not-bound", "当前账号未关联代理档案，请联系管理员绑定");
        Assert.isTrue(!TeamEnum.Status.ENABLED.getCode().equals(agent.getStatus()),
                "team.current-agent-unavailable", "当前代理档案不可用，无法读取销售员名单");
        IPage<SalespersonVO> page = new Page<>(pageNum, pageSize);
        return salespersonMapper.mySalespeople(page, agent.getId(), query);
    }

    private Agent requireProfile(Long id, Long version) {
        Agent profile = super.baseMapper.selectById(id);
        Assert.isNull(profile, "team.profile-not-found", "档案不存在或已删除");
        Assert.isTrue(!profile.getVersion().equals(version), "team.version-conflict", "档案已被修改，请重新读取后确认");
        return profile;
    }

    private void applyAccount(Agent profile, TeamAccountBindingVO binding) {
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
            SysUser user = userMapper.selectOne(query);
            Assert.isTrue(user == null || !SysUserStatus.isEnabled(user.getStatus()),
                    "team.account-unavailable", "关联账号不存在或已停用，请重新选择");
        }
        profile.setUserId(userId);
    }

    private AgentVO save(Agent profile, TeamProfileSnapshot before, TeamEnum.Action action,
            LambdaUpdateWrapper<Agent> update) {
        Long nextVersion = Math.incrementExact(before.getVersion());
        update.eq(Agent::getId, profile.getId());
        update.eq(Agent::getVersion, before.getVersion());
        update.set(Agent::getVersion, nextVersion);
        Agent audit = new Agent();
        try {
            int updated = super.baseMapper.update(audit, update);
            Assert.isTrue(updated != 1, "team.version-conflict", "档案已被修改，请重新读取后确认");
        } catch (DuplicateKeyException e) {
            throw new BusinessException("team.agent-account-occupied", "账号已关联其他代理档案，请先解除原绑定", e);
        }
        profile.setVersion(nextVersion);
        TeamProfileSnapshot after = BeanConvertUtils.convert(profile, TeamProfileSnapshot.class);
        changeService.append(TeamEnum.ProfileType.AGENT, action, before, after);
        AgentVO result = new AgentVO();
        result.setId(profile.getId());
        result.setVersion(profile.getVersion());
        result.setStatus(profile.getStatus());
        return result;
    }

    private AgentVO redact(AgentVO profile) {
        UserPrincipal user = SecurityUtils.getCurrentUser();
        Set<String> permissions = user == null ? Set.of() : AuthorityUtils.authorityListToSet(user.getAuthorities());
        if (!permissions.contains("team-manager:account:bind")) {
            profile.setAccountBinding(null);
        }

        return profile;
    }
}
