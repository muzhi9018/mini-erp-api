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
import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * <p>
 * 销售员独立业务档案，保存当前所属代理及逐人分配配置，首版仅启停不删除
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-02
 */
@AutoMapper(target = TeamProfileSnapshot.class)
@Getter
@Setter
@ToString
@TableName("salesperson")
public class Salesperson implements Serializable {

    @Serial
    private static final long serialVersionUID = 3798219995094192169L;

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
     * 销售员姓名，去除首尾空白后填写，允许重名
     */
    @TableField("name")
    private String name;

    /**
     * 联系电话，允许区号及常见分隔符，不要求唯一
     */
    @TableField("phone")
    private String phone;

    /**
     * 档案状态，参见 {@link com.muzhi.minierp.enums.TeamEnum.Status}，与代理及系统账号状态独立
     */
    @TableField("status")
    private String status;

    /**
     * 销售员自身按利润计提的百分数，10 表示 10%，范围 0～100，保留两位小数
     */
    @TableField("commission_rate")
    private BigDecimal commissionRate;

    /**
     * 当前所属代理档案 ID（逻辑关联），最多一位，与两项代理分配比例同时填写或同时为空
     */
    @TableField("agent_id")
    private Long agentId;

    /**
     * 当前代理从本销售员提成中取得的百分数，10 表示 10%，范围 0～100，保留两位小数
     */
    @TableField("agent_commission_share_rate")
    private BigDecimal agentCommissionShareRate;

    /**
     * 当前代理从公司利润中取得的百分数，10 表示 10%，范围 0～100，保留两位小数，不与另一分配比例合计校验
     */
    @TableField("agent_profit_share_rate")
    private BigDecimal agentProfitShareRate;

    /**
     * 可选关联的系统用户 ID（逻辑关联），同类档案全表唯一，可与一份代理档案绑定同一账号
     */
    @TableField("user_id")
    private Long userId;

    /**
     * 档案备注，纯文本，最多 1000 字符
     */
    @TableField("remark")
    private String remark;

    /**
     * 档案统一版本，新增为 0，资料、状态、三个比例、代理关系或账号绑定变更时由应用校验并递增
     */
    @Version
    @TableField("version")
    private Integer version;

    /**
     * 基本工资（CNY），空表示未配置，显式 0 有效，不进入订单快照
     */
    @ToString.Exclude
    @TableField("base_salary")
    private BigDecimal baseSalary;
}
