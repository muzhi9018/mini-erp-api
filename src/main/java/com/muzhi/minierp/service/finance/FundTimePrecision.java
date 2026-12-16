package com.muzhi.minierp.service.finance;

import java.time.Instant;
import java.time.OffsetDateTime;

/**
 * <p>
 * 公司资金业务时间统一按 PostgreSQL timestamptz 的微秒精度四舍五入，
 * 用于入库、请求摘要和来源内容比较。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
public final class FundTimePrecision {

    private FundTimePrecision() {
    }

    /**
     * 将时间四舍五入到微秒，保留原时区偏移。
     */
    public static OffsetDateTime toDatabasePrecision(OffsetDateTime value) {
        if (value == null) {
            return null;
        }
        Instant instant = value.toInstant();
        long seconds = instant.getEpochSecond();
        long micros = (instant.getNano() + 500L) / 1000L;
        if (micros >= 1_000_000L) {
            seconds++;
            micros = 0L;
        }
        Instant normalized = Instant.ofEpochSecond(seconds, micros * 1000L);
        return OffsetDateTime.ofInstant(normalized, value.getOffset());
    }

    /**
     * 按持久化微秒精度比较两个时间是否表示同一时刻，忽略时区偏移差异。
     */
    public static boolean sameInstant(OffsetDateTime left, OffsetDateTime right) {
        if (left == null || right == null) {
            return false;
        }
        return FundTimePrecision.toDatabasePrecision(left).toInstant()
                .equals(FundTimePrecision.toDatabasePrecision(right).toInstant());
    }

    /**
     * 生成用于请求摘要的稳定时刻文本，等价时刻的不同时区偏移得到同一值。
     */
    public static String instantKey(OffsetDateTime value) {
        return value == null ? null : FundTimePrecision.toDatabasePrecision(value).toInstant().toString();
    }
}
