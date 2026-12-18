package com.muzhi.minierp.entity.sales;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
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
 * 销售订单问题单，一张原订单可关联多张问题单，处理进度与财务确认、实付分别读取
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
@ToString
@TableName("sales_order_problem")
public class SalesOrderProblem implements Serializable {

    @Serial
    private static final long serialVersionUID = 3816241377486224072L;
    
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
     * 问题单号
     */
    @TableField("problem_number")
    private String problemNumber;

    /**
     * 原销售订单 ID，关联 sales_order，首次财务确认后锁定
     */
    @TableField("order_id")
    private Long orderId;

    /**
     * 问题标题
     */
    @TableField("title")
    private String title;

    /**
     * 问题类型编码
     */
    @TableField("problem_type")
    private String problemType;

    /**
     * 发现日期
     */
    @TableField("discovered_date")
    private LocalDate discoveredDate;

    /**
     * 问题描述
     */
    @TableField("description")
    private String description;

    /**
     * 产生原因，尚未查明时可填写待核实
     */
    @TableField("cause")
    private String cause;

    /**
     * 处理说明
     */
    @TableField("resolution")
    private String resolution;

    /**
     * 原订单币种损失，空表示未记录，仅作溯源，不换算或计入人民币损失
     */
    @TableField("original_loss_amount")
    private BigDecimal originalLossAmount;

    /**
     * 处理状态，DRAFT=草稿，PROCESSING=处理中，CLOSED=已关闭，VOIDED=已作废
     */
    @TableField("status")
    private String status;

    /**
     * 作废原因
     */
    @TableField("void_reason")
    private String voidReason;

    /**
     * 乐观锁版本
     */
    @Version
    @TableField("version")
    private Integer version;
}
