package com.muzhi.minierp.vo.sales;

import com.muzhi.minierp.vo.finance.SalesOrderPaymentVO;

import java.time.OffsetDateTime;

/**
 * <p>
 * 订单历史的授权视图，仅按变更类型返回对应的业务字段。
 * </p>
 *
 * @param targetType 变更对象，参见 {@link com.muzhi.minierp.enums.OrderEnum.ChangeTarget}
 * @param action 操作，参见 {@link com.muzhi.minierp.enums.OrderEnum.ChangeAction}
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
public record SalesOrderChangeVO(
        Long id,
        Long orderId,
        String targetType,
        Long targetId,
        Integer targetVersion,
        String action,
        Long createUser,
        String operatorRoleCode,
        OffsetDateTime gmtCreate,
        String beforeRemark,
        String afterRemark,
        String statusBeforeCancel,
        String cancelReason,
        SalesOrderPaymentVO beforePayment,
        SalesOrderPaymentVO afterPayment
) {
}
