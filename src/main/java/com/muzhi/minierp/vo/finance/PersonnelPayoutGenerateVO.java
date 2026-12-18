package com.muzhi.minierp.vo.finance;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.UUID;

/**
 * <p>
 * 月度单人生成请求：一次请求只处理一个人，避免同一请求键写入多人的日志。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
@ToString
public class PersonnelPayoutGenerateVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 7128930471283904106L;

    /**
     * 发放月 YYYY-MM，Asia/Taipei 解释，保存为当月首日。
     */
    private String payoutMonth;

    /**
     * 销售员档案 ID 或代理档案 ID。
     */
    private Long payeeId;

    /**
     * 人工提交幂等键。
     */
    private UUID requestId;
}
