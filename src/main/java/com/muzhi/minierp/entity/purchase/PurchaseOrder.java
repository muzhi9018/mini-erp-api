package com.muzhi.minierp.entity.purchase;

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
import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * <p>
 * 采购单，创建者即实际采购人，审批资料按版保存
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString
@TableName("purchase_order")
public class PurchaseOrder implements Serializable {

    @Serial
    private static final long serialVersionUID = 8238826175071786890L;
    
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
     * 首次提交生成的采购单号，草稿为空，取消后不复用
     */
    @TableField("purchase_number")
    private String purchaseNumber;

    /**
     * 首次提交的台北业务日期
     */
    @TableField("number_date")
    private LocalDate numberDate;

    /**
     * 当日提交流水，从 1 开始，至少四位
     */
    @TableField("daily_sequence")
    private Integer dailySequence;

    /**
     * 第三方采购单号，可补充、修改或清空
     */
    @TableField("external_number")
    private String externalNumber;

    /**
     * 当前关联销售订单 ID，独立采购或解除关联后为空
     */
    @TableField("order_id")
    private Long orderId;

    /**
     * 创建时的采购人姓名快照
     */
    @TableField("purchaser_name")
    private String purchaserName;

    /**
     * 取消时间，非空即终止，操作身份及原状态见采购历史
     */
    @TableField("cancelled_at")
    private OffsetDateTime cancelledAt;

    /**
     * 取消原因
     */
    @TableField("cancel_reason")
    private String cancelReason;

    /**
     * 乐观锁版本
     */
    @Version
    @TableField("version")
    private Integer version;
}
