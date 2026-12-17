package com.muzhi.minierp.component.task;

import com.muzhi.minierp.service.finance.ISalesOrderCompletionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * <p>
 * 到期订单独立入账定时任务，仅负责触发扫描，待入账处理与单笔事务由订单完结业务服务承担。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "order.posting", name = "enabled", havingValue = "true", matchIfMissing = true)
public class OrderPostingJobs {

    private final ISalesOrderCompletionService salesOrderCompletionService;

    @Scheduled(fixedDelayString = "${order.posting.scan-interval-ms:60000}")
    public void postDueOrders() {
        try {
            salesOrderCompletionService.postDue();
        } catch (RuntimeException e) {
            log.error("订单到期自动入账扫描执行异常", e);
        }
    }
}
