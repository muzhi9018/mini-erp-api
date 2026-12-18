package com.muzhi.minierp.entity.finance;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.alibaba.fastjson2.annotation.JSONField;
import com.muzhi.minierp.handler.type.JsonbTypeHandler;
import com.muzhi.minierp.handler.type.VaultUuidTypeHandler;
import com.muzhi.minierp.model.finance.PersonnelPayoutSnapshot;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * <p>
 * 人员发放操作历史及生成失败记录，只追加，失败不生成半份发放单
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
@ToString
@TableName(value = "personnel_payout_change", autoResultMap = true)
public class PersonnelPayoutChange implements Serializable {

    @Serial
    private static final long serialVersionUID = 2544400879939494688L;
    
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
     * PAYROLL=销售工资，COMMISSION=代理佣金
     */
    @TableField("payout_type")
    private String payoutType;

    /**
     * 发放月首日，生成失败时仍保留
     */
    @JSONField(format = "yyyy-MM", deserialize = false)
    @TableField("payout_month")
    private LocalDate payoutMonth;

    /**
     * 销售员或代理业务档案 ID，整月任务失败时可为空
     */
    @TableField("payee_id")
    private Long payeeId;

    /**
     * 对应 sales_payroll 或 agent_payout 的主键，生成失败时为空
     */
    @TableField("payout_id")
    private Long payoutId;

    /**
     * 操作后的发放单版本，生成失败时为空
     */
    @TableField("payout_version")
    private Integer payoutVersion;

    /**
     * 失败原因，成功为空
     */
    @TableField("failure_reason")
    private String failureReason;

    /**
     * 业务操作编码，PAID 表示整单实付成功
     */
    @TableField("action")
    private String action;

    /**
     * 当前角色编码，自动任务为 SYSTEM
     */
    @TableField("operator_role_code")
    private String operatorRoleCode;

    /**
     * 操作前快照
     */
    @TableField(value = "before_data", typeHandler = JsonbTypeHandler.class)
    private PersonnelPayoutSnapshot beforeData;

    /**
     * 操作后快照，包含操作结果及关联单据依据
     */
    @TableField(value = "after_data", typeHandler = JsonbTypeHandler.class)
    private PersonnelPayoutSnapshot afterData;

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
