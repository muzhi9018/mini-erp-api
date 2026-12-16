package com.muzhi.minierp.controller.finance;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.muzhi.minierp.entity.finance.FundTransaction;
import com.muzhi.minierp.model.JsonResult;
import com.muzhi.minierp.model.finance.CorrectionPosting;
import com.muzhi.minierp.model.finance.FundTransactionCorrection;
import com.muzhi.minierp.model.finance.RefundPosting;
import com.muzhi.minierp.service.finance.IFundPostingService;
import com.muzhi.minierp.service.finance.IFundTransactionService;
import com.muzhi.minierp.vo.finance.FundTransactionCorrectionVO;
import com.muzhi.minierp.vo.finance.FundTransactionRefundStateVO;
import com.muzhi.minierp.vo.finance.FundTransactionSourceVO;
import com.muzhi.minierp.vo.finance.FundTransactionStatVO;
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
 * 公司资金流水查询、统计、来源回查、更正冲正及真实退款接口。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@RestController
@RequestMapping("/fundTransaction")
@RequiredArgsConstructor
public class FundTransactionController {

    private final IFundTransactionService fundTransactionService;

    private final IFundPostingService fundPostingService;

    /**
     * 分页查询正式资金流水，仅 POSTED 记录，余额字段按余额查询权限返回。
     */
    @GetMapping("/list")
    @PreAuthorize("hasAuthority('finance-manager:fund-transaction:query')")
    public JsonResult<IPage<FundTransactionVO>> list(
            FundTransactionVO query,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize) {
        FinanceValidation.page(pageNum, pageSize);
        FinanceValidation.fundTransactionQuery(query);
        IPage<FundTransactionVO> result = fundTransactionService.list(query, pageNum, pageSize);
        return JsonResult.success(result);
    }

    /**
     * 按与列表完全相同的筛选条件统计收入、支出、净额及笔数。
     */
    @GetMapping("/stat")
    @PreAuthorize("hasAuthority('finance-manager:fund-transaction:query')")
    public JsonResult<FundTransactionStatVO> stat(FundTransactionVO query) {
        FinanceValidation.fundTransactionQuery(query);
        FundTransactionStatVO result = fundTransactionService.stat(query);
        return JsonResult.success(result);
    }

    /**
     * 读取单笔已入账流水详情及凭证，余额字段按余额查询权限返回。
     */
    @GetMapping("/detail")
    @PreAuthorize("hasAuthority('finance-manager:fund-transaction:query')")
    public JsonResult<FundTransactionVO> detail(@RequestParam Long id) {
        FinanceValidation.require(id, "finance.fund.id-invalid", "业务 ID 必须大于 0");
        FundTransactionVO result = fundTransactionService.detail(id);
        return JsonResult.success(result);
    }

    /**
     * 回查来源单据及关联销售订单，订单范围按当前角色校验。
     */
    @GetMapping("/source")
    @PreAuthorize("hasAuthority('finance-manager:fund-transaction:query')")
    public JsonResult<FundTransactionSourceVO> source(@RequestParam Long id) {
        FinanceValidation.require(id, "finance.fund.id-invalid", "业务 ID 必须大于 0");
        FundTransactionSourceVO result = fundTransactionService.source(id);
        return JsonResult.success(result);
    }

    /**
     * 查询原资金记录的真实退款进度及剩余可退金额。
     */
    @GetMapping("/refund/state")
    @PreAuthorize("hasAnyAuthority('finance-manager:fund-transaction:query', 'finance-manager:fund-transaction:refund')")
    public JsonResult<FundTransactionRefundStateVO> refundState(@RequestParam Long id) {
        FinanceValidation.require(id, "finance.fund.id-invalid", "业务 ID 必须大于 0");
        FundTransactionRefundStateVO result = fundTransactionService.refundState(id);
        return JsonResult.success(result);
    }

    /**
     * 登记真实 CNY 退款或退回，关联原有效流水及真实凭证。
     */
    @PostMapping("/refund")
    @PreAuthorize("hasAuthority('finance-manager:fund-transaction:refund')")
    public JsonResult<FundTransactionVO> refund(@RequestBody FundTransactionVO form) {
        FinanceValidation.refund(form);
        RefundPosting posting = new RefundPosting();
        posting.setOriginalTransactionId(form.getOriginalTransactionId());
        posting.setAccountId(form.getAccountId());
        posting.setAmount(form.getAmount());
        posting.setOccurredAt(form.getOccurredAt());
        posting.setReason(form.getReason());
        posting.setRemark(form.getRemark());
        posting.setRequestId(form.getRequestId());
        posting.setAttachmentIds(form.getAttachmentIds());
        FundTransaction transaction = fundPostingService.postRefund(posting);
        FundTransactionVO result = fundTransactionService.operationDetail(transaction.getId());
        return JsonResult.success(result);
    }

    /**
     * 记账冲正，仅追加反向记录，原记录及后续重记留存。
     */
    @PostMapping("/reverse")
    @PreAuthorize("hasAuthority('finance-manager:fund-transaction:correct')")
    public JsonResult<FundTransactionCorrectionVO> reverse(@RequestBody FundTransactionVO form) {
        FinanceValidation.reverse(form);
        CorrectionPosting posting = new CorrectionPosting();
        posting.setOriginalTransactionId(form.getOriginalTransactionId());
        posting.setReason(form.getReason());
        posting.setRemark(form.getRemark());
        posting.setRequestId(form.getRequestId());
        FundTransactionCorrection correction = fundPostingService.reverse(posting);
        FundTransactionCorrectionVO result = this.correctionView(correction);
        return JsonResult.success(result);
    }

    /**
     * 记账更正，同事务追加冲正与重记并保留原流水。
     */
    @PostMapping("/correct")
    @PreAuthorize("hasAuthority('finance-manager:fund-transaction:correct')")
    public JsonResult<FundTransactionCorrectionVO> correct(@RequestBody FundTransactionVO form) {
        FinanceValidation.correct(form);
        CorrectionPosting posting = new CorrectionPosting();
        posting.setOriginalTransactionId(form.getOriginalTransactionId());
        posting.setAccountId(form.getAccountId());
        posting.setAmount(form.getAmount());
        posting.setOccurredAt(form.getOccurredAt());
        posting.setReason(form.getReason());
        posting.setRemark(form.getRemark());
        posting.setRequestId(form.getRequestId());
        FundTransactionCorrection correction = fundPostingService.correct(posting);
        FundTransactionCorrectionVO result = this.correctionView(correction);
        return JsonResult.success(result);
    }

    private FundTransactionCorrectionVO correctionView(FundTransactionCorrection correction) {
        FundTransactionCorrectionVO view = new FundTransactionCorrectionVO();
        view.setReversal(fundTransactionService.operationDetail(correction.reversal().getId()));
        if (correction.replacement() != null) {
            view.setReplacement(fundTransactionService.operationDetail(correction.replacement().getId()));
        }
        return view;
    }
}
