package com.muzhi.minierp.vo.finance;

import com.muzhi.minierp.entity.finance.SalesOrderPostingFailure;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * <p>
 * 入账失败记录授权查询视图，仅追加，不提供修改或删除。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = SalesOrderPostingFailure.class)
public class SalesOrderPostingFailureVO extends SalesOrderPostingFailure {

    @Serial
    private static final long serialVersionUID = 6182390461238904217L;

    /**
     * 操作人或系统任务显示名称
     */
    private String operatorName;
}
