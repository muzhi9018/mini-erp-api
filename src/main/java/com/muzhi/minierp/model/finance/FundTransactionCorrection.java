package com.muzhi.minierp.model.finance;

import com.muzhi.minierp.entity.finance.FundTransaction;

/**
 * <p>
 * 一次记账更正产生的结果，仅冲正时重记记录为空。
 * </p>
 *
 * @param reversal 冲正记录
 * @param replacement 更正重记记录，可为空
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
public record FundTransactionCorrection(FundTransaction reversal, FundTransaction replacement) {
}
