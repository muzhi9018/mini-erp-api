package com.muzhi.minierp.controller.finance;

import com.muzhi.minierp.model.JsonResult;
import com.muzhi.minierp.service.finance.IFundTransactionService;
import com.muzhi.minierp.vo.finance.FundTransactionVO;
import com.muzhi.minierp.vo.system.AttachmentVO;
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
 * 公司资金凭证查询及关联接口。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@RestController
@RequestMapping("/fundTransactionAttachment")
@RequiredArgsConstructor
public class FundTransactionAttachmentController {

    private final IFundTransactionService fundTransactionService;

    /**
     * 查询资金记录关联的凭证附件及授权访问地址。
     */
    @GetMapping("/list")
    @PreAuthorize("hasAuthority('finance-manager:fund-transaction:query')")
    public JsonResult<List<AttachmentVO>> list(@RequestParam Long id) {
        FinanceValidation.require(id, "finance.fund.id-invalid", "业务 ID 必须大于 0");
        List<AttachmentVO> result = fundTransactionService.attachments(id);
        return JsonResult.success(result);
    }

    /**
     * 追加当前账号上传的公司资金凭证，保留原有凭证及顺序。
     */
    @PostMapping("/link")
    @PreAuthorize("hasAnyAuthority('finance-manager:fund-transaction:correct', 'finance-manager:fund-transaction:refund')")
    public JsonResult<List<AttachmentVO>> link(@RequestBody FundTransactionVO form) {
        FinanceValidation.linkAttachments(form);
        List<AttachmentVO> result = fundTransactionService.linkAttachments(form.getId(), form.getAttachmentIds());
        return JsonResult.success(result);
    }
}
