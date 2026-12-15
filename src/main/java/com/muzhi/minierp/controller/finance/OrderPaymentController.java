package com.muzhi.minierp.controller.finance;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.muzhi.minierp.model.JsonResult;
import com.muzhi.minierp.service.finance.IOrderPaymentService;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.vo.finance.OrderPaymentVO;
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
 * 订单收款录入、财务审核列表及通过驳回接口。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
@RestController
@RequestMapping("/orderPayment")
@RequiredArgsConstructor
public class OrderPaymentController {

    private final IOrderPaymentService orderPaymentService;

    /**
     * 订单详情收款区，待审核与已生效分别返回。
     */
    @GetMapping("/list")
    @PreAuthorize("hasAnyAuthority('sales-manager:order:query', 'sales-manager:order:query-all', 'finance-manager:payment-review:query')")
    public JsonResult<IPage<OrderPaymentVO>> list(
            @RequestParam Long orderId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize) {
        FinanceValidation.id(orderId);
        FinanceValidation.page(pageNum, pageSize);
        IPage<OrderPaymentVO> result = orderPaymentService.findByOrder(orderId, pageNum, pageSize);
        return JsonResult.success(result);
    }

    /**
     * 财务审核列表，订单号、客户名称、录入人和状态分别筛选。
     */
    @GetMapping("/review/page")
    @PreAuthorize("hasAuthority('finance-manager:payment-review:query')")
    public JsonResult<IPage<OrderPaymentVO>> reviewPage(
            OrderPaymentVO query,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize) {
        FinanceValidation.page(pageNum, pageSize);
        FinanceValidation.paymentQuery(query);
        IPage<OrderPaymentVO> result = orderPaymentService.reviewPage(query, pageNum, pageSize);
        return JsonResult.success(result);
    }

    /**
     * 单笔收款详情，审核前核对原录入内容、账户快照与凭证。
     */
    @GetMapping("/detail")
    @PreAuthorize("hasAnyAuthority('sales-manager:order:query', 'sales-manager:order:query-all', 'finance-manager:payment-review:query')")
    public JsonResult<OrderPaymentVO> detail(@RequestParam Long id) {
        FinanceValidation.id(id);
        OrderPaymentVO result = orderPaymentService.detail(id);
        return JsonResult.success(result);
    }

    /**
     * 录入收款，来源和直接生效结果由后端按当前账号能力判断。
     */
    @PostMapping("/create")
    @PreAuthorize("hasAnyAuthority('sales-manager:order:payment-create', 'finance-manager:order-payment:create')")
    public JsonResult<OrderPaymentVO> create(@RequestBody OrderPaymentVO form) {
        FinanceValidation.payment(form);
        Assert.isNull(form.getRequestId(), "order.request-required", "请提供本次提交的唯一标识");
        OrderPaymentVO result = orderPaymentService.create(form);
        return JsonResult.success(result);
    }

    /**
     * 审核通过待审核收款，只累计一次。
     */
    @PostMapping("/approve")
    @PreAuthorize("hasAuthority('finance-manager:payment-review:review')")
    public JsonResult<OrderPaymentVO> approve(@RequestBody OrderPaymentVO reference) {
        FinanceValidation.review(reference);
        OrderPaymentVO result = orderPaymentService.approve(reference);
        return JsonResult.success(result);
    }

    /**
     * 驳回待审核收款，必须填写原因并保留原提交内容。
     */
    @PostMapping("/reject")
    @PreAuthorize("hasAuthority('finance-manager:payment-review:review')")
    public JsonResult<OrderPaymentVO> reject(@RequestBody OrderPaymentVO reference) {
        FinanceValidation.reject(reference);
        OrderPaymentVO result = orderPaymentService.reject(reference);
        return JsonResult.success(result);
    }

    /**
     * 修改待审核收款，驳回补正仍通过新增接口关联原记录。
     */
    @PostMapping("/update")
    @PreAuthorize("hasAnyAuthority('sales-manager:order:payment-create', 'finance-manager:order-payment:create')")
    public JsonResult<OrderPaymentVO> update(@RequestBody OrderPaymentVO form) {
        FinanceValidation.payment(form);
        FinanceValidation.review(form);
        OrderPaymentVO result = orderPaymentService.updatePending(form);
        return JsonResult.success(result);
    }
}
