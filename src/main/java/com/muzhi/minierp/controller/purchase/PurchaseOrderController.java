package com.muzhi.minierp.controller.purchase;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.muzhi.minierp.model.JsonResult;
import com.muzhi.minierp.service.purchase.IPurchaseOrderService;
import com.muzhi.minierp.vo.purchase.OrderPurchaseSummaryVO;
import com.muzhi.minierp.vo.purchase.PurchaseChangeVO;
import com.muzhi.minierp.vo.purchase.PurchaseOrderOptionVO;
import com.muzhi.minierp.vo.purchase.PurchaseOrderSourceItemVO;
import com.muzhi.minierp.vo.purchase.PurchaseOrderVO;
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
 * 采购单，创建者即实际采购人，审批资料按版保存 前端控制器
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@RestController
@RequestMapping("/purchaseOrder")
@RequiredArgsConstructor
public class PurchaseOrderController {

    private final IPurchaseOrderService purchaseOrderService;

    /**
     * 采购选单的分页销售订单列表，遵循当前角色的订单访问范围。
     */
    @GetMapping("/order/options")
    @PreAuthorize("hasAnyAuthority('purchase-manager:purchase-order:create', 'purchase-manager:purchase-order:update')")
    public JsonResult<IPage<PurchaseOrderOptionVO>> orderOptions(
            PurchaseOrderOptionVO query,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize) {
        PurchaseValidation.page(pageNum, pageSize);
        PurchaseValidation.orderOptionQuery(query);
        IPage<PurchaseOrderOptionVO> result = purchaseOrderService.orderOptions(query, pageNum, pageSize);
        return JsonResult.success(result);
    }

    /**
     * 读取销售订单可带入采购的明细行，含 SKU 快照精度但不带入销售单价。
     */
    @GetMapping("/order/items")
    @PreAuthorize("hasAnyAuthority('purchase-manager:purchase-order:create', 'purchase-manager:purchase-order:update')")
    public JsonResult<List<PurchaseOrderSourceItemVO>> orderItems(@RequestParam Long orderId) {
        PurchaseValidation.id(orderId);
        List<PurchaseOrderSourceItemVO> result = purchaseOrderService.orderItems(orderId);
        return JsonResult.success(result);
    }

    /**
     * 保存采购草稿，不分配正式采购单号。
     */
    @PostMapping("/draft/save")
    @PreAuthorize("(#form == null or #form.id == null) ? hasAuthority('purchase-manager:purchase-order:create') : hasAuthority('purchase-manager:purchase-order:update')")
    public JsonResult<PurchaseOrderVO> saveDraft(@RequestBody PurchaseOrderVO form) {
        PurchaseValidation.purchaseForm(form, false, false);
        PurchaseOrderVO result = purchaseOrderService.saveDraft(form);
        return JsonResult.success(result);
    }

    /**
     * 提交采购审批（新建提交、草稿提交或驳回补正），首次提交生成正式采购单号。
     */
    @PostMapping("/submit")
    @PreAuthorize("(#form == null or #form.id == null) ? hasAuthority('purchase-manager:purchase-order:create') : hasAuthority('purchase-manager:purchase-order:update')")
    public JsonResult<PurchaseOrderVO> submit(@RequestBody PurchaseOrderVO form) {
        PurchaseValidation.purchaseForm(form, true, false);
        PurchaseOrderVO result = purchaseOrderService.submit(form);
        return JsonResult.success(result);
    }

    /**
     * 唯一业务审批通过（兼容首次审批与采购变更审批），需财务或管理员当前角色。
     */
    @PostMapping("/approve")
    @PreAuthorize("hasAuthority('purchase-manager:purchase-order:review')")
    public JsonResult<PurchaseOrderVO> approve(@RequestBody PurchaseOrderVO form) {
        PurchaseValidation.review(form, false);
        PurchaseOrderVO result = purchaseOrderService.approve(form);
        return JsonResult.success(result);
    }

    /**
     * 业务审批驳回（兼容首次审批与采购变更审批），需财务或管理员当前角色。
     */
    @PostMapping("/reject")
    @PreAuthorize("hasAuthority('purchase-manager:purchase-order:review')")
    public JsonResult<PurchaseOrderVO> reject(@RequestBody PurchaseOrderVO form) {
        PurchaseValidation.review(form, true);
        PurchaseOrderVO result = purchaseOrderService.reject(form);
        return JsonResult.success(result);
    }

    /**
     * 维护第三方采购单号，不触发重新审批。
     */
    @PostMapping("/externalNumber/update")
    @PreAuthorize("hasAuthority('purchase-manager:purchase-order:update')")
    public JsonResult<PurchaseOrderVO> updateExternalNumber(@RequestBody PurchaseOrderVO form) {
        PurchaseValidation.externalNumber(form);
        PurchaseOrderVO result = purchaseOrderService.updateExternalNumber(form);
        return JsonResult.success(result);
    }

    /**
     * 提交已审批采购的变更申请，待审期间暂停下游。
     */
    @PostMapping("/change/submit")
    @PreAuthorize("hasAuthority('purchase-manager:purchase-order:change')")
    public JsonResult<PurchaseOrderVO> submitChange(@RequestBody PurchaseOrderVO form) {
        PurchaseValidation.purchaseForm(form, true, true);
        PurchaseOrderVO result = purchaseOrderService.submitChange(form);
        return JsonResult.success(result);
    }

    /**
     * 取消无实际垫付、实付、待核对、验收及成本的采购单。
     */
    @PostMapping("/cancel")
    @PreAuthorize("hasAuthority('purchase-manager:purchase-order:cancel')")
    public JsonResult<PurchaseOrderVO> cancel(@RequestBody PurchaseOrderVO form) {
        PurchaseValidation.cancel(form);
        PurchaseOrderVO result = purchaseOrderService.cancel(form);
        return JsonResult.success(result);
    }

    /**
     * 销售订单取消后显式解除采购与原订单的当前关联并留痕。
     */
    @PostMapping("/unlinkOrder")
    @PreAuthorize("hasAuthority('purchase-manager:purchase-order:update')")
    public JsonResult<PurchaseOrderVO> unlinkOrder(@RequestBody PurchaseOrderVO form) {
        PurchaseValidation.unlinkOrder(form);
        PurchaseOrderVO result = purchaseOrderService.unlinkOrder(form);
        return JsonResult.success(result);
    }

    /**
     * 采购变更后已确认成本与批准金额不一致时，由财务留痕更正采购来源成本。
     */
    @PostMapping("/cost/reconcile")
    @PreAuthorize("hasAuthority('purchase-manager:purchase-order:review')")
    public JsonResult<PurchaseOrderVO> reconcileCost(@RequestBody PurchaseOrderVO form) {
        PurchaseValidation.costReconcile(form);
        PurchaseOrderVO result = purchaseOrderService.reconcileCost(form);
        return JsonResult.success(result);
    }

    /**
     * 分页查询采购单列表，按当前角色数据范围裁剪。
     */
    @GetMapping("/list")
    @PreAuthorize("hasAuthority('purchase-manager:purchase-order:query')")
    public JsonResult<IPage<PurchaseOrderVO>> list(
            PurchaseOrderVO query,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize) {
        PurchaseValidation.page(pageNum, pageSize);
        PurchaseValidation.purchaseQuery(query);
        IPage<PurchaseOrderVO> result = purchaseOrderService.list(query, pageNum, pageSize);
        return JsonResult.success(result);
    }

    /**
     * 查询采购单完整详情。
     */
    @GetMapping("/detail")
    @PreAuthorize("hasAuthority('purchase-manager:purchase-order:query')")
    public JsonResult<PurchaseOrderVO> detail(@RequestParam Long id) {
        PurchaseValidation.id(id);
        PurchaseOrderVO result = purchaseOrderService.detail(id);
        return JsonResult.success(result);
    }

    /**
     * 分页查询单张采购单的全链路操作历史。
     */
    @GetMapping("/changes")
    @PreAuthorize("hasAuthority('purchase-manager:purchase-order:query')")
    public JsonResult<IPage<PurchaseChangeVO>> changes(
            @RequestParam Long purchaseOrderId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize) {
        PurchaseValidation.id(purchaseOrderId);
        PurchaseValidation.page(pageNum, pageSize);
        IPage<PurchaseChangeVO> result = purchaseOrderService.changes(purchaseOrderId, pageNum, pageSize);
        return JsonResult.success(result);
    }

    /**
     * 查询销售订单侧的有效关联采购、三项进度、已确认成本及完结阻断原因。
     */
    @GetMapping("/order/summary")
    @PreAuthorize("hasAnyAuthority('sales-manager:sales-order:query', 'sales-manager:sales-order:query-all', 'purchase-manager:purchase-order:query')")
    public JsonResult<OrderPurchaseSummaryVO> orderSummary(@RequestParam Long orderId) {
        PurchaseValidation.id(orderId);
        OrderPurchaseSummaryVO result = purchaseOrderService.orderSummary(orderId);
        return JsonResult.success(result);
    }

    /**
     * 查询销售订单侧的采购操作及解除关联历史。
     */
    @GetMapping("/order/changes")
    @PreAuthorize("hasAnyAuthority('sales-manager:sales-order:query', 'sales-manager:sales-order:query-all', 'purchase-manager:purchase-order:query')")
    public JsonResult<IPage<PurchaseChangeVO>> orderPurchaseChanges(
            @RequestParam Long orderId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize) {
        PurchaseValidation.id(orderId);
        PurchaseValidation.page(pageNum, pageSize);
        IPage<PurchaseChangeVO> result = purchaseOrderService.orderPurchaseChanges(orderId, pageNum, pageSize);
        return JsonResult.success(result);
    }
}
