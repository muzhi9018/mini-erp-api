package com.muzhi.minierp.model.finance;

/**
 * <p>
 * 资金记账的登记人与当前角色，自动任务没有用户 ID，角色为 SYSTEM。
 * </p>
 *
 * @param userId 系统用户 ID，自动任务为空
 * @param roleCode 当前角色编码或 SYSTEM
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
public record FundActor(Long userId, String roleCode) {
}
