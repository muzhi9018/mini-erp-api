package com.muzhi.minierp.service.sales.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.muzhi.minierp.entity.finance.FundTransaction;
import com.muzhi.minierp.entity.finance.PaymentOrder;
import com.muzhi.minierp.entity.finance.SalesOrderCompletion;
import com.muzhi.minierp.entity.sales.SalesOrder;
import com.muzhi.minierp.entity.sales.SalesOrderProblem;
import com.muzhi.minierp.entity.sales.SalesOrderProblemChange;
import com.muzhi.minierp.entity.sales.SalesOrderProblemLossItem;
import com.muzhi.minierp.entity.sales.SalesOrderProblemRevision;
import com.muzhi.minierp.entity.system.SysUser;
import com.muzhi.minierp.entity.team.Agent;
import com.muzhi.minierp.entity.team.Salesperson;
import com.muzhi.minierp.enums.DefaultRoleEnum;
import com.muzhi.minierp.enums.FinanceEnum;
import com.muzhi.minierp.enums.PaymentEnum;
import com.muzhi.minierp.enums.ProblemEnum;
import com.muzhi.minierp.enums.PurchaseEnum;
import com.muzhi.minierp.enums.TeamEnum;
import com.muzhi.minierp.mapper.finance.PaymentOrderMapper;
import com.muzhi.minierp.mapper.finance.SalesOrderCompletionMapper;
import com.muzhi.minierp.mapper.sales.SalesOrderMapper;
import com.muzhi.minierp.mapper.sales.SalesOrderProblemMapper;
import com.muzhi.minierp.mapper.sales.SalesOrderProblemRevisionMapper;
import com.muzhi.minierp.mapper.system.SysUserMapper;
import com.muzhi.minierp.mapper.team.AgentMapper;
import com.muzhi.minierp.mapper.team.SalespersonMapper;
import com.muzhi.minierp.model.AgentIdentity;
import com.muzhi.minierp.model.SalespersonIdentity;
import com.muzhi.minierp.model.UserPrincipal;
import com.muzhi.minierp.model.finance.PaymentNetStats;
import com.muzhi.minierp.model.finance.PaymentPosting;
import com.muzhi.minierp.model.sales.OrderProblemMetric;
import com.muzhi.minierp.model.sales.ProblemChangeSnapshot;
import com.muzhi.minierp.model.sales.ProblemOrderLockContext;
import com.muzhi.minierp.model.sales.ProblemPaymentAdjustmentSnapshot;
import com.muzhi.minierp.security.SecurityUtils;
import com.muzhi.minierp.service.finance.IFundPostingService;
import com.muzhi.minierp.service.finance.IFundTransactionAttachmentService;
import com.muzhi.minierp.service.purchase.PurchaseSubmissionHash;
import com.muzhi.minierp.service.sales.ISalesOrderProblemAttachmentService;
import com.muzhi.minierp.service.sales.ISalesOrderProblemChangeService;
import com.muzhi.minierp.service.sales.ISalesOrderProblemLossItemService;
import com.muzhi.minierp.service.sales.ISalesOrderProblemRevisionService;
import com.muzhi.minierp.service.sales.ISalesOrderProblemService;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.finance.FundTransactionVO;
import com.muzhi.minierp.vo.finance.PaymentOrderVO;
import com.muzhi.minierp.vo.sales.CurrencyAmountVO;
import com.muzhi.minierp.vo.sales.ProblemCompensationPaymentVO;
import com.muzhi.minierp.vo.sales.ProblemOrderOptionVO;
import com.muzhi.minierp.vo.sales.SalesOrderProblemActionVO;
import com.muzhi.minierp.vo.sales.SalesOrderProblemChangeVO;
import com.muzhi.minierp.vo.sales.SalesOrderProblemConfirmVO;
import com.muzhi.minierp.vo.sales.SalesOrderProblemLossItemVO;
import com.muzhi.minierp.vo.sales.SalesOrderProblemPaymentsVO;
import com.muzhi.minierp.vo.sales.SalesOrderProblemQueryVO;
import com.muzhi.minierp.vo.sales.SalesOrderProblemRevisionVO;
import com.muzhi.minierp.vo.sales.SalesOrderProblemStatVO;
import com.muzhi.minierp.vo.sales.SalesOrderProblemVO;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * <p>
 * 销售订单问题单管理、人民币损失确认、版本变更、例外扣成与统一赔付安排服务实现。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Service
@RequiredArgsConstructor
public class SalesOrderProblemServiceImpl
        extends ServiceImpl<SalesOrderProblemMapper, SalesOrderProblem>
        implements ISalesOrderProblemService {

    private static final String UPDATE_AUTHORITY = "sales-manager:sales-order-problem:update";

    private static final String CONFIRM_AUTHORITY = "sales-manager:sales-order-problem:confirm";

    private static final String CLOSE_AUTHORITY = "sales-manager:sales-order-problem:close";

    private static final String VOID_AUTHORITY = "sales-manager:sales-order-problem:void";

    private static final String PAYMENT_QUERY_AUTHORITY = "finance-manager:payment-order:query";

    private static final String PAYMENT_EXECUTE_AUTHORITY = "finance-manager:payment-order:execute";

    private static final String LEDGER_QUERY_AUTHORITY = "finance-manager:fund-transaction:query";

    private static final String BALANCE_QUERY_AUTHORITY = "finance-manager:company-account:balance-query";

    private final SalesOrderMapper salesOrderMapper;

    private final SalesOrderCompletionMapper salesOrderCompletionMapper;

    private final SalesOrderProblemRevisionMapper revisionMapper;

    private final PaymentOrderMapper paymentOrderMapper;

    private final SalespersonMapper salespersonMapper;

    private final AgentMapper agentMapper;

    private final SysUserMapper sysUserMapper;

    private final ISalesOrderProblemRevisionService revisionService;

    private final ISalesOrderProblemLossItemService lossItemService;

    private final ISalesOrderProblemAttachmentService attachmentService;

    private final ISalesOrderProblemChangeService changeService;

    private final IFundPostingService fundPostingService;

    private final IFundTransactionAttachmentService fundTransactionAttachmentService;

    @Override
    public IPage<SalesOrderProblemVO> list(SalesOrderProblemQueryVO query, Integer pageNum, Integer pageSize) {
        this.requireUser();
        boolean finance = SecurityUtils.isFinanceRole();
        Long scopeSalespersonId = this.resolveScopeSalespersonId(finance);
        Long scopeAgentId = this.resolveScopeAgentId(finance);
        SalesOrderProblemQueryVO normalized = this.normalizeQuery(query);
        Page<SalesOrderProblem> page = new Page<>(pageNum, pageSize);
        IPage<SalesOrderProblem> result = super.baseMapper.selectProblemPage(page, normalized, finance,
                scopeSalespersonId, scopeAgentId);
        List<SalesOrderProblemVO> views = this.buildListViews(result.getRecords());
        Page<SalesOrderProblemVO> out = new Page<>(page.getCurrent(), page.getSize(), result.getTotal());
        out.setRecords(views);
        return out;
    }

    @Override
    public SalesOrderProblemStatVO stat(SalesOrderProblemQueryVO query) {
        this.requireUser();
        boolean finance = SecurityUtils.isFinanceRole();
        Long scopeSalespersonId = this.resolveScopeSalespersonId(finance);
        Long scopeAgentId = this.resolveScopeAgentId(finance);
        SalesOrderProblemQueryVO normalized = this.normalizeQuery(query);
        SalesOrderProblemStatVO stat = super.baseMapper.selectProblemStat(normalized, finance,
                scopeSalespersonId, scopeAgentId);
        if (stat == null) {
            stat = new SalesOrderProblemStatVO();
            stat.setTotalCount(0L);
            stat.setDraftCount(0L);
            stat.setProcessingCount(0L);
            stat.setClosedCount(0L);
            stat.setVoidedCount(0L);
            stat.setConfirmedLossAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            stat.setNewLossAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            stat.setConfirmedCompensationAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            stat.setPaidCompensationAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            stat.setRemainingCompensationAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        } else {
            stat.setConfirmedLossAmount(this.scale2Zero(stat.getConfirmedLossAmount()));
            stat.setNewLossAmount(this.scale2Zero(stat.getNewLossAmount()));
            stat.setConfirmedCompensationAmount(this.scale2Zero(stat.getConfirmedCompensationAmount()));
            stat.setPaidCompensationAmount(this.scale2Zero(stat.getPaidCompensationAmount()));
            stat.setRemainingCompensationAmount(this.scale2Zero(stat.getRemainingCompensationAmount()));
        }
        List<CurrencyAmountVO> originalByCurrency = super.baseMapper.selectOriginalLossStatByCurrency(
                normalized, finance, scopeSalespersonId, scopeAgentId);
        for (CurrencyAmountVO item : originalByCurrency) {
            item.setAmount(this.scale2Zero(item.getAmount()));
        }
        stat.setOriginalLossByCurrency(originalByCurrency);
        return stat;
    }

    @Override
    public SalesOrderProblemVO detail(Long id) {
        this.requireUser();
        SalesOrderProblem problem = super.baseMapper.selectById(id);
        Assert.isNull(problem, "order.problem.not-found", "问题订单不存在或已删除");
        SalesOrder order = this.requireReadableOrder(problem.getOrderId());
        return this.buildDetailView(problem, order);
    }

    @Override
    public IPage<ProblemOrderOptionVO> orderOptions(ProblemOrderOptionVO query, Integer pageNum, Integer pageSize) {
        this.requireUser();
        boolean finance = SecurityUtils.isFinanceRole();
        Long scopeSalespersonId = this.resolveScopeSalespersonId(finance);
        Long scopeAgentId = this.resolveScopeAgentId(finance);
        if (!finance && scopeSalespersonId == null && scopeAgentId == null) {
            return new Page<>(pageNum, pageSize, 0);
        }
        String keyword = query == null ? null : StringUtils.trimToNull(query.getKeyword());
        Page<SalesOrder> page = new Page<>(pageNum, pageSize);
        super.baseMapper.selectOrderOptionPage(page, query, keyword, scopeAgentId, scopeSalespersonId);
        List<SalesOrder> orders = page.getRecords();
        if (orders.isEmpty()) {
            return new Page<>(pageNum, pageSize, page.getTotal());
        }
        List<Long> orderIds = orders.stream().map(SalesOrder::getId).toList();
        Map<Long, OrderProblemMetric> metricByOrder = this.loadOrderMetrics(orderIds);
        Map<Long, SalesOrderCompletion> completionByOrder = this.loadCompletionsByOrder(orderIds);
        List<ProblemOrderOptionVO> records = new ArrayList<>();
        for (SalesOrder order : orders) {
            ProblemOrderOptionVO option = new ProblemOrderOptionVO();
            option.setId(order.getId());
            option.setOrderNumber(order.getOrderNumber());
            option.setCustomerName(order.getCustomerName());
            option.setContactName(order.getContactName());
            option.setSalespersonId(order.getSalespersonId());
            option.setSalespersonName(order.getSalespersonName());
            option.setAgentId(order.getAgentId());
            option.setAgentName(order.getAgentName());
            option.setCurrency(order.getCurrency());
            option.setStatus(order.getStatus());
            option.setTotalAmount(this.scale2(order.getTotalAmount()));
            option.setTaxAmount(this.scale2(order.getTaxAmount()));
            BigDecimal total = order.getTotalAmount() == null ? BigDecimal.ZERO : order.getTotalAmount();
            BigDecimal tax = order.getTaxAmount() == null ? BigDecimal.ZERO : order.getTaxAmount();
            option.setReceivableAmount(this.scale2(total.add(tax)));
            option.setGmtCreate(order.getGmtCreate());

            OrderProblemMetric metric = metricByOrder.get(order.getId());
            int problemCount = metric == null || metric.getProblemCount() == null ? 0 : metric.getProblemCount();
            BigDecimal effectiveNewLoss = metric == null ? BigDecimal.ZERO
                    : this.scale2Zero(metric.getEffectiveNewLossAmount());
            BigDecimal usedDeduction = metric == null ? BigDecimal.ZERO
                    : this.scale2Zero(metric.getUsedDeductionAmount());
            option.setProblemCount(problemCount);
            option.setEffectiveNewLossAmount(effectiveNewLoss);
            option.setSalesCommissionUsed(usedDeduction);

            SalesOrderCompletion completion = completionByOrder.get(order.getId());
            if (completion != null) {
                boolean legacy = completion.getAutoPostAt() == null;
                boolean posted = completion.getAutoPostAt() != null && completion.getFundTransactionId() != null;
                option.setPostingStatus(legacy ? FinanceEnum.CompletionPostingStatus.LEGACY.getCode()
                        : (posted ? FinanceEnum.CompletionPostingStatus.POSTED.getCode()
                        : FinanceEnum.CompletionPostingStatus.PENDING_POSTING.getCode()));
                if (posted) {
                    BigDecimal finalProfit = this.scale2(completion.getFinalProfitAmount());
                    option.setFinalProfitAmount(finalProfit);
                    if (finalProfit != null) {
                        option.setAdjustedOperatingResult(this.scale2(finalProfit.subtract(effectiveNewLoss)));
                    }
                    BigDecimal salesComm = this.scale2Zero(completion.getSalespersonAmount());
                    option.setSalesCommissionTotal(salesComm);
                    BigDecimal available = salesComm.subtract(usedDeduction);
                    if (available.signum() < 0) {
                        available = BigDecimal.ZERO;
                    }
                    option.setSalesCommissionAvailable(this.scale2(available));
                    option.setSalesCommissionDeductible(available.signum() > 0);
                } else {
                    option.setSalesCommissionAvailable(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
                    option.setSalesCommissionDeductible(false);
                }
            } else {
                option.setSalesCommissionAvailable(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
                option.setSalesCommissionDeductible(false);
            }
            records.add(option);
        }
        Page<ProblemOrderOptionVO> out = new Page<>(pageNum, pageSize, page.getTotal());
        out.setRecords(records);
        return out;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalesOrderProblemVO create(SalesOrderProblemVO form) {
        this.requireWritableActor();
        String hash = this.hashProblemForm("CREATE", form);
        SalesOrderProblemChange existing = changeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null) {
            return this.detail(existing.getProblemId());
        }

        SalesOrder order = salesOrderMapper.selectForUpdate(form.getOrderId());
        Assert.isNull(order, "order.not-found", "原销售订单不存在或已删除");
        this.checkWritableOrderScope(order);

        List<Long> attachmentIds = form.getAttachmentIds() == null ? List.of()
                : attachmentService.validateAttachments(form.getAttachmentIds(), List.of());

        String problemNumber = this.nextProblemNumber();
        boolean submit = Boolean.TRUE.equals(form.getSubmit());
        SalesOrderProblem problem = new SalesOrderProblem();
        problem.setId(IdWorker.getId());
        problem.setProblemNumber(problemNumber);
        problem.setOrderId(order.getId());
        problem.setTitle(form.getTitle().strip());
        problem.setProblemType(StringUtils.trimToNull(form.getProblemType()));
        problem.setDiscoveredDate(form.getDiscoveredDate());
        problem.setDescription(form.getDescription().strip());
        problem.setCause(form.getCause().strip());
        problem.setResolution(StringUtils.trimToNull(form.getResolution()));
        problem.setOriginalLossAmount(this.scale2(form.getOriginalLossAmount()));
        problem.setStatus(submit ? ProblemEnum.Status.PROCESSING.getCode() : ProblemEnum.Status.DRAFT.getCode());
        problem.setVersion(0);
        problem.setIsDeleted(false);
        int inserted = super.baseMapper.insert(problem);
        Assert.isTrue(inserted != 1, "order.problem.save-failed", "保存问题单失败，请重试");

        if (!attachmentIds.isEmpty()) {
            attachmentService.replaceAttachments(problem.getId(), attachmentIds);
        }

        SalesOrderProblemRevision draftRev = null;
        List<SalesOrderProblemLossItem> savedItems = List.of();
        if (this.hasDraftFinancialInput(form)) {
            draftRev = this.saveOrUpdateDraftRevision(order, problem, null, form);
            savedItems = lossItemService.listByRevision(draftRev.getId());
        }

        SalesOrderProblem stored = super.baseMapper.selectById(problem.getId());
        ProblemChangeSnapshot after = this.snapshotProblem(stored, draftRev, savedItems, attachmentIds);
        changeService.append(stored.getId(), stored.getVersion(), draftRev == null ? null : draftRev.getId(),
                submit ? ProblemEnum.ChangeAction.CREATE : ProblemEnum.ChangeAction.CREATE_DRAFT,
                null, after, form.getRequestId(), hash);
        return this.buildDetailView(stored, order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalesOrderProblemVO update(SalesOrderProblemVO form) {
        this.requireWritableActor();
        String hash = this.hashProblemForm("UPDATE", form);
        SalesOrderProblemChange existing = changeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null) {
            return this.detail(existing.getProblemId());
        }

        ProblemOrderLockContext ctx = this.lockProblemChain(form.getId(), form.getOrderId());
        SalesOrderProblem problem = ctx.getProblem();
        SalesOrder oldOrder = ctx.getSalesOrder();
        this.checkWritableOrderScope(oldOrder);
        this.requireExpectedVersion(problem, form.getVersion());
        this.requireEditableStatus(problem);

        SalesOrder targetOrder = oldOrder;
        boolean orderChanged = form.getOrderId() != null && !Objects.equals(form.getOrderId(), problem.getOrderId());
        if (orderChanged) {
            Assert.isTrue(ctx.isEverConfirmed(), "order.problem.order-locked",
                    "首次财务确认后原订单已锁定，不允许更换关联订单");
            targetOrder = salesOrderMapper.selectById(form.getOrderId());
            Assert.isNull(targetOrder, "order.not-found", "原销售订单不存在或已删除");
            this.checkWritableOrderScope(targetOrder);
        }

        if (ctx.isEverConfirmed()) {
            Assert.isTrue(this.hasDraftFinancialInput(form), "order.problem.change-via-revision-required",
                    "已财务确认的问题单调整损失、赔付或扣成决定必须走财务变更流程并填写变更原因");
        }

        List<Long> oldAttachments = attachmentService.activeAttachmentIds(problem.getId());
        SalesOrderProblemRevision oldRev = ctx.getConfirmedRevision() != null
                ? ctx.getConfirmedRevision() : ctx.getDraftRevision();
        List<SalesOrderProblemLossItem> oldItems = oldRev == null
                ? List.of() : lossItemService.listByRevision(oldRev.getId());
        ProblemChangeSnapshot before = this.snapshotProblem(problem, oldRev, oldItems, oldAttachments);

        List<Long> targetAttachments = oldAttachments;
        if (form.getAttachmentIds() != null) {
            targetAttachments = attachmentService.validateAttachments(form.getAttachmentIds(), oldAttachments);
            attachmentService.replaceAttachments(problem.getId(), targetAttachments);
        }

        SalesOrderProblemRevision currentRev = ctx.getConfirmedRevision();
        List<SalesOrderProblemLossItem> currentItems = oldItems;
        if (!ctx.isEverConfirmed()) {
            if (this.hasDraftFinancialInput(form)) {
                currentRev = this.saveOrUpdateDraftRevision(targetOrder, problem, ctx.getDraftRevision(), form);
                currentItems = lossItemService.listByRevision(currentRev.getId());
            } else if (orderChanged && ctx.getDraftRevision() != null) {
                // 换单后如原草稿财务版本存在引用明细，强制清空并由新订单重新确认避免跨单引用。
                SalesOrderProblemRevision draft = ctx.getDraftRevision();
                if (draft.getDeductionSalespersonId() != null) {
                    draft.setDeductionSalespersonId(targetOrder.getSalespersonId());
                    int updatedRev = revisionMapper.updateById(draft);
                    Assert.isTrue(updatedRev != 1, "order.problem.revision-version-conflict", "财务版本已更新，请刷新后重试");
                }
                List<SalesOrderProblemLossItem> existingDraftItems = lossItemService.listByRevision(draft.getId());
                if (!existingDraftItems.isEmpty()) {
                    List<SalesOrderProblemLossItemVO> converted = BeanConvertUtils.mapList(
                            existingDraftItems, SalesOrderProblemLossItemVO.class);
                    lossItemService.validateAndCalculateNewLoss(targetOrder.getId(), problem.getId(), converted,
                            draft.getLossAmount(), draft.getNewLossAmount(), false);
                }
                currentRev = draft;
                currentItems = existingDraftItems;
            }
        }

        LambdaUpdateWrapper<SalesOrderProblem> update = Wrappers.lambdaUpdate();
        update.eq(SalesOrderProblem::getId, problem.getId());
        update.set(SalesOrderProblem::getOrderId, targetOrder.getId());
        update.set(SalesOrderProblem::getTitle, form.getTitle().strip());
        update.set(SalesOrderProblem::getProblemType, StringUtils.trimToNull(form.getProblemType()));
        update.set(SalesOrderProblem::getDiscoveredDate, form.getDiscoveredDate());
        update.set(SalesOrderProblem::getDescription, form.getDescription().strip());
        update.set(SalesOrderProblem::getCause, form.getCause().strip());
        update.set(SalesOrderProblem::getResolution, StringUtils.trimToNull(form.getResolution()));
        update.set(SalesOrderProblem::getOriginalLossAmount, this.scale2(form.getOriginalLossAmount()));
        SalesOrderProblem patch = new SalesOrderProblem();
        patch.setVersion(problem.getVersion());
        int updated = super.baseMapper.update(patch, update);
        Assert.isTrue(updated != 1, "order.problem.version-conflict", "问题单已更新，请刷新后确认");

        SalesOrderProblem saved = super.baseMapper.selectById(problem.getId());
        ProblemChangeSnapshot after = this.snapshotProblem(saved, currentRev, currentItems, targetAttachments);
        changeService.append(saved.getId(), saved.getVersion(), currentRev == null ? null : currentRev.getId(),
                ProblemEnum.ChangeAction.UPDATE, before, after, form.getRequestId(), hash);
        return this.buildDetailView(saved, targetOrder);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalesOrderProblemVO startProcessing(SalesOrderProblemActionVO form) {
        this.requireWritableActor();
        String hash = PurchaseSubmissionHash.hash(Arrays.asList("START", form.getId(), form.getVersion()));
        SalesOrderProblemChange existing = changeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null) {
            return this.detail(existing.getProblemId());
        }

        ProblemOrderLockContext ctx = this.lockProblemChain(form.getId());
        SalesOrderProblem problem = ctx.getProblem();
        this.checkWritableOrderScope(ctx.getSalesOrder());
        this.requireExpectedVersion(problem, form.getVersion());
        boolean isDraft = ProblemEnum.Status.DRAFT.getCode().equals(problem.getStatus());
        Assert.isTrue(!isDraft, "order.problem.not-draft", "只有草稿状态的问题单可以开始处理");

        List<Long> attachments = attachmentService.activeAttachmentIds(problem.getId());
        ProblemChangeSnapshot before = this.snapshotProblem(problem, ctx.getDraftRevision(), List.of(), attachments);

        problem.setStatus(ProblemEnum.Status.PROCESSING.getCode());
        int updated = super.baseMapper.updateById(problem);
        Assert.isTrue(updated != 1, "order.problem.version-conflict", "问题单已更新，请刷新后确认");

        SalesOrderProblem saved = super.baseMapper.selectById(problem.getId());
        ProblemChangeSnapshot after = this.snapshotProblem(saved, ctx.getDraftRevision(), List.of(), attachments);
        changeService.append(saved.getId(), saved.getVersion(),
                ctx.getDraftRevision() == null ? null : ctx.getDraftRevision().getId(),
                ProblemEnum.ChangeAction.START_PROCESSING, before, after, form.getRequestId(), hash);
        return this.buildDetailView(saved, ctx.getSalesOrder());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalesOrderProblemVO supplement(SalesOrderProblemVO form) {
        this.requireWritableActor();
        String hash = PurchaseSubmissionHash.hash(Arrays.asList("SUPPLEMENT", form.getId(), form.getVersion(),
                StringUtils.trimToNull(form.getResolution()), form.getAttachmentIds()));
        SalesOrderProblemChange existing = changeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null) {
            return this.detail(existing.getProblemId());
        }

        ProblemOrderLockContext ctx = this.lockProblemChain(form.getId());
        SalesOrderProblem problem = ctx.getProblem();
        this.checkWritableOrderScope(ctx.getSalesOrder());
        this.requireExpectedVersion(problem, form.getVersion());
        this.requireEditableStatus(problem);

        List<Long> oldAttachments = attachmentService.activeAttachmentIds(problem.getId());
        ProblemChangeSnapshot before = this.snapshotProblem(problem, ctx.getConfirmedRevision(), List.of(), oldAttachments);

        List<Long> targetAttachments = oldAttachments;
        if (form.getAttachmentIds() != null) {
            targetAttachments = attachmentService.validateAttachments(form.getAttachmentIds(), oldAttachments);
            attachmentService.replaceAttachments(problem.getId(), targetAttachments);
        }
        LambdaUpdateWrapper<SalesOrderProblem> update = Wrappers.lambdaUpdate();
        update.eq(SalesOrderProblem::getId, problem.getId());
        if (form.getResolution() != null) {
            update.set(SalesOrderProblem::getResolution, StringUtils.trimToNull(form.getResolution()));
        }
        SalesOrderProblem patch = new SalesOrderProblem();
        patch.setVersion(problem.getVersion());
        int updated = super.baseMapper.update(patch, update);
        Assert.isTrue(updated != 1, "order.problem.version-conflict", "问题单已更新，请刷新后确认");

        SalesOrderProblem saved = super.baseMapper.selectById(problem.getId());
        ProblemChangeSnapshot after = this.snapshotProblem(saved, ctx.getConfirmedRevision(), List.of(), targetAttachments);
        changeService.append(saved.getId(), saved.getVersion(),
                ctx.getConfirmedRevision() == null ? null : ctx.getConfirmedRevision().getId(),
                ProblemEnum.ChangeAction.SUPPLEMENT_RESOLUTION, before, after, form.getRequestId(), hash);
        return this.buildDetailView(saved, ctx.getSalesOrder());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalesOrderProblemVO confirm(SalesOrderProblemConfirmVO form) {
        SecurityUtils.requireFinanceRole();
        UserPrincipal user = this.requireUser();
        String hash = this.hashConfirmForm("CONFIRM", form);
        SalesOrderProblemChange existing = changeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null) {
            return this.detail(existing.getProblemId());
        }

        ProblemOrderLockContext ctx = this.lockProblemChain(form.getId());
        SalesOrderProblem problem = ctx.getProblem();
        SalesOrder order = ctx.getSalesOrder();
        this.requireExpectedVersion(problem, form.getVersion());
        this.requireEditableStatus(problem);
        Assert.isTrue(ctx.getConfirmedRevision() != null, "order.problem.already-confirmed",
                "该问题单已完成财务确认，修改方案请提交财务变更后重新确认");

        BigDecimal lossAmount = this.scale2(form.getLossAmount());
        BigDecimal compensationAmount = this.scale2Zero(form.getCompensationAmount());
        BigDecimal deductionAmount = this.scale2Zero(form.getDeductionAmount());
        BigDecimal newLossAmount = lossItemService.validateAndCalculateNewLoss(
                order.getId(), problem.getId(), form.getLossItems(), lossAmount, form.getNewLossAmount(), true);
        lossItemService.validateCompensationSources(order.getId(), problem.getId(), form.getLossItems(),
                newLossAmount, compensationAmount, ctx.totalPaymentOccupied());
        this.validateDeductionEligibility(order, problem.getId(), deductionAmount, lossAmount);

        List<Long> attachments = attachmentService.activeAttachmentIds(problem.getId());
        SalesOrderProblemRevision existingDraft = ctx.getDraftRevision();
        List<SalesOrderProblemLossItem> oldItems = existingDraft == null
                ? List.of() : lossItemService.listByRevision(existingDraft.getId());
        ProblemChangeSnapshot before = this.snapshotProblem(problem, existingDraft, oldItems, attachments);

        OffsetDateTime now = OffsetDateTime.now();
        SalesOrderProblemRevision targetRev;
        if (existingDraft != null) {
            if (form.getDraftRevisionVersion() != null) {
                boolean stale = !Objects.equals(existingDraft.getVersion(), form.getDraftRevisionVersion());
                Assert.isTrue(stale, "order.problem.revision-version-conflict", "待确认财务版本已更新，请刷新后确认");
            }
            this.applyRevisionFinancials(existingDraft, order, lossAmount, newLossAmount, form.getLossRemark(),
                    compensationAmount, form.getCompensationRemark(), deductionAmount,
                    form.getDeductionReason(), form.getDeductionBasis());
            existingDraft.setStatus(ProblemEnum.RevisionStatus.CONFIRMED.getCode());
            existingDraft.setConfirmedBy(user.getId());
            existingDraft.setConfirmRoleCode(user.getRoleCode());
            existingDraft.setConfirmedAt(now);
            this.updateRevisionWithNullableFields(existingDraft);
            targetRev = revisionMapper.selectById(existingDraft.getId());
        } else {
            SalesOrderProblemRevision rev = new SalesOrderProblemRevision();
            rev.setId(IdWorker.getId());
            rev.setProblemId(problem.getId());
            rev.setPreviousRevisionId(null);
            rev.setChangeReason(null);
            rev.setStatus(ProblemEnum.RevisionStatus.CONFIRMED.getCode());
            this.applyRevisionFinancials(rev, order, lossAmount, newLossAmount, form.getLossRemark(),
                    compensationAmount, form.getCompensationRemark(), deductionAmount,
                    form.getDeductionReason(), form.getDeductionBasis());
            rev.setConfirmedBy(user.getId());
            rev.setConfirmRoleCode(user.getRoleCode());
            rev.setConfirmedAt(now);
            rev.setVersion(0);
            rev.setIsDeleted(false);
            int insertedRev = revisionMapper.insert(rev);
            Assert.isTrue(insertedRev != 1, "order.problem.save-failed", "保存财务确认版本失败，请重试");
            targetRev = revisionMapper.selectById(rev.getId());
        }
        List<SalesOrderProblemLossItem> savedItems = lossItemService.replaceItems(targetRev.getId(), form.getLossItems());

        if (ProblemEnum.Status.DRAFT.getCode().equals(problem.getStatus())) {
            problem.setStatus(ProblemEnum.Status.PROCESSING.getCode());
        }
        SalesOrderProblem saved = this.bumpProblemVersion(problem);
        ProblemChangeSnapshot after = this.snapshotProblem(saved, targetRev, savedItems, attachments);
        after.setFinanceConfirmStatus(ProblemEnum.FinanceConfirmStatus.CONFIRMED.getCode());
        changeService.append(saved.getId(), saved.getVersion(), targetRev.getId(),
                ProblemEnum.ChangeAction.CONFIRM, before, after, form.getRequestId(), hash);
        return this.buildDetailView(saved, order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalesOrderProblemVO submitChange(SalesOrderProblemConfirmVO form) {
        SecurityUtils.requireFinanceRole();
        this.requireUser();
        String hash = this.hashConfirmForm("SUBMIT_CHANGE", form);
        SalesOrderProblemChange existing = changeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null) {
            return this.detail(existing.getProblemId());
        }

        ProblemOrderLockContext ctx = this.lockProblemChain(form.getId());
        SalesOrderProblem problem = ctx.getProblem();
        SalesOrder order = ctx.getSalesOrder();
        this.requireExpectedVersion(problem, form.getVersion());
        boolean processing = ProblemEnum.Status.PROCESSING.getCode().equals(problem.getStatus());
        Assert.isTrue(!processing, "order.problem.not-processing", "只有处理中的问题单可以提交财务变更");

        SalesOrderProblemRevision confirmed = ctx.getConfirmedRevision();
        Assert.isNull(confirmed, "order.problem.not-confirmed", "该问题单尚未完成首次财务确认");
        if (form.getConfirmedRevisionVersion() != null) {
            boolean stale = !Objects.equals(confirmed.getVersion(), form.getConfirmedRevisionVersion());
            Assert.isTrue(stale, "order.problem.revision-version-conflict", "当前生效财务版本已更新，请刷新后确认");
        }
        Assert.isTrue(ctx.hasAnyUnknownPayment(), "order.problem.unknown-payment-pending",
                "存在银行结果待核对的赔付交易，请先核实原交易后再变更方案");

        BigDecimal lossAmount = this.scale2(form.getLossAmount());
        BigDecimal compensationAmount = this.scale2Zero(form.getCompensationAmount());
        BigDecimal deductionAmount = this.scale2Zero(form.getDeductionAmount());
        BigDecimal netPaid = ctx.totalNetPaid();
        boolean belowPaid = compensationAmount.compareTo(netPaid) < 0;
        Assert.isTrue(belowPaid, "order.problem.compensation-below-paid",
                "确认赔付总额不能低于当前有效已付净额 {0}", netPaid.setScale(2, RoundingMode.HALF_UP));

        BigDecimal newLossAmount = lossItemService.validateAndCalculateNewLoss(
                order.getId(), problem.getId(), form.getLossItems(), lossAmount, form.getNewLossAmount(), true);
        lossItemService.validateAndMapReferencedItemsForChange(problem.getId(), confirmed.getId(), form.getLossItems());
        this.validateCompensationReductionPlan(ctx, compensationAmount);
        lossItemService.validateCompensationSources(order.getId(), problem.getId(), form.getLossItems(),
                newLossAmount, compensationAmount, netPaid);
        this.validateDeductionEligibility(order, problem.getId(), deductionAmount, lossAmount);

        List<Long> attachments = attachmentService.activeAttachmentIds(problem.getId());
        List<SalesOrderProblemLossItem> confirmedItems = lossItemService.listByRevision(confirmed.getId());
        ProblemChangeSnapshot before = this.snapshotProblem(problem, confirmed, confirmedItems, attachments);

        SalesOrderProblemRevision draft = ctx.getDraftRevision();
        SalesOrderProblemRevision targetDraft;
        if (draft != null) {
            if (form.getDraftRevisionVersion() != null) {
                boolean stale = !Objects.equals(draft.getVersion(), form.getDraftRevisionVersion());
                Assert.isTrue(stale, "order.problem.revision-version-conflict", "待确认变更版本已更新，请刷新后确认");
            }
            draft.setPreviousRevisionId(confirmed.getId());
            draft.setChangeReason(form.getChangeReason().strip());
            this.applyRevisionFinancials(draft, order, lossAmount, newLossAmount, form.getLossRemark(),
                    compensationAmount, form.getCompensationRemark(), deductionAmount,
                    form.getDeductionReason(), form.getDeductionBasis());
            this.updateRevisionWithNullableFields(draft);
            targetDraft = revisionMapper.selectById(draft.getId());
        } else {
            SalesOrderProblemRevision newDraft = new SalesOrderProblemRevision();
            newDraft.setId(IdWorker.getId());
            newDraft.setProblemId(problem.getId());
            newDraft.setPreviousRevisionId(confirmed.getId());
            newDraft.setChangeReason(form.getChangeReason().strip());
            newDraft.setStatus(ProblemEnum.RevisionStatus.DRAFT.getCode());
            this.applyRevisionFinancials(newDraft, order, lossAmount, newLossAmount, form.getLossRemark(),
                    compensationAmount, form.getCompensationRemark(), deductionAmount,
                    form.getDeductionReason(), form.getDeductionBasis());
            newDraft.setVersion(0);
            newDraft.setIsDeleted(false);
            int insertedRev = revisionMapper.insert(newDraft);
            Assert.isTrue(insertedRev != 1, "order.problem.save-failed", "保存待确认财务变更失败，请重试");
            targetDraft = revisionMapper.selectById(newDraft.getId());
        }
        List<SalesOrderProblemLossItem> draftItems = lossItemService.replaceItems(targetDraft.getId(), form.getLossItems());

        SalesOrderProblem saved = this.bumpProblemVersion(problem);
        ProblemChangeSnapshot after = this.snapshotProblem(saved, targetDraft, draftItems, attachments);
        after.setFinanceConfirmStatus(ProblemEnum.FinanceConfirmStatus.CHANGE_PENDING.getCode());
        after.setReason(form.getChangeReason().strip());
        after.setLossDelta(this.scale2(lossAmount.subtract(confirmed.getLossAmount())));
        after.setNewLossDelta(this.scale2(newLossAmount.subtract(confirmed.getNewLossAmount())));
        after.setCompensationDelta(this.scale2(compensationAmount.subtract(confirmed.getCompensationAmount())));
        after.setDeductionDelta(this.scale2(deductionAmount.subtract(confirmed.getDeductionAmount())));
        changeService.append(saved.getId(), saved.getVersion(), targetDraft.getId(),
                ProblemEnum.ChangeAction.SUBMIT_CHANGE, before, after, form.getRequestId(), hash);
        return this.buildDetailView(saved, order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalesOrderProblemVO reconfirm(SalesOrderProblemActionVO form) {
        SecurityUtils.requireFinanceRole();
        UserPrincipal user = this.requireUser();
        String hash = PurchaseSubmissionHash.hash(Arrays.asList("RECONFIRM", form.getId(), form.getVersion(),
                form.getDraftRevisionId(), form.getDraftRevisionVersion(), form.getConfirmedRevisionVersion()));
        SalesOrderProblemChange existing = changeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null) {
            return this.detail(existing.getProblemId());
        }

        ProblemOrderLockContext ctx = this.lockProblemChain(form.getId());
        SalesOrderProblem problem = ctx.getProblem();
        SalesOrder order = ctx.getSalesOrder();
        this.requireExpectedVersion(problem, form.getVersion());
        boolean processing = ProblemEnum.Status.PROCESSING.getCode().equals(problem.getStatus());
        Assert.isTrue(!processing, "order.problem.not-processing", "只有处理中的问题单可以重新确认财务变更");

        SalesOrderProblemRevision confirmed = ctx.getConfirmedRevision();
        SalesOrderProblemRevision draft = ctx.getDraftRevision();
        Assert.isNull(confirmed, "order.problem.not-confirmed", "该问题单尚未完成首次财务确认");
        Assert.isNull(draft, "order.problem.no-pending-change", "当前不存在待确认的财务变更版本");
        if (form.getDraftRevisionId() != null) {
            Assert.isTrue(!Objects.equals(draft.getId(), form.getDraftRevisionId()),
                    "order.problem.revision-version-conflict", "待确认财务变更版本已变化，请刷新后确认");
        }
        if (form.getDraftRevisionVersion() != null) {
            Assert.isTrue(!Objects.equals(draft.getVersion(), form.getDraftRevisionVersion()),
                    "order.problem.revision-version-conflict", "待确认财务变更版本已更新，请刷新后确认");
        }
        if (form.getConfirmedRevisionVersion() != null) {
            Assert.isTrue(!Objects.equals(confirmed.getVersion(), form.getConfirmedRevisionVersion()),
                    "order.problem.revision-version-conflict", "当前生效财务版本已更新，请刷新后确认");
        }
        Assert.isTrue(ctx.hasAnyUnknownPayment(), "order.problem.unknown-payment-pending",
                "存在银行结果待核对的赔付交易，请先核实原交易后再重新确认");

        BigDecimal netPaid = ctx.totalNetPaid();
        boolean belowPaid = draft.getCompensationAmount().compareTo(netPaid) < 0;
        Assert.isTrue(belowPaid, "order.problem.compensation-below-paid",
                "确认赔付总额不能低于当前有效已付净额 {0}", netPaid.setScale(2, RoundingMode.HALF_UP));

        List<SalesOrderProblemLossItem> draftItems = lossItemService.listByRevision(draft.getId());
        List<SalesOrderProblemLossItemVO> draftItemViews = BeanConvertUtils.mapList(
                draftItems, SalesOrderProblemLossItemVO.class);
        lossItemService.validateAndCalculateNewLoss(order.getId(), problem.getId(), draftItemViews,
                draft.getLossAmount(), draft.getNewLossAmount(), true);
        lossItemService.validateAndMapReferencedItemsForChange(problem.getId(), confirmed.getId(), draftItemViews);
        lossItemService.validateCompensationSources(order.getId(), problem.getId(), draftItemViews,
                draft.getNewLossAmount(), draft.getCompensationAmount(), netPaid);
        this.validateDeductionEligibility(order, problem.getId(), draft.getDeductionAmount(), draft.getLossAmount());

        List<PaymentOrder> voidCandidates = new ArrayList<>();
        Map<PaymentOrder, BigDecimal> adjustCandidates = new LinkedHashMap<>();
        this.buildCompensationReductionPlan(ctx, draft.getCompensationAmount(), voidCandidates, adjustCandidates);

        List<Long> voidedPaymentIds = new ArrayList<>();
        for (PaymentOrder payment : voidCandidates) {
            this.voidPaymentOrder(payment);
            voidedPaymentIds.add(payment.getId());
        }
        List<ProblemPaymentAdjustmentSnapshot> adjustedPayments = new ArrayList<>();
        for (Map.Entry<PaymentOrder, BigDecimal> entry : adjustCandidates.entrySet()) {
            PaymentOrder payment = entry.getKey();
            BigDecimal newAmount = entry.getValue();
            PaymentOrder refreshedPayment = this.reducePaymentOrderAmount(payment, newAmount);
            ProblemPaymentAdjustmentSnapshot adj = new ProblemPaymentAdjustmentSnapshot();
            adj.setPaymentOrderId(payment.getId());
            adj.setPaymentNumber(payment.getPaymentNumber());
            adj.setBeforeVersion(payment.getVersion());
            adj.setAfterVersion(refreshedPayment.getVersion());
            adj.setBeforeAmount(this.scale2(payment.getAmount()));
            adj.setAfterAmount(this.scale2(refreshedPayment.getAmount()));
            adj.setPaymentNetPaid(this.scale2(ctx.netPaidOf(payment.getId())));
            adjustedPayments.add(adj);
        }

        List<Long> attachments = attachmentService.activeAttachmentIds(problem.getId());
        List<SalesOrderProblemLossItem> oldItems = lossItemService.listByRevision(confirmed.getId());
        ProblemChangeSnapshot before = this.snapshotProblem(problem, confirmed, oldItems, attachments);

        // 先将原生效版本置为 SUPERSEDED，再将待确认版本置为 CONFIRMED，遵守唯一有效版本索引。
        confirmed.setStatus(ProblemEnum.RevisionStatus.SUPERSEDED.getCode());
        int supersededUpdated = revisionMapper.updateById(confirmed);
        Assert.isTrue(supersededUpdated != 1, "order.problem.revision-version-conflict", "原生效版本已更新，请刷新后确认");

        OffsetDateTime now = OffsetDateTime.now();
        draft.setStatus(ProblemEnum.RevisionStatus.CONFIRMED.getCode());
        draft.setConfirmedBy(user.getId());
        draft.setConfirmRoleCode(user.getRoleCode());
        draft.setConfirmedAt(now);
        int confirmedUpdated = revisionMapper.updateById(draft);
        Assert.isTrue(confirmedUpdated != 1, "order.problem.revision-version-conflict", "待确认版本已更新，请刷新后确认");

        // 将同订单其他有效问题单对旧版本明细的引用重绑定至新生效版本对应明细，避免悬空指向 SUPERSEDED。
        lossItemService.rebindReferencedItemsOnReconfirm(order.getId(), problem.getId(), confirmed.getId(), draftItems);

        SalesOrderProblemRevision newConfirmed = revisionMapper.selectById(draft.getId());
        SalesOrderProblem saved = this.bumpProblemVersion(problem);

        ProblemChangeSnapshot after = this.snapshotProblem(saved, newConfirmed, draftItems, attachments);
        after.setFinanceConfirmStatus(ProblemEnum.FinanceConfirmStatus.CONFIRMED.getCode());
        after.setReason(newConfirmed.getChangeReason());
        after.setLossDelta(this.scale2(newConfirmed.getLossAmount().subtract(confirmed.getLossAmount())));
        after.setNewLossDelta(this.scale2(newConfirmed.getNewLossAmount().subtract(confirmed.getNewLossAmount())));
        after.setCompensationDelta(this.scale2(
                newConfirmed.getCompensationAmount().subtract(confirmed.getCompensationAmount())));
        after.setDeductionDelta(this.scale2(
                newConfirmed.getDeductionAmount().subtract(confirmed.getDeductionAmount())));
        if (!voidedPaymentIds.isEmpty()) {
            after.setVoidedPaymentIds(voidedPaymentIds);
        }
        if (!adjustedPayments.isEmpty()) {
            after.setAdjustedPayments(adjustedPayments);
        }
        changeService.append(saved.getId(), saved.getVersion(), newConfirmed.getId(),
                ProblemEnum.ChangeAction.RECONFIRM, before, after, form.getRequestId(), hash);
        return this.buildDetailView(saved, order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalesOrderProblemVO close(SalesOrderProblemActionVO form) {
        this.requireWritableActor();
        String hash = PurchaseSubmissionHash.hash(Arrays.asList("CLOSE", form.getId(), form.getVersion()));
        SalesOrderProblemChange existing = changeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null) {
            return this.detail(existing.getProblemId());
        }

        ProblemOrderLockContext ctx = this.lockProblemChain(form.getId());
        SalesOrderProblem problem = ctx.getProblem();
        this.checkWritableOrderScope(ctx.getSalesOrder());
        this.requireExpectedVersion(problem, form.getVersion());
        boolean processing = ProblemEnum.Status.PROCESSING.getCode().equals(problem.getStatus());
        Assert.isTrue(!processing, "order.problem.not-processing", "只有处理中的问题单可以关闭");
        Assert.isTrue(StringUtils.isBlank(problem.getResolution()), "order.problem.resolution-required",
                "关闭问题单前必须填写完整的处理说明");
        Assert.isNull(ctx.getConfirmedRevision(), "order.problem.not-confirmed",
                "关闭问题单前必须完成财务损失确认");
        Assert.isTrue(ctx.getDraftRevision() != null, "order.problem.change-pending",
                "存在未确认的财务变更，请先重新确认后再关闭");
        Assert.isTrue(ctx.hasAnyUnknownPayment(), "order.problem.unknown-payment-pending",
                "存在银行结果待核对的赔付交易，请先核实原交易后再关闭");
        BigDecimal confirmedComp = ctx.getConfirmedRevision().getCompensationAmount();
        if (confirmedComp.signum() > 0) {
            boolean unsettled = ctx.totalNetPaid().compareTo(confirmedComp) < 0;
            Assert.isTrue(unsettled, "order.problem.compensation-unsettled",
                    "赔付尚未全部结清，不能关闭问题单");
        }
        boolean pendingDeduction = ctx.getConfirmedRevision().getDeductionAmount() != null
                && ctx.getConfirmedRevision().getDeductionAmount().signum() > 0;
        Assert.isTrue(pendingDeduction, "order.problem.deduction-pending",
                "存在尚未处理的例外扣销售提成决定，当前不能关闭问题单");

        List<Long> attachments = attachmentService.activeAttachmentIds(problem.getId());
        ProblemChangeSnapshot before = this.snapshotProblem(problem, ctx.getConfirmedRevision(), List.of(), attachments);

        problem.setStatus(ProblemEnum.Status.CLOSED.getCode());
        int updated = super.baseMapper.updateById(problem);
        Assert.isTrue(updated != 1, "order.problem.version-conflict", "问题单已更新，请刷新后确认");

        SalesOrderProblem saved = super.baseMapper.selectById(problem.getId());
        ProblemChangeSnapshot after = this.snapshotProblem(saved, ctx.getConfirmedRevision(), List.of(), attachments);
        after.setProblemNetPaid(this.scale2(ctx.totalNetPaid()));
        changeService.append(saved.getId(), saved.getVersion(), ctx.getConfirmedRevision().getId(),
                ProblemEnum.ChangeAction.CLOSE, before, after, form.getRequestId(), hash);
        return this.buildDetailView(saved, ctx.getSalesOrder());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalesOrderProblemVO voidProblem(SalesOrderProblemActionVO form) {
        this.requireWritableActor();
        String hash = PurchaseSubmissionHash.hash(Arrays.asList("VOID", form.getId(), form.getVersion(),
                form.getReason().strip()));
        SalesOrderProblemChange existing = changeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null) {
            return this.detail(existing.getProblemId());
        }

        ProblemOrderLockContext ctx = this.lockProblemChain(form.getId());
        SalesOrderProblem problem = ctx.getProblem();
        this.checkWritableOrderScope(ctx.getSalesOrder());
        this.requireExpectedVersion(problem, form.getVersion());
        Assert.isTrue(ProblemEnum.Status.CLOSED.getCode().equals(problem.getStatus()),
                "order.problem.closed-cannot-void", "已关闭的问题单不能作废");
        Assert.isTrue(ProblemEnum.Status.VOIDED.getCode().equals(problem.getStatus()),
                "order.problem.already-voided", "该问题单已作废");
        if (ctx.isEverConfirmed()) {
            SecurityUtils.requireFinanceRole();
        }
        Assert.isTrue(ctx.hasAnyUnknownPayment(), "order.problem.unknown-payment-pending",
                "存在银行结果待核对的赔付交易，请先核实原交易");
        Assert.isTrue(ctx.hasEverPostedPayment(), "order.problem.void-has-payment",
                "该问题单已产生真实赔付实付事实，禁止作废");
        List<String> referencingNumbers = lossItemService.listReferencingProblemNumbers(problem.getId());
        Assert.isTrue(!referencingNumbers.isEmpty(), "order.problem.void-referenced-by-other",
                "其他有效问题单（{0}）引用了本问题单的损失明细，请先处理关联引用后再作废",
                String.join("、", referencingNumbers));

        List<Long> attachments = attachmentService.activeAttachmentIds(problem.getId());
        SalesOrderProblemRevision prevRev = ctx.getConfirmedRevision() != null
                ? ctx.getConfirmedRevision() : ctx.getDraftRevision();
        ProblemChangeSnapshot before = this.snapshotProblem(problem, prevRev, List.of(), attachments);

        List<Long> voidedPaymentIds = new ArrayList<>();
        for (PaymentOrder payment : ctx.getPayments()) {
            if (PurchaseEnum.PaymentStatus.ACTIVE.getCode().equals(payment.getStatus())) {
                this.voidPaymentOrder(payment);
                voidedPaymentIds.add(payment.getId());
            }
        }
        if (ctx.getDraftRevision() != null) {
            SalesOrderProblemRevision draft = ctx.getDraftRevision();
            draft.setStatus(ProblemEnum.RevisionStatus.VOIDED.getCode());
            int updatedDraft = revisionMapper.updateById(draft);
            Assert.isTrue(updatedDraft != 1, "order.problem.revision-version-conflict", "待确认财务版本已更新，请刷新后确认");
        }
        if (ctx.getConfirmedRevision() != null) {
            SalesOrderProblemRevision confirmed = ctx.getConfirmedRevision();
            confirmed.setStatus(ProblemEnum.RevisionStatus.VOIDED.getCode());
            int updatedConfirmed = revisionMapper.updateById(confirmed);
            Assert.isTrue(updatedConfirmed != 1, "order.problem.revision-version-conflict", "生效财务版本已更新，请刷新后确认");
        }

        problem.setStatus(ProblemEnum.Status.VOIDED.getCode());
        problem.setVoidReason(form.getReason().strip());
        int updated = super.baseMapper.updateById(problem);
        Assert.isTrue(updated != 1, "order.problem.version-conflict", "问题单已更新，请刷新后确认");

        SalesOrderProblem saved = super.baseMapper.selectById(problem.getId());
        ProblemChangeSnapshot after = this.snapshotProblem(saved, null, List.of(), attachments);
        after.setReason(form.getReason().strip());
        if (!voidedPaymentIds.isEmpty()) {
            after.setVoidedPaymentIds(voidedPaymentIds);
        }
        changeService.append(saved.getId(), saved.getVersion(),
                prevRev == null ? null : prevRev.getId(),
                ProblemEnum.ChangeAction.VOID, before, after, form.getRequestId(), hash);
        return this.buildDetailView(saved, ctx.getSalesOrder());
    }

    @Override
    public List<SalesOrderProblemRevisionVO> revisions(Long problemId) {
        this.requireUser();
        SalesOrderProblem problem = super.baseMapper.selectById(problemId);
        Assert.isNull(problem, "order.problem.not-found", "问题订单不存在或已删除");
        SalesOrder order = this.requireReadableOrder(problem.getOrderId());
        return revisionService.listViewsByProblem(problem.getId(), order.getSalespersonName());
    }

    @Override
    public IPage<SalesOrderProblemChangeVO> changes(Long problemId, Integer pageNum, Integer pageSize) {
        this.requireUser();
        SalesOrderProblem problem = super.baseMapper.selectById(problemId);
        Assert.isNull(problem, "order.problem.not-found", "问题订单不存在或已删除");
        this.requireReadableOrder(problem.getOrderId());
        boolean includeBankDetails = this.canReadCompensationBankDetails();
        return changeService.listByProblem(problem.getId(), pageNum, pageSize, includeBankDetails);
    }

    @Override
    public SalesOrderProblemPaymentsVO payments(Long problemId) {
        this.requireUser();
        SalesOrderProblem problem = super.baseMapper.selectById(problemId);
        Assert.isNull(problem, "order.problem.not-found", "问题订单不存在或已删除");
        SalesOrder order = this.requireReadableOrder(problem.getOrderId());
        SalesOrderProblemVO detail = this.buildDetailView(problem, order);

        SalesOrderProblemPaymentsVO view = new SalesOrderProblemPaymentsVO();
        view.setProblemId(detail.getId());
        view.setProblemNumber(detail.getProblemNumber());
        view.setOrderId(detail.getOrderId());
        view.setOrderNumber(detail.getOrderNumber());
        view.setStatus(detail.getStatus());
        view.setFinanceConfirmStatus(detail.getFinanceConfirmStatus());
        view.setCompensationProgress(detail.getCompensationProgress());
        view.setConfirmedCompensationAmount(detail.getConfirmedCompensationAmount());
        view.setScheduledCompensationAmount(detail.getScheduledCompensationAmount());
        view.setUnexecutedScheduledAmount(detail.getUnexecutedScheduledAmount());
        view.setPaidCompensationAmount(detail.getPaidCompensationAmount());
        view.setRemainingCompensationAmount(detail.getRemainingCompensationAmount());
        view.setSchedulableCompensationAmount(detail.getSchedulableCompensationAmount());
        view.setHasUnknownTransaction(detail.getHasUnknownTransaction());
        view.setCanArrangePayment(detail.getCanArrangePayment());
        view.setArrangeBlockReason(this.computeArrangeBlockReason(problem, detail.getConfirmedRevision() != null,
                detail.getDraftRevision() != null, detail.getConfirmedCompensationAmount(),
                Boolean.TRUE.equals(detail.getHasUnknownTransaction()), detail.getSchedulableCompensationAmount()));
        view.setPayments(detail.getPayments());
        view.setTransactions(detail.getTransactions());
        return view;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaymentOrderVO arrangePayment(ProblemCompensationPaymentVO form) {
        SecurityUtils.requireFinanceRole();
        this.requireUser();
        String hash = this.hashCompensationForm("ARRANGE_PAYMENT", form);
        SalesOrderProblemChange existing = changeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null && existing.getAfterData() != null
                && existing.getAfterData().getPaymentOrderId() != null) {
            return this.buildCompensationPaymentDetail(existing.getAfterData().getPaymentOrderId(), true);
        }

        ProblemOrderLockContext ctx = this.lockProblemChain(form.getProblemId());
        this.validateCompensationArrangeable(ctx, form.getProblemVersion(), form.getAmount());

        SalesOrderProblem problem = ctx.getProblem();
        SalesOrderProblemRevision confirmed = ctx.getConfirmedRevision();
        PaymentOrder payment = this.insertCompensationPaymentOrder(problem.getId(), form);

        SalesOrderProblem savedProblem = this.bumpProblemVersion(problem);
        ProblemChangeSnapshot before = this.snapshotProblem(problem, confirmed, List.of(), List.of());
        before.setProblemNetPaid(this.scale2(ctx.totalNetPaid()));

        ProblemChangeSnapshot after = this.snapshotProblem(savedProblem, confirmed, List.of(), List.of());
        after.setPaymentOrderId(payment.getId());
        after.setPaymentNumber(payment.getPaymentNumber());
        after.setPaymentVersion(payment.getVersion());
        after.setPaymentAmount(this.scale2(payment.getAmount()));
        after.setPaymentNetPaid(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        after.setActionAmount(this.scale2(payment.getAmount()));
        after.setProblemNetPaid(this.scale2(ctx.totalNetPaid()));
        after.setPayeeName(payment.getPayeeName());
        after.setAccountName(payment.getAccountName());
        after.setBankName(payment.getBankName());
        after.setAccountNo(payment.getAccountNo());
        after.setRemark(StringUtils.trimToNull(form.getRemark()));
        changeService.append(savedProblem.getId(), savedProblem.getVersion(), confirmed.getId(),
                ProblemEnum.ChangeAction.ARRANGE_PAYMENT, before, after, form.getRequestId(), hash);
        return this.buildCompensationPaymentDetail(payment.getId(), true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaymentOrderVO recordOfflinePayment(ProblemCompensationPaymentVO form) {
        SecurityUtils.requireFinanceRole();
        this.requireUser();
        String hash = this.hashCompensationForm("OFFLINE_PAYMENT", form);
        SalesOrderProblemChange existing = changeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null && existing.getAfterData() != null
                && existing.getAfterData().getPaymentOrderId() != null) {
            PaymentOrderVO replayed = this.buildCompensationPaymentDetail(
                    existing.getAfterData().getPaymentOrderId(), true);
            replayed.setLatestExecutionId(existing.getAfterData().getExecutionId());
            replayed.setLatestTransactionId(existing.getAfterData().getFundTransactionId());
            return replayed;
        }

        ProblemOrderLockContext ctx = this.lockProblemChain(form.getProblemId());
        this.validateCompensationArrangeable(ctx, form.getProblemVersion(), form.getAmount());
        BigDecimal remaining = ctx.remainingCompensationAmount();
        boolean exceedsRemaining = form.getAmount().compareTo(remaining) > 0;
        Assert.isTrue(exceedsRemaining, "order.problem.payment-exceeds-confirmed",
                "本次赔付金额超过问题单剩余待付金额 {0}", remaining.setScale(2, RoundingMode.HALF_UP));

        SalesOrderProblem problem = ctx.getProblem();
        SalesOrderProblemRevision confirmed = ctx.getConfirmedRevision();
        PaymentOrder payment = this.insertCompensationPaymentOrder(problem.getId(), form);

        long executionId = IdWorker.getId();
        PaymentPosting posting = new PaymentPosting();
        posting.setSourceId(executionId);
        posting.setSourceNumber(payment.getPaymentNumber());
        posting.setSourceDetailId(payment.getId());
        posting.setOrderId(problem.getOrderId());
        posting.setCounterparty(payment.getPayeeName());
        posting.setAccountId(form.getAccountId());
        posting.setAmount(form.getAmount());
        posting.setOccurredAt(form.getOccurredAt());
        posting.setRemark(StringUtils.trimToNull(form.getRemark()));
        posting.setAttachmentIds(form.getAttachmentIds());
        FundTransaction posted = fundPostingService.postPayment(posting);

        PaymentOrder patch = new PaymentOrder();
        patch.setId(payment.getId());
        patch.setVersion(payment.getVersion());
        patch.setStatus(payment.getStatus());
        int updatedPayment = paymentOrderMapper.updateById(patch);
        Assert.isTrue(updatedPayment != 1, "purchase.payment.version-conflict", "付款单已更新，请重新读取后确认。");
        PaymentOrder refreshedPayment = paymentOrderMapper.selectById(payment.getId());

        SalesOrderProblem savedProblem = this.bumpProblemVersion(problem);
        BigDecimal beforeProblemPaid = ctx.totalNetPaid();
        BigDecimal afterProblemPaid = beforeProblemPaid.add(form.getAmount());
        ProblemChangeSnapshot before = this.snapshotProblem(problem, confirmed, List.of(), List.of());
        before.setProblemNetPaid(this.scale2(beforeProblemPaid));

        ProblemChangeSnapshot after = this.snapshotProblem(savedProblem, confirmed, List.of(), List.of());
        after.setPaymentOrderId(refreshedPayment.getId());
        after.setPaymentNumber(refreshedPayment.getPaymentNumber());
        after.setPaymentVersion(refreshedPayment.getVersion());
        after.setPaymentAmount(this.scale2(refreshedPayment.getAmount()));
        after.setPaymentNetPaid(this.scale2(form.getAmount()));
        after.setActionAmount(this.scale2(form.getAmount()));
        after.setProblemNetPaid(this.scale2(afterProblemPaid));
        after.setPayeeName(refreshedPayment.getPayeeName());
        after.setAccountName(refreshedPayment.getAccountName());
        after.setBankName(refreshedPayment.getBankName());
        after.setAccountNo(refreshedPayment.getAccountNo());
        after.setCompanyAccountId(form.getAccountId());
        after.setOccurredAt(posted.getOccurredAt());
        after.setExecutionId(executionId);
        after.setFundTransactionId(posted.getId());
        after.setRemark(StringUtils.trimToNull(form.getRemark()));
        changeService.append(savedProblem.getId(), savedProblem.getVersion(), confirmed.getId(),
                ProblemEnum.ChangeAction.OFFLINE_PAYMENT, before, after, form.getRequestId(), hash);

        PaymentOrderVO view = this.buildCompensationPaymentDetail(refreshedPayment.getId(), true);
        view.setLatestExecutionId(executionId);
        view.setLatestTransactionId(posted.getId());
        return view;
    }

    @Override
    public ProblemOrderLockContext lockProblemChain(Long problemId) {
        return this.lockProblemChain(problemId, null);
    }

    private ProblemOrderLockContext lockProblemChain(Long problemId, Long targetOrderId) {
        SalesOrderProblem snapshot = super.baseMapper.selectById(problemId);
        Assert.isNull(snapshot, "order.problem.not-found", "问题订单不存在或已删除");
        Set<Long> salesOrderIds = new TreeSet<>();
        salesOrderIds.add(snapshot.getOrderId());
        if (targetOrderId != null) {
            salesOrderIds.add(targetOrderId);
        }
        Map<Long, SalesOrder> lockedOrders = new HashMap<>();
        for (Long salesOrderId : salesOrderIds) {
            SalesOrder locked = salesOrderMapper.selectForUpdate(salesOrderId);
            if (locked != null) {
                lockedOrders.put(salesOrderId, locked);
            }
        }
        SalesOrderProblem problem = super.baseMapper.selectForUpdate(problemId);
        Assert.isNull(problem, "order.problem.not-found", "问题订单不存在或已删除");
        SalesOrder order = lockedOrders.get(problem.getOrderId());
        if (order == null) {
            order = salesOrderMapper.selectForUpdate(problem.getOrderId());
        }
        Assert.isNull(order, "order.not-found", "原销售订单不存在或已删除");

        List<SalesOrderProblemRevision> revisions = revisionService.lockByProblem(problem.getId());
        SalesOrderProblemRevision confirmed = null;
        SalesOrderProblemRevision draft = null;
        boolean everConfirmed = false;
        for (SalesOrderProblemRevision rev : revisions) {
            if (rev.getConfirmedAt() != null) {
                everConfirmed = true;
            }
            if (ProblemEnum.RevisionStatus.CONFIRMED.getCode().equals(rev.getStatus())) {
                confirmed = rev;
            } else if (ProblemEnum.RevisionStatus.DRAFT.getCode().equals(rev.getStatus())) {
                draft = rev;
            }
        }
        List<PaymentOrder> payments = paymentOrderMapper.selectBySourceForUpdate(
                PaymentEnum.SourceType.COMPENSATION.getCode(), problem.getId());
        Map<Long, PaymentNetStats> netStats = this.loadPaymentNetStats(
                payments.stream().map(PaymentOrder::getId).toList());

        ProblemOrderLockContext ctx = new ProblemOrderLockContext();
        ctx.setSalesOrder(order);
        ctx.setProblem(problem);
        ctx.setConfirmedRevision(confirmed);
        ctx.setDraftRevision(draft);
        ctx.setEverConfirmed(everConfirmed);
        ctx.setRevisions(revisions);
        ctx.setPayments(payments);
        ctx.setNetStats(netStats);
        return ctx;
    }

    @Override
    public SalesOrderProblem bumpProblemVersion(SalesOrderProblem problem) {
        SalesOrderProblem patch = new SalesOrderProblem();
        patch.setId(problem.getId());
        patch.setVersion(problem.getVersion());
        patch.setStatus(problem.getStatus());
        int updated = super.baseMapper.updateById(patch);
        Assert.isTrue(updated != 1, "order.problem.version-conflict", "问题单已更新，请刷新后确认");
        return super.baseMapper.selectById(problem.getId());
    }

    private void validateCompensationArrangeable(ProblemOrderLockContext ctx, Integer problemVersion, BigDecimal amount) {
        SalesOrderProblem problem = ctx.getProblem();
        this.requireExpectedVersion(problem, problemVersion);
        boolean processing = ProblemEnum.Status.PROCESSING.getCode().equals(problem.getStatus());
        Assert.isTrue(!processing, "order.problem.not-processing", "只有处理中的问题单可以安排赔付");
        SalesOrderProblemRevision confirmed = ctx.getConfirmedRevision();
        Assert.isNull(confirmed, "order.problem.not-confirmed", "请先由财务确认人民币损失和赔付总额");
        Assert.isTrue(ctx.getDraftRevision() != null, "order.problem.change-pending",
                "存在待确认的财务变更，变更确认前暂停安排或执行赔付");
        boolean needComp = confirmed.getCompensationAmount() != null
                && confirmed.getCompensationAmount().signum() > 0;
        Assert.isTrue(!needComp, "order.problem.no-compensation", "本问题单已确认为无需赔付");
        Assert.isTrue(ctx.hasAnyUnknownPayment(), "order.problem.unknown-payment-pending",
                "存在银行结果待核对的赔付交易，请先核实原交易结果");
        BigDecimal schedulable = ctx.schedulableAmount();
        boolean exceeds = amount.compareTo(schedulable) > 0;
        Assert.isTrue(exceeds, "order.problem.compensation-exceeds-schedulable",
                "本次安排赔付金额超过剩余可安排额度 {0}", schedulable.setScale(2, RoundingMode.HALF_UP));
        List<SalesOrderProblemLossItem> confirmedItems = lossItemService.listByRevision(confirmed.getId());
        List<SalesOrderProblemLossItemVO> confirmedViews = BeanConvertUtils.mapList(
                confirmedItems, SalesOrderProblemLossItemVO.class);
        BigDecimal maxCompensable = lossItemService.calculateMaxCompensableAmount(
                problem.getOrderId(), problem.getId(), confirmedViews);
        BigDecimal projectedOccupied = ctx.totalPaymentOccupied().add(amount);
        boolean exceedsCompensable = projectedOccupied.compareTo(maxCompensable) > 0;
        Assert.isTrue(exceedsCompensable, "order.problem.compensation-exceeds-compensable",
                "确认赔付或占用总额超过同源剩余可赔付额度 {0}，已支付或已占用的同源费用不能重复赔付",
                maxCompensable.setScale(2, RoundingMode.HALF_UP));
    }

    private PaymentOrder insertCompensationPaymentOrder(Long problemId, ProblemCompensationPaymentVO form) {
        long paymentId = IdWorker.getId();
        PaymentOrder payment = new PaymentOrder();
        payment.setId(paymentId);
        payment.setPaymentNumber("PP-" + paymentId);
        payment.setSourceType(PaymentEnum.SourceType.COMPENSATION.getCode());
        payment.setSourceId(problemId);
        payment.setPurchaseOrderId(null);
        payment.setRevisionId(null);
        payment.setPaymentStage(null);
        payment.setAmount(form.getAmount().setScale(2, RoundingMode.HALF_UP));
        payment.setPayeeId(null);
        payment.setPayeeName(form.getPayeeName().strip());
        payment.setAccountName(form.getAccountName().strip());
        payment.setBankName(form.getBankName().strip());
        // 收款账号保留前导零，仅去除首尾空白。
        payment.setAccountNo(form.getAccountNo().strip());
        payment.setStatus(PurchaseEnum.PaymentStatus.ACTIVE.getCode());
        payment.setVersion(0);
        payment.setIsDeleted(false);
        int inserted = paymentOrderMapper.insert(payment);
        Assert.isTrue(inserted != 1, "order.problem.payment-save-failed", "生成赔付付款单失败，请重试");
        return paymentOrderMapper.selectById(paymentId);
    }

    private void voidPaymentOrder(PaymentOrder payment) {
        PaymentOrder patch = new PaymentOrder();
        patch.setId(payment.getId());
        patch.setVersion(payment.getVersion());
        patch.setStatus(PurchaseEnum.PaymentStatus.VOIDED.getCode());
        int updated = paymentOrderMapper.updateById(patch);
        Assert.isTrue(updated != 1, "purchase.payment.version-conflict", "付款单已更新，请重新读取后确认。");
    }

    private PaymentOrder reducePaymentOrderAmount(PaymentOrder payment, BigDecimal newAmount) {
        LambdaUpdateWrapper<PaymentOrder> update = Wrappers.lambdaUpdate();
        update.eq(PaymentOrder::getId, payment.getId());
        update.eq(PaymentOrder::getStatus, PurchaseEnum.PaymentStatus.ACTIVE.getCode());
        update.set(PaymentOrder::getAmount, newAmount.setScale(2, RoundingMode.HALF_UP));
        PaymentOrder patch = new PaymentOrder();
        patch.setVersion(payment.getVersion());
        int updated = paymentOrderMapper.update(patch, update);
        Assert.isTrue(updated != 1, "purchase.payment.version-conflict", "付款单已更新，请重新读取后确认。");
        return paymentOrderMapper.selectById(payment.getId());
    }

    private void validateCompensationReductionPlan(ProblemOrderLockContext ctx, BigDecimal targetCompensation) {
        List<PaymentOrder> voidCandidates = new ArrayList<>();
        Map<PaymentOrder, BigDecimal> adjustCandidates = new LinkedHashMap<>();
        this.buildCompensationReductionPlan(ctx, targetCompensation, voidCandidates, adjustCandidates);
    }

    /**
     * 规划确认赔付总额降额时的付款单释放与缩减策略：
     * 1) 优先作废从未实付且当前净额为 0 的未执行付款单；
     * 2) 仍存在超额占用时，若降额至有效已付净额或仅存唯一一张有剩余未执行额度的付款单，按新额度精确缩减；
     * 3) 若存在多张部分已付且各有剩余额度的付款单且新额度高于已付净额，无法无歧义自动分配扣减，明确阻止。
     */
    private void buildCompensationReductionPlan(ProblemOrderLockContext ctx, BigDecimal targetCompensation,
            List<PaymentOrder> voidCandidates, Map<PaymentOrder, BigDecimal> adjustCandidates) {
        BigDecimal totalNetPaid = ctx.totalNetPaid();
        BigDecimal totalUnexecuted = ctx.totalUnexecutedScheduled();
        BigDecimal excess = totalNetPaid.add(totalUnexecuted).subtract(targetCompensation);
        if (excess.signum() <= 0) {
            return;
        }
        Set<Long> voidedIds = new HashSet<>();
        for (PaymentOrder payment : ctx.getPayments()) {
            if (!PurchaseEnum.PaymentStatus.ACTIVE.getCode().equals(payment.getStatus())) {
                continue;
            }
            BigDecimal paid = ctx.netPaidOf(payment.getId());
            long postedCount = ctx.postedCountOf(payment.getId());
            if (paid.signum() == 0 && postedCount == 0 && !ctx.hasUnknown(payment.getId())) {
                voidCandidates.add(payment);
                voidedIds.add(payment.getId());
                excess = excess.subtract(payment.getAmount());
                if (excess.signum() <= 0) {
                    return;
                }
            }
        }
        List<PaymentOrder> reducible = new ArrayList<>();
        for (PaymentOrder payment : ctx.getPayments()) {
            if (!PurchaseEnum.PaymentStatus.ACTIVE.getCode().equals(payment.getStatus())
                    || voidedIds.contains(payment.getId())) {
                continue;
            }
            BigDecimal remaining = payment.getAmount().subtract(ctx.netPaidOf(payment.getId()));
            if (remaining.signum() > 0) {
                reducible.add(payment);
            }
        }
        if (reducible.isEmpty()) {
            return;
        }
        if (targetCompensation.compareTo(totalNetPaid) == 0) {
            for (PaymentOrder payment : reducible) {
                BigDecimal paid = ctx.netPaidOf(payment.getId());
                if (paid.signum() > 0) {
                    adjustCandidates.put(payment, paid.setScale(2, RoundingMode.HALF_UP));
                } else {
                    voidCandidates.add(payment);
                }
            }
            return;
        }
        if (reducible.size() == 1) {
            PaymentOrder target = reducible.get(0);
            BigDecimal paid = ctx.netPaidOf(target.getId());
            BigDecimal newAmount = target.getAmount().subtract(excess);
            if (newAmount.compareTo(paid) < 0) {
                newAmount = paid;
            }
            if (newAmount.signum() > 0) {
                adjustCandidates.put(target, newAmount.setScale(2, RoundingMode.HALF_UP));
            } else {
                voidCandidates.add(target);
            }
            return;
        }
        Assert.isTrue(true, "order.problem.compensation-reduction-ambiguous",
                "存在多张部分已付且仍有剩余额度的赔付付款单，无法自动分配本次降额扣减，请核对后将确认赔付总额调整至等于有效已付净额 {0} 或不低于已安排额度",
                totalNetPaid.setScale(2, RoundingMode.HALF_UP));
    }

    private void validateDeductionEligibility(SalesOrder order, Long excludeProblemId,
            BigDecimal deductionAmount, BigDecimal lossAmount) {
        if (deductionAmount == null || deductionAmount.signum() == 0) {
            return;
        }
        boolean exceedsLoss = deductionAmount.compareTo(lossAmount) > 0;
        Assert.isTrue(exceedsLoss, "order.problem.deduction-exceeds-loss",
                "例外扣销售提成金额不能超过本问题人民币确认损失");
        LambdaQueryWrapper<SalesOrderCompletion> compQuery = Wrappers.lambdaQuery();
        compQuery.eq(SalesOrderCompletion::getOrderId, order.getId());
        SalesOrderCompletion completion = salesOrderCompletionMapper.selectOne(compQuery);
        boolean posted = completion != null && completion.getAutoPostAt() != null
                && completion.getFundTransactionId() != null;
        BigDecimal totalCommission = posted && completion.getSalespersonAmount() != null
                ? completion.getSalespersonAmount() : BigDecimal.ZERO;
        Assert.isTrue(!posted || totalCommission.signum() <= 0, "order.problem.deduction-unavailable",
                "原订单尚无有效已入账的可扣销售提成依据，不能设定例外扣成");
        BigDecimal usedByOthers = super.baseMapper.selectOrderUsedDeduction(order.getId(), excludeProblemId);
        BigDecimal already = usedByOthers == null ? BigDecimal.ZERO : usedByOthers;
        BigDecimal available = totalCommission.subtract(already);
        if (available.signum() < 0) {
            available = BigDecimal.ZERO;
        }
        boolean exceedsAvailable = deductionAmount.compareTo(available) > 0;
        Assert.isTrue(exceedsAvailable, "order.problem.deduction-exceeds",
                "例外扣成金额超过该订单销售提成剩余可扣额度 {0}", available.setScale(2, RoundingMode.HALF_UP));
    }

    private SalesOrderProblemRevision saveOrUpdateDraftRevision(SalesOrder order, SalesOrderProblem problem,
            SalesOrderProblemRevision existingDraft, SalesOrderProblemVO form) {
        BigDecimal lossAmount = this.scale2(form.getLossAmount());
        BigDecimal compensationAmount = this.scale2Zero(form.getCompensationAmount());
        BigDecimal deductionAmount = this.scale2Zero(form.getDeductionAmount());
        if (lossAmount == null) {
            boolean hasDependent = compensationAmount.signum() > 0 || deductionAmount.signum() > 0
                    || form.getNewLossAmount() != null
                    || (form.getLossItems() != null && !form.getLossItems().isEmpty());
            Assert.isTrue(hasDependent, "order.problem.loss-amount-required",
                    "填写赔付、扣成或损失明细前须先明确填写人民币损失金额");
        } else {
            Assert.isTrue(compensationAmount.compareTo(lossAmount) > 0,
                    "order.problem.compensation-exceeds-loss", "确认赔付总额不能超过人民币损失总额");
            Assert.isTrue(deductionAmount.compareTo(lossAmount) > 0,
                    "order.problem.deduction-exceeds-loss", "例外扣销售提成金额不能超过人民币损失总额");
        }
        BigDecimal newLossAmount = lossItemService.validateAndCalculateNewLoss(
                order.getId(), problem.getId(), form.getLossItems(), lossAmount, form.getNewLossAmount(), false);
        if (deductionAmount.signum() > 0) {
            Assert.isTrue(StringUtils.isBlank(form.getDeductionReason()), "order.problem.deduction-reason-required",
                    "选择例外扣销售提成时必须填写原因");
            Assert.isTrue(StringUtils.isBlank(form.getDeductionBasis()), "order.problem.deduction-basis-required",
                    "选择例外扣销售提成时必须填写依据");
        }

        SalesOrderProblemRevision target;
        if (existingDraft != null) {
            this.applyRevisionFinancials(existingDraft, order, lossAmount, newLossAmount, form.getLossRemark(),
                    compensationAmount, form.getCompensationRemark(), deductionAmount,
                    form.getDeductionReason(), form.getDeductionBasis());
            this.updateRevisionWithNullableFields(existingDraft);
            target = revisionMapper.selectById(existingDraft.getId());
        } else {
            SalesOrderProblemRevision rev = new SalesOrderProblemRevision();
            rev.setId(IdWorker.getId());
            rev.setProblemId(problem.getId());
            rev.setPreviousRevisionId(null);
            rev.setChangeReason(null);
            rev.setStatus(ProblemEnum.RevisionStatus.DRAFT.getCode());
            this.applyRevisionFinancials(rev, order, lossAmount, newLossAmount, form.getLossRemark(),
                    compensationAmount, form.getCompensationRemark(), deductionAmount,
                    form.getDeductionReason(), form.getDeductionBasis());
            rev.setVersion(0);
            rev.setIsDeleted(false);
            int inserted = revisionMapper.insert(rev);
            Assert.isTrue(inserted != 1, "order.problem.save-failed", "保存草稿财务信息失败，请重试");
            target = revisionMapper.selectById(rev.getId());
        }
        if (form.getLossItems() != null) {
            lossItemService.replaceItems(target.getId(), form.getLossItems());
        } else if (lossAmount == null || lossAmount.signum() == 0) {
            lossItemService.replaceItems(target.getId(), List.of());
        }
        return target;
    }

    private void applyRevisionFinancials(SalesOrderProblemRevision rev, SalesOrder order,
            BigDecimal lossAmount, BigDecimal newLossAmount, String lossRemark,
            BigDecimal compensationAmount, String compensationRemark,
            BigDecimal deductionAmount, String deductionReason, String deductionBasis) {
        rev.setLossAmount(lossAmount);
        rev.setNewLossAmount(newLossAmount);
        rev.setLossRemark(StringUtils.trimToNull(lossRemark));
        rev.setCompensationAmount(compensationAmount == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP) : compensationAmount);
        rev.setCompensationRemark(StringUtils.trimToNull(compensationRemark));
        BigDecimal deduction = deductionAmount == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP) : deductionAmount;
        rev.setDeductionAmount(deduction);
        if (deduction.signum() > 0) {
            rev.setDeductionSalespersonId(order.getSalespersonId());
            rev.setDeductionReason(StringUtils.trimToNull(deductionReason));
            rev.setDeductionBasis(StringUtils.trimToNull(deductionBasis));
        } else {
            rev.setDeductionSalespersonId(null);
            rev.setDeductionReason(null);
            rev.setDeductionBasis(null);
        }
    }

    private void updateRevisionWithNullableFields(SalesOrderProblemRevision rev) {
        LambdaUpdateWrapper<SalesOrderProblemRevision> update = Wrappers.lambdaUpdate();
        update.eq(SalesOrderProblemRevision::getId, rev.getId());
        update.set(SalesOrderProblemRevision::getPreviousRevisionId, rev.getPreviousRevisionId());
        update.set(SalesOrderProblemRevision::getChangeReason, rev.getChangeReason());
        update.set(SalesOrderProblemRevision::getStatus, rev.getStatus());
        update.set(SalesOrderProblemRevision::getLossAmount, rev.getLossAmount());
        update.set(SalesOrderProblemRevision::getNewLossAmount, rev.getNewLossAmount());
        update.set(SalesOrderProblemRevision::getLossRemark, rev.getLossRemark());
        update.set(SalesOrderProblemRevision::getCompensationAmount, rev.getCompensationAmount());
        update.set(SalesOrderProblemRevision::getCompensationRemark, rev.getCompensationRemark());
        update.set(SalesOrderProblemRevision::getDeductionAmount, rev.getDeductionAmount());
        update.set(SalesOrderProblemRevision::getDeductionSalespersonId, rev.getDeductionSalespersonId());
        update.set(SalesOrderProblemRevision::getDeductionReason, rev.getDeductionReason());
        update.set(SalesOrderProblemRevision::getDeductionBasis, rev.getDeductionBasis());
        update.set(SalesOrderProblemRevision::getConfirmedBy, rev.getConfirmedBy());
        update.set(SalesOrderProblemRevision::getConfirmRoleCode, rev.getConfirmRoleCode());
        update.set(SalesOrderProblemRevision::getConfirmedAt, rev.getConfirmedAt());
        SalesOrderProblemRevision patch = new SalesOrderProblemRevision();
        patch.setVersion(rev.getVersion());
        int updated = revisionMapper.update(patch, update);
        Assert.isTrue(updated != 1, "order.problem.revision-version-conflict", "财务版本已更新，请刷新后确认");
    }

    private boolean hasDraftFinancialInput(SalesOrderProblemVO form) {
        return form.getLossAmount() != null
                || form.getNewLossAmount() != null
                || StringUtils.isNotBlank(form.getLossRemark())
                || (form.getLossItems() != null && !form.getLossItems().isEmpty())
                || (form.getCompensationAmount() != null && form.getCompensationAmount().signum() != 0)
                || StringUtils.isNotBlank(form.getCompensationRemark())
                || (form.getDeductionAmount() != null && form.getDeductionAmount().signum() != 0)
                || StringUtils.isNotBlank(form.getDeductionReason())
                || StringUtils.isNotBlank(form.getDeductionBasis());
    }

    private List<SalesOrderProblemVO> buildListViews(List<SalesOrderProblem> problems) {
        if (problems == null || problems.isEmpty()) {
            return List.of();
        }
        List<Long> problemIds = problems.stream().map(SalesOrderProblem::getId).toList();
        List<Long> orderIds = problems.stream().map(SalesOrderProblem::getOrderId).distinct().toList();
        Map<Long, SalesOrder> orderById = new HashMap<>();
        for (SalesOrder order : salesOrderMapper.selectByIds(orderIds)) {
            orderById.put(order.getId(), order);
        }
        Map<Long, SalesOrderProblemRevision> confirmedByProblem = revisionService.findConfirmedByProblemIds(problemIds);
        Map<Long, SalesOrderProblemRevision> draftByProblem = revisionService.findDraftByProblemIds(problemIds);
        Map<Long, Boolean> everConfirmedByProblem = revisionService.findEverConfirmedByProblemIds(problemIds);
        Map<Long, List<PaymentOrder>> paymentsByProblem = this.loadPaymentsByProblems(problemIds);
        List<Long> allPaymentIds = paymentsByProblem.values().stream()
                .flatMap(List::stream).map(PaymentOrder::getId).toList();
        Map<Long, PaymentNetStats> netStats = this.loadPaymentNetStats(allPaymentIds);
        Map<Long, String> creatorNames = this.loadUserNames(
                problems.stream().map(SalesOrderProblem::getCreateUser).filter(Objects::nonNull).toList());

        List<SalesOrderProblemVO> views = new ArrayList<>();
        for (SalesOrderProblem problem : problems) {
            SalesOrder order = orderById.get(problem.getOrderId());
            SalesOrderProblemRevision confirmed = confirmedByProblem.get(problem.getId());
            SalesOrderProblemRevision draft = draftByProblem.get(problem.getId());
            boolean everConfirmed = Boolean.TRUE.equals(everConfirmedByProblem.get(problem.getId()));
            List<PaymentOrder> problemPayments = paymentsByProblem.getOrDefault(problem.getId(), List.of());
            SalesOrderProblemVO view = this.assembleBaseView(problem, order, confirmed, draft, everConfirmed,
                    problemPayments, netStats, creatorNames.get(problem.getCreateUser()));
            views.add(view);
        }
        return views;
    }

    private SalesOrderProblemVO buildDetailView(SalesOrderProblem problem, SalesOrder order) {
        List<SalesOrderProblemRevision> allRevs = revisionMapper.selectList(
                Wrappers.<SalesOrderProblemRevision>lambdaQuery()
                        .eq(SalesOrderProblemRevision::getProblemId, problem.getId()));
        SalesOrderProblemRevision confirmed = null;
        SalesOrderProblemRevision draft = null;
        boolean everConfirmed = false;
        for (SalesOrderProblemRevision rev : allRevs) {
            if (rev.getConfirmedAt() != null) {
                everConfirmed = true;
            }
            if (ProblemEnum.RevisionStatus.CONFIRMED.getCode().equals(rev.getStatus())) {
                confirmed = rev;
            } else if (ProblemEnum.RevisionStatus.DRAFT.getCode().equals(rev.getStatus())) {
                draft = rev;
            }
        }
        List<PaymentOrder> payments = this.loadPaymentsByProblems(List.of(problem.getId()))
                .getOrDefault(problem.getId(), List.of());
        Map<Long, PaymentNetStats> netStats = this.loadPaymentNetStats(
                payments.stream().map(PaymentOrder::getId).toList());
        String creatorName = problem.getCreateUser() == null ? null
                : this.loadUserNames(List.of(problem.getCreateUser())).get(problem.getCreateUser());

        SalesOrderProblemVO view = this.assembleBaseView(problem, order, confirmed, draft, everConfirmed,
                payments, netStats, creatorName);

        // 补充原订单经营结果与销售提成可扣额度
        Map<Long, OrderProblemMetric> metrics = this.loadOrderMetrics(List.of(order.getId()));
        OrderProblemMetric metric = metrics.get(order.getId());
        BigDecimal totalEffectiveNewLoss = metric == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : this.scale2Zero(metric.getEffectiveNewLossAmount());
        view.setOrderTotalEffectiveNewLoss(totalEffectiveNewLoss);

        LambdaQueryWrapper<SalesOrderCompletion> compQuery = Wrappers.lambdaQuery();
        compQuery.eq(SalesOrderCompletion::getOrderId, order.getId());
        SalesOrderCompletion completion = salesOrderCompletionMapper.selectOne(compQuery);
        boolean orderPosted = completion != null && completion.getAutoPostAt() != null
                && completion.getFundTransactionId() != null;
        view.setOrderPosted(orderPosted);
        BigDecimal usedByOthers = super.baseMapper.selectOrderUsedDeduction(order.getId(), problem.getId());
        BigDecimal usedOthersScaled = this.scale2Zero(usedByOthers);
        view.setSalesCommissionUsedByOthers(usedOthersScaled);
        if (orderPosted) {
            BigDecimal finalProfit = this.scale2(completion.getFinalProfitAmount());
            view.setOrderOriginalFinalProfit(finalProfit);
            if (finalProfit != null) {
                view.setOrderAdjustedOperatingResult(this.scale2(finalProfit.subtract(totalEffectiveNewLoss)));
            }
            BigDecimal salesComm = this.scale2Zero(completion.getSalespersonAmount());
            view.setSalesCommissionTotal(salesComm);
            BigDecimal available = salesComm.subtract(usedOthersScaled);
            if (available.signum() < 0) {
                available = BigDecimal.ZERO;
            }
            view.setSalesCommissionAvailable(this.scale2(available));
            view.setSalesCommissionDeductible(available.signum() > 0);
        } else {
            view.setOrderOriginalFinalProfit(null);
            view.setOrderAdjustedOperatingResult(null);
            view.setSalesCommissionTotal(null);
            view.setSalesCommissionAvailable(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            view.setSalesCommissionDeductible(false);
        }

        // 附件、财务版本明细、关联付款单及授权资金流水
        view.setAttachments(attachmentService.listViewsByProblem(problem.getId()));
        view.setConfirmedRevision(revisionService.buildView(confirmed, order.getSalespersonName()));
        view.setDraftRevision(revisionService.buildView(draft, order.getSalespersonName()));

        boolean canReadBank = this.canReadCompensationBankDetails();
        boolean canReadTxns = this.canReadCompensationTransactions();
        boolean allowBalance = SecurityUtils.hasAuthority(BALANCE_QUERY_AUTHORITY);
        BigDecimal problemNetPaid = view.getPaidCompensationAmount();
        boolean problemUnknown = Boolean.TRUE.equals(view.getHasUnknownTransaction());
        BigDecimal confirmedComp = view.getConfirmedCompensationAmount();
        List<PaymentOrderVO> paymentViews = new ArrayList<>();
        List<FundTransactionVO> allTransactions = new ArrayList<>();
        for (PaymentOrder payment : payments) {
            PaymentNetStats stat = netStats.get(payment.getId());
            BigDecimal net = stat == null || stat.getNetPaidAmount() == null ? BigDecimal.ZERO : stat.getNetPaidAmount();
            boolean unknown = stat != null && stat.getUnknownCount() != null && stat.getUnknownCount() > 0;
            PaymentOrderVO pv = this.buildCompensationPaymentView(payment, problem, order, confirmed, draft,
                    net, unknown, problemNetPaid, problemUnknown, confirmedComp, canReadBank);
            paymentViews.add(pv);
            if (canReadTxns) {
                List<FundTransaction> txns = paymentOrderMapper.selectPaymentTransactions(payment.getId());
                for (FundTransaction txn : txns) {
                    FundTransactionVO tv = BeanConvertUtils.convert(txn, FundTransactionVO.class);
                    if (!allowBalance) {
                        tv.setBalanceBefore(null);
                        tv.setBalanceAfter(null);
                    }
                    tv.setAttachments(fundTransactionAttachmentService.listByTransaction(txn.getId()));
                    allTransactions.add(tv);
                }
            }
        }
        view.setPayments(paymentViews);
        view.setTransactions(canReadTxns ? allTransactions : List.of());

        this.populateActionFlags(view, problem, confirmed, draft, everConfirmed, payments, netStats);
        return view;
    }

    private SalesOrderProblemVO assembleBaseView(SalesOrderProblem problem, SalesOrder order,
            SalesOrderProblemRevision confirmed, SalesOrderProblemRevision draft, boolean everConfirmed,
            List<PaymentOrder> payments, Map<Long, PaymentNetStats> netStats, String creatorName) {
        SalesOrderProblemVO view = BeanConvertUtils.convert(problem, SalesOrderProblemVO.class);
        view.setOriginalLossAmount(this.scale2(problem.getOriginalLossAmount()));
        view.setCreatorName(creatorName);
        view.setOrderLocked(everConfirmed);
        if (order != null) {
            view.setOrderNumber(order.getOrderNumber());
            view.setCustomerName(order.getCustomerName());
            view.setContactName(order.getContactName());
            view.setSalespersonId(order.getSalespersonId());
            view.setSalespersonName(order.getSalespersonName());
            view.setAgentId(order.getAgentId());
            view.setAgentName(order.getAgentName());
            view.setOrderCurrency(order.getCurrency());
            view.setOrderStatus(order.getStatus());
            view.setOrderTotalAmount(this.scale2(order.getTotalAmount()));
            view.setOrderTaxAmount(this.scale2(order.getTaxAmount()));
            BigDecimal total = order.getTotalAmount() == null ? BigDecimal.ZERO : order.getTotalAmount();
            BigDecimal tax = order.getTaxAmount() == null ? BigDecimal.ZERO : order.getTaxAmount();
            view.setOrderReceivableAmount(this.scale2(total.add(tax)));
        }

        if (confirmed != null && draft != null) {
            view.setFinanceConfirmStatus(ProblemEnum.FinanceConfirmStatus.CHANGE_PENDING.getCode());
        } else if (confirmed != null) {
            view.setFinanceConfirmStatus(ProblemEnum.FinanceConfirmStatus.CONFIRMED.getCode());
        } else {
            view.setFinanceConfirmStatus(ProblemEnum.FinanceConfirmStatus.UNCONFIRMED.getCode());
        }

        BigDecimal confirmedComp = BigDecimal.ZERO;
        BigDecimal confirmedDeduction = BigDecimal.ZERO;
        if (confirmed != null) {
            view.setConfirmedLossAmount(this.scale2(confirmed.getLossAmount()));
            view.setConfirmedNewLossAmount(this.scale2(confirmed.getNewLossAmount()));
            confirmedComp = confirmed.getCompensationAmount() == null ? BigDecimal.ZERO : confirmed.getCompensationAmount();
            confirmedDeduction = confirmed.getDeductionAmount() == null ? BigDecimal.ZERO : confirmed.getDeductionAmount();
            view.setPlannedCompanyBearAmount(this.scale2(confirmed.getLossAmount().subtract(confirmedDeduction)));
        }
        view.setConfirmedCompensationAmount(this.scale2(confirmedComp));
        view.setConfirmedDeductionAmount(this.scale2(confirmedDeduction));
        view.setDeductionStatus(confirmedDeduction.signum() > 0
                ? ProblemEnum.DeductionStatus.PENDING.getCode()
                : ProblemEnum.DeductionStatus.NONE.getCode());

        BigDecimal scheduled = BigDecimal.ZERO;
        BigDecimal unexecuted = BigDecimal.ZERO;
        BigDecimal paid = BigDecimal.ZERO;
        boolean hasUnknown = false;
        for (PaymentOrder payment : payments) {
            PaymentNetStats stat = netStats.get(payment.getId());
            BigDecimal pNet = stat == null || stat.getNetPaidAmount() == null ? BigDecimal.ZERO : stat.getNetPaidAmount();
            boolean pUnknown = stat != null && stat.getUnknownCount() != null && stat.getUnknownCount() > 0;
            paid = paid.add(pNet);
            if (pUnknown) {
                hasUnknown = true;
            }
            if (PurchaseEnum.PaymentStatus.ACTIVE.getCode().equals(payment.getStatus())) {
                scheduled = scheduled.add(payment.getAmount());
                BigDecimal rem = payment.getAmount().subtract(pNet);
                if (rem.signum() > 0) {
                    unexecuted = unexecuted.add(rem);
                }
            }
        }
        BigDecimal remaining = confirmedComp.subtract(paid);
        if (remaining.signum() < 0) {
            remaining = BigDecimal.ZERO;
        }
        BigDecimal schedulable = confirmedComp.subtract(paid).subtract(unexecuted);
        if (schedulable.signum() < 0) {
            schedulable = BigDecimal.ZERO;
        }
        view.setScheduledCompensationAmount(this.scale2(scheduled));
        view.setUnexecutedScheduledAmount(this.scale2(unexecuted));
        view.setPaidCompensationAmount(this.scale2(paid));
        view.setRemainingCompensationAmount(this.scale2(remaining));
        view.setSchedulableCompensationAmount(this.scale2(schedulable));
        view.setHasUnknownTransaction(hasUnknown);

        String progress;
        if (hasUnknown) {
            progress = ProblemEnum.CompensationProgress.UNKNOWN.getCode();
        } else if (confirmedComp.signum() <= 0) {
            progress = ProblemEnum.CompensationProgress.NO_COMPENSATION.getCode();
        } else if (paid.compareTo(confirmedComp) >= 0) {
            progress = ProblemEnum.CompensationProgress.PAID.getCode();
        } else if (paid.signum() > 0) {
            progress = ProblemEnum.CompensationProgress.PARTIAL.getCode();
        } else {
            progress = ProblemEnum.CompensationProgress.PENDING.getCode();
        }
        view.setCompensationProgress(progress);
        return view;
    }

    private PaymentOrderVO buildCompensationPaymentDetail(Long paymentId, boolean includeTransactions) {
        PaymentOrder payment = paymentOrderMapper.selectById(paymentId);
        Assert.isNull(payment, "purchase.payment.not-found", "付款单不存在");
        SalesOrderProblem problem = super.baseMapper.selectById(payment.getSourceId());
        Assert.isNull(problem, "order.problem.not-found", "问题订单不存在或已删除");
        SalesOrder order = salesOrderMapper.selectById(problem.getOrderId());
        Map<Long, SalesOrderProblemRevision> confirmedMap = revisionService.findConfirmedByProblemIds(List.of(problem.getId()));
        Map<Long, SalesOrderProblemRevision> draftMap = revisionService.findDraftByProblemIds(List.of(problem.getId()));
        SalesOrderProblemRevision confirmed = confirmedMap.get(problem.getId());
        SalesOrderProblemRevision draft = draftMap.get(problem.getId());
        List<PaymentOrder> allPayments = this.loadPaymentsByProblems(List.of(problem.getId()))
                .getOrDefault(problem.getId(), List.of());
        Map<Long, PaymentNetStats> stats = this.loadPaymentNetStats(
                allPayments.stream().map(PaymentOrder::getId).toList());
        BigDecimal problemNetPaid = BigDecimal.ZERO;
        boolean problemUnknown = false;
        for (PaymentOrder p : allPayments) {
            PaymentNetStats s = stats.get(p.getId());
            if (s != null && s.getNetPaidAmount() != null) {
                problemNetPaid = problemNetPaid.add(s.getNetPaidAmount());
            }
            if (s != null && s.getUnknownCount() != null && s.getUnknownCount() > 0) {
                problemUnknown = true;
            }
        }
        PaymentNetStats selfStat = stats.get(payment.getId());
        BigDecimal selfNet = selfStat == null || selfStat.getNetPaidAmount() == null
                ? BigDecimal.ZERO : selfStat.getNetPaidAmount();
        boolean selfUnknown = selfStat != null && selfStat.getUnknownCount() != null && selfStat.getUnknownCount() > 0;
        BigDecimal confirmedComp = confirmed == null || confirmed.getCompensationAmount() == null
                ? BigDecimal.ZERO : confirmed.getCompensationAmount();
        PaymentOrderVO view = this.buildCompensationPaymentView(payment, problem, order, confirmed, draft,
                selfNet, selfUnknown, problemNetPaid, problemUnknown, confirmedComp, true);
        if (includeTransactions) {
            List<FundTransaction> txns = paymentOrderMapper.selectPaymentTransactions(payment.getId());
            boolean allowBalance = SecurityUtils.hasAuthority(BALANCE_QUERY_AUTHORITY);
            List<FundTransactionVO> txnViews = new ArrayList<>();
            for (FundTransaction txn : txns) {
                FundTransactionVO tv = BeanConvertUtils.convert(txn, FundTransactionVO.class);
                if (!allowBalance) {
                    tv.setBalanceBefore(null);
                    tv.setBalanceAfter(null);
                }
                tv.setAttachments(fundTransactionAttachmentService.listByTransaction(txn.getId()));
                txnViews.add(tv);
            }
            view.setTransactions(txnViews);
        }
        return view;
    }

    private PaymentOrderVO buildCompensationPaymentView(PaymentOrder payment, SalesOrderProblem problem,
            SalesOrder order, SalesOrderProblemRevision confirmed, SalesOrderProblemRevision draft,
            BigDecimal selfNet, boolean selfUnknown, BigDecimal problemNetPaid, boolean problemUnknown,
            BigDecimal confirmedComp, boolean canReadBank) {
        PaymentOrderVO view = BeanConvertUtils.convert(payment, PaymentOrderVO.class);
        view.setSourceNumber(problem.getProblemNumber());
        view.setProblemNumber(problem.getProblemNumber());
        view.setSourceStatus(problem.getStatus());
        view.setSourceVersion(problem.getVersion());
        if (order != null) {
            view.setOrderId(order.getId());
            view.setOrderNumber(order.getOrderNumber());
        }
        view.setNetPaidAmount(this.scale2(selfNet));
        BigDecimal remaining = payment.getAmount().subtract(selfNet);
        view.setRemainingAmount(this.scale2(remaining.signum() < 0 ? BigDecimal.ZERO : remaining));
        view.setHasUnknownTransaction(selfUnknown);
        boolean pendingChange = draft != null;
        view.setHasPendingChange(pendingChange);

        String execStatus;
        String blockReason = null;
        boolean voided = PurchaseEnum.PaymentStatus.VOIDED.getCode().equals(payment.getStatus());
        if (voided) {
            execStatus = PurchaseEnum.PaymentExecutionStatus.VOIDED.getCode();
            blockReason = "付款单已作废";
        } else if (selfUnknown) {
            execStatus = PurchaseEnum.PaymentExecutionStatus.UNKNOWN.getCode();
            blockReason = "存在银行结果待核对记录，请先核实原交易";
        } else if (selfNet.compareTo(payment.getAmount()) >= 0) {
            execStatus = PurchaseEnum.PaymentExecutionStatus.PAID.getCode();
            blockReason = "付款单已付清";
        } else if (pendingChange || confirmed == null
                || ProblemEnum.Status.DRAFT.getCode().equals(problem.getStatus())
                || ProblemEnum.Status.VOIDED.getCode().equals(problem.getStatus())) {
            execStatus = PurchaseEnum.PaymentExecutionStatus.PAUSED.getCode();
            blockReason = pendingChange ? "问题单存在待确认的财务变更，付款已暂停" : "问题单尚未完成财务确认或已作废";
        } else if (ProblemEnum.Status.CLOSED.getCode().equals(problem.getStatus())) {
            execStatus = selfNet.signum() > 0
                    ? PurchaseEnum.PaymentExecutionStatus.PARTIAL.getCode()
                    : PurchaseEnum.PaymentExecutionStatus.PENDING.getCode();
            blockReason = "问题单已关闭，不能继续执行付款";
        } else {
            execStatus = selfNet.signum() > 0
                    ? PurchaseEnum.PaymentExecutionStatus.PARTIAL.getCode()
                    : PurchaseEnum.PaymentExecutionStatus.PENDING.getCode();
            if (problemUnknown) {
                blockReason = "同问题单存在银行结果待核对的赔付交易，请先核实原交易";
            } else if (confirmedComp.signum() <= 0 || problemNetPaid.compareTo(confirmedComp) >= 0) {
                blockReason = "问题单确认赔付总额已结清";
            }
        }
        view.setExecutionStatus(execStatus);
        view.setExecutable(blockReason == null);
        view.setBlockReason(blockReason);
        if (!canReadBank) {
            view.setAccountName(null);
            view.setBankName(null);
            view.setAccountNo(null);
        }
        return view;
    }

    private void populateActionFlags(SalesOrderProblemVO view, SalesOrderProblem problem,
            SalesOrderProblemRevision confirmed, SalesOrderProblemRevision draft, boolean everConfirmed,
            List<PaymentOrder> payments, Map<Long, PaymentNetStats> netStats) {
        boolean finance = SecurityUtils.isFinanceRole();
        boolean writerRole = finance || SecurityUtils.currentRole() == DefaultRoleEnum.SALES;
        boolean draftStatus = ProblemEnum.Status.DRAFT.getCode().equals(problem.getStatus());
        boolean processingStatus = ProblemEnum.Status.PROCESSING.getCode().equals(problem.getStatus());
        boolean openStatus = draftStatus || processingStatus;

        boolean hasUpdateAuth = SecurityUtils.hasAuthority(UPDATE_AUTHORITY);
        boolean hasConfirmAuth = SecurityUtils.hasAuthority(CONFIRM_AUTHORITY);
        boolean hasCloseAuth = SecurityUtils.hasAuthority(CLOSE_AUTHORITY);
        boolean hasVoidAuth = SecurityUtils.hasAuthority(VOID_AUTHORITY);
        boolean hasPayExecAuth = SecurityUtils.hasAuthority(PAYMENT_EXECUTE_AUTHORITY);

        view.setCanEdit(writerRole && hasUpdateAuth && openStatus);
        view.setCanStartProcessing(writerRole && hasUpdateAuth && draftStatus);
        view.setCanSupplement(writerRole && hasUpdateAuth && openStatus);
        view.setCanConfirm(finance && hasConfirmAuth && openStatus && confirmed == null);
        view.setCanSubmitChange(finance && hasConfirmAuth && processingStatus && confirmed != null
                && !Boolean.TRUE.equals(view.getHasUnknownTransaction()));
        view.setCanReconfirm(finance && hasConfirmAuth && processingStatus && confirmed != null && draft != null
                && !Boolean.TRUE.equals(view.getHasUnknownTransaction()));

        String arrangeBlock = this.computeArrangeBlockReason(problem, confirmed != null, draft != null,
                view.getConfirmedCompensationAmount(), Boolean.TRUE.equals(view.getHasUnknownTransaction()),
                view.getSchedulableCompensationAmount());
        view.setCanArrangePayment(finance && hasPayExecAuth && arrangeBlock == null);

        List<String> closeBlocks = new ArrayList<>();
        if (!processingStatus) {
            closeBlocks.add("仅处理中的问题单可关闭");
        }
        if (StringUtils.isBlank(problem.getResolution())) {
            closeBlocks.add("缺少完整的处理说明");
        }
        if (confirmed == null) {
            closeBlocks.add("财务损失尚未确认");
        }
        if (draft != null) {
            closeBlocks.add("存在待确认的财务变更");
        }
        if (Boolean.TRUE.equals(view.getHasUnknownTransaction())) {
            closeBlocks.add("存在结果待核对的赔付交易");
        }
        if (confirmed != null && confirmed.getCompensationAmount() != null
                && confirmed.getCompensationAmount().signum() > 0
                && view.getPaidCompensationAmount().compareTo(confirmed.getCompensationAmount()) < 0) {
            closeBlocks.add("应赔付金额尚未结清");
        }
        if (confirmed != null && confirmed.getDeductionAmount() != null
                && confirmed.getDeductionAmount().signum() > 0) {
            closeBlocks.add("存在尚未处理的例外扣销售提成决定");
        }
        view.setCloseBlockReasons(closeBlocks);
        view.setCanClose(writerRole && hasCloseAuth && closeBlocks.isEmpty());

        String voidBlock = null;
        if (ProblemEnum.Status.CLOSED.getCode().equals(problem.getStatus())) {
            voidBlock = "已关闭的问题单不能作废";
        } else if (ProblemEnum.Status.VOIDED.getCode().equals(problem.getStatus())) {
            voidBlock = "该问题单已作废";
        } else if (everConfirmed && !finance) {
            voidBlock = "已财务确认的问题单仅财务或管理员可作废";
        } else if (Boolean.TRUE.equals(view.getHasUnknownTransaction())) {
            voidBlock = "存在银行结果待核对的赔付交易";
        } else {
            boolean everPosted = false;
            for (PaymentOrder payment : payments) {
                PaymentNetStats stat = netStats.get(payment.getId());
                if (stat != null && ((stat.getPostedCount() != null && stat.getPostedCount() > 0)
                        || (stat.getNetPaidAmount() != null && stat.getNetPaidAmount().signum() > 0))) {
                    everPosted = true;
                    break;
                }
            }
            if (everPosted) {
                voidBlock = "已存在真实赔付实付记录，不能作废";
            }
        }
        view.setVoidBlockReason(voidBlock);
        view.setCanVoid(writerRole && hasVoidAuth && voidBlock == null);
    }

    private String computeArrangeBlockReason(SalesOrderProblem problem, boolean hasConfirmed, boolean hasDraft,
            BigDecimal confirmedComp, boolean hasUnknown, BigDecimal schedulable) {
        if (!ProblemEnum.Status.PROCESSING.getCode().equals(problem.getStatus())) {
            return "只有处理中的问题单可以安排赔付";
        }
        if (!hasConfirmed) {
            return "请先完成财务损失与赔付额度确认";
        }
        if (hasDraft) {
            return "存在待确认的财务变更，变更确认前不能安排赔付";
        }
        if (confirmedComp == null || confirmedComp.signum() <= 0) {
            return "本问题单已确认为无需赔付";
        }
        if (hasUnknown) {
            return "存在银行结果待核对的赔付交易，请先核实原交易";
        }
        if (schedulable == null || schedulable.signum() <= 0) {
            return "剩余可安排赔付额度为 0，请继续执行已有付款单";
        }
        return null;
    }

    private ProblemChangeSnapshot snapshotProblem(SalesOrderProblem problem, SalesOrderProblemRevision revision,
            List<SalesOrderProblemLossItem> items, List<Long> attachmentIds) {
        ProblemChangeSnapshot snap = new ProblemChangeSnapshot();
        snap.setProblemId(problem.getId());
        snap.setProblemNumber(problem.getProblemNumber());
        snap.setOrderId(problem.getOrderId());
        snap.setVersion(problem.getVersion());
        snap.setStatus(problem.getStatus());
        snap.setTitle(problem.getTitle());
        snap.setProblemType(problem.getProblemType());
        snap.setDiscoveredDate(problem.getDiscoveredDate());
        snap.setDescription(problem.getDescription());
        snap.setCause(problem.getCause());
        snap.setResolution(problem.getResolution());
        snap.setOriginalLossAmount(this.scale2(problem.getOriginalLossAmount()));
        snap.setVoidReason(problem.getVoidReason());
        if (attachmentIds != null && !attachmentIds.isEmpty()) {
            snap.setAttachmentIds(new ArrayList<>(attachmentIds));
        }
        if (revision != null) {
            snap.setRevisionId(revision.getId());
            snap.setRevisionStatus(revision.getStatus());
            snap.setRevisionVersion(revision.getVersion());
            snap.setPreviousRevisionId(revision.getPreviousRevisionId());
            snap.setLossAmount(this.scale2(revision.getLossAmount()));
            snap.setNewLossAmount(this.scale2(revision.getNewLossAmount()));
            snap.setLossRemark(revision.getLossRemark());
            snap.setCompensationAmount(this.scale2(revision.getCompensationAmount()));
            snap.setCompensationRemark(revision.getCompensationRemark());
            snap.setDeductionAmount(this.scale2(revision.getDeductionAmount()));
            snap.setDeductionSalespersonId(revision.getDeductionSalespersonId());
            snap.setDeductionReason(revision.getDeductionReason());
            snap.setDeductionBasis(revision.getDeductionBasis());
            snap.setLossItems(lossItemService.toSnapshots(items));
        }
        return snap;
    }

    private String nextProblemNumber() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Taipei"));
        super.baseMapper.lockDailySequence(today);
        String prefix = "PRB-" + today.format(DateTimeFormatter.BASIC_ISO_DATE) + "-";
        Integer max = super.baseMapper.selectMaxDailySequence(prefix);
        int next = max == null ? 1 : max + 1;
        return prefix + String.format(Locale.ROOT, "%03d", next);
    }

    private SalesOrderProblemQueryVO normalizeQuery(SalesOrderProblemQueryVO query) {
        if (query == null) {
            return new SalesOrderProblemQueryVO();
        }
        SalesOrderProblemQueryVO normalized = new SalesOrderProblemQueryVO();
        normalized.setProblemNumber(StringUtils.trimToNull(query.getProblemNumber()));
        normalized.setOrderId(query.getOrderId());
        normalized.setOrderNumber(StringUtils.trimToNull(query.getOrderNumber()));
        normalized.setCustomerName(StringUtils.trimToNull(query.getCustomerName()));
        normalized.setSalespersonId(query.getSalespersonId());
        normalized.setSalespersonName(StringUtils.trimToNull(query.getSalespersonName()));
        normalized.setProblemType(StringUtils.trimToNull(query.getProblemType()));
        normalized.setStatus(StringUtils.trimToNull(query.getStatus()));
        normalized.setFinanceConfirmStatus(StringUtils.trimToNull(query.getFinanceConfirmStatus()));
        normalized.setCompensationProgress(StringUtils.trimToNull(query.getCompensationProgress()));
        normalized.setDeductionStatus(StringUtils.trimToNull(query.getDeductionStatus()));
        normalized.setDiscoveredFrom(query.getDiscoveredFrom());
        normalized.setDiscoveredTo(query.getDiscoveredTo());
        return normalized;
    }

    private UserPrincipal requireUser() {
        UserPrincipal user = SecurityUtils.getCurrentUser();
        if (user == null) {
            throw new AccessDeniedException("order.authentication-required");
        }
        return user;
    }

    private void requireWritableActor() {
        this.requireUser();
        boolean allowed = SecurityUtils.isFinanceRole()
                || SecurityUtils.currentRole() == DefaultRoleEnum.SALES;
        if (!allowed) {
            throw new AccessDeniedException("order.problem.permission-denied");
        }
    }

    private void checkWritableOrderScope(SalesOrder order) {
        if (SecurityUtils.isFinanceRole()) {
            return;
        }
        Long salespersonId = this.currentEnabledSalespersonId();
        boolean own = salespersonId != null && salespersonId.equals(order.getSalespersonId());
        Assert.isTrue(!own, "order.not-found", "原销售订单不存在或已删除");
    }

    private SalesOrder requireReadableOrder(Long orderId) {
        SalesOrder order = salesOrderMapper.selectById(orderId);
        Assert.isNull(order, "order.problem.not-found", "问题订单不存在或已删除");
        if (SecurityUtils.isFinanceRole()) {
            return order;
        }
        DefaultRoleEnum role = SecurityUtils.currentRole();
        if (role == DefaultRoleEnum.SALES) {
            Long salespersonId = this.currentEnabledSalespersonId();
            boolean own = salespersonId != null && salespersonId.equals(order.getSalespersonId());
            Assert.isTrue(!own, "order.problem.not-found", "问题订单不存在或已删除");
            return order;
        }
        if (role == DefaultRoleEnum.AGENT) {
            Long agentId = this.currentEnabledAgentId();
            boolean own = agentId != null && agentId.equals(order.getAgentId());
            Assert.isTrue(!own, "order.problem.not-found", "问题订单不存在或已删除");
            return order;
        }
        Assert.isTrue(true, "order.problem.not-found", "问题订单不存在或已删除");
        return order;
    }

    private Long resolveScopeSalespersonId(boolean finance) {
        if (finance || SecurityUtils.currentRole() != DefaultRoleEnum.SALES) {
            return null;
        }
        return this.currentEnabledSalespersonId();
    }

    private Long resolveScopeAgentId(boolean finance) {
        if (finance || SecurityUtils.currentRole() != DefaultRoleEnum.AGENT) {
            return null;
        }
        return this.currentEnabledAgentId();
    }

    private Long currentEnabledSalespersonId() {
        UserPrincipal user = SecurityUtils.getCurrentUser();
        SalespersonIdentity identity = user == null ? null : user.getSalespersonIdentity();
        if (identity == null || identity.getId() == null) {
            return null;
        }
        Salesperson profile = salespersonMapper.selectById(identity.getId());
        if (profile == null || !user.getId().equals(profile.getUserId())
                || !TeamEnum.Status.ENABLED.getCode().equals(profile.getStatus())) {
            return null;
        }
        return profile.getId();
    }

    private Long currentEnabledAgentId() {
        UserPrincipal user = SecurityUtils.getCurrentUser();
        AgentIdentity identity = user == null ? null : user.getAgentIdentity();
        if (identity == null || identity.getId() == null) {
            return null;
        }
        Agent profile = agentMapper.selectById(identity.getId());
        if (profile == null || !user.getId().equals(profile.getUserId())
                || !TeamEnum.Status.ENABLED.getCode().equals(profile.getStatus())) {
            return null;
        }
        return profile.getId();
    }

    private boolean canReadCompensationBankDetails() {
        return SecurityUtils.isFinanceRole()
                || SecurityUtils.hasAuthority(PAYMENT_QUERY_AUTHORITY)
                || SecurityUtils.hasAuthority(PAYMENT_EXECUTE_AUTHORITY);
    }

    private boolean canReadCompensationTransactions() {
        return SecurityUtils.isFinanceRole()
                || SecurityUtils.hasAuthority(LEDGER_QUERY_AUTHORITY)
                || SecurityUtils.hasAuthority(PAYMENT_QUERY_AUTHORITY);
    }

    private void requireExpectedVersion(SalesOrderProblem problem, Integer expectedVersion) {
        boolean stale = !Objects.equals(problem.getVersion(), expectedVersion);
        Assert.isTrue(stale, "order.problem.version-conflict", "问题单已更新，请刷新后确认");
    }

    private void requireEditableStatus(SalesOrderProblem problem) {
        boolean closedOrVoided = ProblemEnum.Status.CLOSED.getCode().equals(problem.getStatus())
                || ProblemEnum.Status.VOIDED.getCode().equals(problem.getStatus());
        Assert.isTrue(closedOrVoided, "order.problem.not-editable", "已关闭或已作废的问题单不可编辑");
    }

    private Map<Long, OrderProblemMetric> loadOrderMetrics(Collection<Long> orderIds) {
        if (orderIds == null || orderIds.isEmpty()) {
            return Map.of();
        }
        List<OrderProblemMetric> rows = super.baseMapper.selectOrderMetrics(new ArrayList<>(orderIds));
        Map<Long, OrderProblemMetric> map = new HashMap<>();
        for (OrderProblemMetric row : rows) {
            map.put(row.getOrderId(), row);
        }
        return map;
    }

    private Map<Long, SalesOrderCompletion> loadCompletionsByOrder(Collection<Long> orderIds) {
        if (orderIds == null || orderIds.isEmpty()) {
            return Map.of();
        }
        LambdaQueryWrapper<SalesOrderCompletion> query = Wrappers.lambdaQuery();
        query.in(SalesOrderCompletion::getOrderId, orderIds);
        Map<Long, SalesOrderCompletion> map = new HashMap<>();
        for (SalesOrderCompletion c : salesOrderCompletionMapper.selectList(query)) {
            map.put(c.getOrderId(), c);
        }
        return map;
    }

    private Map<Long, List<PaymentOrder>> loadPaymentsByProblems(Collection<Long> problemIds) {
        if (problemIds == null || problemIds.isEmpty()) {
            return Map.of();
        }
        LambdaQueryWrapper<PaymentOrder> query = Wrappers.lambdaQuery();
        query.eq(PaymentOrder::getSourceType, PaymentEnum.SourceType.COMPENSATION.getCode());
        query.in(PaymentOrder::getSourceId, problemIds);
        query.orderByAsc(PaymentOrder::getGmtCreate, PaymentOrder::getId);
        Map<Long, List<PaymentOrder>> grouped = new LinkedHashMap<>();
        for (PaymentOrder payment : paymentOrderMapper.selectList(query)) {
            grouped.computeIfAbsent(payment.getSourceId(), key -> new ArrayList<>()).add(payment);
        }
        return grouped;
    }

    private Map<Long, PaymentNetStats> loadPaymentNetStats(Collection<Long> paymentIds) {
        if (paymentIds == null || paymentIds.isEmpty()) {
            return Map.of();
        }
        List<Long> unique = paymentIds.stream().filter(Objects::nonNull).distinct().toList();
        if (unique.isEmpty()) {
            return Map.of();
        }
        Map<Long, PaymentNetStats> map = new HashMap<>();
        for (PaymentNetStats row : paymentOrderMapper.selectNetStats(unique)) {
            map.put(row.getPaymentId(), row);
        }
        return map;
    }

    private Map<Long, String> loadUserNames(Collection<Long> userIds) {
        Set<Long> unique = new LinkedHashSet<>();
        if (userIds != null) {
            for (Long id : userIds) {
                if (id != null) {
                    unique.add(id);
                }
            }
        }
        if (unique.isEmpty()) {
            return Map.of();
        }
        Map<Long, String> names = new HashMap<>();
        for (SysUser user : sysUserMapper.selectByIds(unique)) {
            String display = StringUtils.isNotBlank(user.getRealName()) ? user.getRealName() : user.getUsername();
            names.put(user.getId(), display);
        }
        return names;
    }

    private BigDecimal scale2(BigDecimal value) {
        return value == null ? null : value.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal scale2Zero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP) : value.setScale(2, RoundingMode.HALF_UP);
    }

    private String hashProblemForm(String action, SalesOrderProblemVO form) {
        List<Object> itemKeys = new ArrayList<>();
        if (form.getLossItems() != null) {
            for (SalesOrderProblemLossItemVO item : form.getLossItems()) {
                itemKeys.add(Arrays.asList(StringUtils.trimToNull(item.getDescription()),
                        PurchaseSubmissionHash.amount(item.getAmount()),
                        StringUtils.trimToNull(item.getSourceType()), item.getSourceId()));
            }
        }
        return PurchaseSubmissionHash.hash(Arrays.asList(
                action, form.getId(), form.getVersion(), form.getOrderId(), form.getSubmit(),
                StringUtils.trimToNull(form.getTitle()), StringUtils.trimToNull(form.getProblemType()),
                form.getDiscoveredDate() == null ? null : form.getDiscoveredDate().toString(),
                StringUtils.trimToNull(form.getDescription()), StringUtils.trimToNull(form.getCause()),
                StringUtils.trimToNull(form.getResolution()),
                PurchaseSubmissionHash.amount(form.getOriginalLossAmount()),
                form.getAttachmentIds(),
                PurchaseSubmissionHash.amount(form.getLossAmount()),
                PurchaseSubmissionHash.amount(form.getNewLossAmount()),
                StringUtils.trimToNull(form.getLossRemark()),
                PurchaseSubmissionHash.amount(form.getCompensationAmount()),
                StringUtils.trimToNull(form.getCompensationRemark()),
                PurchaseSubmissionHash.amount(form.getDeductionAmount()),
                StringUtils.trimToNull(form.getDeductionReason()),
                StringUtils.trimToNull(form.getDeductionBasis()),
                itemKeys
        ));
    }

    private String hashConfirmForm(String action, SalesOrderProblemConfirmVO form) {
        List<Object> itemKeys = new ArrayList<>();
        if (form.getLossItems() != null) {
            for (SalesOrderProblemLossItemVO item : form.getLossItems()) {
                itemKeys.add(Arrays.asList(StringUtils.trimToNull(item.getDescription()),
                        PurchaseSubmissionHash.amount(item.getAmount()),
                        StringUtils.trimToNull(item.getSourceType()), item.getSourceId()));
            }
        }
        return PurchaseSubmissionHash.hash(Arrays.asList(
                action, form.getId(), form.getVersion(),
                StringUtils.trimToNull(form.getChangeReason()),
                PurchaseSubmissionHash.amount(form.getLossAmount()),
                PurchaseSubmissionHash.amount(form.getNewLossAmount()),
                StringUtils.trimToNull(form.getLossRemark()),
                PurchaseSubmissionHash.amount(form.getCompensationAmount()),
                StringUtils.trimToNull(form.getCompensationRemark()),
                PurchaseSubmissionHash.amount(form.getDeductionAmount()),
                StringUtils.trimToNull(form.getDeductionReason()),
                StringUtils.trimToNull(form.getDeductionBasis()),
                form.getConfirmedRevisionVersion(), form.getDraftRevisionVersion(),
                itemKeys
        ));
    }

    private String hashCompensationForm(String action, ProblemCompensationPaymentVO form) {
        return PurchaseSubmissionHash.hash(Arrays.asList(
                action, form.getProblemId(), form.getProblemVersion(),
                StringUtils.trimToNull(form.getPayeeName()),
                StringUtils.trimToNull(form.getAccountName()),
                StringUtils.trimToNull(form.getBankName()),
                StringUtils.trimToNull(form.getAccountNo()),
                PurchaseSubmissionHash.amount(form.getAmount()),
                form.getAccountId(),
                PurchaseSubmissionHash.instant(form.getOccurredAt()),
                form.getAttachmentIds(),
                StringUtils.trimToNull(form.getRemark())
        ));
    }
}
