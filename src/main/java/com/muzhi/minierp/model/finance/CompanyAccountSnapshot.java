package com.muzhi.minierp.model.finance;

import com.alibaba.fastjson2.PropertyNamingStrategy;
import com.alibaba.fastjson2.annotation.JSONType;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * <p>
 * 公司账户单个版本的完整资料快照，不包含期初和账面余额。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Getter
@Setter
@ToString
@JSONType(naming = PropertyNamingStrategy.SnakeCase)
public class CompanyAccountSnapshot implements Serializable {

    @Serial
    private static final long serialVersionUID = 4373297803128701538L;

    /**
     * 公司账户 ID。
     */
    private Long id;

    /**
     * 快照对应的账户资料版本。
     */
    private Integer version;

    /**
     * 账户名称。
     */
    private String title;

    /**
     * 公司银行账号，保留前导零。
     */
    private String accountNo;

    /**
     * 开户户名。
     */
    private String accountName;

    /**
     * 银行代码，保留前导零。
     */
    private String bankCode;

    /**
     * 开户银行。
     */
    private String bankName;

    /**
     * 开户分行。
     */
    private String branchName;

    /**
     * 币种，固定 CNY。
     */
    private String currency;

    /**
     * 用途，参见 {@link com.muzhi.minierp.enums.FinanceEnum.AccountPurpose}。
     */
    private String purpose;

    /**
     * 启停状态，参见 {@link com.muzhi.minierp.enums.OrderEnum.ConfigStatus}。
     */
    private String status;

    /**
     * 账户说明。
     */
    private String remark;
}
