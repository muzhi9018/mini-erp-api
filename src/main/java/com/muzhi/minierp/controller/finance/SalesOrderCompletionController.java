package com.muzhi.minierp.controller.finance;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.muzhi.minierp.model.JsonResult;
import com.muzhi.minierp.service.finance.ISalesOrderCompletionService;
import com.muzhi.minierp.vo.finance.OrderCompletionEligibilityVO;
import com.muzhi.minierp.vo.finance.OrderCompletionRevisionVO;
import com.muzhi.minierp.vo.finance.OrderPostingVO;
import com.muzhi.minierp.vo.finance.SalesOrderCompletionVO;
import com.muzhi.minierp.vo.finance.SalesOrderPostingFailureVO;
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
 * 订单财务完结预览、提交、入账前修订、独立入账及授权查询接口。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
@RestController
@RequestMapping("/orderCompletion")
@RequiredArgsConstructor
public class SalesOrderCompletionController {

    private final ISalesOrderCompletionService salesOrderCompletionService;

    /**
     * 读取已保存的完结记录及派生入账状态，未完结时返回空数据。
     */
    @GetMapping("/detail")
    @PreAuthorize("hasAnyAuthority('finance-manager:sales-order-cost:query', 'sales-manager:sales-order:query', 'sales-manager:sales-order:query-all')")
    public JsonResult<SalesOrderCompletionVO> detail(@RequestParam Long orderId) {
        FinanceValidation.id(orderId);
        SalesOrderCompletionVO result = salesOrderCompletionService.detail(orderId);
        return JsonResult.success(result);
    }

    /**
     * 读取订单完结资格及可定位到采购单的全部阻断原因。
     */
    @GetMapping("/eligibility")
    @PreAuthorize("hasAnyAuthority('finance-manager:sales-order-cost:query', 'sales-manager:sales-order:query', 'sales-manager:sales-order:query-all')")
    public JsonResult<OrderCompletionEligibilityVO> eligibility(@RequestParam Long orderId) {
        FinanceValidation.id(orderId);
        OrderCompletionEligibilityVO result = salesOrderCompletionService.eligibility(orderId);
        return JsonResult.success(result);
    }

    /**
     * 预览结算金额、账户、成本、利润及提成，不保存任何结果。
     */
    @PostMapping("/preview")
    @PreAuthorize("hasAuthority('finance-manager:sales-order-completion:create')")
    public JsonResult<SalesOrderCompletionVO> preview(@RequestBody SalesOrderCompletionVO form) {
        FinanceValidation.completion(form);
        SalesOrderCompletionVO result = salesOrderCompletionService.preview(form);
        return JsonResult.success(result);
    }

    /**
     * 财务确认完结，提交时按最新收款、成本及采购重新计算并保存待入账记录。
     */
    @PostMapping("/complete")
    @PreAuthorize("hasAuthority('finance-manager:sales-order-completion:create')")
    public JsonResult<SalesOrderCompletionVO> complete(@RequestBody SalesOrderCompletionVO form) {
        FinanceValidation.completionConfirmation(form);
        SalesOrderCompletionVO result = salesOrderCompletionService.complete(form);
        return JsonResult.success(result);
    }

    /**
     * 预览入账前财务修订，不保存修改。
     */
    @PostMapping("/revise/preview")
    @PreAuthorize("hasAuthority('finance-manager:sales-order-completion:revise')")
    public JsonResult<SalesOrderCompletionVO> revisePreview(@RequestBody SalesOrderCompletionVO form) {
        FinanceValidation.completionRevisionPreview(form);
        SalesOrderCompletionVO result = salesOrderCompletionService.revisePreview(form);
        return JsonResult.success(result);
    }

    /**
     * 提交入账前财务修订，保留前后快照且不重置原计划入账时间。
     */
    @PostMapping("/revise")
    @PreAuthorize("hasAuthority('finance-manager:sales-order-completion:revise')")
    public JsonResult<SalesOrderCompletionVO> revise(@RequestBody SalesOrderCompletionVO form) {
        FinanceValidation.completionRevision(form);
        SalesOrderCompletionVO result = salesOrderCompletionService.revise(form);
        return JsonResult.success(result);
    }

    /**
     * 分页读取完结记录入账前修订历史及前后快照。
     */
    @GetMapping("/revise/history")
    @PreAuthorize("hasAuthority('finance-manager:sales-order-completion:history')")
    public JsonResult<IPage<OrderCompletionRevisionVO>> revisionHistory(
            @RequestParam Long orderId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize) {
        FinanceValidation.id(orderId);
        FinanceValidation.page(pageNum, pageSize);
        IPage<OrderCompletionRevisionVO> result = salesOrderCompletionService.revisionHistory(
                orderId, pageNum, pageSize);
        return JsonResult.success(result);
    }

    /**
     * 手动入账或失败重试，入账金额、账户及正式计提只能取自锁定完结记录。
     */
    @PostMapping("/post")
    @PreAuthorize("hasAuthority('finance-manager:sales-order-completion:post')")
    public JsonResult<SalesOrderCompletionVO> post(@RequestBody OrderPostingVO form) {
        FinanceValidation.posting(form);
        SalesOrderCompletionVO result = salesOrderCompletionService.post(form);
        return JsonResult.success(result);
    }

    /**
     * 查询实际入账结果，未入账时返回待入账或历史完结状态。
     */
    @GetMapping("/posting/result")
    @PreAuthorize("hasAnyAuthority('finance-manager:sales-order-cost:query', 'finance-manager:sales-order-completion:post', 'finance-manager:sales-order-completion:posting-query', 'sales-manager:sales-order:query', 'sales-manager:sales-order:query-all')")
    public JsonResult<SalesOrderCompletionVO> postingResult(@RequestParam Long orderId) {
        FinanceValidation.id(orderId);
        SalesOrderCompletionVO result = salesOrderCompletionService.detail(orderId);
        return JsonResult.success(result);
    }

    /**
     * 分页查询入账失败历史，仅追加记录且需独立查询权限。
     */
    @GetMapping("/posting/failure/list")
    @PreAuthorize("hasAuthority('finance-manager:sales-order-completion:posting-query')")
    public JsonResult<IPage<SalesOrderPostingFailureVO>> postingFailures(
            @RequestParam Long orderId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize) {
        FinanceValidation.id(orderId);
        FinanceValidation.page(pageNum, pageSize);
        IPage<SalesOrderPostingFailureVO> result = salesOrderCompletionService.postingFailures(
                orderId, pageNum, pageSize);
        return JsonResult.success(result);
    }
}
