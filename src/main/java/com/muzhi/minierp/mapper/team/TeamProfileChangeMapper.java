package com.muzhi.minierp.mapper.team;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.muzhi.minierp.entity.team.TeamProfileChange;

/**
 * <p>
 * 销售员与代理档案变更记录，每次成功写入一条，仅新增和查询，不随来源档案或账号删除 Mapper 接口
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-02
 */
public interface TeamProfileChangeMapper extends BaseMapper<TeamProfileChange> {

}
