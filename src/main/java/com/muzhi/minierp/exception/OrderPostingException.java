package com.muzhi.minierp.exception;

import lombok.Getter;

import java.io.Serial;

/**
 * <p>
 * 订单入账尝试异常，区分普通状态校验与真实入账执行失败，供外层在回滚后独立记录。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
public class OrderPostingException extends BusinessException {

    @Serial
    private static final long serialVersionUID = 7123890412390841777L;

    /**
     * 是否为真实入账执行失败，手动及自动均需追加失败记录
     */
    private final boolean executionFailure;

    /**
     * 自动任务是否记录该失败；版本竞争、旧记录等不记为失败
     */
    private final boolean autoLoggable;

    private final Long completionId;

    private final Integer completionVersion;

    public OrderPostingException(String i18nCode, String message,
            boolean executionFailure, boolean autoLoggable,
            Long completionId, Integer completionVersion) {
        super(i18nCode, message);
        this.executionFailure = executionFailure;
        this.autoLoggable = autoLoggable;
        this.completionId = completionId;
        this.completionVersion = completionVersion;
    }

    public OrderPostingException(String i18nCode, String message, Throwable cause,
            boolean executionFailure, boolean autoLoggable,
            Long completionId, Integer completionVersion) {
        super(i18nCode, message, cause);
        this.executionFailure = executionFailure;
        this.autoLoggable = autoLoggable;
        this.completionId = completionId;
        this.completionVersion = completionVersion;
    }
}
