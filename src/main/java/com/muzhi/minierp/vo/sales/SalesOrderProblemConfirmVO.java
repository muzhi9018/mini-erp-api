package com.muzhi.minierp.vo.sales;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * <p>
 * 问题单首次财务确认与已确认后提交财务变更共用参数对象。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-18
 */
@Getter
@Setter
@ToString
public class SalesOrderProblemConfirmVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 8192736451029384728L;

    /**
     * 问题单 ID。
     */
    private Long id;

    /**
     * 问题单乐观锁版本。
     */
    private Integer version;

    /**
     * 人工提交幂等键。
     */
    private UUID requestId;

    /**
     * 变更原因（已确认后提交变更时必填）。
     */
    private String changeReason;

    /**
     * 确认损失总额 CNY，非负且允许显式填 0，最多两位小数。
     */
    private BigDecimal lossAmount;

    /**
     * 本次新增计入经营结果的 CNY 损失；省略时按无已计损来源明细自动合计，提供时须与明细一致。
     */
    private BigDecimal newLossAmount;

    /**
     * 损失组成及核对说明。
     */
    private String lossRemark;

    /**
     * 损失组成明细（lossAmount > 0 时必填）。
     */
    private List<SalesOrderProblemLossItemVO> lossItems;

    /**
     * 确认赔付总额 CNY，0 表示无需赔付，不得超过 lossAmount。
     */
    private BigDecimal compensationAmount;

    /**
     * 赔付说明。
     */
    private String compensationRemark;

    /**
     * 例外拟扣销售提成 CNY，0 表示不扣，正数仅保留待处理决定。
     */
    private BigDecimal deductionAmount;

    /**
     * 例外拟扣原因（deductionAmount > 0 时必填）。
     */
    private String deductionReason;

    /**
     * 例外拟扣依据（deductionAmount > 0 时必填）。
     */
    private String deductionBasis;

    /**
     * 当前生效财务版本乐观锁版本（可选）。
     */
    private Integer confirmedRevisionVersion;

    /**
     * 当前待确认财务版本乐观锁版本（可选）。
     */
    private Integer draftRevisionVersion;
}
