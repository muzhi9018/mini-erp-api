package com.muzhi.minierp.vo.finance;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.UUID;

/**
 * <p>
 * 人员发放正向补发请求，关联原正常发放单并逐单证明增量。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
@ToString
public class PersonnelPayoutSupplementVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 7128930471283904109L;

    /**
     * 原正常工资单或佣金发放单 ID。
     */
    private Long originalId;

    /**
     * 补发原因及可核验依据。
     */
    private String reason;

    /**
     * 补发明细，至少一项。
     */
    private List<PersonnelPayoutSupplementItemVO> items;

    /**
     * 人工提交幂等键。
     */
    private UUID requestId;
}
