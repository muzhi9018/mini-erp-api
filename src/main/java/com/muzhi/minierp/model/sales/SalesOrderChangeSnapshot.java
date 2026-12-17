package com.muzhi.minierp.model.sales;

import com.alibaba.fastjson2.JSONWriter;
import com.alibaba.fastjson2.annotation.JSONField;
import com.alibaba.fastjson2.annotation.JSONType;
import com.alibaba.fastjson2.filter.PropertyPreFilter;
import com.muzhi.minierp.entity.finance.SalesOrderPayment;
import com.muzhi.minierp.entity.sales.SalesOrder;
import com.muzhi.minierp.model.finance.CompletionCostSnapshot;
import com.muzhi.minierp.vo.finance.SalesOrderPaymentVO;
import io.github.linpeilie.annotations.AutoMapper;
import io.github.linpeilie.annotations.AutoMappers;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;

/**
 * <p>
 * 销售订单、商品行及客户收款变更记录的业务快照，按操作范围仅序列化对应业务字段。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString
@JSONType(serializeFilters = SalesOrderChangeSnapshot.ScopeFilter.class)
@AutoMappers({
        @AutoMapper(target = SalesOrderPayment.class, convertGenerate = false),
        @AutoMapper(target = SalesOrderPaymentVO.class, reverseConvertGenerate = false)
})
public class SalesOrderChangeSnapshot implements Serializable {

    @Serial
    private static final long serialVersionUID = 8134907264159820411L;

    /**
     * 对象主键（订单取消快照为订单 ID，收款快照为收款 ID）。
     */
    private Long id;

    /**
     * 变更对应的乐观锁版本。
     */
    private Integer version;

    /**
     * 订单状态或收款状态编码。
     */
    private String status;

    /**
     * 订单备注、商品行备注或收款备注，备注变更清空时显式写入 null。
     */
    private String remark;

    /**
     * 订单取消前的状态编码，参见 {@link com.muzhi.minierp.enums.OrderEnum.Status}。
     */
    private String statusBeforeCancel;

    /**
     * 订单取消原因。
     */
    private String cancelReason;

    /**
     * 取消订单的系统用户 ID。
     */
    private Long cancelledBy;

    /**
     * 取消订单时的当前角色编码。
     */
    private String cancelRoleCode;

    /**
     * 订单取消时间。
     */
    private OffsetDateTime cancelledAt;

    /**
     * 所属订单 ID，收款快照使用。
     */
    private Long orderId;

    /**
     * 收款分类，参见 {@link com.muzhi.minierp.enums.OrderEnum.PaymentCategory}。
     */
    private String category;

    /**
     * 收款金额，沿用订单币种。
     */
    private BigDecimal amount;

    /**
     * 收款业务时间。
     */
    private OffsetDateTime paidAt;

    /**
     * 收款账户 ID。
     */
    private Long paymentAccountId;

    /**
     * 收款账户标题快照。
     */
    private String accountTitle;

    /**
     * 收款账号快照，保留前导零。
     */
    private String accountNo;

    /**
     * 收款账户户名快照。
     */
    private String accountName;

    /**
     * 收款银行代码快照，保留前导零。
     */
    private String bankCode;

    /**
     * 收款银行名称快照。
     */
    private String bankName;

    /**
     * 收款分行名称快照。
     */
    private String branchName;

    /**
     * 收款录入来源，参见 {@link com.muzhi.minierp.enums.OrderEnum.PaymentSource}。
     */
    private String source;

    /**
     * 订单取消作废前的收款状态，参见 {@link com.muzhi.minierp.enums.OrderEnum.PaymentStatus}。
     */
    private String statusBeforeVoid;

    /**
     * 审核人系统用户 ID。
     */
    private Long reviewedBy;

    /**
     * 审核通过或驳回时间，财务直接录入时为生效时间。
     */
    private OffsetDateTime reviewedAt;

    /**
     * 驳回原因。
     */
    private String rejectReason;

    /**
     * 被补正的已驳回收款 ID。
     */
    private Long previousPaymentId;

    /**
     * 收款录入人系统用户 ID。
     */
    private Long createUser;

    /**
     * 收款录入时间。
     */
    private OffsetDateTime gmtCreate;

    /**
     * 收款更新时间。
     */
    private OffsetDateTime gmtModified;

    /**
     * 按顺序排列的收款凭证附件 ID。
     */
    private List<Long> attachmentIds;

    /**
     * 入账前修订快照：服务商实际 CNY 结算金额。
     */
    private BigDecimal settlementAmount;

    /**
     * 入账前修订快照：参考汇率。
     */
    private BigDecimal referenceRate;

    /**
     * 入账前修订快照：参考汇率来源，参见 {@link com.muzhi.minierp.enums.OrderEnum.ReferenceRateSource}。
     */
    private String referenceRateSource;

    /**
     * 入账前修订快照：公司入账账户 ID。
     */
    private Long accountId;

    /**
     * 入账前修订快照：公司账户资料版本。
     */
    private Integer accountVersion;

    /**
     * 入账前修订快照：服务商实际结算时间。
     */
    private OffsetDateTime settledAt;

    /**
     * 入账前修订快照：结算说明及依据。
     */
    private String settlementRemark;

    /**
     * 入账前修订快照：计划自动入账时间，修订不变。
     */
    private OffsetDateTime autoPostAt;

    /**
     * 入账前修订快照：采购成本合计。
     */
    private BigDecimal purchaseCostAmount;

    /**
     * 入账前修订快照：其他成本合计。
     */
    private BigDecimal otherCostAmount;

    /**
     * 入账前修订快照：总成本。
     */
    private BigDecimal totalCostAmount;

    /**
     * 入账前修订快照：提成前利润 P。
     */
    private BigDecimal profitAmount;

    /**
     * 入账前修订快照：非负提成基数 B。
     */
    private BigDecimal commissionBase;

    /**
     * 入账前修订快照：销售原始提成 S。
     */
    private BigDecimal grossCommission;

    /**
     * 入账前修订快照：代理销售分配 A1。
     */
    private BigDecimal agentCommissionShare;

    /**
     * 入账前修订快照：代理公司利润分配 A2。
     */
    private BigDecimal agentProfitShare;

    /**
     * 入账前修订快照：销售净提成。
     */
    private BigDecimal salespersonAmount;

    /**
     * 入账前修订快照：代理佣金合计。
     */
    private BigDecimal agentAmount;

    /**
     * 入账前修订快照：公司最终利润。
     */
    private BigDecimal finalProfitAmount;

    /**
     * 入账前修订快照：成本明细及来源。
     */
    private List<CompletionCostSnapshot> costs;

    /**
     * 入账前修订快照：本次修改原因，仅后快照保存。
     */
    private String revisionReason;

    /**
     * 仅用于落库序列化时限定输出字段集合，不写入 JSON。
     */
    @JSONField(serialize = false, deserialize = false)
    @ToString.Exclude
    private Scope scope;

    /**
     * 构造备注变更快照，仅序列化 remark 字段以满足数据库约束。
     */
    public static SalesOrderChangeSnapshot ofRemark(String remark) {
        SalesOrderChangeSnapshot snapshot = new SalesOrderChangeSnapshot();
        snapshot.setRemark(remark);
        snapshot.setScope(Scope.REMARK);
        return snapshot;
    }

    /**
     * 构造订单取消前状态快照。
     */
    public static SalesOrderChangeSnapshot ofCancelBefore(String status) {
        SalesOrderChangeSnapshot snapshot = new SalesOrderChangeSnapshot();
        snapshot.setStatus(status);
        snapshot.setScope(Scope.CANCEL_BEFORE);
        return snapshot;
    }

    /**
     * 构造订单取消后状态及取消信息快照。
     */
    public static SalesOrderChangeSnapshot ofCancelAfter(SalesOrder order) {
        SalesOrderChangeSnapshot snapshot = new SalesOrderChangeSnapshot();
        snapshot.setId(order.getId());
        snapshot.setVersion(order.getVersion());
        snapshot.setStatus(order.getStatus());
        snapshot.setStatusBeforeCancel(order.getStatusBeforeCancel());
        snapshot.setCancelReason(order.getCancelReason());
        snapshot.setCancelledBy(order.getCancelledBy());
        snapshot.setCancelRoleCode(order.getCancelRoleCode());
        snapshot.setCancelledAt(order.getCancelledAt());
        snapshot.setScope(Scope.CANCEL_AFTER);
        return snapshot;
    }

    /**
     * 标记为客户收款快照并补齐有序凭证附件标识。
     */
    public SalesOrderChangeSnapshot asPayment(List<Long> attachmentIds) {
        this.attachmentIds = attachmentIds;
        this.scope = Scope.PAYMENT;
        return this;
    }

    /**
     * 标记为完结修订快照并保存有序凭证、成本及计算结果。
     */
    public SalesOrderChangeSnapshot asCompletion(List<Long> attachmentIds,
            List<CompletionCostSnapshot> costs, String revisionReason) {
        this.attachmentIds = attachmentIds;
        this.costs = costs;
        this.revisionReason = revisionReason;
        this.scope = Scope.COMPLETION;
        return this;
    }

    private enum Scope {
        REMARK,
        CANCEL_BEFORE,
        CANCEL_AFTER,
        PAYMENT,
        COMPLETION
    }

    /**
     * 按快照作用域裁剪 JSONB 输出键，避免 WriteNulls 写入无关空字段破坏表约束。
     */
    public static class ScopeFilter implements PropertyPreFilter {

        private static final Set<String> CANCEL_AFTER_FIELDS = Set.of(
                "id", "version", "status", "statusBeforeCancel",
                "cancelReason", "cancelledBy", "cancelRoleCode", "cancelledAt"
        );

        private static final Set<String> PAYMENT_FIELDS = Set.of(
                "id", "orderId", "category", "amount", "paidAt",
                "paymentAccountId", "accountTitle", "accountNo", "accountName",
                "bankCode", "bankName", "branchName", "source", "status",
                "statusBeforeVoid", "remark", "reviewedBy", "reviewedAt",
                "rejectReason", "previousPaymentId", "version", "createUser",
                "gmtCreate", "gmtModified", "attachmentIds"
        );

        private static final Set<String> COMPLETION_FIELDS = Set.of(
                "id", "orderId", "version", "settlementAmount", "referenceRate",
                "referenceRateSource", "accountId", "accountVersion", "settledAt",
                "settlementRemark", "autoPostAt", "attachmentIds", "purchaseCostAmount",
                "otherCostAmount", "totalCostAmount", "profitAmount", "commissionBase",
                "grossCommission", "agentCommissionShare", "agentProfitShare",
                "salespersonAmount", "agentAmount", "finalProfitAmount", "costs",
                "revisionReason"
        );

        @Override
        public boolean process(JSONWriter writer, Object source, String name) {
            if (!(source instanceof SalesOrderChangeSnapshot snapshot) || snapshot.scope == null) {
                return true;
            }
            return switch (snapshot.scope) {
                case REMARK -> "remark".equals(name);
                case CANCEL_BEFORE -> "status".equals(name);
                case CANCEL_AFTER -> CANCEL_AFTER_FIELDS.contains(name);
                case PAYMENT -> PAYMENT_FIELDS.contains(name);
                case COMPLETION -> COMPLETION_FIELDS.contains(name);
            };
        }
    }
}
