package com.muzhi.minierp.entity.team;

import com.alibaba.fastjson2.annotation.JSONType;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.muzhi.minierp.handler.type.JsonbTypeHandler;
import com.muzhi.minierp.model.team.TeamProfileSnapshot;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.time.OffsetDateTime;

/**
 * <p>
 * 销售员与代理档案变更记录，每次成功写入一条，仅新增和查询，不随来源档案或账号删除
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-02
 */
@Getter
@Setter
@ToString
@JSONType(ignores = {"gmtModified", "updateUser", "isDeleted"})
@TableName(value = "team_profile_change", autoResultMap = true)
public class TeamProfileChange implements Serializable {

    @Serial
    private static final long serialVersionUID = 2202411633711303034L;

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
     * 档案类型，参见 {@link com.muzhi.minierp.enums.TeamEnum.ProfileType}
     */
    @TableField("profile_type")
    private String profileType;

    /**
     * 对应类型的业务档案 ID（逻辑关联），不使用系统用户 ID 代替
     */
    @TableField("profile_id")
    private Long profileId;

    /**
     * 本次写入成功后的档案版本，同一档案每个版本仅一条记录，按版本倒序查询历史
     */
    @TableField("profile_version")
    private Integer profileVersion;

    /**
     * 操作类型，参见 {@link com.muzhi.minierp.enums.TeamEnum.Action}
     */
    @TableField("action")
    private String action;

    /**
     * 变更前业务字段快照，新增时为空；由服务端明确类型的快照模型生成，不含认证信息
     */
    @TableField(value = "before_data", typeHandler = JsonbTypeHandler.class)
    private TeamProfileSnapshot beforeData;

    /**
     * 变更后业务字段快照，包含完整关系及比例配置；查询时按字段权限裁剪，禁止原样返回存储 JSON
     */
    @TableField(value = "after_data", typeHandler = JsonbTypeHandler.class)
    private TeamProfileSnapshot afterData;

    /**
     * 操作时的当前角色编码，历史记录可能为空
     */
    @TableField("operator_role_code")
    private String operatorRoleCode;
}
