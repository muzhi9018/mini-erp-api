package com.muzhi.minierp.controller.finance;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.muzhi.minierp.model.JsonResult;
import com.muzhi.minierp.service.finance.ISalesPayrollService;
import com.muzhi.minierp.vo.finance.PersonnelPayoutActionVO;
import com.muzhi.minierp.vo.finance.PersonnelPayoutChangeVO;
import com.muzhi.minierp.vo.finance.PersonnelPayoutGenerateVO;
import com.muzhi.minierp.vo.finance.PersonnelPayoutStatVO;
import com.muzhi.minierp.vo.finance.PersonnelPayoutSupplementVO;
import com.muzhi.minierp.vo.finance.SalesPayrollQueryVO;
import com.muzhi.minierp.vo.finance.SalesPayrollMonthVO;
import com.muzhi.minierp.vo.finance.SalesPayrollVO;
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
 * 销售工资发放单月度结果、生成补缺、核对、复核、补发及查询控制器。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@RestController
@RequestMapping("/salesPayroll")
@RequiredArgsConstructor
public class SalesPayrollController {

    private final ISalesPayrollService salesPayrollService;

    /**
     * 分页查询当前角色范围内的工资发放单。
     */
    @GetMapping("/list")
    @PreAuthorize("hasAuthority('finance-manager:sales-payroll:query')")
    public JsonResult<IPage<SalesPayrollVO>> list(SalesPayrollQueryVO query,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize) {
        PersonnelPayoutValidation.payrollQuery(query, pageNum, pageSize);
        return JsonResult.success(salesPayrollService.list(query, pageNum, pageSize));
    }

    /**
     * 按与列表相同的筛选条件统计全部筛选结果。
     */
    @GetMapping("/stat")
    @PreAuthorize("hasAuthority('finance-manager:sales-payroll:query')")
    public JsonResult<PersonnelPayoutStatVO> stat(SalesPayrollQueryVO query) {
        PersonnelPayoutValidation.payrollQuery(query, 1, 15);
        return JsonResult.success(salesPayrollService.stat(query));
    }

    /**
     * 读取工资发放单详情、逐单来源及回执。
     */
    @GetMapping("/detail")
    @PreAuthorize("hasAuthority('finance-manager:sales-payroll:query')")
    public JsonResult<SalesPayrollVO> detail(@RequestParam Long id) {
        PersonnelPayoutValidation.id(id);
        return JsonResult.success(salesPayrollService.detail(id));
    }

    /**
     * 读取发放月生成结果、缺失人员及失败记录。
     */
    @GetMapping("/month")
    @PreAuthorize("hasAuthority('finance-manager:sales-payroll:query')")
    public JsonResult<SalesPayrollMonthVO> month(@RequestParam String payoutMonth) {
        PersonnelPayoutValidation.monthQuery(payoutMonth);
        return JsonResult.success(salesPayrollService.month(payoutMonth));
    }

    /**
     * 财务或管理员为单个销售员手动补缺生成工资单，不出账。
     */
    @PostMapping("/generate")
    @PreAuthorize("hasAuthority('finance-manager:sales-payroll:generate')")
    public JsonResult<SalesPayrollVO> generate(@RequestBody PersonnelPayoutGenerateVO form) {
        PersonnelPayoutValidation.generate(form);
        return JsonResult.success(salesPayrollService.generate(form));
    }

    /**
     * 维护工资单收款资料快照。
     */
    @PostMapping("/receiver/update")
    @PreAuthorize("hasAuthority('finance-manager:sales-payroll:update-account')")
    public JsonResult<SalesPayrollVO> updateAccount(@RequestBody SalesPayrollVO form) {
        PersonnelPayoutValidation.payrollAccount(form);
        return JsonResult.success(salesPayrollService.updateAccount(form));
    }

    /**
     * 提交工资单复核。
     */
    @PostMapping("/submit")
    @PreAuthorize("hasAuthority('finance-manager:sales-payroll:submit')")
    public JsonResult<SalesPayrollVO> submit(@RequestBody PersonnelPayoutActionVO form) {
        PersonnelPayoutValidation.action(form, false);
        return JsonResult.success(salesPayrollService.submit(form));
    }

    /**
     * 复核退回工资单并记录原因。
     */
    @PostMapping("/reject")
    @PreAuthorize("hasAuthority('finance-manager:sales-payroll:review')")
    public JsonResult<SalesPayrollVO> reject(@RequestBody PersonnelPayoutActionVO form) {
        PersonnelPayoutValidation.action(form, true);
        return JsonResult.success(salesPayrollService.reject(form));
    }

    /**
     * 复核通过工资单并同事务建立唯一有效统一付款单。
     */
    @PostMapping("/approve")
    @PreAuthorize("hasAuthority('finance-manager:sales-payroll:review')")
    public JsonResult<SalesPayrollVO> approve(@RequestBody PersonnelPayoutActionVO form) {
        PersonnelPayoutValidation.action(form, false);
        return JsonResult.success(salesPayrollService.approve(form));
    }

    /**
     * 对原正常工资单逐单证明增量后生成正向补发单。
     */
    @PostMapping("/supplement")
    @PreAuthorize("hasAuthority('finance-manager:sales-payroll:supplement')")
    public JsonResult<SalesPayrollVO> supplement(@RequestBody PersonnelPayoutSupplementVO form) {
        PersonnelPayoutValidation.supplement(form);
        return JsonResult.success(salesPayrollService.supplement(form));
    }

    /**
     * 分页查询工资单操作、复核及失败历史。
     */
    @GetMapping("/changes")
    @PreAuthorize("hasAuthority('finance-manager:sales-payroll:query')")
    public JsonResult<IPage<PersonnelPayoutChangeVO>> changes(@RequestParam Long id,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize) {
        PersonnelPayoutValidation.id(id);
        PersonnelPayoutValidation.payrollQuery(null, pageNum, pageSize);
        return JsonResult.success(salesPayrollService.changes(id, pageNum, pageSize));
    }
}
