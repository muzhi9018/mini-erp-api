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
import java.time.OffsetDateTime;

/**
 * <p>
 * 逐行保存票面数量和单价，供采购、验收、票据比对
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString
@TableName("purchase_order_invoice_item")
public class PurchaseOrderInvoiceItem implements Serializable {

    @Serial
    private static final long serialVersionUID = -255832250082149001L;
    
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
     * 采购票据 ID
     */
    @TableField("invoice_id")
    private Long invoiceId;

    /**
     * 对应采购明细 ID
     */
    @TableField("purchase_item_id")
    private Long purchaseItemId;

    /**
     * 票面数量
     */
    @TableField("quantity")
    private BigDecimal quantity;

    /**
     * 票面人民币单价
     */
    @TableField("unit_price")
    private BigDecimal unitPrice;

    /**
     * 票面行小计，四舍五入到分
     */
    @TableField("line_amount")
    private BigDecimal lineAmount;
}
