package com.muzhi.minierp.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * <p>
 * 订单到期自动入账任务配置，默认仅启用定时扫描并限制单次批量。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "order.posting")
public class OrderPostingProperties {

    /**
     * 是否启用到期自动入账定时任务
     */
    private boolean enabled = true;

    /**
     * 定时扫描间隔毫秒
     */
    private long scanIntervalMs = 60000L;

    /**
     * 每批读取的到期完结记录数量
     */
    private int batchSize = 100;

    /**
     * 单次任务最多处理的批次数，避免一次占用过长时间
     */
    private int maxBatches = 100;

    /**
     * 同一版本失败后的自动重试冷却秒数，手动重试不受限
     */
    private long retryCooldownSeconds = 3600L;
}
