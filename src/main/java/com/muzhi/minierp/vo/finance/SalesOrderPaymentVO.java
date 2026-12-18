package com.muzhi.minierp.vo.finance;

import com.muzhi.minierp.entity.finance.SalesOrderPayment;
import com.muzhi.minierp.vo.system.AttachmentVO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.List;

/**
 * 订单收款录入、审核、列表和详情共用模型。
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = SalesOrderPayment.class, convertGenerate = false)
public class SalesOrderPaymentVO extends SalesOrderPayment {

    @Serial
    private static final long serialVersionUID = 5503325172430868561L;

    /**
     * 录入收款时提交的凭证附件 ID，至少一份
     */
    private List<Long> attachmentIds;

    /**
     * 收款凭证，读取时补充附件名称和授权访问地址
     */
    private List<AttachmentVO> attachments;

    /**
     * 所属订单号，列表和详情展示
     */
    private String orderNumber;

    /**
     * 所属订单客户名称
     */
    private String customerName;

    /**
     * 所属订单状态，参见 {@link com.muzhi.minierp.enums.OrderEnum.Status}
     */
    private String orderStatus;

    /**
     * 所属订单币种，收款金额沿用该币种
     */
    private String orderCurrency;

    /**
     * 录入人显示名称，审核列表独立筛选
     */
    private String recorderName;

    /**
     * 审核人显示名称
     */
    private String reviewerName;

    /**
     * 已登记的服务商侧原币真实退款核对合计（原订单币种，不产生公司 CNY 流水）
     */
    private BigDecimal providerRefundedAmount;

    /**
     * 剩余可登记的服务商侧原币退款核对金额（仅已生效收款返回）
     */
    private BigDecimal providerRemainingRefundableAmount;

    /**
     * 服务商侧原币真实退款核对记录列表（仅详情接口返回）
     */
    private List<SalesOrderPaymentRefundVO> providerRefunds;
}
