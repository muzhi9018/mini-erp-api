package com.muzhi.minierp.service.finance.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.muzhi.minierp.config.OrderPostingProperties;
import com.muzhi.minierp.entity.finance.CompanyAccount;
import com.muzhi.minierp.entity.finance.FundTransaction;
import com.muzhi.minierp.entity.finance.SalesOrderCompletion;
import com.muzhi.minierp.entity.finance.SalesOrderCost;
import com.muzhi.minierp.entity.finance.SalesOrderPayment;
import com.muzhi.minierp.entity.sales.SalesOrder;
import com.muzhi.minierp.entity.sales.SalesOrderChange;
import com.muzhi.minierp.entity.system.SysUser;
import com.muzhi.minierp.enums.CurrencyEnum;
import com.muzhi.minierp.enums.FinanceEnum;
import com.muzhi.minierp.enums.OrderEnum;
import com.muzhi.minierp.exception.BusinessException;
import com.muzhi.minierp.exception.OrderPostingException;
import com.muzhi.minierp.mapper.finance.FundTransactionMapper;
import com.muzhi.minierp.mapper.finance.SalesOrderCompletionMapper;
import com.muzhi.minierp.mapper.finance.SalesOrderPaymentMapper;
import com.muzhi.minierp.mapper.sales.SalesOrderChangeMapper;
import com.muzhi.minierp.mapper.sales.SalesOrderMapper;
import com.muzhi.minierp.mapper.system.SysUserMapper;
import com.muzhi.minierp.model.UserPrincipal;
import com.muzhi.minierp.model.finance.CompletionCostSnapshot;
import com.muzhi.minierp.model.finance.CompanyAccountSnapshot;
import com.muzhi.minierp.model.finance.OrderCostSummary;
import com.muzhi.minierp.model.finance.OrderPostingExecution;
import com.muzhi.minierp.model.finance.OrderProfitResult;
import com.muzhi.minierp.model.sales.SalesOrderChangeSnapshot;
import com.muzhi.minierp.security.SecurityUtils;
import com.muzhi.minierp.service.finance.FundTimePrecision;
import com.muzhi.minierp.service.finance.ICompanyAccountService;
import com.muzhi.minierp.service.finance.ISalesOrderCompletionAttachmentService;
import com.muzhi.minierp.service.finance.ISalesOrderCompletionService;
import com.muzhi.minierp.service.finance.ISalesOrderCostService;
import com.muzhi.minierp.service.finance.ISalesOrderPostingFailureService;
import com.muzhi.minierp.service.finance.OrderProfitCalculator;
import com.muzhi.minierp.service.purchase.PurchaseCompletionGate;
import com.muzhi.minierp.service.sales.ISalesOrderService;
import com.muzhi.minierp.service.sales.SalesOrderChangeRecorder;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.finance.OrderCompletionBlockerVO;
import com.muzhi.minierp.vo.finance.OrderCompletionEligibilityVO;
import com.muzhi.minierp.vo.finance.OrderCompletionRevisionVO;
import com.muzhi.minierp.vo.finance.OrderPostingVO;
import com.muzhi.minierp.vo.finance.SalesOrderCompletionVO;
import com.muzhi.minierp.vo.finance.SalesOrderPostingFailureVO;
import com.muzhi.minierp.vo.purchase.OrderPurchaseBlockerVO;
import com.muzhi.minierp.vo.purchase.OrderPurchaseSummaryVO;
import com.muzhi.minierp.vo.system.AttachmentVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 财务完结预览、提交、入账前修订、手动及到期自动入账入口、详情查询，
 * 结算、成本快照和利润在同一事务落库，单笔正式入账由独立事务组件执行。
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SalesOrderCompletionServiceImpl extends ServiceImpl<SalesOrderCompletionMapper, SalesOrderCompletion> implements ISalesOrderCompletionService {

    private final ISalesOrderService salesOrderService;

    private final SalesOrderPaymentMapper salesOrderPaymentMapper;

    private final SalesOrderMapper salesOrderMapper;

    private final SalesOrderChangeMapper salesOrderChangeMapper;

    private final SysUserMapper sysUserMapper;

    private final FundTransactionMapper fundTransactionMapper;

    private final PurchaseCompletionGate purchaseCompletionGate;

    private final ISalesOrderPostingFailureService postingFailureService;

    private final SalesOrderChangeRecorder changeRecorder;

    private final ISalesOrderCostService salesOrderCostService;

    private final ISalesOrderCompletionAttachmentService completionAttachmentService;

    private final ICompanyAccountService companyAccountService;

    private final OrderPostingTransactionService postingTransactionService;

    private final OrderPostingProperties postingProperties;

    @Override
    public SalesOrderCompletionVO detail(Long orderId) {
        SalesOrder order = salesOrderService.requireReadable(orderId);
        SalesOrderCompletion completion = this.findByOrder(orderId);
        if (completion == null) {
            return null;
        }
        return this.toView(order, completion, true);
    }

    @Override
    public OrderCompletionEligibilityVO eligibility(Long orderId) {
        SalesOrder order = salesOrderService.requireReadable(orderId);
        List<OrderCompletionBlockerVO> blockers = new ArrayList<>();
        boolean pending = OrderEnum.Status.PENDING_COMPLETION.getCode().equals(order.getStatus());
        if (!pending) {
            blockers.add(this.blocker("ORDER", "ORDER_STATUS", "订单当前状态不可完结", null, null));
        }
        boolean terminal = OrderEnum.Status.COMPLETED.getCode().equals(order.getStatus())
                || OrderEnum.Status.CANCELLED.getCode().equals(order.getStatus());
        OrderCompletionEligibilityVO result;
        if (terminal) {
            result = new OrderCompletionEligibilityVO();
            result.setPendingPaymentCount(0);
            result.setPendingPaymentAmount(BigDecimal.ZERO);
        } else {
            BigDecimal effective = salesOrderPaymentMapper.selectAmountTotal(orderId,
                    OrderEnum.PaymentStatus.EFFECTIVE.getCode());
            BigDecimal received = effective == null ? BigDecimal.ZERO : effective;
            BigDecimal receivable = order.getTotalAmount().add(order.getTaxAmount());
            if (received.compareTo(receivable) < 0) {
                blockers.add(this.blocker("PAYMENT", "PAYMENT_UNPAID", "原币有效收款尚未达到订单应收",
                        null, null));
            }
            result = salesOrderPaymentMapper.selectPendingPaymentSummary(
                    orderId,
                    OrderEnum.PaymentStatus.PENDING.getCode()
            );
            if (result.getPendingPaymentCount() > 0) {
                blockers.add(this.blocker("PAYMENT", "PAYMENT_PENDING_REVIEW",
                        "仍有待审核收款，请先完成审核或驳回", null, null));
            }
        }
        OrderPurchaseSummaryVO summary = purchaseCompletionGate.summary(order);
        if (summary.getBlockers() != null) {
            for (OrderPurchaseBlockerVO item : summary.getBlockers()) {
                blockers.add(this.blocker("PURCHASE", item.getCode(), item.getMessage(),
                        item.getPurchaseOrderId(), item.getPurchaseNumber()));
            }
        }
        result.setOrderId(order.getId());
        result.setOrderNumber(order.getOrderNumber());
        result.setOrderStatus(order.getStatus());
        result.setCompletable(blockers.isEmpty());
        result.setBlockers(blockers);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalesOrderCompletionVO preview(SalesOrderCompletionVO form) {
        SecurityUtils.requireFinanceRole();
        this.assertCreateAuthority();
        SalesOrder order = salesOrderService.lockOrder(form.getOrderId());
        this.checkCompletable(order);
        return this.evaluateInitial(order, form, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalesOrderCompletionVO complete(SalesOrderCompletionVO form) {
        SecurityUtils.requireFinanceRole();
        this.assertCreateAuthority();
        SalesOrder order = salesOrderService.lockOrder(form.getOrderId());
        this.checkCompletable(order);
        SalesOrderCompletion existing = this.findByOrder(order.getId());
        Assert.isTrue(existing != null, "order.completion.exists", "该订单已完结，不能重复提交");
        SalesOrderCompletionVO evaluated = this.evaluateInitial(order, form, true);
        boolean changed = !Objects.equals(form.getPreviewVersion(), evaluated.getPreviewVersion());
        Assert.isTrue(changed, "order.completion.preview-changed", "成本或收款已变化，请重新预览并确认完结结果");
        OffsetDateTime completionTime = FundTimePrecision.toDatabasePrecision(OffsetDateTime.now());
        OffsetDateTime autoPostAt = completionTime.atZoneSameInstant(ZoneId.of("Asia/Taipei"))
                .plusDays(10).toOffsetDateTime();
        SalesOrderCompletion completion = BeanConvertUtils.convert(evaluated, SalesOrderCompletion.class);
        completion.setId(IdWorker.getId());
        completion.setOrderId(order.getId());
        completion.setGmtCreate(completionTime);
        completion.setAutoPostAt(autoPostAt);
        completion.setFundTransactionId(null);
        completion.setVersion(0);
        completion.setIsDeleted(false);
        completion.setCreateRoleCode(SecurityUtils.getCurrentUser().getRoleCode());
        try {
            super.baseMapper.insert(completion);
        } catch (DuplicateKeyException e) {
            throw new BusinessException("order.completion.exists", "该订单已完结，不能重复提交", e);
        }
        List<Long> attachmentIds = evaluated.getAttachmentIds() == null
                ? List.of() : evaluated.getAttachmentIds();
        completionAttachmentService.replaceAttachments(completion.getId(), attachmentIds);
        LambdaUpdateWrapper<SalesOrder> update = Wrappers.lambdaUpdate();
        update.eq(SalesOrder::getId, order.getId());
        update.set(SalesOrder::getStatus, OrderEnum.Status.COMPLETED.getCode());
        SalesOrder audit = new SalesOrder();
        audit.setVersion(order.getVersion());
        int updated = salesOrderMapper.update(audit, update);
        Assert.isTrue(updated != 1, "order.completion.save-failed", "保存完结结果失败，请刷新后确认");
        return this.detail(order.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalesOrderCompletionVO revisePreview(SalesOrderCompletionVO form) {
        SecurityUtils.requireFinanceRole();
        this.assertReviseAuthority();
        SalesOrder order = salesOrderService.lockOrder(form.getOrderId());
        this.checkCompletedOrder(order);
        purchaseCompletionGate.verifyCompletable(order);
        SalesOrderCompletion completion = this.lockCompletionByOrder(order.getId());
        this.validateRevisable(completion, form.getVersion());
        return this.evaluateRevision(order, completion, form, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalesOrderCompletionVO revise(SalesOrderCompletionVO form) {
        SecurityUtils.requireFinanceRole();
        this.assertReviseAuthority();
        String revisionReason = StringUtils.trimToNull(form.getRevisionReason());
        Assert.isNull(revisionReason, "order.completion.revise-reason-required", "请填写修订原因");
        SalesOrder order = salesOrderService.lockOrder(form.getOrderId());
        this.checkCompletedOrder(order);
        purchaseCompletionGate.verifyCompletable(order);
        SalesOrderCompletion completion = this.lockCompletionByOrder(order.getId());
        this.validateRevisable(completion, form.getVersion());
        Assert.isNull(form.getAccountId(), "order.completion.account-required", "请选择公司入账账户");
        OffsetDateTime settledAt = this.requireSettlementTime(form.getSettledAt());
        CompanyAccount account = companyAccountService.requireUsableInflowAccount(
                form.getAccountId(), form.getAccountVersion(), settledAt, true);
        BigDecimal settlement = this.requireSettlement(form.getSettlementAmount());
        OrderCostSummary oldSummary = salesOrderCostService.summarizeCosts(order.getId());
        salesOrderCostService.resolveRevisionCosts(order.getId(), oldSummary.getCosts(),
                form.getManualCosts());
        String bindingVersion = salesOrderMapper.selectFinanceVersion(order.getId(), account.getId());
        boolean stale = !Objects.equals(form.getPreviewVersion(), bindingVersion);
        Assert.isTrue(stale, "order.completion.preview-changed",
                "来源数据或结算账户已变化，请重新预览修订结果");
        List<Long> oldAttachments = completionAttachmentService.activeAttachmentIds(completion.getId());
        List<Long> targetAttachments = form.getAttachmentIds() == null
                ? completionAttachmentService.validateSettlementAttachments(oldAttachments, oldAttachments)
                : completionAttachmentService.validateSettlementAttachments(
                        form.getAttachmentIds(), oldAttachments);
        SalesOrderChangeSnapshot before = this.completionSnapshot(completion,
                oldSummary.getCosts(), oldAttachments, null);
        if (form.getManualCosts() != null) {
            salesOrderCostService.applyManualCosts(order.getId(), oldSummary.getCosts(),
                    form.getManualCosts());
        }
        OrderCostSummary newSummary = salesOrderCostService.summarizeCosts(order.getId());
        boolean hasAgent = order.getAgentId() != null;
        OrderProfitResult profit = OrderProfitCalculator.calculate(settlement,
                newSummary.getPurchaseCostAmount(), newSummary.getOtherCostAmount(),
                order.getSalespersonCommissionRate(), order.getAgentCommissionShareRate(),
                order.getAgentProfitShareRate(), hasAgent);
        BigDecimal referenceRate = form.getReferenceRate();
        OrderEnum.ReferenceRateSource rateSource;
        if (referenceRate != null) {
            rateSource = OrderEnum.ReferenceRateSource.MANUAL;
        } else {
            referenceRate = SalesOrderCompletionServiceImpl.deriveReferenceRate(settlement,
                    order.getTotalAmount());
            rateSource = referenceRate == null
                    ? OrderEnum.ReferenceRateSource.NOT_APPLICABLE
                    : OrderEnum.ReferenceRateSource.DERIVED;
        }
        String newPreviewVersion = salesOrderMapper.selectFinanceVersion(order.getId(), account.getId());
        Integer oldVersion = completion.getVersion();
        Integer newVersion = oldVersion + 1;
        String settlementRemark = StringUtils.trimToNull(form.getSettlementRemark());
        LambdaUpdateWrapper<SalesOrderCompletion> update = Wrappers.lambdaUpdate();
        update.eq(SalesOrderCompletion::getId, completion.getId());
        update.eq(SalesOrderCompletion::getVersion, oldVersion);
        update.isNotNull(SalesOrderCompletion::getAutoPostAt);
        update.isNull(SalesOrderCompletion::getFundTransactionId);
        update.set(SalesOrderCompletion::getSettlementAmount, settlement);
        update.set(SalesOrderCompletion::getReferenceRate, referenceRate);
        update.set(SalesOrderCompletion::getReferenceRateSource, rateSource.getCode());
        update.set(SalesOrderCompletion::getAccountId, account.getId());
        update.set(SalesOrderCompletion::getAccountVersion, account.getVersion());
        update.set(SalesOrderCompletion::getSettledAt, settledAt);
        update.set(SalesOrderCompletion::getSettlementRemark, settlementRemark);
        update.set(SalesOrderCompletion::getPurchaseCostAmount, newSummary.getPurchaseCostAmount());
        update.set(SalesOrderCompletion::getOtherCostAmount, newSummary.getOtherCostAmount());
        update.set(SalesOrderCompletion::getTotalCostAmount, newSummary.getTotalCostAmount());
        update.set(SalesOrderCompletion::getProfitAmount, profit.getProfitAmount());
        update.set(SalesOrderCompletion::getGrossCommission, profit.getGrossCommission());
        update.set(SalesOrderCompletion::getAgentCommissionShare, profit.getAgentCommissionShare());
        update.set(SalesOrderCompletion::getAgentProfitShare, profit.getAgentProfitShare());
        update.set(SalesOrderCompletion::getSalespersonAmount, profit.getSalespersonAmount());
        update.set(SalesOrderCompletion::getAgentAmount, profit.getAgentAmount());
        update.set(SalesOrderCompletion::getFinalProfitAmount, profit.getFinalProfitAmount());
        update.set(SalesOrderCompletion::getPreviewVersion, newPreviewVersion);
        update.set(SalesOrderCompletion::getVersion, newVersion);
        SalesOrderCompletion audit = new SalesOrderCompletion();
        int updated = super.baseMapper.update(audit, update);
        Assert.isTrue(updated != 1, "order.completion.version-conflict",
                "完结记录已更新，请重新读取后修订");
        completionAttachmentService.replaceAttachments(completion.getId(), targetAttachments);
        SalesOrderCompletion saved = super.baseMapper.selectById(completion.getId());
        SalesOrderChangeSnapshot after = this.completionSnapshot(saved,
                newSummary.getCosts(), targetAttachments, revisionReason);
        changeRecorder.append(order.getId(), OrderEnum.ChangeTarget.COMPLETION,
                saved.getId(), newVersion, OrderEnum.ChangeAction.REVISE, before, after);
        return this.detail(order.getId());
    }

    @Override
    public IPage<OrderCompletionRevisionVO> revisionHistory(Long orderId, Integer pageNum, Integer pageSize) {
        SecurityUtils.requireFinanceRole();
        this.assertHistoryAuthority();
        salesOrderService.requireReadable(orderId);
        LambdaQueryWrapper<SalesOrderChange> query = Wrappers.lambdaQuery();
        query.eq(SalesOrderChange::getOrderId, orderId);
        query.eq(SalesOrderChange::getTargetType, OrderEnum.ChangeTarget.COMPLETION.getCode());
        query.eq(SalesOrderChange::getAction, OrderEnum.ChangeAction.REVISE.getCode());
        query.orderByDesc(SalesOrderChange::getGmtCreate, SalesOrderChange::getId);
        Page<SalesOrderChange> page = new Page<>(pageNum, pageSize);
        Page<SalesOrderChange> result = salesOrderChangeMapper.selectPage(page, query);
        List<OrderCompletionRevisionVO> views = new ArrayList<>();
        Set<Long> fileIds = new HashSet<>();
        Set<Long> userIds = new HashSet<>();
        Set<Long> accountIds = new HashSet<>();
        for (SalesOrderChange change : result.getRecords()) {
            OrderCompletionRevisionVO view = new OrderCompletionRevisionVO();
            view.setId(change.getId());
            view.setOrderId(change.getOrderId());
            view.setCompletionId(change.getTargetId());
            view.setTargetVersion(change.getTargetVersion());
            view.setAction(change.getAction());
            view.setCreateUser(change.getCreateUser());
            view.setOperatorRoleCode(change.getOperatorRoleCode());
            view.setGmtCreate(change.getGmtCreate());
            view.setBeforeData(change.getBeforeData());
            view.setAfterData(change.getAfterData());
            views.add(view);
            if (change.getCreateUser() != null) {
                userIds.add(change.getCreateUser());
            }
            if (change.getBeforeData() != null) {
                if (change.getBeforeData().getAttachmentIds() != null) {
                    fileIds.addAll(change.getBeforeData().getAttachmentIds());
                }
                if (change.getBeforeData().getAccountId() != null) {
                    accountIds.add(change.getBeforeData().getAccountId());
                }
            }
            if (change.getAfterData() != null) {
                if (change.getAfterData().getAttachmentIds() != null) {
                    fileIds.addAll(change.getAfterData().getAttachmentIds());
                }
                if (change.getAfterData().getAccountId() != null) {
                    accountIds.add(change.getAfterData().getAccountId());
                }
            }
        }
        Map<Long, AttachmentVO> files = new HashMap<>();
        for (AttachmentVO file : completionAttachmentService.attachmentViews(new ArrayList<>(fileIds))) {
            files.put(file.getId(), file);
        }
        Map<Long, String> names = this.userNames(userIds);
        Map<Long, Map<Integer, String>> accountTitles = companyAccountService.accountTitleMap(accountIds);
        for (OrderCompletionRevisionVO view : views) {
            view.setBeforeAttachments(this.orderedFiles(view.getBeforeData(), files));
            view.setAfterAttachments(this.orderedFiles(view.getAfterData(), files));
            view.setBeforeAccountTitle(this.resolveAccountTitle(view.getBeforeData(), accountTitles));
            view.setAfterAccountTitle(this.resolveAccountTitle(view.getAfterData(), accountTitles));
            if (view.getCreateUser() != null) {
                view.setCreatorName(names.get(view.getCreateUser()));
            }
        }
        Page<OrderCompletionRevisionVO> viewPage = new Page<>(pageNum, pageSize, result.getTotal());
        viewPage.setRecords(views);
        return viewPage;
    }

    @Override
    public SalesOrderCompletionVO post(OrderPostingVO form) {
        SecurityUtils.requireFinanceRole();
        Assert.isTrue(!SecurityUtils.hasAuthority("finance-manager:sales-order-completion:post"),
                "order.posting.permission-denied", "无权执行订单入账");
        SalesOrder order = salesOrderService.requireReadable(form.getOrderId());
        SalesOrderCompletion completion = this.findByOrder(order.getId());
        Assert.isTrue(completion == null, "order.completion.not-found", "订单尚未完结或完结记录不存在");
        UserPrincipal user = SecurityUtils.getCurrentUser();
        try {
            OrderPostingExecution execution = postingTransactionService.execute(completion.getId(),
                    form.getVersion(), true, user.getId(), user.getRoleCode());
            SalesOrderCompletionVO view = this.toView(order, execution.completion(), true);
            view.setAlreadyPosted(execution.alreadyPosted());
            return view;
        } catch (OrderPostingException e) {
            boolean alreadyPosted = this.isAlreadyPosted(completion.getId());
            if (alreadyPosted) {
                SalesOrderCompletion current = super.baseMapper.selectById(completion.getId());
                SalesOrderCompletionVO view = this.toView(order, current, true);
                view.setAlreadyPosted(true);
                return view;
            }
            if (e.isExecutionFailure()) {
                String reason = this.safeMessage(e, "入账失败，请核对后重试");
                this.recordFailure(completion.getId(), e.getCompletionVersion(),
                        user.getId(), user.getRoleCode(), reason);
            }
            throw e;
        } catch (RuntimeException e) {
            SalesOrderCompletion current = super.baseMapper.selectById(completion.getId());
            if (current != null && current.getFundTransactionId() != null) {
                SalesOrderCompletionVO view = this.toView(order, current, true);
                view.setAlreadyPosted(true);
                return view;
            }
            log.error("订单手动入账失败，完结记录: {}", completion.getId(), e);
            String reason = "入账失败，请核对后重试";
            this.recordFailure(completion.getId(),
                    current == null ? completion.getVersion() : current.getVersion(),
                    user.getId(), user.getRoleCode(), reason);
            throw new BusinessException("order.posting.failed", reason);
        }
    }

    @Override
    public void postDue() {
        OffsetDateTime now = OffsetDateTime.now();
        long cooldown = Math.max(0L, postingProperties.getRetryCooldownSeconds());
        OffsetDateTime retryBefore = now.minusSeconds(cooldown);
        int batchSize = Math.max(1, postingProperties.getBatchSize());
        int maxBatches = Math.max(1, postingProperties.getMaxBatches());
        long afterId = 0L;
        for (int batch = 0; batch < maxBatches; batch++) {
            List<Long> ids = super.baseMapper.selectDuePendingIds(now, retryBefore, afterId, batchSize);
            if (ids.isEmpty()) {
                return;
            }
            for (Long id : ids) {
                this.attemptAuto(id);
                afterId = id;
            }
            if (ids.size() < batchSize) {
                return;
            }
        }
    }

    private void attemptAuto(Long completionId) {
        SalesOrderCompletion snapshot = super.baseMapper.selectById(completionId);
        if (snapshot == null || snapshot.getFundTransactionId() != null) {
            return;
        }
        Authentication previous = SecurityContextHolder.getContext().getAuthentication();
        SecurityContextHolder.clearContext();
        try {
            postingTransactionService.execute(completionId, null, false, null,
                    FinanceEnum.SYSTEM_ROLE_CODE);
        } catch (OrderPostingException e) {
            if (this.isAlreadyPosted(completionId)) {
                return;
            }
            if (e.isExecutionFailure() || e.isAutoLoggable()) {
                String reason = this.safeMessage(e, "自动入账失败，请核对后重试");
                Integer version = e.getCompletionVersion() == null
                        ? snapshot.getVersion() : e.getCompletionVersion();
                this.recordFailure(completionId, version, null,
                        FinanceEnum.SYSTEM_ROLE_CODE, reason);
                log.warn("订单自动入账失败，完结记录: {}，原因: {}", completionId, reason);
            }
        } catch (RuntimeException e) {
            SalesOrderCompletion current = super.baseMapper.selectById(completionId);
            if (current != null && current.getFundTransactionId() != null) {
                return;
            }
            log.error("订单自动入账执行异常，完结记录: {}", completionId, e);
            String reason = "自动入账失败，请核对后重试";
            this.recordFailure(completionId,
                    current == null ? snapshot.getVersion() : current.getVersion(),
                    null, FinanceEnum.SYSTEM_ROLE_CODE, reason);
        } finally {
            if (previous == null) {
                SecurityContextHolder.clearContext();
            } else {
                SecurityContextHolder.getContext().setAuthentication(previous);
            }
        }
    }

    private boolean isAlreadyPosted(Long completionId) {
        SalesOrderCompletion current = super.baseMapper.selectById(completionId);
        return current != null && current.getFundTransactionId() != null;
    }

    private String safeMessage(BusinessException e, String fallback) {
        String message = e.getMessage();
        return message == null || message.isBlank() ? fallback : message;
    }

    private void recordFailure(Long completionId, Integer version, Long userId,
            String roleCode, String reason) {
        try {
            postingFailureService.record(completionId, version, userId, roleCode, reason);
        } catch (RuntimeException e) {
            log.error("记录订单入账失败原因失败，完结记录: {}", completionId, e);
        }
    }

    @Override
    public IPage<SalesOrderPostingFailureVO> postingFailures(Long orderId, Integer pageNum, Integer pageSize) {
        SecurityUtils.requireFinanceRole();
        Assert.isTrue(!SecurityUtils.hasAuthority("finance-manager:sales-order-completion:posting-query"),
                "order.posting.permission-denied", "无权查询订单入账失败记录");
        salesOrderService.requireReadable(orderId);
        SalesOrderCompletion completion = this.findByOrder(orderId);
        Assert.isTrue(completion == null, "order.completion.not-found", "订单尚未完结或完结记录不存在");
        return postingFailureService.listByCompletion(completion.getId(), pageNum, pageSize);
    }

    private SalesOrderCompletionVO evaluateInitial(SalesOrder order, SalesOrderCompletionVO form,
            boolean lockAccount) {
        BigDecimal settlement = this.requireSettlement(form.getSettlementAmount());
        Assert.isNull(form.getAccountId(), "order.completion.account-required", "请选择公司入账账户");
        OffsetDateTime settledAt = this.requireSettlementTime(form.getSettledAt());
        CompanyAccount account = companyAccountService.requireUsableInflowAccount(
                form.getAccountId(), form.getAccountVersion(), settledAt, lockAccount);
        OrderCostSummary costs = salesOrderCostService.summarizeCosts(order.getId());
        boolean hasAgent = order.getAgentId() != null;
        OrderProfitResult profit = OrderProfitCalculator.calculate(settlement,
                costs.getPurchaseCostAmount(), costs.getOtherCostAmount(),
                order.getSalespersonCommissionRate(), order.getAgentCommissionShareRate(),
                order.getAgentProfitShareRate(), hasAgent);
        BigDecimal referenceRate = form.getReferenceRate();
        OrderEnum.ReferenceRateSource rateSource;
        if (referenceRate != null) {
            rateSource = OrderEnum.ReferenceRateSource.MANUAL;
        } else {
            referenceRate = SalesOrderCompletionServiceImpl.deriveReferenceRate(settlement,
                    order.getTotalAmount());
            rateSource = referenceRate == null
                    ? OrderEnum.ReferenceRateSource.NOT_APPLICABLE
                    : OrderEnum.ReferenceRateSource.DERIVED;
        }
        List<Long> attachmentIds = form.getAttachmentIds() == null
                ? List.of()
                : completionAttachmentService.validateSettlementAttachments(
                        form.getAttachmentIds(), List.of());
        String previewVersion = salesOrderMapper.selectFinanceVersion(order.getId(), account.getId());
        SalesOrderCompletionVO result = new SalesOrderCompletionVO();
        result.setOrderId(order.getId());
        result.setOrderAmount(order.getTotalAmount());
        result.setSettlementAmount(settlement);
        result.setReferenceRate(referenceRate);
        result.setReferenceRateSource(rateSource.getCode());
        result.setPurchaseCostAmount(costs.getPurchaseCostAmount());
        result.setOtherCostAmount(costs.getOtherCostAmount());
        result.setTotalCostAmount(costs.getTotalCostAmount());
        result.setProfitAmount(profit.getProfitAmount());
        result.setCommissionBase(profit.getCommissionBase());
        result.setGrossCommission(profit.getGrossCommission());
        result.setAgentCommissionShare(profit.getAgentCommissionShare());
        result.setAgentProfitShare(profit.getAgentProfitShare());
        result.setSalespersonAmount(profit.getSalespersonAmount());
        result.setAgentAmount(profit.getAgentAmount());
        result.setFinalProfitAmount(profit.getFinalProfitAmount());
        result.setAccountId(account.getId());
        result.setAccountVersion(account.getVersion());
        result.setSettledAt(settledAt);
        result.setSettlementRemark(StringUtils.trimToNull(form.getSettlementRemark()));
        result.setPreviewVersion(previewVersion);
        result.setAttachmentIds(attachmentIds);
        result.setAttachments(completionAttachmentService.attachmentViews(attachmentIds));
        result.setCosts(salesOrderCostService.toDisplayViews(costs.getCosts()));
        result.setReferenceDifferenceAmount(this.difference(order, settlement, referenceRate));
        result.setAccountTitle(account.getTitle());
        result.setAccountNo(account.getAccountNo());
        result.setAccountName(account.getAccountName());
        result.setBankName(account.getBankName());
        result.setBranchName(account.getBranchName());
        result.setOrderNumber(order.getOrderNumber());
        result.setCustomerName(order.getCustomerName());
        this.applyMonths(result, OffsetDateTime.now());
        return result;
    }

    private SalesOrderCompletionVO evaluateRevision(SalesOrder order, SalesOrderCompletion completion,
            SalesOrderCompletionVO form, boolean lockAccount) {
        BigDecimal settlement = this.requireSettlement(form.getSettlementAmount());
        Assert.isNull(form.getAccountId(), "order.completion.account-required", "请选择公司入账账户");
        OffsetDateTime settledAt = this.requireSettlementTime(form.getSettledAt());
        CompanyAccount account = companyAccountService.requireUsableInflowAccount(
                form.getAccountId(), form.getAccountVersion(), settledAt, lockAccount);
        OrderCostSummary oldSummary = salesOrderCostService.summarizeCosts(order.getId());
        List<SalesOrderCost> candidateCosts = salesOrderCostService.resolveRevisionCosts(
                order.getId(), oldSummary.getCosts(), form.getManualCosts());
        OrderCostSummary costs = salesOrderCostService.summarize(candidateCosts);
        boolean hasAgent = order.getAgentId() != null;
        OrderProfitResult profit = OrderProfitCalculator.calculate(settlement,
                costs.getPurchaseCostAmount(), costs.getOtherCostAmount(),
                order.getSalespersonCommissionRate(), order.getAgentCommissionShareRate(),
                order.getAgentProfitShareRate(), hasAgent);
        BigDecimal referenceRate = form.getReferenceRate();
        OrderEnum.ReferenceRateSource rateSource;
        if (referenceRate != null) {
            rateSource = OrderEnum.ReferenceRateSource.MANUAL;
        } else {
            referenceRate = SalesOrderCompletionServiceImpl.deriveReferenceRate(settlement,
                    order.getTotalAmount());
            rateSource = referenceRate == null
                    ? OrderEnum.ReferenceRateSource.NOT_APPLICABLE
                    : OrderEnum.ReferenceRateSource.DERIVED;
        }
        List<Long> retained = completionAttachmentService.activeAttachmentIds(completion.getId());
        List<Long> attachmentIds = form.getAttachmentIds() == null
                ? completionAttachmentService.validateSettlementAttachments(retained, retained)
                : completionAttachmentService.validateSettlementAttachments(
                        form.getAttachmentIds(), retained);
        String bindingVersion = salesOrderMapper.selectFinanceVersion(order.getId(), account.getId());
        SalesOrderCompletionVO result = BeanConvertUtils.convert(completion, SalesOrderCompletionVO.class);
        result.setSettlementAmount(settlement);
        result.setReferenceRate(referenceRate);
        result.setReferenceRateSource(rateSource.getCode());
        result.setPurchaseCostAmount(costs.getPurchaseCostAmount());
        result.setOtherCostAmount(costs.getOtherCostAmount());
        result.setTotalCostAmount(costs.getTotalCostAmount());
        result.setProfitAmount(profit.getProfitAmount());
        result.setCommissionBase(profit.getCommissionBase());
        result.setGrossCommission(profit.getGrossCommission());
        result.setAgentCommissionShare(profit.getAgentCommissionShare());
        result.setAgentProfitShare(profit.getAgentProfitShare());
        result.setSalespersonAmount(profit.getSalespersonAmount());
        result.setAgentAmount(profit.getAgentAmount());
        result.setFinalProfitAmount(profit.getFinalProfitAmount());
        result.setAccountId(account.getId());
        result.setAccountVersion(account.getVersion());
        result.setSettledAt(settledAt);
        result.setSettlementRemark(StringUtils.trimToNull(form.getSettlementRemark()));
        result.setPreviewVersion(bindingVersion);
        result.setAttachmentIds(attachmentIds);
        result.setAttachments(completionAttachmentService.attachmentViews(attachmentIds));
        result.setCosts(salesOrderCostService.toDisplayViews(candidateCosts));
        result.setReferenceDifferenceAmount(this.difference(order, settlement, referenceRate));
        result.setAccountTitle(account.getTitle());
        result.setAccountNo(account.getAccountNo());
        result.setAccountName(account.getAccountName());
        result.setBankName(account.getBankName());
        result.setBranchName(account.getBranchName());
        result.setOrderNumber(order.getOrderNumber());
        result.setCustomerName(order.getCustomerName());
        result.setCreatorName(this.userName(completion.getCreateUser()));
        result.setPostingStatus(FinanceEnum.CompletionPostingStatus.PENDING_POSTING.getCode());
        this.applyMonths(result, completion.getGmtCreate());
        return result;
    }

    private void checkCompletable(SalesOrder order) {
        boolean pending = OrderEnum.Status.PENDING_COMPLETION.getCode().equals(order.getStatus());
        Assert.isTrue(!pending, "order.completion.not-pending", "只有待完结订单可以执行财务完结");
        BigDecimal effective = salesOrderPaymentMapper.selectAmountTotal(order.getId(),
                OrderEnum.PaymentStatus.EFFECTIVE.getCode());
        BigDecimal received = effective == null ? BigDecimal.ZERO : effective;
        BigDecimal receivable = order.getTotalAmount().add(order.getTaxAmount());
        boolean unpaid = received.compareTo(receivable) < 0;
        Assert.isTrue(unpaid, "order.completion.payment-unpaid", "原币有效收款尚未达到订单应收，不能完结");
        LambdaQueryWrapper<SalesOrderPayment> query = Wrappers.lambdaQuery();
        query.eq(SalesOrderPayment::getOrderId, order.getId());
        query.eq(SalesOrderPayment::getStatus, OrderEnum.PaymentStatus.PENDING.getCode());
        boolean pendingReview = salesOrderPaymentMapper.exists(query);
        Assert.isTrue(pendingReview, "order.pending-review", "仍有待审核收款，不能完结");
        purchaseCompletionGate.verifyCompletable(order);
    }

    private void checkCompletedOrder(SalesOrder order) {
        boolean completed = OrderEnum.Status.COMPLETED.getCode().equals(order.getStatus());
        Assert.isTrue(!completed, "order.completion.not-completed", "订单尚未正式完结，不能执行此操作");
    }

    private SalesOrderCompletion lockCompletionByOrder(Long orderId) {
        SalesOrderCompletion completion = super.baseMapper.selectByOrderIdForUpdate(orderId);
        Assert.isTrue(completion == null, "order.completion.not-found", "订单完结记录不存在或已删除");
        return completion;
    }

    private void validateRevisable(SalesOrderCompletion completion, Integer expectedVersion) {
        boolean legacy = completion.getAutoPostAt() == null;
        Assert.isTrue(legacy, "order.completion.legacy-locked", "历史完结记录不支持入账前修订");
        boolean posted = completion.getFundTransactionId() != null;
        Assert.isTrue(posted, "order.completion.posted-locked", "订单已入账，财务资料已锁定，不能修订");
        boolean versionConflict = !Objects.equals(completion.getVersion(), expectedVersion);
        Assert.isTrue(versionConflict, "order.completion.version-conflict",
                "完结记录已更新，请重新读取后修订");
    }

    private SalesOrderCompletion findByOrder(Long orderId) {
        LambdaQueryWrapper<SalesOrderCompletion> query = Wrappers.lambdaQuery();
        query.eq(SalesOrderCompletion::getOrderId, orderId);
        return super.baseMapper.selectOne(query);
    }

    private BigDecimal requireSettlement(BigDecimal amount) {
        boolean invalid = amount == null || amount.signum() < 0
                || amount.compareTo(CurrencyEnum.AMOUNT_UPPER_EXCLUSIVE) >= 0
                || amount.stripTrailingZeros().scale() > 2;
        Assert.isTrue(invalid, "order.completion.settlement-invalid",
                "不含税结算金额不能为负，最多两位小数");
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    private OffsetDateTime requireSettlementTime(OffsetDateTime settledAt) {
        Assert.isNull(settledAt, "order.completion.settled-at-required", "请填写实际结算时间");
        OffsetDateTime normalized = FundTimePrecision.toDatabasePrecision(settledAt);
        boolean future = normalized.isAfter(OffsetDateTime.now());
        Assert.isTrue(future, "order.completion.settled-at-future", "实际结算时间不能晚于当前时间");
        return normalized;
    }

    private SalesOrderCompletionVO toView(SalesOrder order, SalesOrderCompletion completion,
            boolean includeCosts) {
        SalesOrderCompletionVO view = BeanConvertUtils.convert(completion, SalesOrderCompletionVO.class);
        view.setOrderAmount(SalesOrderCompletionServiceImpl.two(completion.getOrderAmount()));
        view.setSettlementAmount(SalesOrderCompletionServiceImpl.two(completion.getSettlementAmount()));
        view.setPurchaseCostAmount(SalesOrderCompletionServiceImpl.two(completion.getPurchaseCostAmount()));
        view.setOtherCostAmount(SalesOrderCompletionServiceImpl.two(completion.getOtherCostAmount()));
        view.setTotalCostAmount(SalesOrderCompletionServiceImpl.two(completion.getTotalCostAmount()));
        view.setProfitAmount(SalesOrderCompletionServiceImpl.two(completion.getProfitAmount()));
        view.setGrossCommission(SalesOrderCompletionServiceImpl.six(completion.getGrossCommission()));
        view.setAgentCommissionShare(SalesOrderCompletionServiceImpl.six(completion.getAgentCommissionShare()));
        view.setAgentProfitShare(SalesOrderCompletionServiceImpl.six(completion.getAgentProfitShare()));
        view.setSalespersonAmount(SalesOrderCompletionServiceImpl.two(completion.getSalespersonAmount()));
        view.setAgentAmount(SalesOrderCompletionServiceImpl.two(completion.getAgentAmount()));
        view.setFinalProfitAmount(SalesOrderCompletionServiceImpl.two(completion.getFinalProfitAmount()));
        view.setOrderNumber(order.getOrderNumber());
        view.setCustomerName(order.getCustomerName());
        view.setReferenceDifferenceAmount(this.difference(order, completion.getSettlementAmount(),
                completion.getReferenceRate()));
        FundTransaction transaction = completion.getFundTransactionId() == null
                ? null : fundTransactionMapper.selectById(completion.getFundTransactionId());
        List<Long> userIds = new ArrayList<>();
        if (completion.getCreateUser() != null) {
            userIds.add(completion.getCreateUser());
        }
        if (transaction != null && transaction.getCreateUser() != null) {
            userIds.add(transaction.getCreateUser());
        }
        Map<Long, String> userNames = this.userNames(userIds);
        view.setCreatorName(userNames.get(completion.getCreateUser()));
        if (completion.getProfitAmount() != null) {
            view.setCommissionBase(completion.getProfitAmount().max(BigDecimal.ZERO)
                    .setScale(2, RoundingMode.HALF_UP));
        }
        this.applyMonths(view, completion.getGmtCreate());
        boolean legacy = completion.getAutoPostAt() == null;
        boolean posted = completion.getFundTransactionId() != null;
        view.setPostingStatus(legacy ? FinanceEnum.CompletionPostingStatus.LEGACY.getCode()
                : (posted ? FinanceEnum.CompletionPostingStatus.POSTED.getCode()
                : FinanceEnum.CompletionPostingStatus.PENDING_POSTING.getCode()));
        boolean hasFailure = postingFailureService.existsByCompletion(completion.getId());
        view.setHasPostingFailure(hasFailure);
        LambdaQueryWrapper<SalesOrderChange> revisionQuery = Wrappers.lambdaQuery();
        revisionQuery.eq(SalesOrderChange::getOrderId, completion.getOrderId());
        revisionQuery.eq(SalesOrderChange::getTargetType, OrderEnum.ChangeTarget.COMPLETION.getCode());
        revisionQuery.eq(SalesOrderChange::getTargetId, completion.getId());
        revisionQuery.eq(SalesOrderChange::getAction, OrderEnum.ChangeAction.REVISE.getCode());
        long revisionCount = salesOrderChangeMapper.selectCount(revisionQuery);
        view.setRevisionCount((int) revisionCount);
        if (completion.getFundTransactionId() != null) {
            if (transaction != null) {
                view.setPostedAt(transaction.getPostedAt());
                boolean auto = FinanceEnum.SYSTEM_ROLE_CODE.equals(transaction.getCreateRoleCode());
                view.setPostingSource(auto ? FinanceEnum.PostingSource.AUTO.getCode()
                        : FinanceEnum.PostingSource.MANUAL.getCode());
                boolean fundVisible = SecurityUtils.isFinanceRole()
                        && SecurityUtils.hasAuthority("finance-manager:fund-transaction:query");
                if (!fundVisible) {
                    view.setFundTransactionId(null);
                }
                if (SecurityUtils.isFinanceRole()) {
                    view.setPostedByName(userNames.get(transaction.getCreateUser()));
                }
            }
        }
        boolean finance = SecurityUtils.isFinanceRole();
        boolean pending = !legacy && !posted;
        boolean canPost = finance && pending && SecurityUtils.hasAuthority(
                "finance-manager:sales-order-completion:post");
        boolean canRevise = finance && pending && SecurityUtils.hasAuthority(
                "finance-manager:sales-order-completion:revise");
        view.setCanPost(canPost);
        view.setCanRetryPosting(canPost && hasFailure);
        view.setCanRevise(canRevise);
        if (includeCosts) {
            List<SalesOrderCost> costs = salesOrderCostService.listEffectiveCosts(order.getId());
            view.setCosts(salesOrderCostService.toDisplayViews(costs));
        }
        if (finance) {
            List<Long> attachmentIds = completionAttachmentService.activeAttachmentIds(completion.getId());
            view.setAttachmentIds(attachmentIds);
            view.setAttachments(completionAttachmentService.attachmentViews(attachmentIds));
            CompanyAccountSnapshot account = companyAccountService.snapshot(
                    completion.getAccountId(), completion.getAccountVersion());
            if (account != null) {
                view.setAccountTitle(account.getTitle());
                view.setAccountNo(account.getAccountNo());
                view.setAccountName(account.getAccountName());
                view.setBankName(account.getBankName());
                view.setBranchName(account.getBranchName());
            }
            boolean failureVisible = SecurityUtils.hasAuthority(
                    "finance-manager:sales-order-completion:posting-query");
            if (hasFailure && failureVisible) {
                view.setLastPostingFailure(postingFailureService.latestByCompletion(completion.getId()));
            }
        } else {
            view.setAccountId(null);
            view.setAccountVersion(null);
            view.setSettlementRemark(null);
            view.setAttachmentIds(null);
            view.setAttachments(List.of());
            view.setFundTransactionId(null);
            view.setPostedByName(null);
            view.setLastPostingFailure(null);
            view.setAccountTitle(null);
            view.setAccountNo(null);
            view.setAccountName(null);
            view.setBankName(null);
            view.setBranchName(null);
        }
        return view;
    }

    private void applyMonths(SalesOrderCompletionVO view, OffsetDateTime completionTime) {
        if (completionTime == null) {
            return;
        }
        YearMonth month = YearMonth.from(completionTime.atZoneSameInstant(ZoneId.of("Asia/Taipei")));
        view.setCompletionMonth(month.toString());
        view.setPayoutMonth(month.plusMonths(1).toString());
    }

    private static BigDecimal two(BigDecimal value) {
        return value == null ? null : value.setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal six(BigDecimal value) {
        return value == null ? null : value.setScale(6, RoundingMode.HALF_UP);
    }

    private OrderCompletionBlockerVO blocker(String type, String code, String message,
            Long purchaseOrderId, String purchaseNumber) {
        OrderCompletionBlockerVO blocker = new OrderCompletionBlockerVO();
        blocker.setType(type);
        blocker.setCode(code);
        blocker.setMessage(message);
        blocker.setPurchaseOrderId(purchaseOrderId);
        blocker.setPurchaseNumber(purchaseNumber);
        return blocker;
    }

    /**
     * 构造完结修订前后快照，保存结算、账户版本、凭证顺序、成本来源及计算结果。
     */
    private SalesOrderChangeSnapshot completionSnapshot(SalesOrderCompletion completion,
            List<SalesOrderCost> costs, List<Long> attachmentIds, String revisionReason) {
        SalesOrderChangeSnapshot snapshot = BeanConvertUtils.convert(
                completion, SalesOrderChangeSnapshot.class);
        BigDecimal profitAmount = completion.getProfitAmount();
        BigDecimal commissionBase = profitAmount == null ? null
                : profitAmount.max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        snapshot.setCommissionBase(commissionBase);
        List<CompletionCostSnapshot> costSnapshots = BeanConvertUtils.mapList(
                costs, CompletionCostSnapshot.class);
        return snapshot.asCompletion(attachmentIds == null ? List.of() : attachmentIds,
                costSnapshots, revisionReason);
    }

    private Map<Long, String> userNames(Collection<Long> userIds) {
        List<Long> ids = userIds.stream().filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        Map<Long, String> names = new HashMap<>();
        for (SysUser user : sysUserMapper.selectByIds(ids)) {
            String name = StringUtils.isNotBlank(user.getRealName())
                    ? user.getRealName() : user.getUsername();
            names.put(user.getId(), name);
        }
        return names;
    }

    private String userName(Long userId) {
        if (userId == null) {
            return null;
        }
        return this.userNames(List.of(userId)).get(userId);
    }

    private String resolveAccountTitle(SalesOrderChangeSnapshot snapshot,
            Map<Long, Map<Integer, String>> accountTitles) {
        if (snapshot == null || snapshot.getAccountId() == null) {
            return null;
        }
        Map<Integer, String> byVersion = accountTitles.get(snapshot.getAccountId());
        if (byVersion == null) {
            return null;
        }
        String title = snapshot.getAccountVersion() == null ? null : byVersion.get(snapshot.getAccountVersion());
        return title != null ? title : byVersion.get(null);
    }

    private List<AttachmentVO> orderedFiles(SalesOrderChangeSnapshot snapshot,
            Map<Long, AttachmentVO> files) {
        if (snapshot == null || snapshot.getAttachmentIds() == null) {
            return List.of();
        }
        List<AttachmentVO> result = new ArrayList<>();
        for (Long id : snapshot.getAttachmentIds()) {
            AttachmentVO file = files.get(id);
            if (file != null) {
                result.add(file);
            }
        }
        return result;
    }

    private void assertCreateAuthority() {
        Assert.isTrue(!SecurityUtils.hasAuthority("finance-manager:sales-order-completion:create"),
                "order.completion.permission-denied", "无权执行订单完结操作");
    }

    private void assertReviseAuthority() {
        Assert.isTrue(!SecurityUtils.hasAuthority("finance-manager:sales-order-completion:revise"),
                "order.completion.permission-denied", "无权执行入账前修订");
    }

    private void assertHistoryAuthority() {
        Assert.isTrue(!SecurityUtils.hasAuthority("finance-manager:sales-order-completion:history"),
                "order.completion.permission-denied", "无权查询入账前修订历史");
    }

    /**
     * 总售价大于 0 且推导结果为正时保存六位小数参考汇率，否则记录为不适用。
     */
    static BigDecimal deriveReferenceRate(BigDecimal settlement, BigDecimal totalAmount) {
        if (totalAmount == null || totalAmount.signum() <= 0) {
            return null;
        }
        BigDecimal rate = settlement.divide(totalAmount, 6, RoundingMode.HALF_UP);
        // 数据库要求可保存的参考汇率必须为正，零结算额按不适用记录。
        return rate.signum() > 0 ? rate : null;
    }

    /**
     * 手填参考汇率与手填结算金额可能不完全相符，仅展示差异，不覆盖任何一项。
     */
    private BigDecimal difference(SalesOrder order, BigDecimal settlement, BigDecimal rate) {
        if (rate == null) {
            return null;
        }
        BigDecimal converted = order.getTotalAmount().multiply(rate).setScale(2, RoundingMode.HALF_UP);
        return settlement.subtract(converted);
    }
}
