package com.muzhi.minierp.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * <p>
 * 订单自动入账定时任务开关，不依赖密码库配置是否启用。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Configuration
@EnableScheduling
public class OrderPostingConfig {
}
