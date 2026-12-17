package com.muzhi.minierp.entity.finance;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.muzhi.minierp.model.finance.CompletionCostSnapshot;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * <p>
 * 订单已确认成本，人工成本与采购完成后自动归集的采购成本分开记录，均使用 CNY
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
@Getter
@Setter
@ToString
@TableName("sales_order_cost")
@AutoMapper(target = CompletionCostSnapshot.class, reverseConvertGenerate = false)
public class SalesOrderCost implements Serializable {

    @Serial
    private static final long serialVersionUID = -8733142214983831736L;
    
    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 创建时间，也是成本录入时间
     */
    @TableField(value = "gmt_create", fill = FieldFill.INSERT)
    private OffsetDateTime gmtCreate;

    /**
     * 更新时间
     */
    @TableField(value = "gmt_modified", fill = FieldFill.INSERT_UPDATE)
    private OffsetDateTime gmtModified;

    /**
     * 录入人系统用户 ID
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
     * 成本项 ID（逻辑关联），采购成本使用系统采购成本项
     */
    @TableField("cost_item_id")
    private Long costItemId;

    /**
     * 录入时的成本项名称快照，后续改名不覆盖
     */
    @TableField("cost_item_name")
    private String costItemName;

    /**
     * 成本来源：MANUAL=人工录入，PURCHASE=采购完成自动归集；同一采购不重复计入
     */
    @TableField("source")
    private String source;

    /**
     * 采购成本来源采购单 ID（逻辑关联），人工录入为空；采购表随采购模块建立
     */
    @TableField("purchase_order_id")
    private Long purchaseOrderId;

    /**
     * 成本金额，固定 CNY，大于 0，最多两位小数
     */
    @TableField("amount")
    private BigDecimal amount;

    /**
     * 成本发生时间
     */
    @TableField("occurred_at")
    private OffsetDateTime occurredAt;

    /**
     * 成本备注，纯文本
     */
    @TableField("remark")
    private String remark;

    /**
     * 创建时的当前角色编码，历史记录可能为空
     */
    @TableField("create_role_code")
    private String createRoleCode;
}
