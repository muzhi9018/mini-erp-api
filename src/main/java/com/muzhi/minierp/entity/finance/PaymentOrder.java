package com.muzhi.minierp.entity.finance;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * <p>
 * 统一付款单，保存付款单号、来源、金额、收款对象与收款资料快照，付款进度从公司资金流水回查
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString
@TableName("payment_order")
public class PaymentOrder implements Serializable {

    @Serial
    private static final long serialVersionUID = 3829104758291047582L;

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
     * 付款单号，对应付款执行流水的来源单号
     */
    @TableField("payment_number")
    private String paymentNumber;

    /**
     * 业务来源类型，参见 {@link com.muzhi.minierp.enums.PaymentEnum.SourceType}
     */
    @TableField("source_type")
    private String sourceType;

    /**
     * 来源单据 ID
     */
    @TableField("source_id")
    private Long sourceId;

    /**
     * 共同核销的采购单 ID，采购直付及采购报销填写
     */
    @TableField("purchase_order_id")
    private Long purchaseOrderId;

    /**
     * 付款额度对应的采购批准版本 ID
     */
    @TableField("revision_id")
    private Long revisionId;

    /**
     * 仅采购直付填写：FULL=全款，DEPOSIT=订金，BALANCE=尾款
     */
    @TableField("payment_stage")
    private String paymentStage;

    /**
     * 锁定人民币付款金额，包含已执行部分
     */
    @TableField("amount")
    private BigDecimal amount;

    /**
     * 收款对象 ID
     */
    @TableField("payee_id")
    private Long payeeId;

    /**
     * 收款对象名称快照
     */
    @TableField("payee_name")
    private String payeeName;

    /**
     * 锁定收款户名快照
     */
    @TableField("account_name")
    private String accountName;

    /**
     * 锁定开户银行快照
     */
    @TableField("bank_name")
    private String bankName;

    /**
     * 收款账号，按文本保留前导零
     */
    @TableField("account_no")
    private String accountNo;

    /**
     * ACTIVE=有效，VOIDED=未执行作废；支付进度取资金执行记录
     */
    @TableField("status")
    private String status;

    /**
     * 乐观锁版本
     */
    @Version
    @TableField("version")
    private Integer version;
}
