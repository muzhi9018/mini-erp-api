package com.muzhi.minierp.model.finance;

import com.muzhi.minierp.entity.finance.SalesOrderCompletion;

/**
 * <p>
 * 一次订单入账执行的结果，区分本次新入账与此前已入账的幂等重放。
 * </p>
 *
 * @param completion 完结记录
 * @param alreadyPosted 是否为此前已入账的重放
 * @author Mr.Muzhi
 * @since 2026-12-19
 */
public record OrderPostingExecution(SalesOrderCompletion completion, boolean alreadyPosted) {
}
