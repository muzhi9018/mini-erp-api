package com.muzhi.minierp.service.sales.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.muzhi.minierp.entity.finance.PaymentOrder;
import com.muzhi.minierp.entity.finance.SalesOrderCompletion;
import com.muzhi.minierp.entity.finance.SalesOrderCost;
import com.muzhi.minierp.entity.purchase.PurchaseOrder;
import com.muzhi.minierp.entity.purchase.PurchaseOrderRevision;
import com.muzhi.minierp.entity.sales.SalesOrderProblem;
import com.muzhi.minierp.entity.sales.SalesOrderProblemLossItem;
import com.muzhi.minierp.entity.sales.SalesOrderProblemRevision;
import com.muzhi.minierp.enums.PaymentEnum;
import com.muzhi.minierp.enums.ProblemEnum;
import com.muzhi.minierp.enums.PurchaseEnum;
import com.muzhi.minierp.mapper.finance.PaymentOrderMapper;
import com.muzhi.minierp.mapper.finance.SalesOrderCompletionMapper;
import com.muzhi.minierp.mapper.finance.SalesOrderCostMapper;
import com.muzhi.minierp.mapper.purchase.PurchaseOrderMapper;
import com.muzhi.minierp.mapper.purchase.PurchaseOrderRevisionMapper;
import com.muzhi.minierp.mapper.sales.SalesOrderProblemLossItemMapper;
import com.muzhi.minierp.mapper.sales.SalesOrderProblemMapper;
import com.muzhi.minierp.mapper.sales.SalesOrderProblemRevisionMapper;
import com.muzhi.minierp.model.finance.PaymentNetStats;
import com.muzhi.minierp.model.sales.ProblemLossItemReference;
import com.muzhi.minierp.model.sales.ProblemLossItemSnapshot;
import com.muzhi.minierp.service.sales.ISalesOrderProblemLossItemService;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.sales.SalesOrderProblemLossItemVO;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * <p>
 * 问题单损失组成明细校验、去重引用核对及保存服务实现。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Service
@RequiredArgsConstructor
public class SalesOrderProblemLossItemServiceImpl
        extends ServiceImpl<SalesOrderProblemLossItemMapper, SalesOrderProblemLossItem>
        implements ISalesOrderProblemLossItemService {

    private final SalesOrderCompletionMapper salesOrderCompletionMapper;

    private final SalesOrderCostMapper salesOrderCostMapper;

    private final PurchaseOrderMapper purchaseOrderMapper;

    private final PurchaseOrderRevisionMapper purchaseOrderRevisionMapper;

    private final SalesOrderProblemMapper salesOrderProblemMapper;

    private final SalesOrderProblemRevisionMapper salesOrderProblemRevisionMapper;

    private final PaymentOrderMapper paymentOrderMapper;

    @Override
    public BigDecimal validateAndCalculateNewLoss(Long orderId, Long excludeProblemId,
            List<SalesOrderProblemLossItemVO> items, BigDecimal lossAmount, BigDecimal expectedNewLossAmount,
            boolean strictConfirm) {
        boolean hasItems = items != null && !items.isEmpty();
        if (lossAmount == null) {
            Assert.isTrue(hasItems, "order.problem.loss-amount-required", "填写损失明细前须先明确填写人民币损失总额");
            Assert.isTrue(expectedNewLossAmount != null, "order.problem.loss-amount-required",
                    "填写新增损失前须先明确填写人民币损失总额");
            return null;
        }
        if (lossAmount.signum() == 0) {
            Assert.isTrue(hasItems, "order.problem.zero-loss-no-items", "人民币确认损失为 0 时无需填写损失组成明细");
            boolean mismatch = expectedNewLossAmount != null && expectedNewLossAmount.signum() != 0;
            Assert.isTrue(mismatch, "order.problem.new-loss-mismatch", "新增人民币损失必须等于无已计损来源的损失明细合计");
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        if (!hasItems) {
            Assert.isTrue(strictConfirm, "order.problem.loss-items-required", "正金额人民币损失确认时必须填写损失组成明细");
            BigDecimal draftNewLoss = expectedNewLossAmount == null ? lossAmount : expectedNewLossAmount;
            boolean exceeds = draftNewLoss.signum() < 0 || draftNewLoss.compareTo(lossAmount) > 0;
            Assert.isTrue(exceeds, "order.problem.new-loss-exceeds", "新增人民币损失不能超过确认损失总额");
            return draftNewLoss.setScale(2, RoundingMode.HALF_UP);
        }

        BigDecimal totalSum = BigDecimal.ZERO;
        BigDecimal newLossSum = BigDecimal.ZERO;
        Set<String> seenSources = new HashSet<>();
        Map<Long, BigDecimal> purchaseRefInRevision = new HashMap<>();
        Map<Long, BigDecimal> purchaseCapById = new HashMap<>();

        for (SalesOrderProblemLossItemVO item : items) {
            Assert.isNull(item, "order.problem.loss-items-required", "损失明细不能为空");
            BigDecimal amount = item.getAmount();
            totalSum = totalSum.add(amount);
            String sourceTypeCode = StringUtils.trimToNull(item.getSourceType());
            Long sourceId = item.getSourceId();
            if (sourceTypeCode == null && sourceId == null) {
                newLossSum = newLossSum.add(amount);
                continue;
            }
            boolean pairMismatch = sourceTypeCode == null || sourceId == null;
            Assert.isTrue(pairMismatch, "order.problem.loss-source-invalid", "已计损来源类型与来源主键必须成对填写");
            ProblemEnum.LossSourceType sourceType = ProblemEnum.LossSourceType.ofCode(sourceTypeCode);
            Assert.isNull(sourceType, "order.problem.loss-source-invalid", "已计损来源类型无效");
            String sourceKey = sourceType.getCode() + ":" + sourceId;
            boolean duplicate = !seenSources.add(sourceKey);
            Assert.isTrue(duplicate, "order.problem.loss-source-duplicate", "同一版本不能重复引用相同的已计损来源");

            this.validateReferencedSource(orderId, excludeProblemId, sourceType, sourceId, amount,
                    purchaseRefInRevision, purchaseCapById);
        }

        for (Map.Entry<Long, BigDecimal> entry : purchaseRefInRevision.entrySet()) {
            Long purchaseOrderId = entry.getKey();
            BigDecimal cap = purchaseCapById.get(purchaseOrderId);
            BigDecimal usedByOthers = super.baseMapper.selectConfirmedReferencedPurchaseAmount(
                    purchaseOrderId, excludeProblemId);
            BigDecimal already = usedByOthers == null ? BigDecimal.ZERO : usedByOthers;
            BigDecimal remaining = cap.subtract(already);
            if (remaining.signum() < 0) {
                remaining = BigDecimal.ZERO;
            }
            boolean exceeds = entry.getValue().compareTo(remaining) > 0;
            Assert.isTrue(exceeds, "order.problem.loss-source-exceeds",
                    "引用同一采购来源的金额合计超过剩余可引用金额 {0}", remaining.setScale(2, RoundingMode.HALF_UP));
        }

        boolean totalMismatch = totalSum.compareTo(lossAmount) != 0;
        Assert.isTrue(totalMismatch, "order.problem.loss-items-sum-mismatch", "损失组成明细合计必须等于人民币确认损失总额");
        boolean newExceeds = newLossSum.compareTo(lossAmount) > 0;
        Assert.isTrue(newExceeds, "order.problem.new-loss-exceeds", "新增人民币损失不能超过确认损失总额");
        if (expectedNewLossAmount != null) {
            boolean newMismatch = expectedNewLossAmount.compareTo(newLossSum) != 0;
            Assert.isTrue(newMismatch, "order.problem.new-loss-mismatch", "新增人民币损失必须等于无已计损来源的损失明细合计");
        }
        return newLossSum.setScale(2, RoundingMode.HALF_UP);
    }

    private void validateReferencedSource(Long orderId, Long excludeProblemId,
            ProblemEnum.LossSourceType sourceType, Long sourceId, BigDecimal amount,
            Map<Long, BigDecimal> purchaseRefInRevision, Map<Long, BigDecimal> purchaseCapById) {
        if (sourceType == ProblemEnum.LossSourceType.ORDER_SETTLEMENT) {
            SalesOrderCompletion completion = salesOrderCompletionMapper.selectById(sourceId);
            boolean invalid = completion == null || !Objects.equals(completion.getOrderId(), orderId)
                    || completion.getSettlementAmount() == null || completion.getSettlementAmount().signum() <= 0;
            Assert.isTrue(invalid, "order.problem.loss-source-not-found", "引用的原订单结算来源不存在或不属于本订单");
            this.checkSingleSourceCap(sourceType, sourceId, excludeProblemId, amount, completion.getSettlementAmount());
            return;
        }
        if (sourceType == ProblemEnum.LossSourceType.ORDER_COST) {
            SalesOrderCost cost = salesOrderCostMapper.selectById(sourceId);
            boolean invalid = cost == null || !Objects.equals(cost.getOrderId(), orderId)
                    || cost.getAmount() == null || cost.getAmount().signum() <= 0;
            Assert.isTrue(invalid, "order.problem.loss-source-not-found", "引用的订单成本来源不存在或不属于本订单");
            this.checkSingleSourceCap(sourceType, sourceId, excludeProblemId, amount, cost.getAmount());
            if (cost.getPurchaseOrderId() != null) {
                purchaseRefInRevision.merge(cost.getPurchaseOrderId(), amount, BigDecimal::add);
                purchaseCapById.merge(cost.getPurchaseOrderId(), cost.getAmount(), BigDecimal::min);
            }
            return;
        }
        if (sourceType == ProblemEnum.LossSourceType.PURCHASE_ORDER) {
            PurchaseOrder purchase = purchaseOrderMapper.selectById(sourceId);
            boolean invalid = purchase == null || purchase.getCancelledAt() != null
                    || !Objects.equals(purchase.getOrderId(), orderId);
            Assert.isTrue(invalid, "order.problem.loss-source-not-found", "引用的采购单不存在、已取消或不属于本订单");
            LambdaQueryWrapper<PurchaseOrderRevision> revQuery = Wrappers.lambdaQuery();
            revQuery.eq(PurchaseOrderRevision::getPurchaseOrderId, sourceId);
            revQuery.eq(PurchaseOrderRevision::getStatus, PurchaseEnum.RevisionStatus.APPROVED.getCode());
            PurchaseOrderRevision approved = purchaseOrderRevisionMapper.selectOne(revQuery);
            boolean unapproved = approved == null || approved.getTotalAmount() == null
                    || approved.getTotalAmount().signum() <= 0;
            Assert.isTrue(unapproved, "order.problem.loss-source-not-found", "引用的采购单尚未审批通过，不能作为已计损来源");
            purchaseRefInRevision.merge(sourceId, amount, BigDecimal::add);
            purchaseCapById.merge(sourceId, approved.getTotalAmount(), BigDecimal::min);
            return;
        }
        // PROBLEM_LOSS_ITEM：只能引用同一订单下其他未作废问题单当前有效版本的新增损失明细，禁止二级链式或自引用。
        SalesOrderProblemLossItem targetItem = super.baseMapper.selectById(sourceId);
        boolean itemInvalid = targetItem == null || targetItem.getSourceType() != null
                || targetItem.getAmount() == null || targetItem.getAmount().signum() <= 0;
        Assert.isTrue(itemInvalid, "order.problem.loss-source-not-found", "引用的问题损失明细不存在或不是新增损失项");
        SalesOrderProblemRevision targetRev = salesOrderProblemRevisionMapper.selectById(targetItem.getRevisionId());
        boolean revInvalid = targetRev == null
                || !ProblemEnum.RevisionStatus.CONFIRMED.getCode().equals(targetRev.getStatus());
        Assert.isTrue(revInvalid, "order.problem.loss-source-not-found", "引用的问题损失明细不属于当前有效确认版本");
        SalesOrderProblem targetProblem = salesOrderProblemMapper.selectById(targetRev.getProblemId());
        boolean prbInvalid = targetProblem == null
                || ProblemEnum.Status.VOIDED.getCode().equals(targetProblem.getStatus())
                || !Objects.equals(targetProblem.getOrderId(), orderId)
                || Objects.equals(targetProblem.getId(), excludeProblemId);
        Assert.isTrue(prbInvalid, "order.problem.loss-source-not-found", "引用的问题损失明细不属于同订单其他有效问题单");
        this.checkSingleSourceCap(sourceType, sourceId, excludeProblemId, amount, targetItem.getAmount());
    }

    private void checkSingleSourceCap(ProblemEnum.LossSourceType sourceType, Long sourceId, Long excludeProblemId,
            BigDecimal amount, BigDecimal sourceCap) {
        BigDecimal used = super.baseMapper.selectConfirmedReferencedAmount(sourceType.getCode(), sourceId,
                excludeProblemId);
        BigDecimal already = used == null ? BigDecimal.ZERO : used;
        BigDecimal remaining = sourceCap.subtract(already);
        if (remaining.signum() < 0) {
            remaining = BigDecimal.ZERO;
        }
        boolean exceeds = amount.compareTo(remaining) > 0;
        Assert.isTrue(exceeds, "order.problem.loss-source-exceeds",
                "引用金额超过该来源剩余可引用金额 {0}", remaining.setScale(2, RoundingMode.HALF_UP));
    }

    @Override
    public List<SalesOrderProblemLossItem> replaceItems(Long revisionId, List<SalesOrderProblemLossItemVO> items) {
        LambdaQueryWrapper<SalesOrderProblemLossItem> deleteQuery = Wrappers.lambdaQuery();
        deleteQuery.eq(SalesOrderProblemLossItem::getRevisionId, revisionId);
        super.baseMapper.delete(deleteQuery);
        if (items == null || items.isEmpty()) {
            return List.of();
        }
        List<SalesOrderProblemLossItem> saved = new ArrayList<>();
        int sortOrder = 0;
        for (SalesOrderProblemLossItemVO input : items) {
            SalesOrderProblemLossItem entity = new SalesOrderProblemLossItem();
            entity.setId(IdWorker.getId());
            entity.setRevisionId(revisionId);
            entity.setDescription(input.getDescription().strip());
            entity.setAmount(input.getAmount().setScale(2, RoundingMode.HALF_UP));
            String sourceType = StringUtils.trimToNull(input.getSourceType());
            entity.setSourceType(sourceType);
            entity.setSourceId(sourceType == null ? null : input.getSourceId());
            entity.setSortOrder(sortOrder++);
            entity.setIsDeleted(false);
            super.baseMapper.insert(entity);
            saved.add(entity);
        }
        return saved;
    }

    @Override
    public List<SalesOrderProblemLossItem> listByRevision(Long revisionId) {
        if (revisionId == null) {
            return List.of();
        }
        LambdaQueryWrapper<SalesOrderProblemLossItem> query = Wrappers.lambdaQuery();
        query.eq(SalesOrderProblemLossItem::getRevisionId, revisionId);
        query.orderByAsc(SalesOrderProblemLossItem::getSortOrder, SalesOrderProblemLossItem::getId);
        return super.baseMapper.selectList(query);
    }

    @Override
    public Map<Long, List<SalesOrderProblemLossItemVO>> listViewsByRevisions(Collection<Long> revisionIds) {
        if (revisionIds == null || revisionIds.isEmpty()) {
            return Map.of();
        }
        LambdaQueryWrapper<SalesOrderProblemLossItem> query = Wrappers.lambdaQuery();
        query.in(SalesOrderProblemLossItem::getRevisionId, revisionIds);
        query.orderByAsc(SalesOrderProblemLossItem::getSortOrder, SalesOrderProblemLossItem::getId);
        List<SalesOrderProblemLossItem> all = super.baseMapper.selectList(query);
        Map<Long, List<SalesOrderProblemLossItemVO>> grouped = new LinkedHashMap<>();
        for (SalesOrderProblemLossItem item : all) {
            SalesOrderProblemLossItemVO view = BeanConvertUtils.convert(item, SalesOrderProblemLossItemVO.class);
            if (view.getAmount() != null) {
                view.setAmount(view.getAmount().setScale(2, RoundingMode.HALF_UP));
            }
            if (item.getSourceType() != null) {
                ProblemEnum.LossSourceType type = ProblemEnum.LossSourceType.ofCode(item.getSourceType());
                view.setSourceLabel(type == null ? item.getSourceType() : type.getName());
            }
            grouped.computeIfAbsent(item.getRevisionId(), key -> new ArrayList<>()).add(view);
        }
        return grouped;
    }

    @Override
    public boolean hasConfirmedReferencesToProblem(Long problemId) {
        Long count = super.baseMapper.countConfirmedReferencesToProblem(problemId);
        return count != null && count > 0;
    }

    @Override
    public List<String> listReferencingProblemNumbers(Long problemId) {
        if (problemId == null) {
            return List.of();
        }
        List<String> numbers = super.baseMapper.selectReferencingProblemNumbers(problemId);
        return numbers == null ? List.of() : numbers;
    }

    @Override
    public BigDecimal calculateMaxCompensableAmount(Long orderId, Long currentProblemId,
            List<SalesOrderProblemLossItemVO> items) {
        if (items == null || items.isEmpty()) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal newLossSum = BigDecimal.ZERO;
        BigDecimal manualCostSum = BigDecimal.ZERO;
        Map<Long, BigDecimal> purchaseRefInRev = new HashMap<>();
        Map<Long, BigDecimal> purchaseCapById = new HashMap<>();
        Map<Long, BigDecimal> problemRefInRev = new HashMap<>();

        for (SalesOrderProblemLossItemVO item : items) {
            if (item == null || item.getAmount() == null) {
                continue;
            }
            BigDecimal amount = item.getAmount();
            String sourceTypeCode = StringUtils.trimToNull(item.getSourceType());
            if (sourceTypeCode == null) {
                newLossSum = newLossSum.add(amount);
                continue;
            }
            ProblemEnum.LossSourceType sourceType = ProblemEnum.LossSourceType.ofCode(sourceTypeCode);
            if (sourceType == null || sourceType == ProblemEnum.LossSourceType.ORDER_SETTLEMENT) {
                continue;
            }
            Long sourceId = item.getSourceId();
            if (sourceType == ProblemEnum.LossSourceType.ORDER_COST) {
                SalesOrderCost cost = salesOrderCostMapper.selectById(sourceId);
                if (cost == null || cost.getAmount() == null) {
                    continue;
                }
                if (cost.getPurchaseOrderId() == null) {
                    manualCostSum = manualCostSum.add(amount);
                } else {
                    Long purchaseId = cost.getPurchaseOrderId();
                    BigDecimal purchaseCap = this.resolvePurchaseCap(purchaseId, cost.getAmount());
                    purchaseRefInRev.merge(purchaseId, amount, BigDecimal::add);
                    purchaseCapById.merge(purchaseId, purchaseCap, BigDecimal::min);
                }
                continue;
            }
            if (sourceType == ProblemEnum.LossSourceType.PURCHASE_ORDER) {
                BigDecimal purchaseCap = this.resolvePurchaseCap(sourceId, null);
                if (purchaseCap.signum() > 0) {
                    purchaseRefInRev.merge(sourceId, amount, BigDecimal::add);
                    purchaseCapById.merge(sourceId, purchaseCap, BigDecimal::min);
                }
                continue;
            }
            // PROBLEM_LOSS_ITEM 按被引用明细所属的源问题单聚合可赔付池。
            SalesOrderProblemLossItem targetItem = super.baseMapper.selectById(sourceId);
            if (targetItem == null) {
                continue;
            }
            SalesOrderProblemRevision targetRev = salesOrderProblemRevisionMapper.selectById(targetItem.getRevisionId());
            if (targetRev == null || !ProblemEnum.RevisionStatus.CONFIRMED.getCode().equals(targetRev.getStatus())) {
                continue;
            }
            problemRefInRev.merge(targetRev.getProblemId(), amount, BigDecimal::add);
        }

        if (purchaseRefInRev.isEmpty() && problemRefInRev.isEmpty()) {
            return newLossSum.add(manualCostSum).setScale(2, RoundingMode.HALF_UP);
        }

        Map<Long, SalesOrderProblemRevision> orderConfirmedRevs = this.loadOrderConfirmedRevisions(orderId);
        Map<Long, List<SalesOrderProblemLossItem>> revItems = this.loadItemsByRevisionIds(
                orderConfirmedRevs.values().stream().map(SalesOrderProblemRevision::getId).toList());
        Map<Long, BigDecimal> problemOccupiedById = this.loadProblemOccupiedAmounts(orderConfirmedRevs);
        Map<Long, BigDecimal> borrowedByProblem = this.computeBorrowedFromRefs(orderConfirmedRevs, problemOccupiedById);
        Map<Long, Long> costToPurchase = this.loadOrderCostPurchaseMap(orderId);
        Map<Long, Long> itemToProblem = this.buildItemToProblemMap(orderConfirmedRevs, revItems);

        BigDecimal purchaseCompensable = BigDecimal.ZERO;
        for (Map.Entry<Long, BigDecimal> entry : purchaseRefInRev.entrySet()) {
            Long purchaseId = entry.getKey();
            BigDecimal refInRev = entry.getValue();
            BigDecimal cap = purchaseCapById.getOrDefault(purchaseId, BigDecimal.ZERO);
            BigDecimal poPaymentOccupied = this.loadPurchasePaymentOccupied(purchaseId);
            BigDecimal otherBorrowed = this.sumOtherProblemsBorrowedForPurchase(purchaseId, currentProblemId,
                    orderConfirmedRevs, revItems, borrowedByProblem, costToPurchase);
            BigDecimal remaining = cap.subtract(poPaymentOccupied).subtract(otherBorrowed);
            if (remaining.signum() < 0) {
                remaining = BigDecimal.ZERO;
            }
            BigDecimal contrib = refInRev.compareTo(remaining) <= 0 ? refInRev : remaining;
            purchaseCompensable = purchaseCompensable.add(contrib);
        }

        BigDecimal problemCompensable = BigDecimal.ZERO;
        for (Map.Entry<Long, BigDecimal> entry : problemRefInRev.entrySet()) {
            Long srcProblemId = entry.getKey();
            BigDecimal refToSrc = entry.getValue();
            SalesOrderProblemRevision srcRev = orderConfirmedRevs.get(srcProblemId);
            if (srcRev == null) {
                continue;
            }
            BigDecimal srcNewLoss = srcRev.getNewLossAmount() == null ? BigDecimal.ZERO : srcRev.getNewLossAmount();
            BigDecimal srcOccupied = problemOccupiedById.getOrDefault(srcProblemId, BigDecimal.ZERO);
            BigDecimal otherBorrowed = this.sumOtherProblemsBorrowedForProblem(srcProblemId, currentProblemId,
                    orderConfirmedRevs, revItems, borrowedByProblem, itemToProblem);
            BigDecimal remaining = srcNewLoss.subtract(srcOccupied).subtract(otherBorrowed);
            if (remaining.signum() < 0) {
                remaining = BigDecimal.ZERO;
            }
            BigDecimal contrib = refToSrc.compareTo(remaining) <= 0 ? refToSrc : remaining;
            problemCompensable = problemCompensable.add(contrib);
        }

        return newLossSum.add(manualCostSum).add(purchaseCompensable).add(problemCompensable)
                .setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public void validateCompensationSources(Long orderId, Long currentProblemId,
            List<SalesOrderProblemLossItemVO> items, BigDecimal candidateNewLossAmount,
            BigDecimal candidateCompensationAmount, BigDecimal currentProblemPaymentOccupied) {
        BigDecimal comp = candidateCompensationAmount == null ? BigDecimal.ZERO : candidateCompensationAmount;
        BigDecimal paymentOccupied = currentProblemPaymentOccupied == null
                ? BigDecimal.ZERO : currentProblemPaymentOccupied;
        BigDecimal effectiveOccupied = comp.compareTo(paymentOccupied) >= 0 ? comp : paymentOccupied;

        if (effectiveOccupied.signum() > 0) {
            BigDecimal maxCompensable = this.calculateMaxCompensableAmount(orderId, currentProblemId, items);
            boolean exceeds = effectiveOccupied.compareTo(maxCompensable) > 0;
            Assert.isTrue(exceeds, "order.problem.compensation-exceeds-compensable",
                    "确认赔付或占用总额超过同源剩余可赔付额度 {0}，已支付或已占用的同源费用不能重复赔付",
                    maxCompensable.setScale(2, RoundingMode.HALF_UP));
        }

        // 反向守恒：若同订单其他有效问题单引用本问题单并借用了赔付额度，本问题单不得压缩剩余可赔付池。
        if (currentProblemId == null) {
            return;
        }
        Map<Long, SalesOrderProblemRevision> orderConfirmedRevs = this.loadOrderConfirmedRevisions(orderId);
        if (!orderConfirmedRevs.containsKey(currentProblemId)) {
            return;
        }
        Map<Long, List<SalesOrderProblemLossItem>> revItems = this.loadItemsByRevisionIds(
                orderConfirmedRevs.values().stream().map(SalesOrderProblemRevision::getId).toList());
        Map<Long, BigDecimal> problemOccupiedById = this.loadProblemOccupiedAmounts(orderConfirmedRevs);
        Map<Long, BigDecimal> borrowedByProblem = this.computeBorrowedFromRefs(orderConfirmedRevs, problemOccupiedById);
        Map<Long, Long> itemToProblem = this.buildItemToProblemMap(orderConfirmedRevs, revItems);
        BigDecimal otherBorrowedFromSelf = this.sumOtherProblemsBorrowedForProblem(currentProblemId, currentProblemId,
                orderConfirmedRevs, revItems, borrowedByProblem, itemToProblem);
        if (otherBorrowedFromSelf.signum() > 0) {
            BigDecimal newLoss = candidateNewLossAmount == null ? BigDecimal.ZERO : candidateNewLossAmount;
            BigDecimal maxAllowedSelf = newLoss.subtract(otherBorrowedFromSelf);
            if (maxAllowedSelf.signum() < 0) {
                maxAllowedSelf = BigDecimal.ZERO;
            }
            boolean poolBroken = effectiveOccupied.compareTo(maxAllowedSelf) > 0;
            Assert.isTrue(poolBroken, "order.problem.compensation-exceeds-compensable",
                    "确认赔付或占用总额超过同源剩余可赔付额度 {0}，已支付或已占用的同源费用不能重复赔付",
                    maxAllowedSelf.setScale(2, RoundingMode.HALF_UP));
        }
    }

    @Override
    public Map<Long, Integer> validateAndMapReferencedItemsForChange(Long problemId, Long confirmedRevisionId,
            List<SalesOrderProblemLossItemVO> candidateItems) {
        if (confirmedRevisionId == null) {
            return Map.of();
        }
        List<ProblemLossItemReference> references = super.baseMapper.selectConfirmedReferencesByRevision(
                confirmedRevisionId, problemId);
        if (references == null || references.isEmpty()) {
            return Map.of();
        }
        List<SalesOrderProblemLossItem> oldItems = this.listByRevision(confirmedRevisionId);
        Map<Long, SalesOrderProblemLossItem> oldById = new HashMap<>();
        for (SalesOrderProblemLossItem oldItem : oldItems) {
            oldById.put(oldItem.getId(), oldItem);
        }
        List<SalesOrderProblemLossItemVO> candidates = candidateItems == null ? List.of() : candidateItems;
        Set<Integer> matchedIndices = new HashSet<>();
        Map<Long, Integer> mapping = new LinkedHashMap<>();

        for (ProblemLossItemReference ref : references) {
            SalesOrderProblemLossItem oldItem = oldById.get(ref.getSourceItemId());
            if (oldItem == null) {
                continue;
            }
            BigDecimal requiredAmount = ref.getReferencedAmount() == null ? BigDecimal.ZERO : ref.getReferencedAmount();
            String oldDesc = oldItem.getDescription() == null ? "" : oldItem.getDescription().strip();
            int matchedIdx = this.findMatchingCandidateIndex(candidates, matchedIndices, oldItem, oldDesc, requiredAmount);
            if (matchedIdx < 0) {
                Assert.isTrue(true, "order.problem.change-referenced-loss-protected",
                        "其他有效问题单（{0}）引用了本问题单的损失明细“{1}”，不能删除、替换或将金额降低至已引用金额 {2} 以下",
                        ref.getReferencingProblemNumbers(), oldDesc, requiredAmount.setScale(2, RoundingMode.HALF_UP));
            }
            SalesOrderProblemLossItemVO matched = candidates.get(matchedIdx);
            boolean amountInsufficient = matched.getAmount() == null
                    || matched.getAmount().compareTo(requiredAmount) < 0;
            Assert.isTrue(amountInsufficient, "order.problem.change-referenced-loss-protected",
                    "其他有效问题单（{0}）引用了本问题单的损失明细“{1}”，不能删除、替换或将金额降低至已引用金额 {2} 以下",
                    ref.getReferencingProblemNumbers(), oldDesc, requiredAmount.setScale(2, RoundingMode.HALF_UP));
            matchedIndices.add(matchedIdx);
            mapping.put(oldItem.getId(), matchedIdx);
        }
        return mapping;
    }

    @Override
    public void rebindReferencedItemsOnReconfirm(Long orderId, Long problemId, Long oldConfirmedRevisionId,
            List<SalesOrderProblemLossItem> newConfirmedItems) {
        if (oldConfirmedRevisionId == null) {
            return;
        }
        List<SalesOrderProblemLossItemVO> newViews = BeanConvertUtils.mapList(
                newConfirmedItems == null ? List.of() : newConfirmedItems, SalesOrderProblemLossItemVO.class);
        Map<Long, Integer> mapping = this.validateAndMapReferencedItemsForChange(
                problemId, oldConfirmedRevisionId, newViews);
        if (mapping.isEmpty()) {
            return;
        }
        for (Map.Entry<Long, Integer> entry : mapping.entrySet()) {
            Long oldItemId = entry.getKey();
            Long newItemId = newConfirmedItems.get(entry.getValue()).getId();
            if (!Objects.equals(oldItemId, newItemId)) {
                super.baseMapper.rebindProblemItemReferences(orderId, oldItemId, newItemId);
            }
        }
    }

    private int findMatchingCandidateIndex(List<SalesOrderProblemLossItemVO> candidates, Set<Integer> matchedIndices,
            SalesOrderProblemLossItem oldItem, String oldDesc, BigDecimal requiredAmount) {
        // 1) 优先按显式传入的明细 ID 精确匹配（同为新增损失项）
        for (int i = 0; i < candidates.size(); i++) {
            if (matchedIndices.contains(i)) {
                continue;
            }
            SalesOrderProblemLossItemVO candidate = candidates.get(i);
            if (candidate == null || StringUtils.trimToNull(candidate.getSourceType()) != null) {
                continue;
            }
            if (candidate.getId() != null && candidate.getId().equals(oldItem.getId())) {
                return i;
            }
        }
        // 2) 按去空白描述精确匹配，优先选择金额满足引用下限且最接近原金额的候选行
        int bestSatisfying = -1;
        BigDecimal bestDiff = null;
        int fallbackSameDesc = -1;
        for (int i = 0; i < candidates.size(); i++) {
            if (matchedIndices.contains(i)) {
                continue;
            }
            SalesOrderProblemLossItemVO candidate = candidates.get(i);
            if (candidate == null || StringUtils.trimToNull(candidate.getSourceType()) != null) {
                continue;
            }
            String candDesc = candidate.getDescription() == null ? "" : candidate.getDescription().strip();
            if (!oldDesc.equals(candDesc)) {
                continue;
            }
            if (fallbackSameDesc < 0) {
                fallbackSameDesc = i;
            }
            if (candidate.getAmount() != null && candidate.getAmount().compareTo(requiredAmount) >= 0) {
                BigDecimal diff = oldItem.getAmount() == null
                        ? BigDecimal.ZERO : candidate.getAmount().subtract(oldItem.getAmount()).abs();
                if (bestSatisfying < 0 || diff.compareTo(bestDiff) < 0) {
                    bestSatisfying = i;
                    bestDiff = diff;
                }
            }
        }
        return bestSatisfying >= 0 ? bestSatisfying : fallbackSameDesc;
    }

    private BigDecimal resolvePurchaseCap(Long purchaseOrderId, BigDecimal costAmount) {
        if (purchaseOrderId == null) {
            return BigDecimal.ZERO;
        }
        LambdaQueryWrapper<PurchaseOrderRevision> revQuery = Wrappers.lambdaQuery();
        revQuery.eq(PurchaseOrderRevision::getPurchaseOrderId, purchaseOrderId);
        revQuery.eq(PurchaseOrderRevision::getStatus, PurchaseEnum.RevisionStatus.APPROVED.getCode());
        PurchaseOrderRevision approved = purchaseOrderRevisionMapper.selectOne(revQuery);
        BigDecimal approvedTotal = approved == null || approved.getTotalAmount() == null
                ? BigDecimal.ZERO : approved.getTotalAmount();
        if (costAmount == null) {
            return approvedTotal;
        }
        return approvedTotal.signum() > 0 ? approvedTotal.min(costAmount) : costAmount;
    }

    private BigDecimal loadPurchasePaymentOccupied(Long purchaseOrderId) {
        LambdaQueryWrapper<PaymentOrder> query = Wrappers.lambdaQuery();
        query.eq(PaymentOrder::getPurchaseOrderId, purchaseOrderId);
        List<PaymentOrder> payments = paymentOrderMapper.selectList(query);
        if (payments.isEmpty()) {
            return BigDecimal.ZERO;
        }
        List<Long> paymentIds = payments.stream().map(PaymentOrder::getId).toList();
        Map<Long, PaymentNetStats> stats = this.loadPaymentNetStatsMap(paymentIds);
        return this.sumPaymentOccupied(payments, stats);
    }

    private Map<Long, SalesOrderProblemRevision> loadOrderConfirmedRevisions(Long orderId) {
        LambdaQueryWrapper<SalesOrderProblem> problemQuery = Wrappers.lambdaQuery();
        problemQuery.eq(SalesOrderProblem::getOrderId, orderId);
        problemQuery.ne(SalesOrderProblem::getStatus, ProblemEnum.Status.VOIDED.getCode());
        List<SalesOrderProblem> problems = salesOrderProblemMapper.selectList(problemQuery);
        if (problems.isEmpty()) {
            return Map.of();
        }
        List<Long> problemIds = problems.stream().map(SalesOrderProblem::getId).toList();
        LambdaQueryWrapper<SalesOrderProblemRevision> revQuery = Wrappers.lambdaQuery();
        revQuery.in(SalesOrderProblemRevision::getProblemId, problemIds);
        revQuery.eq(SalesOrderProblemRevision::getStatus, ProblemEnum.RevisionStatus.CONFIRMED.getCode());
        List<SalesOrderProblemRevision> revisions = salesOrderProblemRevisionMapper.selectList(revQuery);
        Map<Long, SalesOrderProblemRevision> map = new HashMap<>();
        for (SalesOrderProblemRevision rev : revisions) {
            map.put(rev.getProblemId(), rev);
        }
        return map;
    }

    private Map<Long, List<SalesOrderProblemLossItem>> loadItemsByRevisionIds(List<Long> revisionIds) {
        if (revisionIds == null || revisionIds.isEmpty()) {
            return Map.of();
        }
        LambdaQueryWrapper<SalesOrderProblemLossItem> query = Wrappers.lambdaQuery();
        query.in(SalesOrderProblemLossItem::getRevisionId, revisionIds);
        List<SalesOrderProblemLossItem> all = super.baseMapper.selectList(query);
        Map<Long, List<SalesOrderProblemLossItem>> grouped = new HashMap<>();
        for (SalesOrderProblemLossItem item : all) {
            grouped.computeIfAbsent(item.getRevisionId(), key -> new ArrayList<>()).add(item);
        }
        return grouped;
    }

    private Map<Long, BigDecimal> loadProblemOccupiedAmounts(
            Map<Long, SalesOrderProblemRevision> confirmedRevsByProblem) {
        if (confirmedRevsByProblem.isEmpty()) {
            return Map.of();
        }
        List<Long> problemIds = new ArrayList<>(confirmedRevsByProblem.keySet());
        LambdaQueryWrapper<PaymentOrder> payQuery = Wrappers.lambdaQuery();
        payQuery.eq(PaymentOrder::getSourceType, PaymentEnum.SourceType.COMPENSATION.getCode());
        payQuery.in(PaymentOrder::getSourceId, problemIds);
        List<PaymentOrder> payments = paymentOrderMapper.selectList(payQuery);
        Map<Long, List<PaymentOrder>> paymentsByProblem = new HashMap<>();
        for (PaymentOrder payment : payments) {
            paymentsByProblem.computeIfAbsent(payment.getSourceId(), key -> new ArrayList<>()).add(payment);
        }
        List<Long> paymentIds = payments.stream().map(PaymentOrder::getId).toList();
        Map<Long, PaymentNetStats> stats = this.loadPaymentNetStatsMap(paymentIds);

        Map<Long, BigDecimal> occupied = new HashMap<>();
        for (Map.Entry<Long, SalesOrderProblemRevision> entry : confirmedRevsByProblem.entrySet()) {
            Long problemId = entry.getKey();
            SalesOrderProblemRevision rev = entry.getValue();
            BigDecimal confirmedComp = rev.getCompensationAmount() == null
                    ? BigDecimal.ZERO : rev.getCompensationAmount();
            List<PaymentOrder> problemPayments = paymentsByProblem.getOrDefault(problemId, List.of());
            BigDecimal paymentOccupied = this.sumPaymentOccupied(problemPayments, stats);
            occupied.put(problemId, confirmedComp.compareTo(paymentOccupied) >= 0 ? confirmedComp : paymentOccupied);
        }
        return occupied;
    }

    private Map<Long, BigDecimal> computeBorrowedFromRefs(
            Map<Long, SalesOrderProblemRevision> confirmedRevsByProblem,
            Map<Long, BigDecimal> problemOccupiedById) {
        Map<Long, BigDecimal> borrowed = new HashMap<>();
        for (Map.Entry<Long, SalesOrderProblemRevision> entry : confirmedRevsByProblem.entrySet()) {
            Long problemId = entry.getKey();
            SalesOrderProblemRevision rev = entry.getValue();
            BigDecimal newLoss = rev.getNewLossAmount() == null ? BigDecimal.ZERO : rev.getNewLossAmount();
            BigDecimal occupied = problemOccupiedById.getOrDefault(problemId, BigDecimal.ZERO);
            BigDecimal diff = occupied.subtract(newLoss);
            borrowed.put(problemId, diff.signum() > 0 ? diff : BigDecimal.ZERO);
        }
        return borrowed;
    }

    private Map<Long, Long> loadOrderCostPurchaseMap(Long orderId) {
        LambdaQueryWrapper<SalesOrderCost> query = Wrappers.lambdaQuery();
        query.eq(SalesOrderCost::getOrderId, orderId);
        query.isNotNull(SalesOrderCost::getPurchaseOrderId);
        List<SalesOrderCost> costs = salesOrderCostMapper.selectList(query);
        Map<Long, Long> map = new HashMap<>();
        for (SalesOrderCost cost : costs) {
            map.put(cost.getId(), cost.getPurchaseOrderId());
        }
        return map;
    }

    private Map<Long, Long> buildItemToProblemMap(Map<Long, SalesOrderProblemRevision> confirmedRevsByProblem,
            Map<Long, List<SalesOrderProblemLossItem>> revItems) {
        Map<Long, Long> map = new HashMap<>();
        for (Map.Entry<Long, SalesOrderProblemRevision> entry : confirmedRevsByProblem.entrySet()) {
            Long problemId = entry.getKey();
            List<SalesOrderProblemLossItem> items = revItems.getOrDefault(entry.getValue().getId(), List.of());
            for (SalesOrderProblemLossItem item : items) {
                map.put(item.getId(), problemId);
            }
        }
        return map;
    }

    private BigDecimal sumOtherProblemsBorrowedForPurchase(Long purchaseOrderId, Long excludeProblemId,
            Map<Long, SalesOrderProblemRevision> orderConfirmedRevs,
            Map<Long, List<SalesOrderProblemLossItem>> revItems,
            Map<Long, BigDecimal> borrowedByProblem,
            Map<Long, Long> costToPurchase) {
        BigDecimal total = BigDecimal.ZERO;
        for (Map.Entry<Long, SalesOrderProblemRevision> entry : orderConfirmedRevs.entrySet()) {
            Long problemId = entry.getKey();
            if (Objects.equals(problemId, excludeProblemId)) {
                continue;
            }
            BigDecimal borrowed = borrowedByProblem.getOrDefault(problemId, BigDecimal.ZERO);
            if (borrowed.signum() <= 0) {
                continue;
            }
            BigDecimal refAmount = BigDecimal.ZERO;
            List<SalesOrderProblemLossItem> items = revItems.getOrDefault(entry.getValue().getId(), List.of());
            for (SalesOrderProblemLossItem item : items) {
                if (ProblemEnum.LossSourceType.PURCHASE_ORDER.getCode().equals(item.getSourceType())
                        && Objects.equals(purchaseOrderId, item.getSourceId())) {
                    refAmount = refAmount.add(item.getAmount());
                } else if (ProblemEnum.LossSourceType.ORDER_COST.getCode().equals(item.getSourceType())
                        && Objects.equals(purchaseOrderId, costToPurchase.get(item.getSourceId()))) {
                    refAmount = refAmount.add(item.getAmount());
                }
            }
            if (refAmount.signum() > 0) {
                total = total.add(refAmount.compareTo(borrowed) <= 0 ? refAmount : borrowed);
            }
        }
        return total;
    }

    private BigDecimal sumOtherProblemsBorrowedForProblem(Long srcProblemId, Long excludeProblemId,
            Map<Long, SalesOrderProblemRevision> orderConfirmedRevs,
            Map<Long, List<SalesOrderProblemLossItem>> revItems,
            Map<Long, BigDecimal> borrowedByProblem,
            Map<Long, Long> itemToProblem) {
        BigDecimal total = BigDecimal.ZERO;
        for (Map.Entry<Long, SalesOrderProblemRevision> entry : orderConfirmedRevs.entrySet()) {
            Long problemId = entry.getKey();
            if (Objects.equals(problemId, excludeProblemId) || Objects.equals(problemId, srcProblemId)) {
                continue;
            }
            BigDecimal borrowed = borrowedByProblem.getOrDefault(problemId, BigDecimal.ZERO);
            if (borrowed.signum() <= 0) {
                continue;
            }
            BigDecimal refAmount = BigDecimal.ZERO;
            List<SalesOrderProblemLossItem> items = revItems.getOrDefault(entry.getValue().getId(), List.of());
            for (SalesOrderProblemLossItem item : items) {
                if (ProblemEnum.LossSourceType.PROBLEM_LOSS_ITEM.getCode().equals(item.getSourceType())
                        && Objects.equals(srcProblemId, itemToProblem.get(item.getSourceId()))) {
                    refAmount = refAmount.add(item.getAmount());
                }
            }
            if (refAmount.signum() > 0) {
                total = total.add(refAmount.compareTo(borrowed) <= 0 ? refAmount : borrowed);
            }
        }
        return total;
    }

    private Map<Long, PaymentNetStats> loadPaymentNetStatsMap(List<Long> paymentIds) {
        if (paymentIds == null || paymentIds.isEmpty()) {
            return Map.of();
        }
        List<Long> unique = paymentIds.stream().filter(Objects::nonNull).distinct().toList();
        if (unique.isEmpty()) {
            return Map.of();
        }
        Map<Long, PaymentNetStats> map = new HashMap<>();
        for (PaymentNetStats stat : paymentOrderMapper.selectNetStats(unique)) {
            map.put(stat.getPaymentId(), stat);
        }
        return map;
    }

    private BigDecimal sumPaymentOccupied(List<PaymentOrder> payments, Map<Long, PaymentNetStats> stats) {
        BigDecimal total = BigDecimal.ZERO;
        for (PaymentOrder payment : payments) {
            PaymentNetStats stat = stats.get(payment.getId());
            BigDecimal netPaid = stat == null || stat.getNetPaidAmount() == null
                    ? BigDecimal.ZERO : stat.getNetPaidAmount();
            if (netPaid.signum() < 0) {
                netPaid = BigDecimal.ZERO;
            }
            BigDecimal unknownAmount = stat == null || stat.getUnknownAmount() == null
                    ? BigDecimal.ZERO : stat.getUnknownAmount();
            if (unknownAmount.signum() < 0) {
                unknownAmount = BigDecimal.ZERO;
            }
            BigDecimal paidPlusUnknown = netPaid.add(unknownAmount);
            if (PurchaseEnum.PaymentStatus.ACTIVE.getCode().equals(payment.getStatus())) {
                BigDecimal scheduled = payment.getAmount() == null ? BigDecimal.ZERO : payment.getAmount();
                total = total.add(scheduled.compareTo(paidPlusUnknown) >= 0 ? scheduled : paidPlusUnknown);
            } else if (paidPlusUnknown.signum() > 0) {
                total = total.add(paidPlusUnknown);
            }
        }
        return total;
    }

    @Override
    public List<ProblemLossItemSnapshot> toSnapshots(List<SalesOrderProblemLossItem> items) {
        if (items == null || items.isEmpty()) {
            return List.of();
        }
        List<ProblemLossItemSnapshot> snapshots = new ArrayList<>();
        for (SalesOrderProblemLossItem item : items) {
            ProblemLossItemSnapshot snap = new ProblemLossItemSnapshot();
            snap.setId(item.getId());
            snap.setDescription(item.getDescription());
            snap.setAmount(item.getAmount());
            snap.setSourceType(item.getSourceType());
            snap.setSourceId(item.getSourceId());
            snap.setSortOrder(item.getSortOrder());
            snapshots.add(snap);
        }
        return snapshots;
    }
}
