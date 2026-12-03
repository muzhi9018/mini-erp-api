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
 * 订单逐笔收款，保存录入来源、审核结果及当时的收款账户快照，只有已生效记录计入收齐判断
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
@Getter
@Setter
@ToString
@TableName("order_payment")
public class OrderPayment implements Serializable {

    @Serial
    private static final long serialVersionUID = 1294098192712962158L;
    
    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 创建时间，也是收款录入时间
     */
    @TableField(value = "gmt_create", fill = FieldFill.INSERT)
    private OffsetDateTime gmtCreate;

    /**
     * 更新时间，审核及补正时由应用维护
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
     * 收款分类：DEPOSIT=订金，BALANCE=尾款，FULL=全款，CASH_ON_DELIVERY=货到付款
     */
    @TableField("category")
    private String category;

    /**
     * 收款金额，使用订单币种，大于 0，最多两位小数
     */
    @TableField("amount")
    private BigDecimal amount;

    /**
     * 收款业务时间，与录入时间分别记录
     */
    @TableField("paid_at")
    private OffsetDateTime paidAt;

    /**
     * 录入时选择的收款账户 ID（逻辑关联），账户改名或停用不改写本快照
     */
    @TableField("payment_account_id")
    private Long paymentAccountId;

    /**
     * 收款账户标题快照
     */
    @TableField("account_title")
    private String accountTitle;

    /**
     * 收款账号快照，保留前导零
     */
    @TableField("account_no")
    private String accountNo;

    /**
     * 收款账户户名快照
     */
    @TableField("account_name")
    private String accountName;

    /**
     * 收款银行代码快照，可为空
     */
    @TableField("bank_code")
    private String bankCode;

    /**
     * 收款银行名称快照
     */
    @TableField("bank_name")
    private String bankName;

    /**
     * 收款分行名称快照，可为空
     */
    @TableField("branch_name")
    private String branchName;

    /**
     * 录入来源：SALESPERSON=销售录入，FINANCE=财务直接录入并生效
     */
    @TableField("source")
    private String source;

    /**
     * 收款状态：PENDING=待审核，EFFECTIVE=已生效，REJECTED=已驳回；待审核及驳回款项不计入收齐判断
     */
    @TableField("status")
    private String status;

    /**
     * 收款备注，纯文本
     */
    @TableField("remark")
    private String remark;

    /**
     * 审核人系统用户 ID，财务直接录入时为空，不伪造人工审核
     */
    @TableField("reviewed_by")
    private Long reviewedBy;

    /**
     * 审核通过或驳回时间，财务直接录入时为生效时间
     */
    @TableField("reviewed_at")
    private OffsetDateTime reviewedAt;

    /**
     * 驳回原因，仅驳回记录填写
     */
    @TableField("reject_reason")
    private String rejectReason;

    /**
     * 被补正的已驳回收款 ID（逻辑关联），补正重新提交为新记录并保留原记录
     */
    @TableField("previous_payment_id")
    private Long previousPaymentId;
}
