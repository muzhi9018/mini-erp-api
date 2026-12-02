package com.muzhi.minierp.service.team;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.muzhi.minierp.entity.team.Agent;
import com.muzhi.minierp.vo.team.*;

/**
 * <p>
 * 代理档案业务服务，不提供删除入口。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-02
 */
public interface IAgentService extends IService<Agent> {

    /**
     * 分页查询授权范围内的档案，pageNum 为页码，pageSize 为每页数量。
     */
    IPage<AgentVO> findByPage(Integer pageNum, Integer pageSize, TeamProfileQueryVO query);

    /**
     * 读取档案详情并裁剪敏感字段。
     */
    AgentVO detail(Long id);

    /**
     * 新增档案及完整变化记录。
     */
    AgentVO create(AgentVO query);

    /**
     * 按期望版本保存资料及显式提交的配置、账号绑定。
     */
    AgentVO updateProfile(AgentVO query);

    /**
     * 按期望版本绑定、替换或解除账号，不修改基本资料。
     */
    AgentVO bindAccount(AgentVO query);

    /**
     * 按期望版本设置目标状态，不联动账号或其他档案。
     */
    AgentVO changeStatus(AgentVO query);

    /**
     * 仅按认证账号查询当前代理名下销售员及两项分配比例。
     */
    IPage<SalespersonVO> mySalespeople(Integer pageNum, Integer pageSize, TeamProfileQueryVO query);
}
