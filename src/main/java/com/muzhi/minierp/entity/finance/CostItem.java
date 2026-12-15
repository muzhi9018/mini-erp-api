package com.muzhi.minierp.entity.finance;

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
import java.time.OffsetDateTime;

/**
 * <p>
 * 订单可选用的人工成本项目配置，另保留唯一的系统采购成本项
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
@Getter
@Setter
@ToString
@TableName("cost_item")
public class CostItem implements Serializable {

    @Serial
    private static final long serialVersionUID = 1637091919420152738L;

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
     * 成本项名称，启用范围内不重名，去除首尾空白后保存
     */
    @TableField("name")
    private String name;

    /**
     * 成本项说明，纯文本
     */
    @TableField("description")
    private String description;

    /**
     * 成本项来源：MANUAL=人工配置，PURCHASE=系统采购成本，系统项全表唯一且不可按普通配置改写
     */
    @TableField("source")
    private String source;

    /**
     * 成本项状态：ENABLED=启用，DISABLED=停用；停用仅禁止新增选择
     */
    @TableField("status")
    private String status;

    /**
     * 配置版本，新增为 0，编辑及启停时由应用校验并递增
     */
    @Version
    @TableField("version")
    private Integer version;
}
