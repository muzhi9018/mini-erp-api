package com.muzhi.minierp.vo.finance;

import com.muzhi.minierp.entity.finance.PaymentAccount;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 收款账户配置新增、修改、启停及列表共用模型。
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = PaymentAccount.class, convertGenerate = false)
public class PaymentAccountVO extends PaymentAccount {

    @Serial
    private static final long serialVersionUID = 3386754574032484205L;
}
