package com.muzhi.minierp.controller.finance;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.muzhi.minierp.model.JsonResult;
import com.muzhi.minierp.service.finance.ISalesOrderPaymentService;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.vo.finance.SalesOrderPaymentRefundVO;
import com.muzhi.minierp.vo.finance.SalesOrderPaymentVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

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
public class SalesOrderPaymentController {

    private final ISalesOrderPaymentService salesOrderPaymentService;

    /**
     * 订单详情收款区，待审核与已生效分别返回。
     */
    @GetMapping("/list")
    @PreAuthorize("hasAnyAuthority('sales-manager:sales-order:query', 'sales-manager:sales-order:query-all', 'finance-manager:sales-order-payment:query')")
    public JsonResult<IPage<SalesOrderPaymentVO>> list(
            @RequestParam Long orderId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize) {
        FinanceValidation.id(orderId);
        FinanceValidation.page(pageNum, pageSize);
        IPage<SalesOrderPaymentVO> result = salesOrderPaymentService.findByOrder(orderId, pageNum, pageSize);
        return JsonResult.success(result);
    }

    /**
     * 财务审核列表，订单号、客户名称、录入人和状态分别筛选。
     */
    @GetMapping("/review/page")
    @PreAuthorize("hasAuthority('finance-manager:sales-order-payment:query')")
    public JsonResult<IPage<SalesOrderPaymentVO>> reviewPage(
            SalesOrderPaymentVO query,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize) {
        FinanceValidation.page(pageNum, pageSize);
        FinanceValidation.paymentQuery(query);
        IPage<SalesOrderPaymentVO> result = salesOrderPaymentService.reviewPage(query, pageNum, pageSize);
        return JsonResult.success(result);
    }

    /**
     * 单笔收款详情，审核前核对原录入内容、账户快照与凭证。
     */
    @GetMapping("/detail")
    @PreAuthorize("hasAnyAuthority('sales-manager:sales-order:query', 'sales-manager:sales-order:query-all', 'finance-manager:sales-order-payment:query')")
    public JsonResult<SalesOrderPaymentVO> detail(@RequestParam Long id) {
        FinanceValidation.id(id);
        SalesOrderPaymentVO result = salesOrderPaymentService.detail(id);
        return JsonResult.success(result);
    }

    /**
     * 录入收款，来源和直接生效结果由后端按当前账号能力判断。
     */
    @PostMapping("/create")
    @PreAuthorize("hasAnyAuthority('sales-manager:sales-order:payment-create', 'finance-manager:sales-order-payment:create')")
    public JsonResult<SalesOrderPaymentVO> create(@RequestBody SalesOrderPaymentVO form) {
        FinanceValidation.payment(form);
        Assert.isNull(form.getRequestId(), "order.request-required", "请提供本次提交的唯一标识");
        SalesOrderPaymentVO result = salesOrderPaymentService.create(form);
        return JsonResult.success(result);
    }

    /**
     * 审核通过待审核收款，只累计一次。
     */
    @PostMapping("/approve")
    @PreAuthorize("hasAuthority('finance-manager:sales-order-payment:review')")
    public JsonResult<SalesOrderPaymentVO> approve(@RequestBody SalesOrderPaymentVO reference) {
        FinanceValidation.review(reference);
        SalesOrderPaymentVO result = salesOrderPaymentService.approve(reference);
        return JsonResult.success(result);
    }

    /**
     * 驳回待审核收款，必须填写原因并保留原提交内容。
     */
    @PostMapping("/reject")
    @PreAuthorize("hasAuthority('finance-manager:sales-order-payment:review')")
    public JsonResult<SalesOrderPaymentVO> reject(@RequestBody SalesOrderPaymentVO reference) {
        FinanceValidation.reject(reference);
        SalesOrderPaymentVO result = salesOrderPaymentService.reject(reference);
        return JsonResult.success(result);
    }

    /**
     * 修改待审核收款，驳回补正仍通过新增接口关联原记录。
     */
    @PostMapping("/update")
    @PreAuthorize("hasAnyAuthority('sales-manager:sales-order:payment-create', 'finance-manager:sales-order-payment:create')")
    public JsonResult<SalesOrderPaymentVO> update(@RequestBody SalesOrderPaymentVO form) {
        FinanceValidation.payment(form);
        FinanceValidation.review(form);
        SalesOrderPaymentVO result = salesOrderPaymentService.updatePending(form);
        return JsonResult.success(result);
    }

    /**
     * 为已生效客户原币收款登记服务商侧真实退款核对记录（不产生公司 CNY 资金流水）。
     */
    @PostMapping("/provider-refund")
    @PreAuthorize("hasAuthority('finance-manager:sales-order-payment:review')")
    public JsonResult<SalesOrderPaymentRefundVO> recordProviderRefund(@RequestBody SalesOrderPaymentRefundVO form) {
        FinanceValidation.providerRefund(form);
        SalesOrderPaymentRefundVO result = salesOrderPaymentService.recordProviderRefund(form);
        return JsonResult.success(result);
    }

    /**
     * 查询某笔客户收款或某张订单的服务商侧原币真实退款核对记录。
     */
    @GetMapping("/provider-refund/list")
    @PreAuthorize("hasAnyAuthority('sales-manager:sales-order:query', 'sales-manager:sales-order:query-all', 'finance-manager:sales-order-payment:query')")
    public JsonResult<List<SalesOrderPaymentRefundVO>> listProviderRefunds(
            @RequestParam(required = false) Long orderId,
            @RequestParam(required = false) Long paymentId) {
        Assert.isTrue(orderId == null && paymentId == null, "order.id-invalid", "请指定订单或收款记录 ID");
        if (orderId != null) {
            FinanceValidation.id(orderId);
        }
        if (paymentId != null) {
            FinanceValidation.id(paymentId);
        }
        List<SalesOrderPaymentRefundVO> result = salesOrderPaymentService.listProviderRefunds(orderId, paymentId);
        return JsonResult.success(result);
    }
}
