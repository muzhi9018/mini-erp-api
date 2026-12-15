package com.muzhi.minierp.controller.finance;

import com.muzhi.minierp.model.JsonResult;
import com.muzhi.minierp.service.finance.IOrderCostService;
import com.muzhi.minierp.vo.finance.OrderCostVO;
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
 * 订单成本录入与查询接口，采购自动回写随采购模块建立。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
@RestController
@RequestMapping("/orderCost")
@RequiredArgsConstructor
public class OrderCostController {

    private final IOrderCostService orderCostService;

    /**
     * 成本与利润查看单独授权，不随订单查询权限放开。
     */
    @GetMapping("/list")
    @PreAuthorize("hasAnyAuthority('finance-manager:order-cost:query', 'sales-manager:order:query', 'sales-manager:order:query-all')")
    public JsonResult<List<OrderCostVO>> list(@RequestParam Long orderId) {
        FinanceValidation.id(orderId);
        List<OrderCostVO> result = orderCostService.findByOrder(orderId);
        return JsonResult.success(result);
    }

    /**
     * 新增人工成本，只能选择启用的人工成本项且金额固定 CNY。
     */
    @PostMapping("/create")
    @PreAuthorize("hasAuthority('finance-manager:order-cost:create')")
    public JsonResult<OrderCostVO> create(@RequestBody OrderCostVO form) {
        FinanceValidation.cost(form);
        OrderCostVO result = orderCostService.create(form);
        return JsonResult.success(result);
    }
}
