package com.muzhi.minierp.model.finance;

import com.alibaba.fastjson2.annotation.JSONField;
import com.muzhi.minierp.handler.json.MonthDateJsonDeserializer;
import com.muzhi.minierp.handler.json.MonthDateJsonSerializer;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * <p>
 * 人员发放操作历史及失败记录的显式 JSONB 快照，不保存完整原始附件地址。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
@ToString
public class PersonnelPayoutSnapshot implements Serializable {

    @Serial
    private static final long serialVersionUID = 5528193704281904712L;

    /**
     * 发放类型：PAYROLL 或 COMMISSION。
     */
    private String payoutType;

    /**
     * 发放月首日。
     */
    @JSONField(serializeUsing = MonthDateJsonSerializer.class,
            deserializeUsing = MonthDateJsonDeserializer.class)
    private LocalDate payoutMonth;

    /**
     * 发放单 ID，失败记录为空。
     */
    private Long payoutId;

    /**
     * 操作后的发放单版本，失败记录为空。
     */
    private Integer payoutVersion;

    /**
     * 发放单核对复核状态。
     */
    private String status;

    /**
     * 实付派生进度状态。
     */
    private String paymentState;

    /**
     * 销售员或代理业务档案 ID。
     */
    private Long payeeId;

    /**
     * 销售员或代理名称快照。
     */
    private String payeeName;

    /**
     * 应发合计。
     */
    private BigDecimal amount;

    /**
     * 基本工资快照，代理为空。
     */
    private BigDecimal baseSalary;

    /**
     * 提成或佣金合计。
     */
    private BigDecimal commissionAmount;

    /**
     * 正常工资发放单号。
     */
    private String documentNumber;

    /**
     * 补发所依据的原发放单 ID。
     */
    private Long originalPayoutId;

    /**
     * 补发原因及依据。
     */
    private String supplementReason;

    /**
     * 收款户名快照。
     */
    private String accountName;

    /**
     * 开户银行快照。
     */
    private String bankName;

    /**
     * 收款账号文本快照。
     */
    private String accountNo;

    /**
     * 本次提交复核时间。
     */
    private OffsetDateTime submittedAt;

    /**
     * 复核人系统用户 ID。
     */
    private Long reviewedBy;

    /**
     * 复核时当前角色编码。
     */
    private String reviewRoleCode;

    /**
     * 复核时间。
     */
    private OffsetDateTime reviewedAt;

    /**
     * 退回原因。
     */
    private String rejectReason;

    /**
     * 本次操作生成的付款单 ID。
     */
    private Long paymentOrderId;

    /**
     * 本次操作关联的付款单号。
     */
    private String paymentNumber;

    /**
     * 本次操作关联的资金流水 ID。
     */
    private Long transactionId;

    /**
     * 本次操作的服务端实际执行 ID。
     */
    private Long executionId;

    /**
     * 银行结果待核对或确认未扣款原因。
     */
    private String reason;

    /**
     * 失败业务编码。
     */
    private String failureCode;

    /**
     * 可展示的失败原因。
     */
    private String failureMessage;

    /**
     * 本次生成的逐单来源快照。
     */
    private List<PersonnelPayoutItemSnapshot> items;
}
