package com.muzhi.minierp.service.purchase;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONWriter;
import com.muzhi.minierp.service.finance.FundTimePrecision;

import java.math.BigDecimal;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.List;

/**
 * <p>
 * 采购与供应商人工提交内容的 SHA-256 规范化摘要计算，供 (create_user, request_id) 幂等校验使用。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
public final class PurchaseSubmissionHash {

    private PurchaseSubmissionHash() {
    }

    public static BigDecimal amount(BigDecimal value) {
        return value == null ? null : value.stripTrailingZeros();
    }

    public static String instant(OffsetDateTime value) {
        return FundTimePrecision.instantKey(value);
    }

    public static String hash(List<?> values) {
        byte[] data = JSON.toJSONBytes(values, JSONWriter.Feature.WriteNulls);
        try {
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            byte[] digest = sha.digest(data);
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
