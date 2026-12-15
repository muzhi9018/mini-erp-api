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
 * 每个公司账户仅一次确认期初，未确认时无记录，后续差额单独记账
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Getter
@Setter
@ToString
@TableName("company_account_opening")
public class CompanyAccountOpening implements Serializable {

    @Serial
    private static final long serialVersionUID = 7358752153364053165L;
    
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
     * 公司账户 ID，全表唯一
     */
    @TableField("account_id")
    private Long accountId;

    /**
     * 确认时的账户资料版本，关联 company_account_change
     */
    @TableField("account_version")
    private Integer accountVersion;

    /**
     * 启账截止时点，含该时点已核定的实际收支
     */
    @TableField("cutoff_at")
    private OffsetDateTime cutoffAt;

    /**
     * 截止时点核定的 CNY 期初余额，允许为零，不计经营收入
     */
    @TableField("opening_balance")
    private BigDecimal openingBalance;

    /**
     * 确认启账时的当前角色编码
     */
    @TableField("operator_role_code")
    private String operatorRoleCode;

    /**
     * 期初核定依据及说明
     */
    @TableField("remark")
    private String remark;
}
