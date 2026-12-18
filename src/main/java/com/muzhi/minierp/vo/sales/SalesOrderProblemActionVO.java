package com.muzhi.minierp.vo.sales;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.UUID;

/**
 * <p>
 * 问题单开始处理、重新确认、关闭与作废操作共用参数对象。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-18
 */
@Getter
@Setter
@ToString
public class SalesOrderProblemActionVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 8192736451029384727L;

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
     * 操作原因（作废时必填）。
     */
    private String reason;

    /**
     * 重新确认时的待确认财务版本 ID（可选，提供时须匹配当前待确认版本）。
     */
    private Long draftRevisionId;

    /**
     * 重新确认时的待确认财务版本乐观锁版本。
     */
    private Integer draftRevisionVersion;

    /**
     * 重新确认时的当前生效财务版本乐观锁版本。
     */
    private Integer confirmedRevisionVersion;
}
