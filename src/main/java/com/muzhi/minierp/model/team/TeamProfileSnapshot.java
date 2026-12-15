package com.muzhi.minierp.model.team;

import com.alibaba.fastjson2.PropertyNamingStrategy;
import com.alibaba.fastjson2.annotation.JSONType;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * <p>
 * 销售员与代理档案的业务快照，销售员专属配置在代理快照中为空。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-02
 */
@Getter
@Setter
@ToString
@JSONType(naming = PropertyNamingStrategy.SnakeCase)
public class TeamProfileSnapshot implements Serializable {

    @Serial
    private static final long serialVersionUID = 8210099891351654111L;

    /**
     * 业务档案 ID。
     */
    private Long id;

    /**
     * 销售员姓名或代理名称。
     */
    private String name;

    /**
     * 联系电话。
     */
    private String phone;

    /**
     * 档案状态，与来源档案的状态编码保持一致。
     */
    private String status;

    /**
     * 关联的系统用户 ID，未绑定时为空。
     */
    private Long userId;

    /**
     * 档案备注。
     */
    private String remark;

    /**
     * 快照对应的档案版本。
     */
    private Integer version;

    /**
     * 销售员自身按利润计提的百分数，代理快照为空。
     */
    private BigDecimal commissionRate;

    /**
     * 销售员所属代理档案 ID，未关联或代理快照为空。
     */
    private Long agentId;

    /**
     * 代理从本销售员提成中取得的百分数，未关联或代理快照为空。
     */
    private BigDecimal agentCommissionShareRate;

    /**
     * 代理从公司利润中取得的百分数，未关联或代理快照为空。
     */
    private BigDecimal agentProfitShareRate;

    /**
     * 基本工资（人民币），未设置时为空。
     */
    private BigDecimal baseSalary;
}
