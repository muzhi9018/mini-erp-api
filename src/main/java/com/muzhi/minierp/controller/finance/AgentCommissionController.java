package com.muzhi.minierp.controller.finance;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.muzhi.minierp.model.JsonResult;
import com.muzhi.minierp.service.finance.ICommissionQueryService;
import com.muzhi.minierp.vo.finance.AgentCommissionStatVO;
import com.muzhi.minierp.vo.finance.AgentCommissionVO;
import com.muzhi.minierp.vo.finance.CommissionQueryVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * <p>
 * 财务管理代理佣金独立查询接口。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@RestController
@RequestMapping("/agentCommission")
@RequiredArgsConstructor
public class AgentCommissionController {

    private final ICommissionQueryService commissionQueryService;

    /**
     * 分页查询当前角色数据范围内的正式代理佣金明细。
     */
    @GetMapping("/list")
    @PreAuthorize("hasAuthority('finance-manager:agent-commission:query')")
    public JsonResult<IPage<AgentCommissionVO>> list(CommissionQueryVO query,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize) {
        FinanceValidation.page(pageNum, pageSize);
        FinanceValidation.commissionQuery(query);
        return JsonResult.success(commissionQueryService.agentPage(query, pageNum, pageSize));
    }

    /**
     * 按与列表一致的筛选条件汇总当前角色数据范围内的代理佣金。
     */
    @GetMapping("/stat")
    @PreAuthorize("hasAuthority('finance-manager:agent-commission:query')")
    public JsonResult<AgentCommissionStatVO> stat(CommissionQueryVO query) {
        FinanceValidation.commissionQuery(query);
        return JsonResult.success(commissionQueryService.agentStat(query));
    }

    /**
     * 读取单笔正式完结记录的代理佣金明细及成本依据。
     */
    @GetMapping("/detail")
    @PreAuthorize("hasAuthority('finance-manager:agent-commission:query')")
    public JsonResult<AgentCommissionVO> detail(@RequestParam Long completionId) {
        FinanceValidation.require(completionId, "finance.commission.id-invalid", "请指定完结记录");
        return JsonResult.success(commissionQueryService.agentDetail(completionId));
    }
}
