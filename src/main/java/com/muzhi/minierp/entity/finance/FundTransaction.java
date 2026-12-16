package com.muzhi.minierp.entity.finance;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.alibaba.fastjson2.annotation.JSONField;
import com.muzhi.minierp.handler.type.VaultUuidTypeHandler;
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
 * 公司 CNY 资金来源及处理结果，仅 POSTED 为资金流水，已入账记录只追加更正
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Getter
@Setter
@ToString
@TableName("fund_transaction")
public class FundTransaction implements Serializable {

    @Serial
    private static final long serialVersionUID = 4678549455762308189L;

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
     * 资金类型：ORDER_SETTLEMENT=订单结算，PAYMENT=付款执行，PAYROLL=工资发放，COMMISSION=代理发放，REFUND=真实退款或退回，OPENING_ADJUSTMENT=期初调整，REVERSAL=冲正，REPLACEMENT=更正重记
     */
    @TableField("transaction_type")
    private String transactionType;

    /**
     * 类型内唯一的来源 ID，订单用完结 ID，支出用实际执行 ID，退款、调整及更正用各自业务事件 ID
     */
    @TableField("source_id")
    private Long sourceId;

    /**
     * 原业务单号快照，期初调整使用启账记录编号
     */
    @TableField("source_number")
    private String sourceNumber;

    /**
     * 来源单据明细 ID，可为空
     */
    @TableField("source_detail_id")
    private Long sourceDetailId;

    /**
     * 关联销售订单 ID，独立付款等无订单来源为空
     */
    @TableField("order_id")
    private Long orderId;

    /**
     * 往来对象名称快照
     */
    @TableField("counterparty")
    private String counterparty;

    /**
     * 真实退款、冲正及更正重记关联的原资金记录 ID
     */
    @TableField("original_transaction_id")
    private Long originalTransactionId;

    /**
     * UNKNOWN=银行结果待核对，FAILED=确认未发生，POSTED=已入账（存量库兼容保留历史状态 PENDING、INCLUDED）
     */
    @TableField("status")
    private String status;

    /**
     * 公司账户 ID
     */
    @TableField("account_id")
    private Long accountId;

    /**
     * 当时的账户资料版本，与账户 ID 共同定位 company_account_change
     */
    @TableField("account_version")
    private Integer accountVersion;

    /**
     * CNY 有符号金额，流入为正、流出为负，零结算保留
     */
    @TableField("amount")
    private BigDecimal amount;

    /**
     * 实际收支发生时间，冲正沿用原发生时间，期初调整使用启账截止时点
     */
    @TableField("occurred_at")
    private OffsetDateTime occurredAt;

    /**
     * 系统实际入账时间，补记时仍保留原发生时间
     */
    @TableField("posted_at")
    private OffsetDateTime postedAt;

    /**
     * 全局唯一的资金流水编号，仅入账成功时分配
     */
    @TableField("ledger_number")
    private String ledgerNumber;

    /**
     * 账户内入账顺序，锁定账户后递增，第一笔为 1
     */
    @TableField("account_sequence")
    private Long accountSequence;

    /**
     * 入账前账面余额，首笔取核定期初
     */
    @TableField("balance_before")
    private BigDecimal balanceBefore;

    /**
     * 入账后账面余额，账户最后一笔为当前余额
     */
    @TableField("balance_after")
    private BigDecimal balanceAfter;

    /**
     * 登记时的当前角色编码，自动任务为 SYSTEM
     */
    @TableField("create_role_code")
    private String createRoleCode;

    /**
     * 确认结果的系统用户 ID，自动任务可为空
     */
    @TableField("confirmed_by")
    private Long confirmedBy;

    /**
     * 确认时的当前角色编码，自动任务为 SYSTEM
     */
    @TableField("confirm_role_code")
    private String confirmRoleCode;

    /**
     * 确认已入账或未扣款的时间
     */
    @TableField("confirmed_at")
    private OffsetDateTime confirmedAt;

    /**
     * 待核对或失败原因、期初调整、退款或更正原因
     */
    @TableField("reason")
    private String reason;

    /**
     * 登记说明或银行回单信息
     */
    @TableField("remark")
    private String remark;

    /**
     * 人工提交幂等键，重试沿用原值
     */
    @TableField(value = "request_id", typeHandler = VaultUuidTypeHandler.class)
    private UUID requestId;

    /**
     * 规范化请求内容的 SHA-256 十六进制摘要
     */
    @JSONField(serialize = false, deserialize = false)
    @ToString.Exclude
    @TableField("request_hash")
    private String requestHash;

    /**
     * 处理待核对记录时的乐观锁版本
     */
    @Version
    @TableField("version")
    private Integer version;
}
