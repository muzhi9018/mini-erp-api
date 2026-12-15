package com.muzhi.minierp.entity.finance;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.time.OffsetDateTime;

/**
 * <p>
 * 财务维护的收款账户配置，停用后不能用于新收款，历史收款保留当时的账户快照
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
@Getter
@Setter
@ToString
@TableName("payment_account")
public class PaymentAccount implements Serializable {

    @Serial
    private static final long serialVersionUID = -550596767112656127L;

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
     * 账户标题，用于选择时辨识
     */
    @TableField("title")
    private String title;

    /**
     * 收款账号，按文本保存前导零，不作数值计算
     */
    @TableField("account_no")
    private String accountNo;

    /**
     * 收款账户户名
     */
    @TableField("account_name")
    private String accountName;

    /**
     * 银行代码，按文本保存前导零，可为空
     */
    @TableField("bank_code")
    private String bankCode;

    /**
     * 银行名称
     */
    @TableField("bank_name")
    private String bankName;

    /**
     * 分行名称，可为空
     */
    @TableField("branch_name")
    private String branchName;

    /**
     * 账户状态：ENABLED=启用，DISABLED=停用；停用仅禁止新增收款
     */
    @TableField("status")
    private String status;

    /**
     * 配置版本，新增为 0，编辑及启停时由应用校验并递增
     */
    @Version
    @TableField("version")
    private Integer version;
}
