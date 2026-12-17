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
 * 问题单财务版本的损失组成，有已计损来源的明细只作引用，不再扣减经营结果
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
@ToString
@TableName("sales_order_problem_loss_item")
public class SalesOrderProblemLossItem implements Serializable {

    @Serial
    private static final long serialVersionUID = -2777364365403192027L;
    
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
     * 所属财务版本 ID，关联 sales_order_problem_revision
     */
    @TableField("revision_id")
    private Long revisionId;

    /**
     * 费用或损失项目及来源说明
     */
    @TableField("description")
    private String description;

    /**
     * 本项损失金额 CNY，计入确认总额，零损失无需明细
     */
    @TableField("amount")
    private BigDecimal amount;

    /**
     * 已计损来源类型，如原结算、订单成本、采购或其他问题损失明细，新增损失为空
     */
    @TableField("source_type")
    private String sourceType;

    /**
     * 已计损来源主键，与来源类型成对保存，新增损失为空
     */
    @TableField("source_id")
    private Long sourceId;

    /**
     * 展示顺序，同值按主键排序
     */
    @TableField("sort_order")
    private Integer sortOrder;
}
