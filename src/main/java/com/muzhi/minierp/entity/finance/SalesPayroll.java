package com.muzhi.minierp.entity.finance;

import com.alibaba.fastjson2.annotation.JSONField;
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
 * 销售员工资发放单，复核通过后按 PAYROLL 关联统一付款单，零应发无需付款
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
@ToString
@TableName("sales_payroll")
public class SalesPayroll implements Serializable {

    @Serial
    private static final long serialVersionUID = 5882488128838068245L;
    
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
     * 工资发放单号
     */
    @TableField("payroll_number")
    private String payrollNumber;

    /**
     * 计划发放月份，固定保存当月首日，正常发放归集上月完结订单
     */
    @JSONField(format = "yyyy-MM", deserialize = false)
    @TableField("payout_month")
    private LocalDate payoutMonth;

    /**
     * 销售员业务档案 ID，关联 salesperson
     */
    @TableField("salesperson_id")
    private Long salespersonId;

    /**
     * 销售员名称快照
     */
    @TableField("salesperson_name")
    private String salespersonName;

    /**
     * 正向补发所依据的原工资单 ID，正常月结为空
     */
    @TableField("original_payroll_id")
    private Long originalPayrollId;

    /**
     * 补发原因及依据
     */
    @TableField("supplement_reason")
    private String supplementReason;

    /**
     * 生成时读取基本工资的销售员档案版本
     */
    @TableField("salesperson_version")
    private Integer salespersonVersion;

    /**
     * 生成时的基本工资快照，显式 0 有效，补发为 0
     */
    @TableField("base_salary")
    private BigDecimal baseSalary;

    /**
     * 本单销售净提成合计，按逐单最终金额求和
     */
    @TableField("commission_amount")
    private BigDecimal commissionAmount;

    /**
     * 应发工资，基本工资加销售净提成，固定 CNY
     */
    @TableField("amount")
    private BigDecimal amount;

    /**
     * 核对及复核状态，DRAFT=待核对，PENDING=待复核，REJECTED=退回，APPROVED=已通过，实付进度回查付款及流水
     */
    @TableField("status")
    private String status;

    /**
     * 收款户名快照
     */
    @TableField("account_name")
    private String accountName;

    /**
     * 开户银行快照
     */
    @TableField("bank_name")
    private String bankName;

    /**
     * 收款账号快照，按文本保留前导零
     */
    @TableField("account_no")
    private String accountNo;

    /**
     * 本次提交复核时间
     */
    @TableField("submitted_at")
    private OffsetDateTime submittedAt;

    /**
     * 复核人系统用户 ID
     */
    @TableField("reviewed_by")
    private Long reviewedBy;

    /**
     * 复核时的当前角色编码
     */
    @TableField("review_role_code")
    private String reviewRoleCode;

    /**
     * 复核时间
     */
    @TableField("reviewed_at")
    private OffsetDateTime reviewedAt;

    /**
     * 退回原因
     */
    @TableField("reject_reason")
    private String rejectReason;

    /**
     * 乐观锁版本
     */
    @Version
    @TableField("version")
    private Integer version;
}
