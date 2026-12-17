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
import java.time.OffsetDateTime;

/**
 * <p>
 * 手动或自动入账失败后独立追加，不产生资金流水，成功结果见原收入流水
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
@ToString
@TableName("sales_order_posting_failure")
public class SalesOrderPostingFailure implements Serializable {

    @Serial
    private static final long serialVersionUID = -9160135786312373724L;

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
     * 完结记录 ID，关联 sales_order_completion
     */
    @TableField("completion_id")
    private Long completionId;

    /**
     * 本次尝试使用的完结版本
     */
    @TableField("completion_version")
    private Integer completionVersion;

    /**
     * 手动入账时的当前角色编码，自动任务为 SYSTEM
     */
    @TableField("create_role_code")
    private String createRoleCode;

    /**
     * 供核对和重试的失败原因
     */
    @TableField("failure_reason")
    private String failureReason;
}
