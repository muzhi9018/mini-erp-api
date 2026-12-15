package com.muzhi.minierp.service.team.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.muzhi.minierp.entity.team.TeamProfileChange;
import com.muzhi.minierp.enums.TeamEnum;
import com.muzhi.minierp.mapper.team.TeamProfileChangeMapper;
import com.muzhi.minierp.model.UserPrincipal;
import com.muzhi.minierp.model.team.TeamProfileSnapshot;
import com.muzhi.minierp.security.SecurityUtils;
import com.muzhi.minierp.service.team.ITeamProfileChangeService;
import com.muzhi.minierp.util.Assert;
import org.springframework.stereotype.Service;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

/**
 * <p>
 * 档案版本历史的事务追加和字段授权。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-02
 */
@Service
public class TeamProfileChangeServiceImpl extends ServiceImpl<TeamProfileChangeMapper, TeamProfileChange> implements ITeamProfileChangeService {

    @Override
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void append(TeamEnum.ProfileType type, TeamEnum.Action action, TeamProfileSnapshot before, TeamProfileSnapshot after) {
        TeamProfileChange change = new TeamProfileChange();
        change.setOperatorRoleCode(SecurityUtils.getCurrentUser().getRoleCode());
        change.setProfileType(type.getCode());
        change.setProfileId(after.getId());
        change.setProfileVersion(after.getVersion());
        change.setAction(action.getCode());
        change.setBeforeData(before);
        change.setAfterData(after);
        change.setIsDeleted(false);
        int inserted = super.baseMapper.insert(change);
        Assert.isTrue(inserted != 1, "team.save-failed", "保存档案失败，请重新查询后重试");
    }

    @Override
    public IPage<TeamProfileChange> findByPage(TeamEnum.ProfileType type, Long id, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<TeamProfileChange> query = Wrappers.lambdaQuery();
        query.eq(TeamProfileChange::getProfileType, type.getCode());
        query.eq(TeamProfileChange::getProfileId, id);
        query.orderByDesc(TeamProfileChange::getProfileVersion);
        IPage<TeamProfileChange> page = new Page<>(pageNum, pageSize);
        page = super.baseMapper.selectPage(page, query);
        return page.convert(this::redact);
    }

    private TeamProfileChange redact(TeamProfileChange change) {
        boolean agent = TeamEnum.ProfileType.AGENT.getCode().equals(change.getProfileType());
        String permission = agent ? "team-manager:agent:bind-user" : "team-manager:salesperson:bind-user";
        this.redactSnapshot(change.getBeforeData(), permission);
        this.redactSnapshot(change.getAfterData(), permission);
        return change;
    }

    /**
     * 仅裁剪本次查询的内存快照，不回写历史记录。
     */
    private void redactSnapshot(TeamProfileSnapshot snapshot, String permission) {
        if (snapshot == null) {
            return;
        }
        UserPrincipal user = SecurityUtils.getCurrentUser();
        Set<String> permissions = user == null ? Set.of() : AuthorityUtils.authorityListToSet(user.getAuthorities());
        if (!permissions.contains(permission)) {
            snapshot.setUserId(null);
        }
        if (!permissions.contains("team-manager:salesperson:salary-query")) {
            snapshot.setBaseSalary(null);
        }
        if (!permissions.contains("team-manager:salesperson:commission-query")) {
            snapshot.setCommissionRate(null);
            snapshot.setAgentCommissionShareRate(null);
            snapshot.setAgentProfitShareRate(null);
        }
    }
}
