package com.muzhi.minierp.service.team;

import com.muzhi.minierp.entity.team.TeamProfileChange;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 销售员与代理档案变更记录，每次成功写入一条，仅新增和查询，不随来源档案或账号删除 服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-02
 */
public interface ITeamProfileChangeService extends IService<TeamProfileChange> {

}
