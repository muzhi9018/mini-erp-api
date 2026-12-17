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
 * 按采购审批版本保存的独立明细，配送及包装等费用也按行记录
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString
@TableName("purchase_order_item")
public class PurchaseOrderItem implements Serializable {

    @Serial
    private static final long serialVersionUID = -8029815140862045590L;
    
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
     * 采购审批版本 ID
     */
    @TableField("revision_id")
    private Long revisionId;

    /**
     * 带入时的销售订单行 ID，解除关联后保留
     */
    @TableField("order_item_id")
    private Long orderItemId;

    /**
     * 带入行对应的商品 SKU 快照 ID，手工行为空
     */
    @TableField("snapshot_id")
    private Long snapshotId;

    /**
     * 采购项名称
     */
    @TableField("product_name")
    private String productName;

    /**
     * 采购规格
     */
    @TableField("specification")
    private String specification;

    /**
     * 单位，可为空
     */
    @TableField("unit_name")
    private String unitName;

    /**
     * 无 SKU 固定为 2，有 SKU 取来源快照允许的小数位
     */
    @TableField("quantity_scale")
    private Integer quantityScale;

    /**
     * 数量，保留输入精度校验，整数部分最多十四位
     */
    @TableField("quantity")
    private BigDecimal quantity;

    /**
     * 人民币采购单价，不带入销售价
     */
    @TableField("unit_price")
    private BigDecimal unitPrice;

    /**
     * 数量乘单价，逐行四舍五入到分
     */
    @TableField("line_amount")
    private BigDecimal lineAmount;

    /**
     * 明细备注
     */
    @TableField("remark")
    private String remark;

    /**
     * 展示顺序
     */
    @TableField("sort_order")
    private Integer sortOrder;
}
