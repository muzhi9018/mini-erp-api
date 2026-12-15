package com.muzhi.minierp.entity.team;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.muzhi.minierp.model.team.TeamProfileSnapshot;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.time.OffsetDateTime;

/**
 * <p>
 * 代理独立业务档案，不维护统一分配比例，首版仅启停不删除
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-02
 */
@AutoMapper(target = TeamProfileSnapshot.class)
@Getter
@Setter
@ToString
@TableName("agent")
public class Agent implements Serializable {

    @Serial
    private static final long serialVersionUID = 497774000914184362L;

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
     * 代理名称，去除首尾空白后填写，允许重名
     */
    @TableField("name")
    private String name;

    /**
     * 联系电话，允许区号及常见分隔符，不要求唯一
     */
    @TableField("phone")
    private String phone;

    /**
     * 档案状态，参见 {@link com.muzhi.minierp.enums.TeamEnum.Status}，与系统账号及销售员状态独立
     */
    @TableField("status")
    private String status;

    /**
     * 可选关联的系统用户 ID（逻辑关联），同类档案全表唯一，停用不释放，解除时显式置空
     */
    @TableField("user_id")
    private Long userId;

    /**
     * 档案备注，纯文本，最多 1000 字符
     */
    @TableField("remark")
    private String remark;

    /**
     * 档案版本，新增为 0，编辑、启停及账号绑定变更时由应用校验并递增
     */
    @Version
    @TableField("version")
    private Integer version;
}
