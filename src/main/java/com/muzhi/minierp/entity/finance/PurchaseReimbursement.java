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
 * 采购垫付报销核对，付款进度通过员工付款单回查
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString
@TableName("purchase_reimbursement")
public class PurchaseReimbursement implements Serializable {

    @Serial
    private static final long serialVersionUID = 7823498678051434956L;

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
     * 报销单号
     */
    @TableField("reimbursement_number")
    private String reimbursementNumber;

    /**
     * 全额供应商应付 ID
     */
    @TableField("payable_id")
    private Long payableId;

    /**
     * 本次核对依据的批准版本 ID，引用其员工、实垫金额、时间和原凭证
     */
    @TableField("revision_id")
    private Long revisionId;

    /**
     * PENDING=待核对，REJECTED=驳回，APPROVED=通过，VOIDED=作废
     */
    @TableField("status")
    private String status;

    /**
     * 核对人系统用户 ID
     */
    @TableField("reviewed_by")
    private Long reviewedBy;

    /**
     * 核对时的当前角色
     */
    @TableField("review_role_code")
    private String reviewRoleCode;

    /**
     * 核对时间
     */
    @TableField("reviewed_at")
    private OffsetDateTime reviewedAt;

    /**
     * 驳回原因，补正后从历史回查
     */
    @TableField("reject_reason")
    private String rejectReason;

    /**
     * 乐观锁版本
     */
    @TableField("version")
    private Integer version;
}
