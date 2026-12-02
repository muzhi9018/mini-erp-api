package com.muzhi.minierp.controller.team;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.muzhi.minierp.entity.team.TeamProfileChange;
import com.muzhi.minierp.enums.TeamEnum;
import com.muzhi.minierp.model.JsonResult;
import com.muzhi.minierp.service.team.*;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.vo.team.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * <p>
 * 代理档案管理 HTTP 接口。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-02
 */
@RestController
@RequestMapping("/agent")
@RequiredArgsConstructor
public class AgentController {

    private final IAgentService agentService;

    private final ITeamProfileChangeService teamProfileChangeService;

    private final ISalespersonService salespersonService;

    /**
     * 分页查询档案，比例和账号信息由服务端按权限裁剪。
     */
    @GetMapping("/findByPage")
    @PreAuthorize("hasAuthority('team-manager:agent:query')")
    public JsonResult<IPage<AgentVO>> findByPage(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize,
            TeamProfileQueryVO query) {
        TeamProfileValidation.page(query, pageNum, pageSize);
        IPage<AgentVO> page = agentService.findByPage(pageNum, pageSize, query);
        return JsonResult.success(page);
    }

    /**
     * 读取档案详情。
     */
    @GetMapping("/detail")
    @PreAuthorize("hasAuthority('team-manager:agent:query')")
    public JsonResult<AgentVO> detail(@RequestParam Long id) {
        TeamProfileValidation.id(id);
        AgentVO profile = agentService.detail(id);
        return JsonResult.success(profile);
    }

    /**
     * 新增独立档案，状态固定初始化为启用。
     */
    @PostMapping("/create")
    @PreAuthorize("hasAuthority('team-manager:agent:create') and (#query == null or #query.accountBinding == null or hasAuthority('team-manager:agent:bind-user'))")
    public JsonResult<AgentVO> create(@RequestBody AgentVO query) {
        this.validateProfile(query);
        AgentVO result = agentService.create(query);
        return JsonResult.success(result);
    }

    /**
     * 保存资料和显式提交的敏感配置，省略的配置保持原值。
     */
    @PostMapping("/update")
    @PreAuthorize("hasAuthority('team-manager:agent:update') and (#query == null or #query.accountBinding == null or hasAuthority('team-manager:agent:bind-user'))")
    public JsonResult<AgentVO> update(@RequestBody AgentVO query) {
        this.validateProfile(query);
        TeamProfileValidation.version(query.getId(), query.getVersion());
        AgentVO result = agentService.updateProfile(query);
        return JsonResult.success(result);
    }

    /**
     * 绑定、替换或解除已有账号，不能修改账号状态和角色。
     */
    @PostMapping("/account/bind")
    @PreAuthorize("hasAuthority('team-manager:agent:bind-user')")
    public JsonResult<AgentVO> bindAccount(@RequestBody AgentVO query) {
        Assert.isNull(query, "team.request-required", "档案信息不能为空");
        TeamProfileValidation.version(query.getId(), query.getVersion());
        Assert.isNull(query.getAccountBinding(), "team.binding-required", "请提交账号绑定信息");
        TeamProfileValidation.account(query.getAccountBinding());
        AgentVO result = agentService.bindAccount(query);
        return JsonResult.success(result);
    }

    /**
     * 显式设置启停状态，带期望版本且不执行反向切换。
     */
    @PostMapping("/change/status")
    @PreAuthorize("hasAuthority('team-manager:agent:change-status')")
    public JsonResult<AgentVO> changeStatus(@RequestBody AgentVO query) {
        Assert.isNull(query, "team.request-required", "档案信息不能为空");
        TeamProfileValidation.version(query.getId(), query.getVersion());
        TeamProfileValidation.status(query.getStatus());
        AgentVO result = agentService.changeStatus(query);
        return JsonResult.success(result);
    }

    /**
     * 按版本倒序查询变化记录，与详情使用相同的字段权限。
     */
    @GetMapping("/changes")
    @PreAuthorize("hasAuthority('team-manager:agent:query')")
    public JsonResult<IPage<TeamProfileChange>> changes(
            @RequestParam Long id,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize) {
        TeamProfileValidation.id(id);
        TeamProfileQueryVO pagination = new TeamProfileQueryVO();
        TeamProfileValidation.page(pagination, pageNum, pageSize);
        agentService.detail(id);
        IPage<TeamProfileChange> page = teamProfileChangeService.findByPage(TeamEnum.ProfileType.AGENT, id, pageNum, pageSize);
        return JsonResult.success(page);
    }

    /**
     * 按认证账号读取本人名单，不接收代理 ID。
     */
    @GetMapping("/my-salespeople")
    @PreAuthorize("hasAuthority('team-manager:agent:my-salespeople:query')")
    public JsonResult<IPage<SalespersonVO>> mySalespeople(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize,
            TeamProfileQueryVO query) {
        TeamProfileValidation.myPage(query, pageNum, pageSize);
        IPage<SalespersonVO> page = agentService.mySalespeople(pageNum, pageSize, query);
        return JsonResult.success(page);
    }

    /**
     * 代理管理详情中的当前销售员名单，不能仅凭代理管理查询权限展开。
     */
    @GetMapping("/salespeople")
    @PreAuthorize("hasAuthority('team-manager:agent:query') and hasAuthority('team-manager:salesperson:query')")
    public JsonResult<IPage<SalespersonVO>> salespeople(
            @RequestParam Long id,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize,
            TeamProfileQueryVO query) {
        TeamProfileValidation.id(id);
        query.setAgentId(id);
        TeamProfileValidation.page(query, pageNum, pageSize);
        agentService.detail(id);
        IPage<SalespersonVO> page = salespersonService.findByPage(pageNum, pageSize, query);
        return JsonResult.success(page);
    }

    private void validateProfile(AgentVO query) {
        Assert.isNull(query, "team.request-required", "档案信息不能为空");
        String name = TeamProfileValidation.name(query.getName(), query.getPhone(), query.getRemark());
        query.setName(name);
        TeamProfileValidation.account(query.getAccountBinding());
    }
}
