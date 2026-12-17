package com.muzhi.minierp.controller.purchase;

import com.muzhi.minierp.model.JsonResult;
import com.muzhi.minierp.service.purchase.IPurchaseOrderInvoiceService;
import com.muzhi.minierp.vo.purchase.PurchaseOrderInvoiceVO;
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
 * 每版采购共用的票据及核对结果，未登记表示待补票 前端控制器
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@RestController
@RequestMapping("/purchaseInvoice")
@RequiredArgsConstructor
public class PurchaseOrderInvoiceController {

    private final IPurchaseOrderInvoiceService purchaseOrderInvoiceService;

    /**
     * 查询当前批准采购版本的票据及核对结果，未登记返回空。
     */
    @GetMapping("/detail")
    @PreAuthorize("hasAnyAuthority('purchase-manager:purchase-order:query', 'finance-manager:reimbursement-order:query')")
    public JsonResult<PurchaseOrderInvoiceVO> detail(@RequestParam Long purchaseOrderId) {
        PurchaseValidation.id(purchaseOrderId);
        PurchaseOrderInvoiceVO result = purchaseOrderInvoiceService.detail(purchaseOrderId);
        return JsonResult.success(result);
    }

    /**
     * 登记或补正票据资料（采购与报销共用），进入待财务核对。
     */
    @PostMapping("/save")
    @PreAuthorize("hasAuthority('purchase-manager:purchase-order:invoice')")
    public JsonResult<PurchaseOrderInvoiceVO> save(@RequestBody PurchaseOrderInvoiceVO form) {
        PurchaseValidation.invoiceSave(form);
        PurchaseOrderInvoiceVO result = purchaseOrderInvoiceService.save(form);
        return JsonResult.success(result);
    }

    /**
     * 财务或管理员核对票据资料并执行三单匹配。
     */
    @PostMapping("/check")
    @PreAuthorize("hasAuthority('purchase-manager:purchase-order:invoice-check')")
    public JsonResult<PurchaseOrderInvoiceVO> check(@RequestBody PurchaseOrderInvoiceVO form) {
        PurchaseValidation.invoiceCheck(form);
        PurchaseOrderInvoiceVO result = purchaseOrderInvoiceService.check(form);
        return JsonResult.success(result);
    }
}
