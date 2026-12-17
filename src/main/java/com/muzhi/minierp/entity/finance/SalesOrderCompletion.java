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
 * 订单财务完结记录，保存结算、参考汇率来源及确认时的成本与利润结果，每单唯一且不可覆盖
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
@Getter
@Setter
@ToString
@TableName("sales_order_completion")
public class SalesOrderCompletion implements Serializable {

    @Serial
    private static final long serialVersionUID = -5654541003536964628L;
    
    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 创建时间，也是财务完结时间
     */
    @TableField(value = "gmt_create", fill = FieldFill.INSERT)
    private OffsetDateTime gmtCreate;

    /**
     * 更新时间
     */
    @TableField(value = "gmt_modified", fill = FieldFill.INSERT_UPDATE)
    private OffsetDateTime gmtModified;

    /**
     * 完结人系统用户 ID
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
     * 所属订单 ID（逻辑关联），全表唯一，表示一张订单只能完结一次
     */
    @TableField("order_id")
    private Long orderId;

    /**
     * 完结时的订单总售价快照，不含本次另加的税金
     */
    @TableField("order_amount")
    private BigDecimal orderAmount;

    /**
     * 财务填写的不含税 CNY 结算金额，允许 0，不由此反算或覆盖收款
     */
    @TableField("settlement_amount")
    private BigDecimal settlementAmount;

    /**
     * 结算参考汇率，方向为 1 单位订单售价币种折合多少 CNY，最多六位小数
     */
    @TableField("reference_rate")
    private BigDecimal referenceRate;

    /**
     * 参考汇率来源：MANUAL=财务填写，DERIVED=按结算金额除以总售价推导，NOT_APPLICABLE=总售价为 0 或无法推导
     */
    @TableField("reference_rate_source")
    private String referenceRateSource;

    /**
     * 完结确认时的采购成本合计，来自各关联采购自动归集的成本
     */
    @TableField("purchase_cost_amount")
    private BigDecimal purchaseCostAmount;

    /**
     * 完结确认时的非采购来源成本合计
     */
    @TableField("other_cost_amount")
    private BigDecimal otherCostAmount;

    /**
     * 完结确认时的全部订单成本，等于采购成本与其他成本之和
     */
    @TableField("total_cost_amount")
    private BigDecimal totalCostAmount;

    /**
     * 订单利润，等于不含税 CNY 结算金额减去全部订单成本，允许为负
     */
    @TableField("profit_amount")
    private BigDecimal profitAmount;

    /**
     * 创建时的当前角色编码，历史记录可能为空
     */
    @TableField("create_role_code")
    private String createRoleCode;

    /**
     * 完结时复核的收款和成本版本摘要，历史未知时为空
     */
    @TableField("preview_version")
    private String previewVersion;
}
