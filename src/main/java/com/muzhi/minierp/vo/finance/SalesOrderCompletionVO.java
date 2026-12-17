package com.muzhi.minierp.vo.finance;

import com.muzhi.minierp.entity.finance.SalesOrderCompletion;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * 订单财务完结预览、提交和详情共用模型。
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = SalesOrderCompletion.class)
public class SalesOrderCompletionVO extends SalesOrderCompletion {

    @Serial
    private static final long serialVersionUID = 2314231819556086744L;

    /**
     * 手填或推导参考汇率折算后的 CNY 金额与结算金额的差异，读取时计算
     */
    private BigDecimal referenceDifferenceAmount;

    /**
     * 完结人显示名称，读取时补充
     */
    private String creatorName;
}
