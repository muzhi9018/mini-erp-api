package com.muzhi.minierp.entity.purchase;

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
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * <p>
 * 采购审批版本，保留当前批准资料、待审方案及历史版本
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString
@TableName("purchase_order_revision")
public class PurchaseOrderRevision implements Serializable {

    @Serial
    private static final long serialVersionUID = 2547717393443779007L;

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
     * 采购单 ID
     */
    @TableField("purchase_order_id")
    private Long purchaseOrderId;

    /**
     * 变更所依据的已批准版本 ID，首次审批及其补正为空
     */
    @TableField("previous_revision_id")
    private Long previousRevisionId;

    /**
     * 已批准采购的变更原因
     */
    @TableField("change_reason")
    private String changeReason;

    /**
     * DRAFT=草稿，PENDING=待审，REJECTED=驳回，APPROVED=当前批准，SUPERSEDED=已被替代，VOIDED=已终止
     */
    @TableField("status")
    private String status;

    /**
     * 采购业务日期
     */
    @TableField("business_date")
    private LocalDate businessDate;

    /**
     * 供应商 ID
     */
    @TableField("supplier_id")
    private Long supplierId;

    /**
     * 取用的供应商档案版本
     */
    @TableField("supplier_version")
    private Integer supplierVersion;

    /**
     * 供应商名称快照
     */
    @TableField("supplier_name")
    private String supplierName;

    /**
     * 联系人快照
     */
    @TableField("contact_name")
    private String contactName;

    /**
     * 联系电话快照
     */
    @TableField("contact_phone")
    private String contactPhone;

    /**
     * 收款户名快照
     */
    @TableField("account_name")
    private String accountName;

    /**
     * 开户银行快照
     */
    @TableField("bank_name")
    private String bankName;

    /**
     * 收款账号，按文本保留前导零
     */
    @TableField("account_no")
    private String accountNo;

    /**
     * 采购明细小计合计，固定人民币
     */
    @TableField("total_amount")
    private BigDecimal totalAmount;

    /**
     * 员工实际垫付，零为不垫付，等于总额为全额垫付
     */
    @TableField("advance_amount")
    private BigDecimal advanceAmount;

    /**
     * 实际垫付员工的系统用户 ID
     */
    @TableField("employee_id")
    private Long employeeId;

    /**
     * 垫付员工姓名快照
     */
    @TableField("employee_name")
    private String employeeName;

    /**
     * 实际垫付时间
     */
    @TableField("advanced_at")
    private OffsetDateTime advancedAt;

    /**
     * 直付约定：PREPAID=先付款，ON_ACCEPTANCE=验收后付，SPLIT=订金加尾款，全额垫付时为空
     */
    @TableField("payment_term")
    private String paymentTerm;

    /**
     * 直付订金，尾款为总额减垫付再减订金
     */
    @TableField("deposit_amount")
    private BigDecimal depositAmount;

    /**
     * 直付全款或尾款是否须先核对票据资料，订金不受限
     */
    @TableField("invoice_required")
    private Boolean invoiceRequired;

    /**
     * 采购备注
     */
    @TableField("remark")
    private String remark;

    /**
     * 提交时间
     */
    @TableField("submitted_at")
    private OffsetDateTime submittedAt;

    /**
     * 审批人系统用户 ID
     */
    @TableField("reviewed_by")
    private Long reviewedBy;

    /**
     * 审批时的当前角色
     */
    @TableField("review_role_code")
    private String reviewRoleCode;

    /**
     * 审批时间
     */
    @TableField("reviewed_at")
    private OffsetDateTime reviewedAt;

    /**
     * 驳回原因
     */
    @TableField("reject_reason")
    private String rejectReason;

    /**
     * 审批通过意见
     */
    @TableField("review_comment")
    private String reviewComment;

    /**
     * 乐观锁版本
     */
    @Version
    @TableField("version")
    private Integer version;
}
