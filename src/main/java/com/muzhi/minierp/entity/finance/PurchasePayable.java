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
 * 每张采购一条全额供应商应付，核销取关联付款的实际净额
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString
@TableName("purchase_payable")
public class PurchasePayable implements Serializable {

    @Serial
    private static final long serialVersionUID = -6944879777055228288L;
    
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
     * 供应商应付单号
     */
    @TableField("payable_number")
    private String payableNumber;

    /**
     * 采购单 ID，全表唯一
     */
    @TableField("purchase_order_id")
    private Long purchaseOrderId;

    /**
     * 当前批准版本 ID，供应商及应付全额取该版本
     */
    @TableField("revision_id")
    private Long revisionId;

    /**
     * ACTIVE=有效，VOIDED=采购取消后终止
     */
    @TableField("status")
    private String status;

    /**
     * 乐观锁版本
     */
    @TableField("version")
    private Integer version;
}
