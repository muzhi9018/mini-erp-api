package com.muzhi.minierp.service.finance;

import com.muzhi.minierp.enums.CurrencyEnum;
import com.muzhi.minierp.exception.BusinessException;
import com.muzhi.minierp.model.finance.OrderProfitResult;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * <p>
 * D4 已确认口径的统一利润及提成计算：S、A1、A2 中间保留六位，
 * 人员最终应得保留两位，公司最终利润按提成前利润减去两类最终应得求差。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public final class OrderProfitCalculator {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private static final int INTERMEDIATE_SCALE = 6;

    private static final int AMOUNT_SCALE = 2;

    private OrderProfitCalculator() {
    }

    /**
     * 按数据库实际存储口径传入金额（CNY 两位）及百分比数值（10 表示 10%），
     * 仅在计算公式前换算一次为 0.10，禁止重复除以 100。
     */
    public static OrderProfitResult calculate(BigDecimal settlementAmount,
            BigDecimal purchaseCostAmount, BigDecimal otherCostAmount,
            BigDecimal salespersonRatePercent,
            BigDecimal agentCommissionShareRatePercent,
            BigDecimal agentProfitShareRatePercent,
            boolean hasAgent) {
        OrderProfitCalculator.validateAmount(settlementAmount, "finance.profit.settlement-invalid",
                "结算金额不能为负，最多两位小数");
        OrderProfitCalculator.validateAmount(purchaseCostAmount, "finance.profit.cost-invalid",
                "采购成本不能为负，最多两位小数");
        OrderProfitCalculator.validateAmount(otherCostAmount, "finance.profit.cost-invalid",
                "其他成本不能为负，最多两位小数");
        OrderProfitCalculator.validateRate(salespersonRatePercent);
        if (hasAgent) {
            OrderProfitCalculator.validateRate(agentCommissionShareRatePercent);
            OrderProfitCalculator.validateRate(agentProfitShareRatePercent);
        } else {
            agentCommissionShareRatePercent = BigDecimal.ZERO;
            agentProfitShareRatePercent = BigDecimal.ZERO;
        }

        BigDecimal profit = settlementAmount.subtract(purchaseCostAmount).subtract(otherCostAmount)
                .setScale(AMOUNT_SCALE, RoundingMode.HALF_UP);
        BigDecimal base = profit.signum() > 0 ? profit : BigDecimal.ZERO.setScale(AMOUNT_SCALE);
        BigDecimal gross = BigDecimal.ZERO.setScale(INTERMEDIATE_SCALE);
        BigDecimal share = BigDecimal.ZERO.setScale(INTERMEDIATE_SCALE);
        BigDecimal profitShare = BigDecimal.ZERO.setScale(INTERMEDIATE_SCALE);
        if (profit.signum() > 0) {
            BigDecimal salespersonRate = OrderProfitCalculator.fraction(salespersonRatePercent);
            BigDecimal agentShareRate = OrderProfitCalculator.fraction(agentCommissionShareRatePercent);
            BigDecimal agentProfitRate = OrderProfitCalculator.fraction(agentProfitShareRatePercent);
            gross = base.multiply(salespersonRate).setScale(INTERMEDIATE_SCALE, RoundingMode.HALF_UP);
            share = gross.multiply(agentShareRate).setScale(INTERMEDIATE_SCALE, RoundingMode.HALF_UP);
            profitShare = base.multiply(agentProfitRate).setScale(INTERMEDIATE_SCALE, RoundingMode.HALF_UP);
        }
        BigDecimal salespersonAmount = gross.subtract(share).setScale(AMOUNT_SCALE, RoundingMode.HALF_UP);
        BigDecimal agentAmount = share.add(profitShare).setScale(AMOUNT_SCALE, RoundingMode.HALF_UP);
        BigDecimal finalProfit = profit.subtract(salespersonAmount).subtract(agentAmount)
                .setScale(AMOUNT_SCALE, RoundingMode.HALF_UP);

        OrderProfitResult result = new OrderProfitResult();
        result.setProfitAmount(profit);
        result.setCommissionBase(base);
        result.setGrossCommission(gross);
        result.setAgentCommissionShare(share);
        result.setAgentProfitShare(profitShare);
        result.setSalespersonAmount(salespersonAmount);
        result.setAgentAmount(agentAmount);
        result.setFinalProfitAmount(finalProfit);
        return result;
    }

    private static BigDecimal fraction(BigDecimal percent) {
        return percent.divide(HUNDRED, 6, RoundingMode.UNNECESSARY);
    }

    private static void validateAmount(BigDecimal amount, String code, String message) {
        boolean invalid = amount == null || amount.signum() < 0
                || amount.compareTo(CurrencyEnum.AMOUNT_UPPER_EXCLUSIVE) >= 0
                || amount.stripTrailingZeros().scale() > AMOUNT_SCALE;
        if (invalid) {
            throw new BusinessException(code, message);
        }
    }

    private static void validateRate(BigDecimal rate) {
        boolean invalid = rate == null || rate.signum() < 0
                || rate.compareTo(HUNDRED) > 0
                || rate.stripTrailingZeros().scale() > AMOUNT_SCALE;
        if (invalid) {
            throw new BusinessException("finance.profit.rate-invalid",
                    "提成比例快照异常，无法计算正式提成");
        }
    }
}
