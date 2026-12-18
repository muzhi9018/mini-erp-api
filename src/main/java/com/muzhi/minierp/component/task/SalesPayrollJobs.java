package com.muzhi.minierp.component.task;

import com.muzhi.minierp.service.finance.ISalesPayrollService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * <p>
 * 销售工资月度自动生成任务，仅调度当前发放月缺失工资的生成；单笔规则和事务由工资服务承担。
 * 系统任务身份为 SYSTEM，不伪造登录账号；错过触发或失败后由每日重试及手动补缺恢复。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "sales.payroll.generation", name = "enabled", havingValue = "true", matchIfMissing = true)
public class SalesPayrollJobs {

    private final ISalesPayrollService salesPayrollService;

    @Scheduled(cron = "${sales.payroll.generation.cron:0 0 2 * * *}", zone = "Asia/Taipei")
    public void generateMonthly() {
        try {
            salesPayrollService.generateMonthlyAuto();
        } catch (RuntimeException e) {
            log.error("销售工资月度自动生成任务执行异常", e);
        }
    }
}
