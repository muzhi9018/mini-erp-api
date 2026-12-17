package com.muzhi.minierp.entity.finance;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * <p>
 * 员工报销单，独立维护业务来源、报销类型、员工、金额、核对状态及来源版本快照
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString
@TableName("reimbursement_order")
public class ReimbursementOrder implements Serializable {

    @Serial
    private static final long serialVersionUID = 7823498678051434957L;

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
     * 报销费用类别，参见 {@link com.muzhi.minierp.enums.ReimbursementEnum.Type}
     */
    @TableField("reimbursement_type")
    private String reimbursementType;

    /**
     * 来源业务类型，参见 {@link com.muzhi.minierp.enums.ReimbursementEnum.SourceType}
     */
    @TableField("source_type")
    private String sourceType;

    /**
     * 来源业务单据 ID，采购报销取采购单 ID
     */
    @TableField("source_id")
    private Long sourceId;

    /**
     * 核对依据的来源版本 ID，采购报销取批准版本 ID
     */
    @TableField("source_revision_id")
    private Long sourceRevisionId;

    /**
     * 报销员工的系统用户 ID
     */
    @TableField("employee_id")
    private Long employeeId;

    /**
     * 报销员工姓名快照
     */
    @TableField("employee_name")
    private String employeeName;

    /**
     * 报销金额（人民币）
     */
    @TableField("amount")
    private BigDecimal amount;

    /**
     * 费用发生日期
     */
    @TableField("expense_date")
    private LocalDate expenseDate;

    /**
     * 报销事由
     */
    @TableField("description")
    private String description;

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
    @Version
    @TableField("version")
    private Integer version;
}
