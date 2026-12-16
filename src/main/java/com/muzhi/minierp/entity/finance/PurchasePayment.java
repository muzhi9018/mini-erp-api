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
 * 采购阶段付款单，报销与供应商直付共用一条应付，分笔执行复用公司资金流水
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString
@TableName("purchase_payment")
public class PurchasePayment implements Serializable {

    @Serial
    private static final long serialVersionUID = -5601474704278930760L;
    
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
     * 付款单号，对应公司资金流水的来源单号
     */
    @TableField("payment_number")
    private String paymentNumber;

    /**
     * 供应商应付 ID
     */
    @TableField("payable_id")
    private Long payableId;

    /**
     * 阶段额度对应的批准版本 ID
     */
    @TableField("revision_id")
    private Long revisionId;

    /**
     * 员工付款对应的报销单 ID，供应商付款为空
     */
    @TableField("reimbursement_id")
    private Long reimbursementId;

    /**
     * EMPLOYEE=员工报销，FULL=直付全款，DEPOSIT=订金，BALANCE=尾款
     */
    @TableField("stage")
    private String stage;

    /**
     * 本阶段锁定人民币金额，包含已执行部分
     */
    @TableField("amount")
    private BigDecimal amount;

    /**
     * 固定收款对象 ID，员工为系统用户，直付为供应商
     */
    @TableField("payee_id")
    private Long payeeId;

    /**
     * 收款人或供应商名称快照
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
    @TableField("version")
    private Integer version;
}
