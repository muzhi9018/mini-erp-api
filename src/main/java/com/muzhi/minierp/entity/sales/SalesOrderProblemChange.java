package com.muzhi.minierp.entity.sales;

import com.alibaba.fastjson2.annotation.JSONField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.muzhi.minierp.handler.type.JsonbTypeHandler;
import com.muzhi.minierp.handler.type.VaultUuidTypeHandler;
import com.muzhi.minierp.model.sales.ProblemChangeSnapshot;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * <p>
 * 问题单操作历史，登记、财务确认、赔付安排、关闭及作废均按问题单版本追加
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
@ToString
@TableName(value = "sales_order_problem_change", autoResultMap = true)
public class SalesOrderProblemChange implements Serializable {

    @Serial
    private static final long serialVersionUID = 6560301067325494310L;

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
     * 问题单 ID，关联 sales_order_problem
     */
    @TableField("problem_id")
    private Long problemId;

    /**
     * 操作后的问题单版本
     */
    @TableField("problem_version")
    private Integer problemVersion;

    /**
     * 本次操作涉及的财务版本 ID，安排赔付时记录其额度依据
     */
    @TableField("revision_id")
    private Long revisionId;

    /**
     * 业务操作编码
     */
    @TableField("action")
    private String action;

    /**
     * 操作时的当前角色编码
     */
    @TableField("operator_role_code")
    private String operatorRoleCode;

    /**
     * 操作前快照
     */
    @TableField(value = "before_data", typeHandler = JsonbTypeHandler.class)
    private ProblemChangeSnapshot beforeData;

    /**
     * 操作后快照，包含操作结果及关联单据依据
     */
    @TableField(value = "after_data", typeHandler = JsonbTypeHandler.class)
    private ProblemChangeSnapshot afterData;

    /**
     * 人工提交的幂等键，仅主操作记录保存
     */
    @TableField(value = "request_id", typeHandler = VaultUuidTypeHandler.class)
    private UUID requestId;

    /**
     * 规范化请求内容的 SHA-256 摘要，与请求键成对保存
     */
    @JSONField(serialize = false, deserialize = false)
    @ToString.Exclude
    @TableField("request_hash")
    private String requestHash;
}
