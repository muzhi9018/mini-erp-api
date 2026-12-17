package com.muzhi.minierp.controller.purchase;

import com.muzhi.minierp.model.JsonResult;
import com.muzhi.minierp.service.purchase.IPurchaseOrderReceiptService;
import com.muzhi.minierp.vo.purchase.PurchaseOrderReceiptVO;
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
 * 每版采购的收货验收，未登记表示待收货 前端控制器
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@RestController
@RequestMapping("/purchaseReceipt")
@RequiredArgsConstructor
public class PurchaseOrderReceiptController {

    private final IPurchaseOrderReceiptService purchaseOrderReceiptService;

    /**
     * 读取当前批准采购版本的收货验收记录，未登记返回空。
     */
    @GetMapping("/detail")
    @PreAuthorize("hasAuthority('purchase-manager:purchase-order:query')")
    public JsonResult<PurchaseOrderReceiptVO> detail(@RequestParam Long purchaseOrderId) {
        PurchaseValidation.id(purchaseOrderId);
        PurchaseOrderReceiptVO result = purchaseOrderReceiptService.detail(purchaseOrderId);
        return JsonResult.success(result);
    }

    /**
     * 登记或更新收货验收（支持验收异常记录与处理后通过）。
     */
    @PostMapping("/save")
    @PreAuthorize("hasAuthority('purchase-manager:purchase-order:receipt')")
    public JsonResult<PurchaseOrderReceiptVO> save(@RequestBody PurchaseOrderReceiptVO form) {
        PurchaseValidation.receiptSave(form);
        PurchaseOrderReceiptVO result = purchaseOrderReceiptService.save(form);
        return JsonResult.success(result);
    }
}
