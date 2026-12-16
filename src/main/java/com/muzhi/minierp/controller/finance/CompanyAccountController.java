package com.muzhi.minierp.controller.finance;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.muzhi.minierp.enums.FinanceEnum;
import com.muzhi.minierp.model.JsonResult;
import com.muzhi.minierp.service.finance.ICompanyAccountService;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.vo.finance.CompanyAccountBalanceSummaryVO;
import com.muzhi.minierp.vo.finance.CompanyAccountBalanceVO;
import com.muzhi.minierp.vo.finance.CompanyAccountVO;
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
 * 公司 CNY 资金账户资料、启停、用途选项及账面余额查询接口。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@RestController
@RequestMapping("/companyAccount")
@RequiredArgsConstructor
public class CompanyAccountController {

    private final ICompanyAccountService companyAccountService;

    /**
     * 分页查询公司账户，仅有账户查询权限时不返回当前账面余额。
     */
    @GetMapping("/list")
    @PreAuthorize("hasAnyAuthority('finance-manager:company-account:query', 'finance-manager:company-account:balance-query')")
    public JsonResult<IPage<CompanyAccountVO>> list(
            CompanyAccountVO query,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize) {
        FinanceValidation.page(pageNum, pageSize);
        FinanceValidation.companyAccountQuery(query);
        IPage<CompanyAccountVO> result = companyAccountService.listByPage(query, pageNum, pageSize);
        return JsonResult.success(result);
    }

    /**
     * 读取公司账户详情，明确区分未启账和期初余额为零。
     */
    @GetMapping("/detail")
    @PreAuthorize("hasAnyAuthority('finance-manager:company-account:query', 'finance-manager:company-account:balance-query')")
    public JsonResult<CompanyAccountVO> detail(@RequestParam Long id) {
        FinanceValidation.require(id, "finance.id-invalid", "业务 ID 必须大于 0");
        CompanyAccountVO result = companyAccountService.detail(id);
        return JsonResult.success(result);
    }

    /**
     * 新增公司 CNY 账户，初始状态启用且尚未启账。
     */
    @PostMapping("/create")
    @PreAuthorize("hasAuthority('finance-manager:company-account:create')")
    public JsonResult<CompanyAccountVO> create(@RequestBody CompanyAccountVO form) {
        FinanceValidation.companyAccount(form, false);
        CompanyAccountVO result = companyAccountService.create(form);
        return JsonResult.success(result);
    }

    /**
     * 按期望版本修改账户资料，启停由独立接口处理。
     */
    @PostMapping("/update")
    @PreAuthorize("hasAuthority('finance-manager:company-account:update')")
    public JsonResult<CompanyAccountVO> update(@RequestBody CompanyAccountVO form) {
        FinanceValidation.companyAccount(form, true);
        CompanyAccountVO result = companyAccountService.update(form);
        return JsonResult.success(result);
    }

    /**
     * 显式启用或停用账户，停用后不能用于新的正常收付款。
     */
    @PostMapping("/change/status")
    @PreAuthorize("hasAuthority('finance-manager:company-account:change-status')")
    public JsonResult<CompanyAccountVO> changeStatus(@RequestBody CompanyAccountVO form) {
        FinanceValidation.companyAccountStatus(form);
        CompanyAccountVO result = companyAccountService.changeStatus(form);
        return JsonResult.success(result);
    }

    /**
     * 按收款或付款用途读取启用且已启账的可选公司账户。
     */
    @GetMapping("/options")
    @PreAuthorize("hasAnyAuthority('finance-manager:company-account:query', 'finance-manager:company-account:balance-query', "
            + "'finance-manager:company-account:reconciliation', 'finance-manager:fund-transaction:query')")
    public JsonResult<List<CompanyAccountVO>> options(@RequestParam String purpose) {
        FinanceEnum.AccountPurpose accountPurpose = FinanceEnum.AccountPurpose.ofCode(purpose);
        Assert.isNull(accountPurpose, "finance.company-account.purpose-invalid", "用途必须为 RECEIPT 或 PAYMENT");
        List<CompanyAccountVO> result = companyAccountService.options(accountPurpose);
        return JsonResult.success(result);
    }

    /**
     * 查询指定账户当前账面余额及启账信息。
     */
    @GetMapping("/balance")
    @PreAuthorize("hasAuthority('finance-manager:company-account:balance-query')")
    public JsonResult<CompanyAccountBalanceVO> balance(@RequestParam Long accountId) {
        FinanceValidation.require(accountId, "finance.id-invalid", "业务 ID 必须大于 0");
        CompanyAccountBalanceVO result = companyAccountService.balance(accountId);
        return JsonResult.success(result);
    }

    /**
     * 汇总全部公司账户的账面余额，未启账账户不计入合计。
     */
    @GetMapping("/balance/summary")
    @PreAuthorize("hasAuthority('finance-manager:company-account:balance-query')")
    public JsonResult<CompanyAccountBalanceSummaryVO> balanceSummary() {
        CompanyAccountBalanceSummaryVO result = companyAccountService.balanceSummary();
        return JsonResult.success(result);
    }
}
