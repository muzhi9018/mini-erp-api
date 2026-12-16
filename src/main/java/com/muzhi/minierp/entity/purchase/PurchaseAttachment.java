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
import java.time.OffsetDateTime;

/**
 * <p>
 * 采购凭证关联，报销补正不覆盖审批原件，实付回单由公司资金模块保存
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString
@TableName("purchase_attachment")
public class PurchaseAttachment implements Serializable {

    @Serial
    private static final long serialVersionUID = -7738851819636381497L;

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
     * ADVANCE=版本垫付原件，REIMBURSEMENT=报销补正，RECEIPT=验收，INVOICE=票据
     */
    @TableField("target_type")
    private String targetType;

    /**
     * 采购审批版本、报销、收货验收或票据 ID
     */
    @TableField("target_id")
    private Long targetId;

    /**
     * 已上传的附件 ID
     */
    @TableField("attachment_id")
    private Long attachmentId;

    /**
     * 展示顺序
     */
    @TableField("sort_order")
    private Integer sortOrder;
}
