package com.muzhi.minierp.service.finance;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONWriter;
import com.muzhi.minierp.enums.FinanceEnum;
import com.muzhi.minierp.model.finance.CorrectionPosting;
import com.muzhi.minierp.model.finance.OpeningAdjustmentPosting;
import com.muzhi.minierp.model.finance.OrderSettlementPosting;
import com.muzhi.minierp.model.finance.PaymentPosting;
import com.muzhi.minierp.model.finance.RefundPosting;

import java.math.BigDecimal;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;

/**
 * <p>
 * 对公司资金人工提交的业务内容计算 SHA-256 摘要，保留空值和凭证顺序。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
public final class FundSubmissionHash {

    private FundSubmissionHash() {
    }

    /**
     * 订单结算人工提交摘要，自动任务不携带请求键。
     */
    public static String digest(OrderSettlementPosting posting) {
        List<?> values = Arrays.asList(
                "ORDER_SETTLEMENT", posting.getCompletionId(), posting.getAccountId(),
                FundSubmissionHash.instant(posting.getOccurredAt()), posting.getReason(),
                posting.getRemark(), posting.getAttachmentIds()
        );
        return FundSubmissionHash.hash(values);
    }

    /**
     * 付款执行、工资发放及代理佣金发放人工提交摘要，按业务类型区分。
     */
    public static String digest(PaymentPosting posting, FinanceEnum.TransactionType type) {
        if (type == FinanceEnum.TransactionType.PAYMENT) {
            List<?> values = Arrays.asList(
                    "PAYMENT", posting.getSourceId(), posting.getSourceNumber(), posting.getSourceDetailId(),
                    posting.getOrderId(), posting.getCounterparty(), posting.getAccountId(),
                    FundSubmissionHash.amount(posting.getAmount()), FundSubmissionHash.instant(posting.getOccurredAt()),
                    posting.getReason(), posting.getRemark(), posting.getAttachmentIds()
            );
            return FundSubmissionHash.hash(values);
        }
        boolean expenseType = type == FinanceEnum.TransactionType.PAYROLL
                || type == FinanceEnum.TransactionType.COMMISSION;
        if (!expenseType) {
            throw new IllegalArgumentException("unsupported expense posting type: " + type);
        }
        List<?> values = Arrays.asList(
                type.getCode(), posting.getSourceId(), posting.getSourceNumber(), posting.getSourceDetailId(),
                posting.getCounterparty(), posting.getAccountId(),
                FundSubmissionHash.amount(posting.getAmount()), FundSubmissionHash.instant(posting.getOccurredAt()),
                posting.getReason(), posting.getRemark(), posting.getAttachmentIds()
        );
        return FundSubmissionHash.hash(values);
    }

    /**
     * 期初留痕调整人工提交摘要。
     */
    public static String digest(OpeningAdjustmentPosting posting) {
        List<?> values = Arrays.asList(
                "OPENING_ADJUSTMENT", posting.getAccountId(),
                FundSubmissionHash.amount(posting.getAmount()), posting.getReason(),
                posting.getRemark(), posting.getAttachmentIds()
        );
        return FundSubmissionHash.hash(values);
    }

    /**
     * 真实退款人工提交摘要。
     */
    public static String digest(RefundPosting posting) {
        List<?> values = Arrays.asList(
                "REFUND", posting.getOriginalTransactionId(), posting.getAccountId(),
                FundSubmissionHash.amount(posting.getAmount()), FundSubmissionHash.instant(posting.getOccurredAt()),
                posting.getReason(), posting.getRemark(), posting.getAttachmentIds()
        );
        return FundSubmissionHash.hash(values);
    }

    /**
     * 记账冲正及更正重记人工提交摘要，按操作类型区分且不包含未使用的字段。
     */
    public static String digest(CorrectionPosting posting, FinanceEnum.TransactionType type) {
        if (type == FinanceEnum.TransactionType.REVERSAL) {
            List<?> values = Arrays.asList(
                    "REVERSAL", posting.getOriginalTransactionId(), posting.getReason(), posting.getRemark()
            );
            return FundSubmissionHash.hash(values);
        }
        if (type != FinanceEnum.TransactionType.REPLACEMENT) {
            throw new IllegalArgumentException("unsupported correction posting type: " + type);
        }
        List<?> values = Arrays.asList(
                "REPLACEMENT", posting.getOriginalTransactionId(), posting.getAccountId(),
                FundSubmissionHash.amount(posting.getAmount()), FundSubmissionHash.instant(posting.getOccurredAt()),
                posting.getReason(), posting.getRemark()
        );
        return FundSubmissionHash.hash(values);
    }

    private static BigDecimal amount(BigDecimal value) {
        return value == null ? null : value.stripTrailingZeros();
    }

    private static String instant(OffsetDateTime value) {
        return FundTimePrecision.instantKey(value);
    }

    private static String hash(List<?> values) {
        byte[] data = JSON.toJSONBytes(values, JSONWriter.Feature.WriteNulls);
        try {
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            byte[] hash = sha.digest(data);
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
