package com.muzhi.minierp.entity.purchase;

import com.alibaba.fastjson2.annotation.JSONField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.muzhi.minierp.handler.type.JsonbTypeHandler;
import com.muzhi.minierp.handler.type.VaultUuidTypeHandler;
import com.muzhi.minierp.model.purchase.PurchaseChangeSnapshot;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * <p>
 * 供应商及采购各环节操作历史，只追加，单次提交仅主记录保存请求键
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString
@TableName(value = "purchase_change", autoResultMap = true)
public class PurchaseChange implements Serializable {

    @Serial
    private static final long serialVersionUID = -2845869046006679892L;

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
     * 所属采购单 ID，供应商档案操作为空
     */
    @TableField("purchase_order_id")
    private Long purchaseOrderId;

    /**
     * 操作关联的销售订单 ID，解除关联时记录原订单
     */
    @TableField("order_id")
    private Long orderId;

    /**
     * 操作对象：供应商、采购单、审批版本、应付、报销、付款、验收或票据
     */
    @TableField("target_type")
    private String targetType;

    /**
     * 操作对象 ID
     */
    @TableField("target_id")
    private Long targetId;

    /**
     * 操作后的对象版本
     */
    @TableField("target_version")
    private Integer targetVersion;

    /**
     * 操作编码，按对象区分审批、变更、执行等动作
     */
    @TableField("action")
    private String action;

    /**
     * 操作时的当前角色
     */
    @TableField("operator_role_code")
    private String operatorRoleCode;

    /**
     * 操作前快照，新增时为空
     */
    @TableField(value = "before_data", typeHandler = JsonbTypeHandler.class)
    private PurchaseChangeSnapshot beforeData;

    /**
     * 操作后快照，含本次结果及所涉单据和凭证
     */
    @TableField(value = "after_data", typeHandler = JsonbTypeHandler.class)
    private PurchaseChangeSnapshot afterData;

    /**
     * 主操作的人工提交幂等键
     */
    @TableField(value = "request_id", typeHandler = VaultUuidTypeHandler.class)
    private UUID requestId;

    /**
     * 请求内容的 SHA-256 摘要
     */
    @JSONField(serialize = false, deserialize = false)
    @ToString.Exclude
    @TableField("request_hash")
    private String requestHash;
}
