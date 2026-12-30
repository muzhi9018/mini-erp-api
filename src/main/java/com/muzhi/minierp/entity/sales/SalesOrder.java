package com.muzhi.minierp.entity.sales;

import com.alibaba.fastjson2.annotation.JSONField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * <p>
 * 正式销售订单，保存归属、下单时代理及比例快照、客户收货、成交与开票结果
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
@Getter
@Setter
@ToString
@TableName("sales_order")
public class SalesOrder implements Serializable {

    @Serial
    private static final long serialVersionUID = -2527128039705725430L;
    
    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 创建时间，也是订单实际创建时间
     */
    @TableField(value = "gmt_create", fill = FieldFill.INSERT)
    private OffsetDateTime gmtCreate;

    /**
     * 更新时间，状态流转时由应用维护
     */
    @TableField(value = "gmt_modified", fill = FieldFill.INSERT_UPDATE)
    private OffsetDateTime gmtModified;

    /**
     * 创建账号，订单创建后不改写
     */
    @TableField(value = "create_user", fill = FieldFill.INSERT)
    private Long createUser;

    /**
     * 更新者
     */
    @TableField(value = "update_user", fill = FieldFill.INSERT_UPDATE)
    private Long updateUser;

    /**
     * 是否删除(false:否; true:是)
     */
    @TableLogic
    @TableField("is_deleted")
    private Boolean isDeleted;

    /**
     * 正式订单号，全表唯一，逻辑删除后不复用
     */
    @TableField("order_number")
    private String orderNumber;

    /**
     * 正式保存时按台北时区取得的编号日期
     */
    @TableField("number_date")
    private LocalDate numberDate;

    /**
     * 同一编号日两种币种共用的正整数流水，至少展示三位
     */
    @TableField("daily_sequence")
    private Integer dailySequence;

    /**
     * 所属销售员档案 ID（逻辑关联），订单访问范围依据，不使用创建账号代替
     */
    @TableField("salesperson_id")
    private Long salespersonId;

    /**
     * 下单时的销售员姓名快照，后续改名不覆盖
     */
    @TableField("salesperson_name")
    private String salespersonName;

    /**
     * 下单时的所属代理档案 ID（逻辑关联），无代理为空
     */
    @TableField("agent_id")
    private Long agentId;

    /**
     * 下单时的代理名称快照，无代理为空
     */
    @TableField("agent_name")
    private String agentName;

    /**
     * 下单时冻结的销售员利润提成比例，10 表示 10%
     */
    @TableField("salesperson_commission_rate")
    private BigDecimal salespersonCommissionRate;

    /**
     * 下单时冻结的代理提成分配比例，10 表示 10%，无代理为空
     */
    @TableField("agent_commission_share_rate")
    private BigDecimal agentCommissionShareRate;

    /**
     * 下单时冻结的代理利润分配比例，10 表示 10%，无代理为空
     */
    @TableField("agent_profit_share_rate")
    private BigDecimal agentProfitShareRate;

    /**
     * 订单来源：QUOTATION=报价转入，DIRECT=直接创建
     */
    @TableField("source")
    private String source;

    /**
     * 报价转入的来源报价 ID（逻辑关联），直接创建为空，一张报价最多生成一张订单
     */
    @TableField("quotation_id")
    private Long quotationId;

    /**
     * 订单状态，参见 {@link com.muzhi.minierp.enums.OrderEnum.Status}
     */
    @TableField("status")
    private String status;

    /**
     * 本单客户名称
     */
    @TableField("customer_name")
    private String customerName;

    /**
     * 本单客户联系人
     */
    @TableField("contact_name")
    private String contactName;

    /**
     * 本单客户联系电话
     */
    @TableField("contact_phone")
    private String contactPhone;

    /**
     * 本单收货人，与客户联系人分别保存
     */
    @TableField("shipping_recipient")
    private String shippingRecipient;

    /**
     * 本单收货电话，与客户联系电话分别保存
     */
    @TableField("shipping_phone")
    private String shippingPhone;

    /**
     * 本单收货地址
     */
    @TableField("shipping_address")
    private String shippingAddress;

    /**
     * 订单备注，纯文本，保留换行
     */
    @TableField("remark")
    private String remark;

    /**
     * 付款方式：DEPOSIT_BALANCE=订金加尾款，FULL=全款，CASH_ON_DELIVERY=货到付款
     */
    @TableField("payment_method")
    private String paymentMethod;

    /**
     * 整单售价及收款币种：CNY=人民币，TWD=新台币，禁止混币
     */
    @TableField("currency")
    private String currency;

    /**
     * 各行原价合计
     */
    @TableField("original_amount")
    private BigDecimal originalAmount;

    /**
     * 各行成交额合计，即整单优惠前金额
     */
    @TableField("subtotal_amount")
    private BigDecimal subtotalAmount;

    /**
     * 整单应付比例，90 表示 9 折，与整单优惠后金额互斥
     */
    @TableField("discount_rate")
    private BigDecimal discountRate;

    /**
     * 手填的整单优惠后金额，与整单折扣互斥
     */
    @TableField("discounted_amount")
    private BigDecimal discountedAmount;

    /**
     * 应用整单优惠后的订单总售价（不含税）；报价转入与原最终报价金额一致
     */
    @TableField("total_amount")
    private BigDecimal totalAmount;

    /**
     * 开票选择：NONE=不开票，TAX_RATE=按税金点，TAX_AMOUNT=直接税额
     */
    @TableField("invoice_type")
    private String invoiceType;

    /**
     * 按税金点开票时的百分数，5 表示 5%，其他方式为空
     */
    @TableField("tax_rate")
    private BigDecimal taxRate;

    /**
     * 订单税金，使用订单币种，不开票时为 0；订单应收由总售价加税金在应用内计算
     */
    @TableField("tax_amount")
    private BigDecimal taxAmount;

    /**
     * 乐观锁版本，新增为 0，更新成功后递增。
     */
    @Version
    @TableField("version")
    private Integer version;

    /**
     * 建单时销售员档案版本，历史未知时为空
     */
    @TableField("salesperson_version")
    private Integer salespersonVersion;

    /**
     * 建单时有效代理档案版本，无有效代理或历史未知时为空
     */
    @TableField("agent_version")
    private Integer agentVersion;

    /**
     * 转单锁定前的来源报价版本，直接建单或历史未知时为空
     */
    @TableField("quotation_version")
    private Integer quotationVersion;

    /**
     * 创建时的当前角色编码，历史记录可能为空
     */
    @TableField("create_role_code")
    private String createRoleCode;

    /**
     * 原始提交的客户端幂等键，同一创建账号在本表内不得重复使用
     */
    @TableField("request_id")
    private UUID requestId;

    /**
     * 服务端计算的首次提交内容 SHA-256 十六进制摘要，后续修改不覆盖
     */
    @JSONField(serialize = false, deserialize = false)
    @ToString.Exclude
    @TableField("request_hash")
    private String requestHash;

    /**
     * 取消前的订单状态，仅收款中或待完结，参见 {@link com.muzhi.minierp.enums.OrderEnum.Status}
     */
    @TableField("status_before_cancel")
    private String statusBeforeCancel;

    /**
     * 取消原因，取消后不可修改
     */
    @TableField("cancel_reason")
    private String cancelReason;

    /**
     * 取消操作人系统用户 ID
     */
    @TableField("cancelled_by")
    private Long cancelledBy;

    /**
     * 取消时的当前角色编码
     */
    @TableField("cancel_role_code")
    private String cancelRoleCode;

    /**
     * 取消时间，后续备注修改不覆盖
     */
    @TableField("cancelled_at")
    private OffsetDateTime cancelledAt;
}
