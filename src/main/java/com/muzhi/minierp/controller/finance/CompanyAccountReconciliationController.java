package com.muzhi.minierp.controller.finance;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.muzhi.minierp.model.JsonResult;
import com.muzhi.minierp.service.finance.ICompanyAccountReconciliationService;
import com.muzhi.minierp.vo.finance.CompanyAccountReconciliationVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * <p>
 * 公司账户时点余额核对预览、保存及历史查询接口。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@RestController
@RequestMapping("/companyAccountReconciliation")
@RequiredArgsConstructor
public class CompanyAccountReconciliationController {

    private final ICompanyAccountReconciliationService companyAccountReconciliationService;

    /**
     * 预览指定时点同期账面余额，不保存记录且不修改账面余额。
     */
    @GetMapping("/preview")
    @PreAuthorize("hasAuthority('finance-manager:company-account:reconciliation')")
    public JsonResult<CompanyAccountReconciliationVO> preview(
            @RequestParam Long accountId,
            @RequestParam OffsetDateTime checkedAt,
            @RequestParam(required = false) BigDecimal bankBalance) {
        FinanceValidation.reconciliationPreview(accountId, checkedAt, bankBalance);
        CompanyAccountReconciliationVO result = companyAccountReconciliationService.preview(accountId,
                checkedAt, bankBalance);
        return JsonResult.success(result);
    }

    /**
     * 保存核对时点、已见最大流水序号、账面与银行余额及差异处理说明。
     */
    @PostMapping("/save")
    @PreAuthorize("hasAuthority('finance-manager:company-account:reconciliation')")
    public JsonResult<CompanyAccountReconciliationVO> save(
            @RequestBody CompanyAccountReconciliationVO form) {
        FinanceValidation.reconciliationSave(form);
        CompanyAccountReconciliationVO result = companyAccountReconciliationService.save(form);
        return JsonResult.success(result);
    }

    /**
     * 分页查询历史余额核对记录，按核对时点倒序。
     */
    @GetMapping("/list")
    @PreAuthorize("hasAuthority('finance-manager:company-account:reconciliation')")
    public JsonResult<IPage<CompanyAccountReconciliationVO>> list(
            @RequestParam Long accountId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize) {
        FinanceValidation.reconciliationList(accountId);
        FinanceValidation.page(pageNum, pageSize);
        IPage<CompanyAccountReconciliationVO> result = companyAccountReconciliationService.list(accountId,
                pageNum, pageSize);
        return JsonResult.success(result);
    }
}
