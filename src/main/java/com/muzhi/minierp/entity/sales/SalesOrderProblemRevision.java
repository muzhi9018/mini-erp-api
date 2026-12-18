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
import java.time.OffsetDateTime;

/**
 * <p>
 * 问题单财务版本，待确认变更保留原生效版本，重新确认后仅新版本生效
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
@ToString
@TableName("sales_order_problem_revision")
public class SalesOrderProblemRevision implements Serializable {

    @Serial
    private static final long serialVersionUID = 5773875137444650384L;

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
     * 问题单 ID，关联 sales_order_problem
     */
    @TableField("problem_id")
    private Long problemId;

    /**
     * 本次变更所依据的已确认版本 ID，首次确认前为空
     */
    @TableField("previous_revision_id")
    private Long previousRevisionId;

    /**
     * 修改已确认损失、赔付额度或扣成决定的原因
     */
    @TableField("change_reason")
    private String changeReason;

    /**
     * DRAFT=待确认，CONFIRMED=当前生效，SUPERSEDED=已被替代，VOIDED=已作废
     */
    @TableField("status")
    private String status;

    /**
     * 确认损失总额 CNY，待确认时可为空，确认时须显式填写，允许为零
     */
    @TableField("loss_amount")
    private BigDecimal lossAmount;

    /**
     * 本版本新增计入经营结果的 CNY 损失，排除已计损来源
     */
    @TableField("new_loss_amount")
    private BigDecimal newLossAmount;

    /**
     * 损失组成及核对说明
     */
    @TableField("loss_remark")
    private String lossRemark;

    /**
     * 确认赔付总额 CNY，0 表示无需赔付，属于确认损失的一部分
     */
    @TableField("compensation_amount")
    private BigDecimal compensationAmount;

    /**
     * 赔付说明
     */
    @TableField("compensation_remark")
    private String compensationRemark;

    /**
     * 例外拟扣销售提成 CNY，0 表示不扣，正数仅表示待处理，不抵减新增损失
     */
    @TableField("deduction_amount")
    private BigDecimal deductionAmount;

    /**
     * 例外责任销售员 ID，须为原订单冻结销售员
     */
    @TableField("deduction_salesperson_id")
    private Long deductionSalespersonId;

    /**
     * 例外拟扣原因
     */
    @TableField("deduction_reason")
    private String deductionReason;

    /**
     * 例外拟扣依据
     */
    @TableField("deduction_basis")
    private String deductionBasis;

    /**
     * 财务确认人系统用户 ID
     */
    @TableField("confirmed_by")
    private Long confirmedBy;

    /**
     * 财务确认时的当前角色编码
     */
    @TableField("confirm_role_code")
    private String confirmRoleCode;

    /**
     * 财务确认时间，版本替代后保留
     */
    @TableField("confirmed_at")
    private OffsetDateTime confirmedAt;

    /**
     * 乐观锁版本
     */
    @Version
    @TableField("version")
    private Integer version;
}
