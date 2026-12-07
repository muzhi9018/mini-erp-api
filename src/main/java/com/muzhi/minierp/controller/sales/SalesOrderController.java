package com.muzhi.minierp.controller.sales;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.muzhi.minierp.controller.product.ProductQueryValidation;
import com.muzhi.minierp.model.JsonResult;
import com.muzhi.minierp.service.product.IProductSkuService;
import com.muzhi.minierp.service.sales.ISalesOrderService;
import com.muzhi.minierp.vo.product.ProductOptionVO;
import com.muzhi.minierp.vo.product.ProductQueryVO;
import com.muzhi.minierp.vo.sales.SalesOrderVO;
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
    @PreAuthorize("hasAuthority('sales-manager:order:create')")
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
    @PreAuthorize("hasAuthority('sales-manager:order:create')")
    public JsonResult<SalesOrderVO> create(@RequestBody SalesOrderVO form) {
        OrderValidation.create(form);
        SalesOrderVO result = salesOrderService.create(form);
        return JsonResult.success(result);
    }

    /**
     * 本人订单默认只查询自己所属，全量查询另行授权。
     */
    @GetMapping("/list")
    @PreAuthorize("hasAnyAuthority('sales-manager:order:query', 'sales-manager:order:query-all')")
    public JsonResult<IPage<SalesOrderVO>> list(
            SalesOrderVO query,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize) {
        OrderValidation.page(pageNum, pageSize);
        OrderValidation.list(query);
        IPage<SalesOrderVO> result = salesOrderService.list(query, pageNum, pageSize);
        return JsonResult.success(result);
    }

    /**
     * 读取订单详情，系统商品行带出冻结快照。
     */
    @GetMapping("/detail")
    @PreAuthorize("hasAnyAuthority('sales-manager:order:query', 'sales-manager:order:query-all')")
    public JsonResult<SalesOrderVO> detail(@RequestParam Long id) {
        OrderValidation.id(id);
        SalesOrderVO result = salesOrderService.detail(id);
        return JsonResult.success(result);
    }
}
