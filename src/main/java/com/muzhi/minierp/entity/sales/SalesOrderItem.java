package com.muzhi.minierp.entity.sales;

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
 * 订单商品明细，系统 SKU 行使用商品快照，手动录入行只保存本单内容
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
@Getter
@Setter
@ToString
@TableName("sales_order_item")
public class SalesOrderItem implements Serializable {

    @Serial
    private static final long serialVersionUID = 7013899699685624658L;
    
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
     * 所属订单 ID（逻辑关联）
     */
    @TableField("order_id")
    private Long orderId;

    /**
     * 行来源：SKU=系统商品，MANUAL=手动录入；不创建虚拟商品或快照
     */
    @TableField("item_source")
    private String itemSource;

    /**
     * 系统商品行的商品快照 ID（逻辑关联），手动录入行为空
     */
    @TableField("snapshot_id")
    private Long snapshotId;

    /**
     * 报价转入时对应的原报价明细 ID（逻辑关联），直接建单及手动录入行为空
     */
    @TableField("quotation_item_id")
    private Long quotationItemId;

    /**
     * 手动录入的商品名称，系统商品行由快照展示，此列为空
     */
    @TableField("product_name")
    private String productName;

    /**
     * 手动录入的规格说明，可为空
     */
    @TableField("specification")
    private String specification;

    /**
     * 手动录入的计量单位名称，可为空
     */
    @TableField("unit_name")
    private String unitName;

    /**
     * 成交数量，大于 0，最多六位小数，系统行按快照数量精度校验
     */
    @TableField("quantity")
    private BigDecimal quantity;

    /**
     * 成交单价，使用订单币种，允许 0，最多六位小数
     */
    @TableField("unit_price")
    private BigDecimal unitPrice;

    /**
     * 单价乘以数量后四舍五入至两位的行原价
     */
    @TableField("original_amount")
    private BigDecimal originalAmount;

    /**
     * 报价转入保留的行应付比例，90 表示 9 折，与行优惠后金额互斥
     */
    @TableField("discount_rate")
    private BigDecimal discountRate;

    /**
     * 报价转入保留的整行优惠后金额，与行折扣互斥
     */
    @TableField("discounted_amount")
    private BigDecimal discountedAmount;

    /**
     * 应用行优惠后的整行成交额，直接建单与原价相同
     */
    @TableField("line_amount")
    private BigDecimal lineAmount;

    /**
     * 商品行备注，纯文本
     */
    @TableField("remark")
    private String remark;

    /**
     * 商品行展示顺序，同值时按主键排序
     */
    @TableField("sort_order")
    private Integer sortOrder;
}
