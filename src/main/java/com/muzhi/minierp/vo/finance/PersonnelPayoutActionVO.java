package com.muzhi.minierp.vo.finance;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.UUID;

/**
 * <p>
 * 人员发放单更新、提交复核、复核退回及通过共用操作请求。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
@ToString
public class PersonnelPayoutActionVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 7128930471283904107L;

    /**
     * 发放单 ID。
     */
    private Long id;

    /**
     * 发放单乐观锁版本。
     */
    private Integer version;

    /**
     * 人工提交幂等键。
     */
    private UUID requestId;

    /**
     * 退回原因，仅驳回使用。
     */
    private String reason;
}
