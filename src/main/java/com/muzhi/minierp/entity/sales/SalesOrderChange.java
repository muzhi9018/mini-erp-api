package com.muzhi.minierp.entity.sales;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.muzhi.minierp.handler.type.JsonbTypeHandler;
import com.muzhi.minierp.model.sales.SalesOrderChangeSnapshot;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.time.OffsetDateTime;

/**
 * <p>
 * 销售订单、商品行及客户收款变更记录，仅追加。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Getter
@Setter
@ToString
@TableName(value = "sales_order_change", autoResultMap = true)
public class SalesOrderChange implements Serializable {


    @Serial
    private static final long serialVersionUID = 6163700938240477192L;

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
     * 所属订单 ID（逻辑关联 sales_order）
     */
    @TableField("order_id")
    private Long orderId;

    /**
     * 变更对象，参见 {@link com.muzhi.minierp.enums.OrderEnum.ChangeTarget}
     */
    @TableField("target_type")
    private String targetType;

    /**
     * 对应订单、商品行或收款记录的主键
     */
    @TableField("target_id")
    private Long targetId;

    /**
     * 变更后版本，订单和商品行使用订单版本，收款使用收款版本
     */
    @TableField("target_version")
    private Integer targetVersion;

    /**
     * 操作，参见 {@link com.muzhi.minierp.enums.OrderEnum.ChangeAction}
     */
    @TableField("action")
    private String action;

    /**
     * 操作时的当前角色编码
     */
    @TableField("operator_role_code")
    private String operatorRoleCode;

    /**
     * 操作前业务快照，新增收款时为空
     */
    @TableField(value = "before_data", typeHandler = JsonbTypeHandler.class)
    private SalesOrderChangeSnapshot beforeData;

    /**
     * 操作后业务快照，按对象和操作类型分别授权读取
     */
    @TableField(value = "after_data", typeHandler = JsonbTypeHandler.class)
    private SalesOrderChangeSnapshot afterData;
}
