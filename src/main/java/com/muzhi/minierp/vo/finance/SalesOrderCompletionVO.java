package com.muzhi.minierp.vo.finance;

import com.muzhi.minierp.entity.finance.SalesOrderCompletion;
import com.muzhi.minierp.vo.system.AttachmentVO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * 订单财务完结预览、提交和详情共用模型。
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = SalesOrderCompletion.class)
public class SalesOrderCompletionVO extends SalesOrderCompletion {

    @Serial
    private static final long serialVersionUID = 2314231819556086744L;

    /**
     * 手填或推导参考汇率折算后的 CNY 金额与结算金额的差异，读取时计算
     */
    private BigDecimal referenceDifferenceAmount;

    /**
     * 完结人显示名称，读取时补充
     */
    private String creatorName;

    /**
     * 请求提交的结算凭证 ID，按展示顺序；读取时仅对财务角色返回有效关联
     */
    private List<Long> attachmentIds;

    /**
     * 有效结算凭证及授权访问地址，仅对财务角色返回
     */
    private List<AttachmentVO> attachments;

    /**
     * 当前或修订预览对应的全部成本明细，采购成本只读
     */
    private List<SalesOrderCostVO> costs;

    /**
     * 修订时提交的订单人工成本完整目标集合；为空表示保持现有人工成本
     */
    private List<SalesOrderCostVO> manualCosts;

    /**
     * 入账前修订原因，修订提交时必填
     */
    private String revisionReason;

    /**
     * 非负提成计算基数 max(提成前利润, 0)，读取时计算
     */
    private BigDecimal commissionBase;

    /**
     * 派生入账状态，参见 {@link com.muzhi.minierp.enums.FinanceEnum.CompletionPostingStatus}
     */
    private String postingStatus;

    /**
     * 正式入账来源，参见 {@link com.muzhi.minierp.enums.FinanceEnum.PostingSource}
     */
    private String postingSource;

    /**
     * 实际入账时间，取关联收入流水的 postedAt
     */
    private OffsetDateTime postedAt;

    /**
     * 实际入账操作人显示名称，自动任务为空
     */
    private String postedByName;

    /**
     * 是否存在入账失败记录
     */
    private Boolean hasPostingFailure;

    /**
     * 最近一次入账失败记录
     */
    private SalesOrderPostingFailureVO lastPostingFailure;

    /**
     * 入账前修订次数
     */
    private Integer revisionCount;

    /**
     * 当前账号当前角色是否允许修订入账前财务资料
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
     * 本次手动入账请求是否为已入账后的幂等重放，仅入账接口返回
     */
    private Boolean alreadyPosted;

    /**
     * 结算账户资料版本对应的账户名称快照，仅财务角色返回
     */
    private String accountTitle;

    /**
     * 结算账户资料版本对应的账号快照，仅财务角色返回
     */
    private String accountNo;

    /**
     * 结算账户资料版本对应的户名快照，仅财务角色返回
     */
    private String accountName;

    /**
     * 结算账户资料版本对应的银行名称快照，仅财务角色返回
     */
    private String bankName;

    /**
     * 结算账户资料版本对应的分行名称快照，仅财务角色返回
     */
    private String branchName;

    /**
     * 订单号
     */
    private String orderNumber;

    /**
     * 客户名称
     */
    private String customerName;

    /**
     * 提成归属完结月份 YYYY-MM，Asia/Taipei
     */
    private String completionMonth;

    /**
     * 计划发放月份 YYYY-MM，为完结月份次月
     */
    private String payoutMonth;
}
