package com.muzhi.minierp.entity.finance;

import com.alibaba.fastjson2.annotation.JSONField;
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
import java.util.UUID;

/**
 * <p>
 * 已生效客户原币收款的服务商侧真实退款核对记录，保留原收款历史且不产生公司 CNY 资金流水。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-18
 */
@Getter
@Setter
@ToString
@TableName("sales_order_payment_refund")
public class SalesOrderPaymentRefund implements Serializable {

    @Serial
    private static final long serialVersionUID = 5503325172430868591L;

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
     * 登记人系统用户 ID。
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
     * 所属销售订单 ID。
     */
    @TableField("order_id")
    private Long orderId;

    /**
     * 关联的原已生效客户收款 ID。
     */
    @TableField("payment_id")
    private Long paymentId;

    /**
     * 原订单销售币种快照（CNY/TWD），不自动换算。
     */
    @TableField("currency")
    private String currency;

    /**
     * 服务商侧原币真实退款金额，大于 0，最多两位小数。
     */
    @TableField("amount")
    private BigDecimal amount;

    /**
     * 服务商侧实际退款时间。
     */
    @TableField("refunded_at")
    private OffsetDateTime refundedAt;

    /**
     * 原服务商收款账户 ID 快照。
     */
    @TableField("payment_account_id")
    private Long paymentAccountId;

    /**
     * 原服务商收款账户标题快照。
     */
    @TableField("account_title")
    private String accountTitle;

    /**
     * 原服务商收款账号快照，保留前导零。
     */
    @TableField("account_no")
    private String accountNo;

    /**
     * 原服务商收款户名快照。
     */
    @TableField("account_name")
    private String accountName;

    /**
     * 原服务商银行代码快照，可为空。
     */
    @TableField("bank_code")
    private String bankCode;

    /**
     * 原服务商银行名称快照。
     */
    @TableField("bank_name")
    private String bankName;

    /**
     * 原服务商分行名称快照，可为空。
     */
    @TableField("branch_name")
    private String branchName;

    /**
     * 服务商侧真实退款原因及核对依据。
     */
    @TableField("reason")
    private String reason;

    /**
     * 核对备注。
     */
    @TableField("remark")
    private String remark;

    /**
     * 登记时的当前角色编码。
     */
    @TableField("operator_role_code")
    private String operatorRoleCode;

    /**
     * 人工提交的客户端幂等键。
     */
    @TableField("request_id")
    private UUID requestId;

    /**
     * 规范化请求内容的 SHA-256 摘要。
     */
    @JSONField(serialize = false, deserialize = false)
    @ToString.Exclude
    @TableField("request_hash")
    private String requestHash;
}
