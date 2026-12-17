package com.muzhi.minierp.controller.finance;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.muzhi.minierp.controller.purchase.PurchaseValidation;
import com.muzhi.minierp.model.JsonResult;
import com.muzhi.minierp.service.finance.IPaymentOrderService;
import com.muzhi.minierp.vo.finance.PaymentOrderExecuteVO;
import com.muzhi.minierp.vo.finance.PaymentOrderStatVO;
import com.muzhi.minierp.vo.finance.PaymentOrderVO;
import com.muzhi.minierp.vo.finance.PurchasePayableStatVO;
import com.muzhi.minierp.vo.finance.PurchasePayableVO;
import com.muzhi.minierp.vo.purchase.PurchaseChangeVO;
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
 * 统一付款单列表、详情、执行支付、结果待核对及付款记录回查控制器
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@RestController
@RequestMapping("/paymentOrder")
@RequiredArgsConstructor
public class PaymentOrderController {

    private final IPaymentOrderService paymentOrderService;

    /**
     * 分页查询统一付款单（支持付款汇总 ALL、员工报销 EMPLOYEE 及供应商付款 SUPPLIER 页签）。
     */
    @GetMapping("/list")
    @PreAuthorize("hasAnyAuthority('finance-manager:payment-order:query', 'finance-manager:reimbursement-order:query')")
    public JsonResult<IPage<PaymentOrderVO>> list(
            PaymentOrderVO query,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize) {
        PurchaseValidation.page(pageNum, pageSize);
        PurchaseValidation.paymentQuery(query);
        IPage<PaymentOrderVO> result = paymentOrderService.list(query, pageNum, pageSize);
        return JsonResult.success(result);
    }

    /**
     * 按与列表相同筛选条件统计待执行数量与金额。
     */
    @GetMapping("/stat")
    @PreAuthorize("hasAnyAuthority('finance-manager:payment-order:query', 'finance-manager:reimbursement-order:query')")
    public JsonResult<PaymentOrderStatVO> stat(PaymentOrderVO query) {
        PurchaseValidation.paymentQuery(query);
        PaymentOrderStatVO result = paymentOrderService.stat(query);
        return JsonResult.success(result);
    }

    /**
     * 读取单张付款单详情及全部实付、退回、更正和待核对记录。
     */
    @GetMapping("/detail")
    @PreAuthorize("hasAnyAuthority('finance-manager:payment-order:query', 'finance-manager:reimbursement-order:query')")
    public JsonResult<PaymentOrderVO> detail(@RequestParam Long id) {
        PurchaseValidation.id(id);
        PaymentOrderVO result = paymentOrderService.detail(id);
        return JsonResult.success(result);
    }

    /**
     * 执行付款（支持分笔），复用 F1 统一记账并扣减公司账户余额与应付未核销额。
     */
    @PostMapping("/execute")
    @PreAuthorize("hasAuthority('finance-manager:payment-order:execute')")
    public JsonResult<PaymentOrderVO> execute(@RequestBody PaymentOrderExecuteVO form) {
        PurchaseValidation.paymentExecute(form, false);
        PaymentOrderVO result = paymentOrderService.execute(form);
        return JsonResult.success(result);
    }

    /**
     * 登记银行结果待核对交易，保留原交易参数并阻止重复支付、采购变更及取消。
     */
    @PostMapping("/unknown/record")
    @PreAuthorize("hasAuthority('finance-manager:payment-order:execute')")
    public JsonResult<PaymentOrderVO> recordUnknown(@RequestBody PaymentOrderExecuteVO form) {
        PurchaseValidation.paymentExecute(form, true);
        PaymentOrderVO result = paymentOrderService.recordUnknown(form);
        return JsonResult.success(result);
    }

    /**
     * 核实银行结果待核对交易实际成功，按原记录补记一次。
     */
    @PostMapping("/unknown/confirm-success")
    @PreAuthorize("hasAuthority('finance-manager:payment-order:execute')")
    public JsonResult<PaymentOrderVO> confirmUnknownSuccess(@RequestBody PaymentOrderExecuteVO form) {
        PurchaseValidation.paymentConfirmUnknown(form, false);
        PaymentOrderVO result = paymentOrderService.confirmUnknownSuccess(form);
        return JsonResult.success(result);
    }

    /**
     * 核实银行结果待核对交易未扣款，转为 FAILED 后允许分配新执行 ID 重试。
     */
    @PostMapping("/unknown/confirm-failed")
    @PreAuthorize("hasAuthority('finance-manager:payment-order:execute')")
    public JsonResult<PaymentOrderVO> confirmUnknownFailed(@RequestBody PaymentOrderExecuteVO form) {
        PurchaseValidation.paymentConfirmUnknown(form, true);
        PaymentOrderVO result = paymentOrderService.confirmUnknownFailed(form);
        return JsonResult.success(result);
    }

    /**
     * 分页查询单张付款单的操作与执行留痕。
     */
    @GetMapping("/changes")
    @PreAuthorize("hasAnyAuthority('finance-manager:payment-order:query', 'finance-manager:reimbursement-order:query')")
    public JsonResult<IPage<PurchaseChangeVO>> changes(
            @RequestParam Long paymentId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize) {
        PurchaseValidation.id(paymentId);
        PurchaseValidation.page(pageNum, pageSize);
        IPage<PurchaseChangeVO> result = paymentOrderService.changes(paymentId, pageNum, pageSize);
        return JsonResult.success(result);
    }

    /**
     * 分页查询采购货款供应商应付聚合列表（采购货款页签）。
     */
    @GetMapping("/payable/list")
    @PreAuthorize("hasAuthority('finance-manager:payment-order:query')")
    public JsonResult<IPage<PurchasePayableVO>> listPayables(
            PurchasePayableVO query,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize) {
        PurchaseValidation.page(pageNum, pageSize);
        PurchaseValidation.payableQuery(query);
        IPage<PurchasePayableVO> result = paymentOrderService.listPayables(query, pageNum, pageSize);
        return JsonResult.success(result);
    }

    /**
     * 按与应付列表相同筛选条件统计供应商应付金额与未结清笔数。
     */
    @GetMapping("/payable/stat")
    @PreAuthorize("hasAuthority('finance-manager:payment-order:query')")
    public JsonResult<PurchasePayableStatVO> statPayables(PurchasePayableVO query) {
        PurchaseValidation.payableQuery(query);
        PurchasePayableStatVO result = paymentOrderService.statPayables(query);
        return JsonResult.success(result);
    }

    /**
     * 按采购单 ID 读取供应商应付聚合详情，兼容 id 与 purchaseOrderId 参数。
     */
    @GetMapping("/payable/detail")
    @PreAuthorize("hasAuthority('finance-manager:payment-order:query')")
    public JsonResult<PurchasePayableVO> payableDetail(@RequestParam(required = false) Long id,
            @RequestParam(required = false) Long purchaseOrderId) {
        Long targetId = purchaseOrderId != null ? purchaseOrderId : id;
        PurchaseValidation.id(targetId);
        PurchasePayableVO result = paymentOrderService.payableDetail(targetId);
        return JsonResult.success(result);
    }
}
