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
 * 服务商侧原币退款核对凭证附件关联实体。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-18
 */
@Getter
@Setter
@ToString
@TableName("sales_order_payment_refund_attachment")
public class SalesOrderPaymentRefundAttachment implements Serializable {

    @Serial
    private static final long serialVersionUID = 5503325172430868592L;

    /**
     * 主键。
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 创建时间。
     */
    @TableField(value = "gmt_create", fill = FieldFill.INSERT)
    private OffsetDateTime gmtCreate;

    /**
     * 更新时间。
     */
    @TableField(value = "gmt_modified", fill = FieldFill.INSERT_UPDATE)
    private OffsetDateTime gmtModified;

    /**
     * 创建者。
     */
    @TableField(value = "create_user", fill = FieldFill.INSERT)
    private Long createUser;

    /**
     * 更新者。
     */
    @TableField(value = "update_user", fill = FieldFill.INSERT_UPDATE)
    private Long updateUser;

    /**
     * 是否删除(false:否; true:是)。
     */
    @TableLogic
    @TableField("is_deleted")
    private Boolean isDeleted;

    /**
     * 所属服务商侧原币退款核对记录 ID。
     */
    @TableField("refund_id")
    private Long refundId;

    /**
     * 已上传的凭证附件 ID。
     */
    @TableField("attachment_id")
    private Long attachmentId;

    /**
     * 凭证展示顺序。
     */
    @TableField("sort_order")
    private Integer sortOrder;
}
