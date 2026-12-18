package com.muzhi.minierp.controller.sales;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.muzhi.minierp.model.JsonResult;
import com.muzhi.minierp.service.sales.ISalesOrderProblemService;
import com.muzhi.minierp.vo.finance.PaymentOrderVO;
import com.muzhi.minierp.vo.sales.ProblemCompensationPaymentVO;
import com.muzhi.minierp.vo.sales.ProblemOrderOptionVO;
import com.muzhi.minierp.vo.sales.SalesOrderProblemActionVO;
import com.muzhi.minierp.vo.sales.SalesOrderProblemChangeVO;
import com.muzhi.minierp.vo.sales.SalesOrderProblemConfirmVO;
import com.muzhi.minierp.vo.sales.SalesOrderProblemPaymentsVO;
import com.muzhi.minierp.vo.sales.SalesOrderProblemQueryVO;
import com.muzhi.minierp.vo.sales.SalesOrderProblemRevisionVO;
import com.muzhi.minierp.vo.sales.SalesOrderProblemStatVO;
import com.muzhi.minierp.vo.sales.SalesOrderProblemVO;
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
 * 销售订单问题单管理、财务损失确认、版本变更、关闭作废及统一赔付安排控制器。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@RestController
@RequestMapping("/salesOrderProblem")
@RequiredArgsConstructor
public class SalesOrderProblemController {

    private final ISalesOrderProblemService problemService;

    /**
     * 分页查询问题订单列表。
     */
    @GetMapping("/list")
    @PreAuthorize("hasAuthority('sales-manager:sales-order-problem:query')")
    public JsonResult<IPage<SalesOrderProblemVO>> list(
            SalesOrderProblemQueryVO query,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize) {
        ProblemValidation.page(pageNum, pageSize);
        ProblemValidation.query(query);
        IPage<SalesOrderProblemVO> result = problemService.list(query, pageNum, pageSize);
        return JsonResult.success(result);
    }

    /**
     * 按与列表相同筛选条件及数据权限统计人民币损失、赔付及按币种分组的原币损失。
     */
    @GetMapping("/stat")
    @PreAuthorize("hasAuthority('sales-manager:sales-order-problem:query')")
    public JsonResult<SalesOrderProblemStatVO> stat(SalesOrderProblemQueryVO query) {
        ProblemValidation.query(query);
        SalesOrderProblemStatVO result = problemService.stat(query);
        return JsonResult.success(result);
    }

    /**
     * 读取单张问题订单完整详情。
     */
    @GetMapping("/detail")
    @PreAuthorize("hasAuthority('sales-manager:sales-order-problem:query')")
    public JsonResult<SalesOrderProblemVO> detail(@RequestParam Long id) {
        ProblemValidation.id(id);
        SalesOrderProblemVO result = problemService.detail(id);
        return JsonResult.success(result);
    }

    /**
     * 分页查询问题订单可关联的原销售订单（覆盖全部状态）。
     */
    @GetMapping("/order/options")
    @PreAuthorize("hasAnyAuthority('sales-manager:sales-order-problem:query', 'sales-manager:sales-order-problem:create', 'sales-manager:sales-order-problem:update')")
    public JsonResult<IPage<ProblemOrderOptionVO>> orderOptions(
            ProblemOrderOptionVO query,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize) {
        ProblemValidation.page(pageNum, pageSize);
        ProblemValidation.orderOptionQuery(query);
        IPage<ProblemOrderOptionVO> result = problemService.orderOptions(query, pageNum, pageSize);
        return JsonResult.success(result);
    }

    /**
     * 新建问题单（草稿或直接进入处理中）。
     */
    @PostMapping("/create")
    @PreAuthorize("hasAuthority('sales-manager:sales-order-problem:create')")
    public JsonResult<SalesOrderProblemVO> create(@RequestBody SalesOrderProblemVO form) {
        ProblemValidation.saveForm(form, false);
        SalesOrderProblemVO result = problemService.create(form);
        return JsonResult.success(result);
    }

    /**
     * 编辑问题单（首次财务确认前可更换关联原订单及维护草稿财务字段）。
     */
    @PostMapping("/update")
    @PreAuthorize("hasAuthority('sales-manager:sales-order-problem:update')")
    public JsonResult<SalesOrderProblemVO> update(@RequestBody SalesOrderProblemVO form) {
        ProblemValidation.saveForm(form, true);
        SalesOrderProblemVO result = problemService.update(form);
        return JsonResult.success(result);
    }

    /**
     * 开始或推进问题处理（DRAFT -> PROCESSING）。
     */
    @PostMapping("/start")
    @PreAuthorize("hasAuthority('sales-manager:sales-order-problem:update')")
    public JsonResult<SalesOrderProblemVO> start(@RequestBody SalesOrderProblemActionVO form) {
        ProblemValidation.action(form, false);
        SalesOrderProblemVO result = problemService.startProcessing(form);
        return JsonResult.success(result);
    }

    /**
     * 补充问题处理说明及附件。
     */
    @PostMapping("/supplement")
    @PreAuthorize("hasAuthority('sales-manager:sales-order-problem:update')")
    public JsonResult<SalesOrderProblemVO> supplement(@RequestBody SalesOrderProblemVO form) {
        ProblemValidation.supplement(form);
        SalesOrderProblemVO result = problemService.supplement(form);
        return JsonResult.success(result);
    }

    /**
     * 财务首次确认人民币损失、新增计损、赔付总额及例外扣成决定。
     */
    @PostMapping("/confirm")
    @PreAuthorize("hasAuthority('sales-manager:sales-order-problem:confirm')")
    public JsonResult<SalesOrderProblemVO> confirm(@RequestBody SalesOrderProblemConfirmVO form) {
        ProblemValidation.confirm(form, false);
        SalesOrderProblemVO result = problemService.confirm(form);
        return JsonResult.success(result);
    }

    /**
     * 已确认后提交或更新待确认财务变更，保留原有效确认版本不变。
     */
    @PostMapping("/revision/change")
    @PreAuthorize("hasAuthority('sales-manager:sales-order-problem:confirm')")
    public JsonResult<SalesOrderProblemVO> submitChange(@RequestBody SalesOrderProblemConfirmVO form) {
        ProblemValidation.confirm(form, true);
        SalesOrderProblemVO result = problemService.submitChange(form);
        return JsonResult.success(result);
    }

    /**
     * 重新确认待确认财务变更，同一事务将旧版本置为 SUPERSEDED 并使新版本生效。
     */
    @PostMapping("/revision/reconfirm")
    @PreAuthorize("hasAuthority('sales-manager:sales-order-problem:confirm')")
    public JsonResult<SalesOrderProblemVO> reconfirm(@RequestBody SalesOrderProblemActionVO form) {
        ProblemValidation.action(form, false);
        SalesOrderProblemVO result = problemService.reconfirm(form);
        return JsonResult.success(result);
    }

    /**
     * 关闭问题单。
     */
    @PostMapping("/close")
    @PreAuthorize("hasAuthority('sales-manager:sales-order-problem:close')")
    public JsonResult<SalesOrderProblemVO> close(@RequestBody SalesOrderProblemActionVO form) {
        ProblemValidation.action(form, false);
        SalesOrderProblemVO result = problemService.close(form);
        return JsonResult.success(result);
    }

    /**
     * 作废问题单。
     */
    @PostMapping("/void")
    @PreAuthorize("hasAuthority('sales-manager:sales-order-problem:void')")
    public JsonResult<SalesOrderProblemVO> voidProblem(@RequestBody SalesOrderProblemActionVO form) {
        ProblemValidation.action(form, true);
        SalesOrderProblemVO result = problemService.voidProblem(form);
        return JsonResult.success(result);
    }

    /**
     * 回查问题单全部财务版本历史。
     */
    @GetMapping("/revisions")
    @PreAuthorize("hasAuthority('sales-manager:sales-order-problem:query')")
    public JsonResult<List<SalesOrderProblemRevisionVO>> revisions(@RequestParam Long problemId) {
        ProblemValidation.id(problemId);
        List<SalesOrderProblemRevisionVO> result = problemService.revisions(problemId);
        return JsonResult.success(result);
    }

    /**
     * 分页回查问题单操作历史。
     */
    @GetMapping("/changes")
    @PreAuthorize("hasAuthority('sales-manager:sales-order-problem:query')")
    public JsonResult<IPage<SalesOrderProblemChangeVO>> changes(
            @RequestParam Long problemId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize) {
        ProblemValidation.id(problemId);
        ProblemValidation.page(pageNum, pageSize);
        IPage<SalesOrderProblemChangeVO> result = problemService.changes(problemId, pageNum, pageSize);
        return JsonResult.success(result);
    }

    /**
     * 查询问题单关联赔付付款单、实付记录及异常进度。
     */
    @GetMapping("/payments")
    @PreAuthorize("hasAuthority('sales-manager:sales-order-problem:query')")
    public JsonResult<SalesOrderProblemPaymentsVO> payments(@RequestParam Long problemId) {
        ProblemValidation.id(problemId);
        SalesOrderProblemPaymentsVO result = problemService.payments(problemId);
        return JsonResult.success(result);
    }

    /**
     * 安排待执行的统一赔付付款单（不扣减公司余额）。
     */
    @PostMapping("/payment/arrange")
    @PreAuthorize("hasAuthority('finance-manager:payment-order:execute')")
    public JsonResult<PaymentOrderVO> arrangePayment(@RequestBody ProblemCompensationPaymentVO form) {
        ProblemValidation.compensationPayment(form, false);
        PaymentOrderVO result = problemService.arrangePayment(form);
        return JsonResult.success(result);
    }

    /**
     * 补记先线下实际支付的人民币赔付，原子生成付款单与真实支出流水一次。
     */
    @PostMapping("/payment/offline")
    @PreAuthorize("hasAuthority('finance-manager:payment-order:execute')")
    public JsonResult<PaymentOrderVO> recordOfflinePayment(@RequestBody ProblemCompensationPaymentVO form) {
        ProblemValidation.compensationPayment(form, true);
        PaymentOrderVO result = problemService.recordOfflinePayment(form);
        return JsonResult.success(result);
    }
}
