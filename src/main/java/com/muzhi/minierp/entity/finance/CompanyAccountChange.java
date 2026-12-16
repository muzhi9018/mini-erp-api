package com.muzhi.minierp.entity.finance;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.muzhi.minierp.handler.type.JsonbTypeHandler;
import com.muzhi.minierp.model.finance.CompanyAccountSnapshot;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.time.OffsetDateTime;

/**
 * <p>
 * 公司账户各版完整资料快照，创建时写第零版，编辑及启停时追加
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Getter
@Setter
@ToString
@TableName(value = "company_account_change", autoResultMap = true)
public class CompanyAccountChange implements Serializable {

    @Serial
    private static final long serialVersionUID = -5161109600659353347L;
    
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
     * 变更后的账户资料版本，前一版为变更前快照
     */
    @TableField("account_version")
    private Integer accountVersion;

    /**
     * 操作时的当前角色编码
     */
    @TableField("operator_role_code")
    private String operatorRoleCode;

    /**
     * 账户名称、账号、户名、银行、分行、币种、用途、启停及说明快照
     */
    @TableField(value = "after_data", typeHandler = JsonbTypeHandler.class)
    private CompanyAccountSnapshot afterData;
}
