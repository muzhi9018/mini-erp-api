package com.muzhi.minierp.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * <p>
 * 销售工资月度自动生成任务配置：时点由项目按 Asia/Taipei 配置，
 * 在归属完结月入账完成后、发放月 15 日前触发；默认每日 02:00 触发只补缺失。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "sales.payroll.generation")
public class SalesPayrollProperties {

    /**
     * 是否启用销售工资月度自动生成
     */
    private boolean enabled = true;

    /**
     * Spring cron 表达式，使用 Asia/Taipei 时区
     */
    private String cron = "0 0 2 * * *";
}
