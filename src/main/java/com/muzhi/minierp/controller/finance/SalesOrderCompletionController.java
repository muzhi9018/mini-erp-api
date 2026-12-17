package com.muzhi.minierp.controller.finance;

import com.muzhi.minierp.model.JsonResult;
import com.muzhi.minierp.service.finance.ISalesOrderCompletionService;
import com.muzhi.minierp.vo.finance.SalesOrderCompletionVO;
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
 * 订单财务完结预览、提交及完结记录查询接口。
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
     * 读取已保存的完结记录，未完结时返回空数据。
     */
    @GetMapping("/detail")
    @PreAuthorize("hasAnyAuthority('finance-manager:sales-order-cost:query', 'sales-manager:sales-order:query', 'sales-manager:sales-order:query-all')")
    public JsonResult<SalesOrderCompletionVO> detail(@RequestParam Long orderId) {
        FinanceValidation.id(orderId);
        SalesOrderCompletionVO result = salesOrderCompletionService.detail(orderId);
        return JsonResult.success(result);
    }

    /**
     * 预览结算金额对应的成本、参考汇率和利润，不保存任何结果。
     */
    @PostMapping("/preview")
    @PreAuthorize("hasAuthority('finance-manager:sales-order-completion:create')")
    public JsonResult<SalesOrderCompletionVO> preview(@RequestBody SalesOrderCompletionVO form) {
        FinanceValidation.completion(form);
        SalesOrderCompletionVO result = salesOrderCompletionService.preview(form);
        return JsonResult.success(result);
    }

    /**
     * 财务确认完结，提交时按最新收款和成本重新计算并锁定订单。
     */
    @PostMapping("/complete")
    @PreAuthorize("hasAuthority('finance-manager:sales-order-completion:create')")
    public JsonResult<SalesOrderCompletionVO> complete(@RequestBody SalesOrderCompletionVO form) {
        FinanceValidation.completionConfirmation(form);
        SalesOrderCompletionVO result = salesOrderCompletionService.complete(form);
        return JsonResult.success(result);
    }
}
