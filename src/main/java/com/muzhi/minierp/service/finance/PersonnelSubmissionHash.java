package com.muzhi.minierp.service.finance;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONWriter;

import java.math.BigDecimal;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;

/**
 * <p>
 * 人员发放人工提交操作的 SHA-256 规范化摘要，包含操作、目标、版本、金额及影响结果字段。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public final class PersonnelSubmissionHash {

    private PersonnelSubmissionHash() {
    }

    public static BigDecimal amount(BigDecimal value) {
        return value == null ? null : value.stripTrailingZeros();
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
