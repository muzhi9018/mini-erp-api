package com.muzhi.minierp.vo.sales;

import com.muzhi.minierp.entity.sales.SalesOrderProblemChange;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * <p>
 * 问题单操作历史展示对象。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-18
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = SalesOrderProblemChange.class)
public class SalesOrderProblemChangeVO extends SalesOrderProblemChange {

    @Serial
    private static final long serialVersionUID = 8192736451029384724L;

    /**
     * 操作人显示名称。
     */
    private String operatorName;
}
