package com.muzhi.minierp.vo.sales;

import com.muzhi.minierp.entity.sales.SalesOrder;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * 订单创建、列表和详情共用模型，服务端按操作白名单处理可写字段。
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = SalesOrder.class, convertGenerate = false)
public class SalesOrderVO extends SalesOrder {

    @Serial
    private static final long serialVersionUID = 6218334856957083392L;

    /**
     * 有序商品明细
     */
    private List<SalesOrderItemVO> items;

    /**
     * 列表创建起始日期，包含边界
     */
    private LocalDate createdFrom;

    /**
     * 列表创建结束日期，包含边界
     */
    private LocalDate createdTo;

    /**
     * 订单应收，等于总售价加税金，读取时计算
     */
    private BigDecimal receivableAmount;

    /**
     * 创建订单的登录账号名称，读取详情时补充
     */
    private String creatorName;

    /**
     * 报价转入时的正式报价单号，读取详情时补充
     */
    private String quotationNumber;

    /**
     * 同币种已生效收款合计，读取时计算
     */
    private BigDecimal effectivePaymentAmount;

    /**
     * 同币种待审核收款合计，读取时计算
     */
    private BigDecimal pendingPaymentAmount;

    /**
     * 取消前已确认收款，不计入当前生效合计。
     */
    private BigDecimal confirmedBeforeCancel;

    /**
     * 来源报价整单优惠比例。
     */
    private BigDecimal quotationDiscountRate;

    /**
     * 来源报价整单优惠后金额。
     */
    private BigDecimal quotationDiscountedAmount;

    /**
     * 财务完结记录 ID，未完结为空
     */
    private Long completionId;

    /**
     * 派生入账状态，参见 {@link com.muzhi.minierp.enums.FinanceEnum.CompletionPostingStatus}
     */
    private String postingStatus;

    /**
     * 正式入账来源，参见 {@link com.muzhi.minierp.enums.FinanceEnum.PostingSource}
     */
    private String postingSource;

    /**
     * 完结记录当前版本
     */
    private Integer completionVersion;

    /**
     * 原财务完结时间
     */
    private OffsetDateTime completionTime;

    /**
     * 计划自动入账时间，旧完结记录为空
     */
    private OffsetDateTime autoPostAt;

    /**
     * 实际入账时间
     */
    private OffsetDateTime postedAt;

    /**
     * 销售原始提成 S 或正式冻结结果
     */
    private BigDecimal grossCommission;

    /**
     * 销售净提成或待入账预览
     */
    private BigDecimal salespersonAmount;

    /**
     * 代理佣金或待入账预览
     */
    private BigDecimal agentAmount;

    /**
     * 公司最终利润或待入账预览
     */
    private BigDecimal finalProfitAmount;

    /**
     * 是否存在入账失败记录
     */
    private Boolean hasPostingFailure;

    /**
     * 当前账号当前角色是否允许入账前修订
     */
    private Boolean canRevise;

    /**
     * 当前账号当前角色是否允许手动入账或重试
     */
    private Boolean canPost;

    /**
     * 当前账号当前角色是否允许失败后重试
     */
    private Boolean canRetryPosting;

    /**
     * 关联未作废问题单数量
     */
    private Integer problemCount;

    /**
     * 关联未作废问题单当前有效新增人民币损失合计 CNY
     */
    private BigDecimal effectiveProblemNewLossAmount;

    /**
     * 问题处理后经营结果（原已入账公司最终利润减累计有效新增人民币损失；未入账为空）
     */
    private BigDecimal adjustedOperatingResult;

    /**
     * 关联问题单只读列表（仅详情返回）
     */
    private List<SalesOrderProblemSummaryVO> problems;
}
