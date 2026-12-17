package com.muzhi.minierp.controller.finance;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.muzhi.minierp.enums.OrderEnum;
import com.muzhi.minierp.model.JsonResult;
import com.muzhi.minierp.service.finance.ICostItemService;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.vo.finance.CostItemVO;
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
 * 财务成本项配置管理接口，系统采购成本项随建表脚本初始化。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
@RestController
@RequestMapping("/costItem")
@RequiredArgsConstructor
public class CostItemController {

    private final ICostItemService costItemService;

    /**
     * 订单新增人工成本时只能选择启用的人工成本项。
     */
    @GetMapping("/options")
    @PreAuthorize("hasAnyAuthority('finance-manager:cost-item:query', 'finance-manager:sales-order-cost:create')")
    public JsonResult<List<CostItemVO>> options() {
        List<CostItemVO> result = costItemService.options();
        return JsonResult.success(result);
    }

    /**
     * 成本项列表包含系统采购成本项，名称模糊匹配并可按状态、来源筛选。
     */
    @GetMapping("/list")
    @PreAuthorize("hasAuthority('finance-manager:cost-item:query')")
    public JsonResult<IPage<CostItemVO>> list(
            CostItemVO query,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize) {
        FinanceValidation.page(pageNum, pageSize);
        if (query.getStatus() != null) {
            FinanceValidation.status(query.getStatus());
        }
        if (query.getSource() != null) {
            Assert.isNull(OrderEnum.CostSource.ofCode(query.getSource()), "finance.cost-item.source-invalid",
                    "成本项来源无效");
        }
        FinanceValidation.text(query.getName(), 128);
        IPage<CostItemVO> result = costItemService.listByPage(query, pageNum, pageSize);
        return JsonResult.success(result);
    }

    /**
     * 新增人工成本项，启用范围内名称唯一。
     */
    @PostMapping("/create")
    @PreAuthorize("hasAuthority('finance-manager:cost-item:create')")
    public JsonResult<CostItemVO> create(@RequestBody CostItemVO form) {
        FinanceValidation.costItem(form, false);
        CostItemVO result = costItemService.create(form);
        return JsonResult.success(result);
    }

    /**
     * 按期望版本修改人工成本项，系统项不可改写。
     */
    @PostMapping("/update")
    @PreAuthorize("hasAuthority('finance-manager:cost-item:update')")
    public JsonResult<CostItemVO> update(@RequestBody CostItemVO form) {
        FinanceValidation.costItem(form, true);
        CostItemVO result = costItemService.update(form);
        return JsonResult.success(result);
    }

    /**
     * 显式启用或停用人工成本项，停用仅禁止新增选择。
     */
    @PostMapping("/change/status")
    @PreAuthorize("hasAuthority('finance-manager:cost-item:change-status')")
    public JsonResult<CostItemVO> changeStatus(@RequestBody CostItemVO form) {
        Assert.isNull(form, "finance.cost-item.form-required", "请提交成本项资料");
        FinanceValidation.version(form.getId(), form.getVersion());
        FinanceValidation.status(form.getStatus());
        CostItemVO result = costItemService.changeStatus(form);
        return JsonResult.success(result);
    }
}
