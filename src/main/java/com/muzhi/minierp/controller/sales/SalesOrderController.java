package com.muzhi.minierp.controller.sales;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.muzhi.minierp.controller.product.ProductQueryValidation;
import com.muzhi.minierp.model.JsonResult;
import com.muzhi.minierp.service.product.IProductSkuService;
import com.muzhi.minierp.service.sales.ISalesOrderService;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.vo.product.ProductOptionVO;
import com.muzhi.minierp.vo.product.ProductQueryVO;
import com.muzhi.minierp.vo.sales.SalesOrderChangeVO;
import com.muzhi.minierp.vo.sales.SalesOrderItemVO;
import com.muzhi.minierp.vo.sales.SalesOrderStatVO;
import com.muzhi.minierp.vo.sales.SalesOrderVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashSet;
import java.util.Set;

/**
 * <p>
 * 订单选品、创建、列表及详情接口。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
@RestController
@RequestMapping("/salesOrder")
@RequiredArgsConstructor
public class SalesOrderController {

    private final ISalesOrderService salesOrderService;

    private final IProductSkuService productSkuService;

    /**
     * 选品查询只返回启用的商品和 SKU，允许零库存及缺少参考售价的项目。
     */
    @GetMapping("/sku/options")
    @PreAuthorize("hasAuthority('sales-manager:sales-order:create')")
    public JsonResult<IPage<ProductOptionVO>> options(ProductQueryVO query,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize) {
        ProductQueryValidation.validate(query, pageNum, pageSize);
        IPage<ProductOptionVO> result = productSkuService.options(query, pageNum, pageSize);
        return JsonResult.success(result);
    }

    /**
     * 正式创建订单，报价转单与直接建单都只取响应中的正式单号。
     */
    @PostMapping("/create")
    @PreAuthorize("hasAuthority('sales-manager:sales-order:create')")
    public JsonResult<SalesOrderVO> create(@RequestBody SalesOrderVO form) {
        SalesOrderValidation.create(form);
        SalesOrderVO result = salesOrderService.create(form);
        return JsonResult.success(result);
    }

    /**
     * 本人订单默认只查询自己所属，全量查询另行授权。
     */
    @GetMapping("/list")
    @PreAuthorize("hasAnyAuthority('sales-manager:sales-order:query', 'sales-manager:sales-order:query-all')")
    public JsonResult<IPage<SalesOrderVO>> list(
            SalesOrderVO query,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize) {
        SalesOrderValidation.page(pageNum, pageSize);
        SalesOrderValidation.list(query);
        IPage<SalesOrderVO> result = salesOrderService.list(query, pageNum, pageSize);
        return JsonResult.success(result);
    }

    /**
     * 按与列表相同的权限和筛选条件统计订单 KPI 数量。
     */
    @GetMapping("/stat")
    @PreAuthorize("hasAnyAuthority('sales-manager:sales-order:query', 'sales-manager:sales-order:query-all')")
    public JsonResult<SalesOrderStatVO> stat(SalesOrderVO query) {
        SalesOrderValidation.list(query);
        SalesOrderStatVO result = salesOrderService.stat(query);
        return JsonResult.success(result);
    }

    /**
     * 读取订单详情，系统商品行带出冻结快照。
     */
    @GetMapping("/detail")
    @PreAuthorize("hasAnyAuthority('sales-manager:sales-order:query', 'sales-manager:sales-order:query-all')")
    public JsonResult<SalesOrderVO> detail(@RequestParam Long id) {
        SalesOrderValidation.id(id);
        SalesOrderVO result = salesOrderService.detail(id);
        return JsonResult.success(result);
    }

    /**
     * 预览当前建单归属。
     */
    @GetMapping("/ownership")
    @PreAuthorize("hasAuthority('sales-manager:sales-order:create')")
    public JsonResult<SalesOrderVO> ownership() {
        SalesOrderVO result = salesOrderService.previewOwnership();
        return JsonResult.success(result);
    }

    /**
     * 按当前订单版本取消，保留取消原因及原收款事实。
     */
    @PostMapping("/cancel")
    @PreAuthorize("hasAuthority('sales-manager:sales-order:cancel')")
    public JsonResult<SalesOrderVO> cancel(@RequestBody SalesOrderVO form) {
        this.validateVersion(form);
        String reason = form.getCancelReason();
        Assert.isTrue(reason == null || reason.isBlank(), "order.cancel-reason", "请填写取消原因");
        SalesOrderValidation.text(reason, 1024);
        SalesOrderVO result = salesOrderService.cancel(form);
        return JsonResult.success(result);
    }

    /**
     * 同一次保存的订单及商品行备注共用一个订单版本。
     */
    @PostMapping("/remark")
    @PreAuthorize("hasAuthority('sales-manager:sales-order:update')")
    public JsonResult<SalesOrderVO> remark(@RequestBody SalesOrderVO form) {
        this.validateVersion(form);
        SalesOrderValidation.text(form.getRemark(), 1024);
        if (form.getItems() != null) {
            Set<Long> ids = new HashSet<>();
            for (SalesOrderItemVO line : form.getItems()) {
                Assert.isNull(line, "order.id-invalid", "商品行无效");
                SalesOrderValidation.id(line.getId());
                boolean repeated = !ids.add(line.getId());
                Assert.isTrue(repeated, "order.id-invalid", "商品行重复");
                SalesOrderValidation.text(line.getRemark(), 1024);
            }
        }
        SalesOrderVO result = salesOrderService.updateRemark(form);
        return JsonResult.success(result);
    }

    private void validateVersion(SalesOrderVO form) {
        Assert.isNull(form, "order.form-required", "请提交订单表单");
        SalesOrderValidation.id(form.getId());
        Integer version = form.getVersion();
        Assert.isTrue(version == null || version < 0 || version == Integer.MAX_VALUE,
                "order.version-conflict", "订单已更新，请刷新后确认");
    }

    /**
     * 查询订单、商品行与可见收款的变更记录。
     */
    @GetMapping("/changes")
    @PreAuthorize("hasAnyAuthority('sales-manager:sales-order:query', 'sales-manager:sales-order:query-all')")
    public JsonResult<IPage<SalesOrderChangeVO>> changes(
            @RequestParam Long orderId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize) {
        SalesOrderValidation.id(orderId);
        SalesOrderValidation.page(pageNum, pageSize);
        IPage<SalesOrderChangeVO> result = salesOrderService.history(orderId, pageNum, pageSize);
        return JsonResult.success(result);
    }
}
