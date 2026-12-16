package com.muzhi.minierp.controller.finance;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.muzhi.minierp.model.JsonResult;
import com.muzhi.minierp.service.finance.ICompanyAccountChangeService;
import com.muzhi.minierp.vo.finance.CompanyAccountChangeVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * <p>
 * 公司账户资料变更历史查询接口。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@RestController
@RequestMapping("/companyAccountChange")
@RequiredArgsConstructor
public class CompanyAccountChangeController {

    private final ICompanyAccountChangeService companyAccountChangeService;

    /**
     * 按账户版本倒序返回完整资料快照及上一版本变更前值。
     */
    @GetMapping("/list")
    @PreAuthorize("hasAuthority('finance-manager:company-account:query')")
    public JsonResult<IPage<CompanyAccountChangeVO>> list(
            @RequestParam Long accountId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize) {
        FinanceValidation.require(accountId, "finance.id-invalid", "业务 ID 必须大于 0");
        FinanceValidation.page(pageNum, pageSize);
        IPage<CompanyAccountChangeVO> result = companyAccountChangeService.history(accountId, pageNum, pageSize);
        return JsonResult.success(result);
    }
}
