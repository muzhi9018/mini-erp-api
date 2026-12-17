package com.muzhi.minierp.controller.team;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.muzhi.minierp.entity.team.TeamProfileChange;
import com.muzhi.minierp.enums.CurrencyEnum;
import com.muzhi.minierp.enums.TeamEnum;
import com.muzhi.minierp.model.JsonResult;
import com.muzhi.minierp.service.team.*;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.vo.team.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

/**
 * <p>
 * 销售员档案管理 HTTP 接口。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-02
 */
@RestController
@RequestMapping("/salesperson")
@RequiredArgsConstructor
public class SalespersonController {

    private final ISalespersonService salespersonService;

    private final ITeamProfileChangeService teamProfileChangeService;

    /**
     * 分页查询档案，比例和账号信息由服务端按权限裁剪。
     */
    @GetMapping("/findByPage")
    @PreAuthorize("hasAuthority('team-manager:salesperson:query')")
    public JsonResult<IPage<SalespersonVO>> findByPage(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize,
            TeamProfileQueryVO query) {
        TeamProfileValidation.page(query, pageNum, pageSize);
        IPage<SalespersonVO> page = salespersonService.findByPage(pageNum, pageSize, query);
        return JsonResult.success(page);
    }

    /**
     * 读取档案详情。
     */
    @GetMapping("/detail")
    @PreAuthorize("hasAuthority('team-manager:salesperson:query')")
    public JsonResult<SalespersonVO> detail(@RequestParam Long id) {
        TeamProfileValidation.id(id);
        SalespersonVO profile = salespersonService.detail(id);
        return JsonResult.success(profile);
    }

    /**
     * 新增独立档案，状态固定初始化为启用。
     */
    @PostMapping("/create")
    @PreAuthorize("hasAuthority('team-manager:salesperson:create') and hasAuthority('team-manager:salesperson:update-commission') and (#query == null or !#query.hasSalaryChange() or hasAuthority('team-manager:salesperson:update-salary')) and (#query == null or #query.accountBinding == null or hasAuthority('team-manager:salesperson:bind-user'))")
    public JsonResult<SalespersonVO> create(@RequestBody SalespersonVO query) {
        this.validateProfile(query);
        Assert.isNull(query.getCommissionRate(), "team.rate-required", "提成和分配比例不能为空");
        SalespersonVO result = salespersonService.create(query);
        return JsonResult.success(result);
    }

    /**
     * 保存资料和显式提交的敏感配置，省略的配置保持原值。
     */
    @PostMapping("/update")
    @PreAuthorize("hasAuthority('team-manager:salesperson:update') and (#query == null or !#query.hasConfiguration() or hasAuthority('team-manager:salesperson:update-commission')) and (#query == null or !#query.hasSalaryChange() or hasAuthority('team-manager:salesperson:update-salary')) and (#query == null or #query.accountBinding == null or hasAuthority('team-manager:salesperson:bind-user'))")
    public JsonResult<SalespersonVO> update(@RequestBody SalespersonVO query) {
        this.validateProfile(query);
        TeamProfileValidation.version(query.getId(), query.getVersion());
        SalespersonVO result = salespersonService.updateProfile(query);
        return JsonResult.success(result);
    }

    /**
     * 绑定、替换或解除已有账号，不能修改账号状态和角色。
     */
    @PostMapping("/account/bind")
    @PreAuthorize("hasAuthority('team-manager:salesperson:bind-user')")
    public JsonResult<SalespersonVO> bindAccount(@RequestBody SalespersonVO query) {
        Assert.isNull(query, "team.request-required", "档案信息不能为空");
        TeamProfileValidation.version(query.getId(), query.getVersion());
        Assert.isNull(query.getAccountBinding(), "team.binding-required", "请提交账号绑定信息");
        TeamProfileValidation.account(query.getAccountBinding());
        SalespersonVO result = salespersonService.bindAccount(query);
        return JsonResult.success(result);
    }

    /**
     * 显式设置启停状态，带期望版本且不执行反向切换。
     */
    @PostMapping("/change/status")
    @PreAuthorize("hasAuthority('team-manager:salesperson:change-status')")
    public JsonResult<SalespersonVO> changeStatus(@RequestBody SalespersonVO query) {
        Assert.isNull(query, "team.request-required", "档案信息不能为空");
        TeamProfileValidation.version(query.getId(), query.getVersion());
        TeamProfileValidation.status(query.getStatus());
        SalespersonVO result = salespersonService.changeStatus(query);
        return JsonResult.success(result);
    }

    /**
     * 按版本倒序查询变化记录，与详情使用相同的字段权限。
     */
    @GetMapping("/changes")
    @PreAuthorize("hasAuthority('team-manager:salesperson:query')")
    public JsonResult<IPage<TeamProfileChange>> changes(
            @RequestParam Long id,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize) {
        TeamProfileValidation.id(id);
        TeamProfileQueryVO pagination = new TeamProfileQueryVO();
        TeamProfileValidation.page(pagination, pageNum, pageSize);
        salespersonService.detail(id);
        IPage<TeamProfileChange> page = teamProfileChangeService.findByPage(TeamEnum.ProfileType.SALESPERSON, id, pageNum, pageSize);
        return JsonResult.success(page);
    }

    /**
     * 仅修改自身提成比例，适用于只有提成维护权限的操作者。
     */
    @PostMapping("/update/commission")
    @PreAuthorize("hasAuthority('team-manager:salesperson:update-commission')")
    public JsonResult<SalespersonVO> updateCommission(@RequestBody SalespersonVO query) {
        Assert.isNull(query, "team.request-required", "档案信息不能为空");
        TeamProfileValidation.version(query.getId(), query.getVersion());
        Assert.isNull(query.getCommissionRate(), "team.rate-required", "提成和分配比例不能为空");
        TeamProfileValidation.configuration(query);
        Assert.isTrue(query.getAgentId() != null, "team.commission-only", "此接口只修改自身提成，请通过档案编辑维护代理关系");
        SalespersonVO result = salespersonService.updateCommission(query);
        return JsonResult.success(result);
    }

    private void validateProfile(SalespersonVO query) {
        Assert.isNull(query, "team.request-required", "档案信息不能为空");
        String name = TeamProfileValidation.name(query.getName(), query.getPhone(), query.getRemark());
        query.setName(name);
        TeamProfileValidation.account(query.getAccountBinding());
        TeamProfileValidation.configuration(query);
        BigDecimal salary = query.getBaseSalary();
        if (salary != null) {
            boolean invalid = Boolean.TRUE.equals(query.getClearBaseSalary())
                    || salary.signum() < 0 || salary.stripTrailingZeros().scale() > 2
                    || salary.compareTo(CurrencyEnum.AMOUNT_UPPER_EXCLUSIVE) >= 0;
            Assert.isTrue(invalid, "team.salary-invalid", "基本工资须非负，整数最多14位，小数最多2位");
        }
    }
}
