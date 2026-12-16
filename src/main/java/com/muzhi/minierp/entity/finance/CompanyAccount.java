package com.muzhi.minierp.entity.finance;

import com.baomidou.mybatisplus.annotation.*;
import com.muzhi.minierp.model.finance.CompanyAccountSnapshot;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.time.OffsetDateTime;

/**
 * <p>
 * 公司内部人民币资金账户，独立于服务商收款账户 payment_account
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Getter
@Setter
@ToString
@AutoMapper(target = CompanyAccountSnapshot.class)
@TableName("company_account")
public class CompanyAccount implements Serializable {

    @Serial
    private static final long serialVersionUID = 4268832949300082416L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 创建时间
     */
    @TableField(value = "gmt_create", fill = FieldFill.INSERT)
    private OffsetDateTime gmtCreate;

    /**
     * 更新时间
     */
    @TableField(value = "gmt_modified", fill = FieldFill.INSERT_UPDATE)
    private OffsetDateTime gmtModified;

    /**
     * 创建者
     */
    @TableField(value = "create_user", fill = FieldFill.INSERT)
    private Long createUser;

    /**
     * 更新者
     */
    @TableField(value = "update_user", fill = FieldFill.INSERT_UPDATE)
    private Long updateUser;

    /**
     * 是否删除(false:否; true:是)
     */
    @TableLogic
    @TableField("is_deleted")
    private Boolean isDeleted;

    /**
     * 账户名称
     */
    @TableField("title")
    private String title;

    /**
     * 公司银行账号，保留前导零
     */
    @TableField("account_no")
    private String accountNo;

    /**
     * 开户户名
     */
    @TableField("account_name")
    private String accountName;

    /**
     * 银行代码，保留前导零
     */
    @TableField("bank_code")
    private String bankCode;

    /**
     * 开户银行
     */
    @TableField("bank_name")
    private String bankName;

    /**
     * 开户分行
     */
    @TableField("branch_name")
    private String branchName;

    /**
     * 币种，固定 CNY
     */
    @TableField("currency")
    private String currency;

    /**
     * 用途：RECEIPT=仅收款，PAYMENT=仅付款，BOTH=收支两用
     */
    @TableField("purpose")
    private String purpose;

    /**
     * 状态：ENABLED=启用，DISABLED=停用，启账另查 company_account_opening
     */
    @TableField("status")
    private String status;

    /**
     * 账户说明
     */
    @TableField("remark")
    private String remark;

    /**
     * 账户资料乐观锁版本
     */
    @Version
    @TableField("version")
    private Integer version;
}
