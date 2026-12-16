package com.muzhi.minierp.entity.purchase;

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
import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * <p>
 * 每版采购共用的票据及核对结果，未登记表示待补票
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString
@TableName("purchase_invoice")
public class PurchaseInvoice implements Serializable {

    @Serial
    private static final long serialVersionUID = -3459629455461406619L;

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
     * 核对依据的批准版本 ID
     */
    @TableField("revision_id")
    private Long revisionId;

    /**
     * 票据原编号
     */
    @TableField("invoice_number")
    private String invoiceNumber;

    /**
     * 开票日期
     */
    @TableField("invoice_date")
    private LocalDate invoiceDate;

    /**
     * 公司抬头
     */
    @TableField("company_name")
    private String companyName;

    /**
     * 票面供应商名称，允许与采购不一致
     */
    @TableField("supplier_name")
    private String supplierName;

    /**
     * 票面人民币全额，等于票据行小计合计
     */
    @TableField("total_amount")
    private BigDecimal totalAmount;

    /**
     * PENDING=待核对，WAIT_RECEIPT=资料一致待验收，MISMATCH=差异待处理，MATCHED=三单一致
     */
    @TableField("status")
    private String status;

    /**
     * 差异原因
     */
    @TableField("difference_reason")
    private String differenceReason;

    /**
     * 核对人系统用户 ID
     */
    @TableField("checked_by")
    private Long checkedBy;

    /**
     * 核对时的当前角色
     */
    @TableField("check_role_code")
    private String checkRoleCode;

    /**
     * 财务核对票据资料时间
     */
    @TableField("checked_at")
    private OffsetDateTime checkedAt;

    /**
     * 乐观锁版本
     */
    @TableField("version")
    private Integer version;
}
