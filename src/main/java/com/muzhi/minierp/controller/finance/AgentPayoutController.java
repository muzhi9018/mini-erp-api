package com.muzhi.minierp.controller.finance;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.muzhi.minierp.model.JsonResult;
import com.muzhi.minierp.service.finance.IAgentPayoutService;
import com.muzhi.minierp.vo.finance.AgentPayoutPreviewVO;
import com.muzhi.minierp.vo.finance.AgentPayoutQueryVO;
import com.muzhi.minierp.vo.finance.AgentPayoutVO;
import com.muzhi.minierp.vo.finance.PersonnelPayoutActionVO;
import com.muzhi.minierp.vo.finance.PersonnelPayoutChangeVO;
import com.muzhi.minierp.vo.finance.PersonnelPayoutGenerateVO;
import com.muzhi.minierp.vo.finance.PersonnelPayoutStatVO;
import com.muzhi.minierp.vo.finance.PersonnelPayoutSupplementVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * <p>
 * 代理佣金发放单预览、独立生成、核对、复核、补发及查询控制器。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@RestController
@RequestMapping("/agentPayout")
@RequiredArgsConstructor
public class AgentPayoutController {

    private final IAgentPayoutService agentPayoutService;

    /**
     * 分页查询当前角色范围内的佣金发放单。
     */
    @GetMapping("/list")
    @PreAuthorize("hasAuthority('finance-manager:agent-payout:query')")
    public JsonResult<IPage<AgentPayoutVO>> list(AgentPayoutQueryVO query,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize) {
        PersonnelPayoutValidation.agentQuery(query, pageNum, pageSize);
        return JsonResult.success(agentPayoutService.list(query, pageNum, pageSize));
    }

    /**
     * 按与列表相同的筛选条件统计全部筛选结果。
     */
    @GetMapping("/stat")
    @PreAuthorize("hasAuthority('finance-manager:agent-payout:query')")
    public JsonResult<PersonnelPayoutStatVO> stat(AgentPayoutQueryVO query) {
        PersonnelPayoutValidation.agentQuery(query, 1, 15);
        return JsonResult.success(agentPayoutService.stat(query));
    }

    /**
     * 读取佣金发放单详情、逐单来源及回执。
     */
    @GetMapping("/detail")
    @PreAuthorize("hasAuthority('finance-manager:agent-payout:query')")
    public JsonResult<AgentPayoutVO> detail(@RequestParam Long id) {
        PersonnelPayoutValidation.id(id);
        return JsonResult.success(agentPayoutService.detail(id));
    }

    /**
     * 财务按月预览代理佣金、已有发放单及失败记录。
     */
    @GetMapping("/preview")
    @PreAuthorize("hasAuthority('finance-manager:agent-payout:query')")
    public JsonResult<AgentPayoutPreviewVO> preview(@RequestParam String payoutMonth) {
        PersonnelPayoutValidation.monthQuery(payoutMonth);
        return JsonResult.success(agentPayoutService.preview(payoutMonth));
    }

    /**
     * 财务或管理员为单个代理独立生成佣金发放单，不含基本工资且不出账。
     */
    @PostMapping("/generate")
    @PreAuthorize("hasAuthority('finance-manager:agent-payout:generate')")
    public JsonResult<AgentPayoutVO> generate(@RequestBody PersonnelPayoutGenerateVO form) {
        PersonnelPayoutValidation.generate(form);
        return JsonResult.success(agentPayoutService.generate(form));
    }

    /**
     * 维护佣金发放单收款资料快照。
     */
    @PostMapping("/receiver/update")
    @PreAuthorize("hasAuthority('finance-manager:agent-payout:update-account')")
    public JsonResult<AgentPayoutVO> updateAccount(@RequestBody AgentPayoutVO form) {
        PersonnelPayoutValidation.agentAccount(form);
        return JsonResult.success(agentPayoutService.updateAccount(form));
    }

    /**
     * 提交佣金发放单复核。
     */
    @PostMapping("/submit")
    @PreAuthorize("hasAuthority('finance-manager:agent-payout:submit')")
    public JsonResult<AgentPayoutVO> submit(@RequestBody PersonnelPayoutActionVO form) {
        PersonnelPayoutValidation.action(form, false);
        return JsonResult.success(agentPayoutService.submit(form));
    }

    /**
     * 复核退回佣金发放单并记录原因。
     */
    @PostMapping("/reject")
    @PreAuthorize("hasAuthority('finance-manager:agent-payout:review')")
    public JsonResult<AgentPayoutVO> reject(@RequestBody PersonnelPayoutActionVO form) {
        PersonnelPayoutValidation.action(form, true);
        return JsonResult.success(agentPayoutService.reject(form));
    }

    /**
     * 复核通过佣金发放单并同事务建立唯一有效统一付款单。
     */
    @PostMapping("/approve")
    @PreAuthorize("hasAuthority('finance-manager:agent-payout:review')")
    public JsonResult<AgentPayoutVO> approve(@RequestBody PersonnelPayoutActionVO form) {
        PersonnelPayoutValidation.action(form, false);
        return JsonResult.success(agentPayoutService.approve(form));
    }

    /**
     * 对原正常佣金单逐单证明增量后生成正向补发单。
     */
    @PostMapping("/supplement")
    @PreAuthorize("hasAuthority('finance-manager:agent-payout:supplement')")
    public JsonResult<AgentPayoutVO> supplement(@RequestBody PersonnelPayoutSupplementVO form) {
        PersonnelPayoutValidation.supplement(form);
        return JsonResult.success(agentPayoutService.supplement(form));
    }

    /**
     * 分页查询佣金发放单操作、复核及失败历史。
     */
    @GetMapping("/changes")
    @PreAuthorize("hasAuthority('finance-manager:agent-payout:query')")
    public JsonResult<IPage<PersonnelPayoutChangeVO>> changes(@RequestParam Long id,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize) {
        PersonnelPayoutValidation.id(id);
        PersonnelPayoutValidation.agentQuery(null, pageNum, pageSize);
        return JsonResult.success(agentPayoutService.changes(id, pageNum, pageSize));
    }
}
