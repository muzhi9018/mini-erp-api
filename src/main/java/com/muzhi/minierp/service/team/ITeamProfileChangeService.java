package com.muzhi.minierp.service.team;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.muzhi.minierp.entity.team.TeamProfileChange;
import com.muzhi.minierp.enums.TeamEnum;
import com.muzhi.minierp.model.team.TeamProfileSnapshot;

/**
 * <p>
 * 档案变化记录的业务追加与查询服务。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-02
 */
public interface ITeamProfileChangeService extends IService<TeamProfileChange> {

    /**
     * 在来源档案事务中追加一个成功版本的完整业务快照。
     */
    void append(TeamEnum.ProfileType type, TeamEnum.Action action, TeamProfileSnapshot before, TeamProfileSnapshot after);

    /**
     * 按版本倒序返回授权字段；pageNum 为页码，pageSize 为每页数量。
     */
    IPage<TeamProfileChange> findByPage(TeamEnum.ProfileType type, Long id, Integer pageNum, Integer pageSize);
}
