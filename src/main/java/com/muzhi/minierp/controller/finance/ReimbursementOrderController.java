package com.muzhi.minierp.controller.finance;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.muzhi.minierp.controller.purchase.PurchaseValidation;
import com.muzhi.minierp.model.JsonResult;
import com.muzhi.minierp.service.finance.IReimbursementOrderService;
import com.muzhi.minierp.vo.finance.ReimbursementOrderStatVO;
import com.muzhi.minierp.vo.finance.ReimbursementOrderVO;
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
 * 员工报销单核对、补正及来源回查 前端控制器
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@RestController
@RequestMapping("/reimbursementOrder")
@RequiredArgsConstructor
public class ReimbursementOrderController {

    private final IReimbursementOrderService reimbursementOrderService;

    /**
     * 分页查询报销单，员工本人仅查看自己的报销。
     */
    @GetMapping("/list")
    @PreAuthorize("hasAuthority('finance-manager:reimbursement-order:query')")
    public JsonResult<IPage<ReimbursementOrderVO>> list(
            ReimbursementOrderVO query,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize) {
        PurchaseValidation.page(pageNum, pageSize);
        PurchaseValidation.reimbursementQuery(query);
        IPage<ReimbursementOrderVO> result = reimbursementOrderService.list(query, pageNum, pageSize);
        return JsonResult.success(result);
    }

    /**
     * 统计报销金额、已实付净额、待核对及已驳回笔数。
     */
    @GetMapping("/stat")
    @PreAuthorize("hasAuthority('finance-manager:reimbursement-order:query')")
    public JsonResult<ReimbursementOrderStatVO> stat(ReimbursementOrderVO query) {
        PurchaseValidation.reimbursementQuery(query);
        ReimbursementOrderStatVO result = reimbursementOrderService.stat(query);
        return JsonResult.success(result);
    }

    /**
     * 读取报销单详情（含来源垫付原件、补正凭证、员工付款单及实付回执）。
     */
    @GetMapping("/detail")
    @PreAuthorize("hasAuthority('finance-manager:reimbursement-order:query')")
    public JsonResult<ReimbursementOrderVO> detail(@RequestParam Long id) {
        PurchaseValidation.id(id);
        ReimbursementOrderVO result = reimbursementOrderService.detail(id);
        return JsonResult.success(result);
    }

    /**
     * 补正垫付凭证，不覆盖原审批凭证，驳回状态下自动回到待报销核对。
     */
    @PostMapping("/supplement")
    @PreAuthorize("hasAuthority('finance-manager:reimbursement-order:supplement')")
    public JsonResult<ReimbursementOrderVO> supplement(@RequestBody ReimbursementOrderVO form) {
        PurchaseValidation.reimbursementSupplement(form);
        ReimbursementOrderVO result = reimbursementOrderService.supplement(form);
        return JsonResult.success(result);
    }

    /**
     * 财务报销核对通过，核对员工及收款资料并生成员工报销付款单。
     */
    @PostMapping("/review/approve")
    @PreAuthorize("hasAuthority('finance-manager:reimbursement-order:review')")
    public JsonResult<ReimbursementOrderVO> approve(@RequestBody ReimbursementOrderVO form) {
        PurchaseValidation.reimbursementApprove(form);
        ReimbursementOrderVO result = reimbursementOrderService.approve(form);
        return JsonResult.success(result);
    }

    /**
     * 财务报销核对驳回，保留原因供补正垫付凭证。
     */
    @PostMapping("/review/reject")
    @PreAuthorize("hasAuthority('finance-manager:reimbursement-order:review')")
    public JsonResult<ReimbursementOrderVO> reject(@RequestBody ReimbursementOrderVO form) {
        PurchaseValidation.reimbursementReject(form);
        ReimbursementOrderVO result = reimbursementOrderService.reject(form);
        return JsonResult.success(result);
    }
}
