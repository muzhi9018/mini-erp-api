package com.muzhi.minierp.service.sales;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONWriter;
import com.muzhi.minierp.vo.finance.SalesOrderPaymentVO;
import com.muzhi.minierp.vo.sales.SalesOrderItemVO;
import com.muzhi.minierp.vo.sales.SalesOrderVO;

import java.math.BigDecimal;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;

/**
 * <p>
 * 对建单和收款的原始请求计算摘要，保留空值和明细顺序。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
public final class SubmissionHash {

    private SubmissionHash() {
    }

    /**
     * 只包含建单可写字段，忽略客户端回传的展示数据和服务器计算结果。
     */
    public static String digest(SalesOrderVO form) {
        List<List<?>> lines = new ArrayList<>();
        if (form.getQuotationId() == null) {
            for (SalesOrderItemVO line : form.getItems()) {
                lines.add(Arrays.asList(
                        line.getSkuId(), line.getProductVersion(), line.getSkuVersion(),
                        line.getProductName(), line.getSpecification(), line.getUnitName(),
                        line.getQuantity().stripTrailingZeros(), line.getUnitPrice().stripTrailingZeros(),
                        SubmissionHash.normalize(line.getDiscountRate()),
                        SubmissionHash.normalize(line.getDiscountedAmount()), line.getRemark()
                ));
            }
        }
        boolean direct = form.getQuotationId() == null;
        List<?> values = Arrays.asList(
                form.getQuotationId(), form.getQuotationVersion(), form.getCustomerName(),
                form.getContactName(), form.getContactPhone(), form.getShippingRecipient(),
                form.getShippingPhone(), form.getShippingAddress(), form.getRemark(), form.getPaymentMethod(),
                direct ? form.getCurrency() : null,
                direct ? SubmissionHash.normalize(form.getDiscountRate()) : null,
                direct ? SubmissionHash.normalize(form.getDiscountedAmount()) : null,
                form.getInvoiceType(),
                SubmissionHash.normalize(form.getTaxRate()), SubmissionHash.normalize(form.getTaxAmount()), lines
        );
        return SubmissionHash.hash(values);
    }

    /**
     * 在补充默认收款时间和账户快照之前计算，凭证顺序参与摘要。
     */
    public static String digest(SalesOrderPaymentVO form) {
        List<?> values = Arrays.asList(
                form.getOrderId(), form.getCategory(), form.getAmount().stripTrailingZeros(),
                form.getPaidAt(), form.getPaymentAccountId(), form.getAttachmentIds(), form.getRemark(),
                form.getPreviousPaymentId()
        );
        return SubmissionHash.hash(values);
    }

    private static BigDecimal normalize(BigDecimal value) {
        return value == null ? null : value.stripTrailingZeros();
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
