package com.muzhi.minierp.entity.finance;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.muzhi.minierp.model.sales.SalesOrderChangeSnapshot;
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
@AutoMapper(target = SalesOrderChangeSnapshot.class, reverseConvertGenerate = false)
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

    /**
     * 公司入账账户 ID，关联 company_account
     */
    @TableField("account_id")
    private Long accountId;

    /**
     * 选择公司账户时的资料版本，关联 company_account_change
     */
    @TableField("account_version")
    private Integer accountVersion;

    /**
     * 服务商实际 CNY 结算时间，对应收入流水发生时间
     */
    @TableField("settled_at")
    private OffsetDateTime settledAt;

    /**
     * 结算依据说明
     */
    @TableField("settlement_remark")
    private String settlementRemark;

    /**
     * 原完结时间满 10 个自然日的计划入账时间，修订不重置，旧完结记录为空
     */
    @TableField("auto_post_at")
    private OffsetDateTime autoPostAt;

    /**
     * 销售原始提成 S，CNY 六位小数
     */
    @TableField("gross_commission")
    private BigDecimal grossCommission;

    /**
     * 代理从销售提成转分的 A1，CNY 六位小数，无代理为 0
     */
    @TableField("agent_commission_share")
    private BigDecimal agentCommissionShare;

    /**
     * 代理从公司利润分配的 A2，CNY 六位小数，无代理为 0
     */
    @TableField("agent_profit_share")
    private BigDecimal agentProfitShare;

    /**
     * 销售净提成，S 减 A1 后四舍五入到分
     */
    @TableField("salesperson_amount")
    private BigDecimal salespersonAmount;

    /**
     * 代理佣金，A1 加 A2 后四舍五入到分
     */
    @TableField("agent_amount")
    private BigDecimal agentAmount;

    /**
     * 公司最终利润，P 减销售净提成和代理佣金，允许为负
     */
    @TableField("final_profit_amount")
    private BigDecimal finalProfitAmount;

    /**
     * 入账成功时关联唯一 ORDER_SETTLEMENT 收入流水，待入账及旧完结记录为空
     */
    @TableField("fund_transaction_id")
    private Long fundTransactionId;

    /**
     * 完结记录乐观锁版本，修订和成功入账时递增，入账后冻结
     */
    @Version
    @TableField("version")
    private Integer version;
}
