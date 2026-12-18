package com.muzhi.minierp.vo.finance;

import com.muzhi.minierp.entity.finance.SalesOrderPaymentRefund;
import com.muzhi.minierp.vo.system.AttachmentVO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.List;

/**
 * <p>
 * 已生效客户原币收款的服务商侧真实退款核对请求与展示模型。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-18
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = SalesOrderPaymentRefund.class, convertGenerate = false)
public class SalesOrderPaymentRefundVO extends SalesOrderPaymentRefund {

    @Serial
    private static final long serialVersionUID = 5503325172430868593L;

    /**
     * 登记退款核对时提交的凭证附件 ID 列表（至少一份）。
     */
    private List<Long> attachmentIds;

    /**
     * 退款核对凭证，读取时补充附件名称与临时授权访问地址。
     */
    private List<AttachmentVO> attachments;

    /**
     * 所属销售订单号。
     */
    private String orderNumber;

    /**
     * 所属销售订单客户名称。
     */
    private String customerName;

    /**
     * 原收款分类。
     */
    private String paymentCategory;

    /**
     * 原已生效客户收款金额（原币）。
     */
    private BigDecimal paymentAmount;

    /**
     * 登记人显示名称。
     */
    private String operatorName;
}
