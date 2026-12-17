package com.muzhi.minierp.controller.purchase;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.muzhi.minierp.model.JsonResult;
import com.muzhi.minierp.service.purchase.ISupplierService;
import com.muzhi.minierp.vo.purchase.PurchaseChangeVO;
import com.muzhi.minierp.vo.purchase.SupplierSyncPreviewVO;
import com.muzhi.minierp.vo.purchase.SupplierVO;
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
 * 供应商档案，允许同名或相同收款账号 前端控制器
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@RestController
@RequestMapping("/supplier")
@RequiredArgsConstructor
public class SupplierController {

    private final ISupplierService supplierService;

    /**
     * 分页查询供应商档案。
     */
    @GetMapping("/list")
    @PreAuthorize("hasAuthority('purchase-manager:supplier:query')")
    public JsonResult<IPage<SupplierVO>> list(
            SupplierVO query,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize) {
        PurchaseValidation.page(pageNum, pageSize);
        PurchaseValidation.supplierQuery(query);
        IPage<SupplierVO> result = supplierService.list(query, pageNum, pageSize);
        return JsonResult.success(result);
    }

    /**
     * 查询供应商档案详情。
     */
    @GetMapping("/detail")
    @PreAuthorize("hasAuthority('purchase-manager:supplier:query')")
    public JsonResult<SupplierVO> detail(@RequestParam Long id) {
        PurchaseValidation.id(id);
        SupplierVO result = supplierService.detail(id);
        return JsonResult.success(result);
    }

    /**
     * 查询启用状态供应商选项，按对象权限裁剪收款账号字段。
     */
    @GetMapping("/options")
    @PreAuthorize("hasAnyAuthority('purchase-manager:supplier:query', 'purchase-manager:purchase-order:create', 'purchase-manager:purchase-order:update')")
    public JsonResult<List<SupplierVO>> options() {
        List<SupplierVO> result = supplierService.options();
        return JsonResult.success(result);
    }

    /**
     * 新建供应商档案，有新增权限即可操作，不限定角色或本人创建。
     */
    @PostMapping("/create")
    @PreAuthorize("hasAuthority('purchase-manager:supplier:create')")
    public JsonResult<SupplierVO> create(@RequestBody SupplierVO form) {
        PurchaseValidation.supplier(form, false);
        SupplierVO result = supplierService.create(form);
        return JsonResult.success(result);
    }

    /**
     * 预览供应商收款资料变更时可同步的未付款有效付款单。
     */
    @PostMapping("/update/preview-sync")
    @PreAuthorize("hasAuthority('purchase-manager:supplier:update')")
    public JsonResult<SupplierSyncPreviewVO> previewSync(@RequestBody SupplierVO form) {
        PurchaseValidation.supplier(form, true);
        SupplierSyncPreviewVO result = supplierService.previewSync(form);
        return JsonResult.success(result);
    }

    /**
     * 修改供应商档案，收款资料变更时按确认选择同步未付款单并留痕。
     */
    @PostMapping("/update")
    @PreAuthorize("hasAuthority('purchase-manager:supplier:update')")
    public JsonResult<SupplierVO> update(@RequestBody SupplierVO form) {
        PurchaseValidation.supplier(form, true);
        SupplierVO result = supplierService.update(form);
        return JsonResult.success(result);
    }

    /**
     * 启用或停用供应商档案，停用不影响在途业务。
     */
    @PostMapping("/change/status")
    @PreAuthorize("hasAuthority('purchase-manager:supplier:change-status')")
    public JsonResult<SupplierVO> changeStatus(@RequestBody SupplierVO form) {
        PurchaseValidation.supplierStatus(form);
        SupplierVO result = supplierService.changeStatus(form);
        return JsonResult.success(result);
    }

    /**
     * 分页查询供应商资料及同步操作历史。
     */
    @GetMapping("/changes")
    @PreAuthorize("hasAuthority('purchase-manager:supplier:query')")
    public JsonResult<IPage<PurchaseChangeVO>> changes(
            @RequestParam Long supplierId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize) {
        PurchaseValidation.id(supplierId);
        PurchaseValidation.page(pageNum, pageSize);
        IPage<PurchaseChangeVO> result = supplierService.changes(supplierId, pageNum, pageSize);
        return JsonResult.success(result);
    }
}
