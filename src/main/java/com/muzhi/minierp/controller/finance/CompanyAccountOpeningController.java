package com.muzhi.minierp.controller.finance;

import com.muzhi.minierp.entity.finance.FundTransaction;
import com.muzhi.minierp.model.JsonResult;
import com.muzhi.minierp.model.finance.OpeningAdjustmentPosting;
import com.muzhi.minierp.service.finance.ICompanyAccountOpeningService;
import com.muzhi.minierp.service.finance.IFundPostingService;
import com.muzhi.minierp.service.finance.IFundTransactionService;
import com.muzhi.minierp.vo.finance.CompanyAccountOpeningVO;
import com.muzhi.minierp.vo.finance.FundTransactionVO;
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
 * 公司账户启账信息查询、期初确认及期初余额留痕调整接口。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@RestController
@RequestMapping("/companyAccountOpening")
@RequiredArgsConstructor
public class CompanyAccountOpeningController {

    private final ICompanyAccountOpeningService companyAccountOpeningService;

    private final IFundPostingService fundPostingService;

    private final IFundTransactionService fundTransactionService;

    /**
     * 查询账户启账信息，未启账时 opened 为 false。
     */
    @GetMapping("/detail")
    @PreAuthorize("hasAnyAuthority('finance-manager:company-account:query', 'finance-manager:company-account:balance-query')")
    public JsonResult<CompanyAccountOpeningVO> detail(@RequestParam Long accountId) {
        FinanceValidation.require(accountId, "finance.id-invalid", "业务 ID 必须大于 0");
        CompanyAccountOpeningVO result = companyAccountOpeningService.detail(accountId);
        return JsonResult.success(result);
    }

    /**
     * 确认期初余额及启账截止时点，每个账户只能确认一次。
     */
    @PostMapping("/confirm")
    @PreAuthorize("hasAuthority('finance-manager:company-account:opening')")
    public JsonResult<CompanyAccountOpeningVO> confirm(@RequestBody CompanyAccountOpeningVO form) {
        FinanceValidation.openingConfirm(form);
        CompanyAccountOpeningVO result = companyAccountOpeningService.confirm(form);
        return JsonResult.success(result);
    }

    /**
     * 追加有符号期初调整流水，发生时间固定为原启账截止时点。
     */
    @PostMapping("/adjust")
    @PreAuthorize("hasAuthority('finance-manager:company-account:opening')")
    public JsonResult<FundTransactionVO> adjust(@RequestBody FundTransactionVO form) {
        FinanceValidation.openingAdjust(form);
        OpeningAdjustmentPosting posting = new OpeningAdjustmentPosting();
        posting.setAccountId(form.getAccountId());
        posting.setAmount(form.getAmount());
        posting.setReason(form.getReason());
        posting.setRemark(form.getRemark());
        posting.setRequestId(form.getRequestId());
        posting.setAttachmentIds(form.getAttachmentIds());
        FundTransaction transaction = fundPostingService.postOpeningAdjustment(posting);
        FundTransactionVO result = fundTransactionService.operationDetail(transaction.getId());
        return JsonResult.success(result);
    }
}
