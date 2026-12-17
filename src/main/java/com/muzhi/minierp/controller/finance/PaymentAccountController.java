package com.muzhi.minierp.controller.finance;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.muzhi.minierp.enums.OrderEnum;
import com.muzhi.minierp.model.JsonResult;
import com.muzhi.minierp.service.finance.IPaymentAccountService;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.vo.finance.PaymentAccountVO;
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
 * 财务收款账户配置管理接口。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
@RestController
@RequestMapping("/paymentAccount")
@RequiredArgsConstructor
public class PaymentAccountController {

    private final IPaymentAccountService paymentAccountService;

    /**
     * 收款录入只需要启用账户，账户维护使用列表接口。
     */
    @GetMapping("/options")
    @PreAuthorize("hasAnyAuthority('finance-manager:payment-account:query', 'sales-manager:sales-order:payment-create', 'finance-manager:sales-order-payment:create')")
    public JsonResult<List<PaymentAccountVO>> options() {
        List<PaymentAccountVO> result = paymentAccountService.options();
        return JsonResult.success(result);
    }

    /**
     * 标题、账号、户名分别模糊匹配，账号保留文本和前导零。
     */
    @GetMapping("/list")
    @PreAuthorize("hasAuthority('finance-manager:payment-account:query')")
    public JsonResult<IPage<PaymentAccountVO>> list(
            PaymentAccountVO query,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize) {
        FinanceValidation.page(pageNum, pageSize);
        if (query.getStatus() != null) {
            FinanceValidation.status(query.getStatus());
        }
        FinanceValidation.text(query.getTitle(), 128);
        FinanceValidation.text(query.getAccountNo(), 64);
        FinanceValidation.text(query.getAccountName(), 128);
        IPage<PaymentAccountVO> result = paymentAccountService.listByPage(query, pageNum, pageSize);
        return JsonResult.success(result);
    }

    /**
     * 新增收款账户，状态固定初始化为启用。
     */
    @PostMapping("/create")
    @PreAuthorize("hasAuthority('finance-manager:payment-account:create')")
    public JsonResult<PaymentAccountVO> create(@RequestBody PaymentAccountVO form) {
        FinanceValidation.account(form, false);
        PaymentAccountVO result = paymentAccountService.create(form);
        return JsonResult.success(result);
    }

    /**
     * 按期望版本修改账户资料，启停由独立接口处理。
     */
    @PostMapping("/update")
    @PreAuthorize("hasAuthority('finance-manager:payment-account:update')")
    public JsonResult<PaymentAccountVO> update(@RequestBody PaymentAccountVO form) {
        FinanceValidation.account(form, true);
        PaymentAccountVO result = paymentAccountService.update(form);
        return JsonResult.success(result);
    }

    /**
     * 显式设置启用或停用，停用后不能再用于新收款。
     */
    @PostMapping("/change/status")
    @PreAuthorize("hasAuthority('finance-manager:payment-account:status')")
    public JsonResult<PaymentAccountVO> changeStatus(@RequestBody PaymentAccountVO form) {
        Assert.isNull(form, "finance.payment-account.form-required", "请提交收款账户资料");
        FinanceValidation.version(form.getId(), form.getVersion());
        OrderEnum.ConfigStatus status = OrderEnum.ConfigStatus.ofCode(form.getStatus());
        Assert.isNull(status, "finance.status-invalid", "状态必须为 ENABLED 或 DISABLED");
        PaymentAccountVO result = paymentAccountService.changeStatus(form);
        return JsonResult.success(result);
    }
}
