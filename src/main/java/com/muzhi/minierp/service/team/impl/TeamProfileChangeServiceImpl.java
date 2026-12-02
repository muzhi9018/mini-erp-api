package com.muzhi.minierp.service.team.impl;

import com.muzhi.minierp.entity.team.TeamProfileChange;
import com.muzhi.minierp.mapper.team.TeamProfileChangeMapper;
import com.muzhi.minierp.service.team.ITeamProfileChangeService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 销售员与代理档案变更记录，每次成功写入一条，仅新增和查询，不随来源档案或账号删除 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-02
 */
@Service
public class TeamProfileChangeServiceImpl extends ServiceImpl<TeamProfileChangeMapper, TeamProfileChange> implements ITeamProfileChangeService {

}
