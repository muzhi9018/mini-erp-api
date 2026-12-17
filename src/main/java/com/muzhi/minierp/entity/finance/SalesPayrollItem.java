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
import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * <p>
 * 销售员工资逐单来源，按已入账的完结记录归集，正向差额另行留痕
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
@ToString
@TableName("sales_payroll_item")
public class SalesPayrollItem implements Serializable {

    @Serial
    private static final long serialVersionUID = -4937993514264820303L;
    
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
     * 所属工资发放单 ID，关联 sales_payroll
     */
    @TableField("payroll_id")
    private Long payrollId;

    /**
     * 已入账的销售订单完结记录 ID，关联 sales_order_completion
     */
    @TableField("completion_id")
    private Long completionId;

    /**
     * 已归集来源的正向差额关联原明细 ID，首次归集时为空（含漏计补发）
     */
    @TableField("original_item_id")
    private Long originalItemId;

    /**
     * 本次归集的销售净提成，正向差额只记增量
     */
    @TableField("amount")
    private BigDecimal amount;
}
