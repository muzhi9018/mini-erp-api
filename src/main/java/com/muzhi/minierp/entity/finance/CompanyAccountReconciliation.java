package com.muzhi.minierp.entity.finance;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * <p>
 * 公司账户时点余额核对记录，差额为银行余额减账面余额，核对不改账
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Getter
@Setter
@ToString
@TableName("company_account_reconciliation")
public class CompanyAccountReconciliation implements Serializable {

    @Serial
    private static final long serialVersionUID = -9093378164294986531L;
    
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
     * 公司账户 ID
     */
    @TableField("account_id")
    private Long accountId;

    /**
     * 核对时的账户资料版本
     */
    @TableField("account_version")
    private Integer accountVersion;

    /**
     * 银行余额对应的核对时点，按实际发生时间计算同期账面余额
     */
    @TableField("checked_at")
    private OffsetDateTime checkedAt;

    /**
     * 核对时已入账的最大账户序号，无流水时为 0，用于排除事后补记
     */
    @TableField("account_sequence")
    private Long accountSequence;

    /**
     * 核对时点的 CNY 账面余额快照
     */
    @TableField("book_balance")
    private BigDecimal bookBalance;

    /**
     * 核对时点的 CNY 银行余额快照
     */
    @TableField("bank_balance")
    private BigDecimal bankBalance;

    /**
     * 核对时的当前角色编码
     */
    @TableField("operator_role_code")
    private String operatorRoleCode;

    /**
     * 差异原因及处理说明
     */
    @TableField("remark")
    private String remark;
}
