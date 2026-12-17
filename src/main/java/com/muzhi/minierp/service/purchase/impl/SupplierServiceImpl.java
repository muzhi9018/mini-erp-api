package com.muzhi.minierp.service.purchase.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.muzhi.minierp.entity.finance.PaymentOrder;
import com.muzhi.minierp.entity.purchase.PurchaseChange;
import com.muzhi.minierp.entity.purchase.PurchaseOrder;
import com.muzhi.minierp.entity.purchase.Supplier;
import com.muzhi.minierp.enums.OrderEnum;
import com.muzhi.minierp.enums.PaymentEnum;
import com.muzhi.minierp.enums.PurchaseEnum;
import com.muzhi.minierp.mapper.finance.PaymentOrderMapper;
import com.muzhi.minierp.mapper.purchase.PurchaseOrderMapper;
import com.muzhi.minierp.mapper.purchase.SupplierMapper;
import com.muzhi.minierp.model.finance.PaymentNetStats;
import com.muzhi.minierp.model.purchase.PurchaseChangeSnapshot;
import com.muzhi.minierp.service.purchase.IPurchaseChangeService;
import com.muzhi.minierp.service.purchase.ISupplierService;
import com.muzhi.minierp.service.purchase.PurchaseSubmissionHash;
import com.muzhi.minierp.service.purchase.PurchaseSupport;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.purchase.PurchaseChangeVO;
import com.muzhi.minierp.vo.purchase.SupplierPaymentSyncTargetVO;
import com.muzhi.minierp.vo.purchase.SupplierSyncPreviewVO;
import com.muzhi.minierp.vo.purchase.SupplierVO;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * <p>
 * 供应商档案建档、启停、收款资料变更及符合条件的未付款单确认同步服务。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Service
@RequiredArgsConstructor
public class SupplierServiceImpl extends ServiceImpl<SupplierMapper, Supplier> implements ISupplierService {

    private final PaymentOrderMapper paymentOrderMapper;

    private final PurchaseOrderMapper purchaseOrderMapper;

    private final IPurchaseChangeService purchaseChangeService;

    private final PurchaseSupport support;

    @Override
    public IPage<SupplierVO> list(SupplierVO query, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<Supplier> criteria = Wrappers.lambdaQuery();
        if (query != null) {
            this.likeIgnoreCase(criteria, "name", query.getName());
            this.likeIgnoreCase(criteria, "contact_name", query.getContactName());
            this.likeIgnoreCase(criteria, "contact_phone", query.getContactPhone());
            this.likeIgnoreCase(criteria, "account_name", query.getAccountName());
            this.likeIgnoreCase(criteria, "bank_name", query.getBankName());
            this.likeIgnoreCase(criteria, "account_no", query.getAccountNo());
            criteria.eq(StringUtils.isNotBlank(query.getStatus()), Supplier::getStatus, query.getStatus());
        }
        criteria.orderByDesc(Supplier::getGmtModified, Supplier::getId);
        Page<Supplier> page = new Page<>(pageNum, pageSize);
        super.baseMapper.selectPage(page, criteria);
        List<SupplierVO> views = BeanConvertUtils.mapList(page.getRecords(), SupplierVO.class);
        Map<Long, String> names = support.userNames(views.stream().map(SupplierVO::getCreateUser).toList());
        for (SupplierVO view : views) {
            view.setCreatorName(names.get(view.getCreateUser()));
        }
        Page<SupplierVO> result = new Page<>(pageNum, pageSize, page.getTotal());
        result.setRecords(views);
        return result;
    }

    @Override
    public SupplierVO detail(Long id) {
        Supplier supplier = super.baseMapper.selectById(id);
        Assert.isNull(supplier, "purchase.supplier.not-found", "供应商不存在或已删除");
        SupplierVO view = BeanConvertUtils.convert(supplier, SupplierVO.class);
        view.setCreatorName(support.userName(supplier.getCreateUser()));
        return view;
    }

    @Override
    public List<SupplierVO> options() {
        LambdaQueryWrapper<Supplier> query = Wrappers.lambdaQuery();
        query.eq(Supplier::getStatus, OrderEnum.ConfigStatus.ENABLED.getCode());
        query.orderByAsc(Supplier::getName, Supplier::getId);
        List<Supplier> suppliers = super.baseMapper.selectList(query);
        boolean allowBank = support.canReadSupplierBankDetails();
        List<SupplierVO> views = new ArrayList<>();
        for (Supplier supplier : suppliers) {
            SupplierVO view = BeanConvertUtils.convert(supplier, SupplierVO.class);
            if (!allowBank) {
                view.setAccountName(null);
                view.setBankName(null);
                view.setAccountNo(null);
            }
            views.add(view);
        }
        return views;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SupplierVO create(SupplierVO form) {
        support.requireUser();
        String hash = form.getRequestId() == null ? null : this.hashCreate(form);
        PurchaseChange existing = purchaseChangeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null) {
            return this.detail(existing.getTargetId());
        }
        Supplier supplier = new Supplier();
        supplier.setId(IdWorker.getId());
        supplier.setName(form.getName().strip());
        supplier.setContactName(StringUtils.trimToNull(form.getContactName()));
        supplier.setContactPhone(StringUtils.trimToNull(form.getContactPhone()));
        supplier.setAccountName(form.getAccountName().strip());
        supplier.setBankName(form.getBankName().strip());
        // 账号按文本原样保存并保留前导零，仅去除首尾空白。
        supplier.setAccountNo(form.getAccountNo().strip());
        supplier.setStatus(OrderEnum.ConfigStatus.ENABLED.getCode());
        supplier.setVersion(0);
        supplier.setIsDeleted(false);
        super.baseMapper.insert(supplier);

        PurchaseChangeSnapshot after = this.snapshotSupplier(supplier, null, null);
        purchaseChangeService.append(null, null, PurchaseEnum.ChangeTarget.SUPPLIER, supplier.getId(),
                supplier.getVersion(), PurchaseEnum.ChangeAction.CREATE, null, after, form.getRequestId(), hash);
        return this.detail(supplier.getId());
    }

    @Override
    public SupplierSyncPreviewVO previewSync(SupplierVO form) {
        support.requireUser();
        Supplier supplier = super.baseMapper.selectById(form.getId());
        Assert.isNull(supplier, "purchase.supplier.not-found", "供应商不存在或已删除");
        boolean versionConflict = !Objects.equals(supplier.getVersion(), form.getVersion());
        Assert.isTrue(versionConflict, "purchase.supplier.version-conflict", "供应商资料已更新，请重新读取后确认");

        String newAccountName = form.getAccountName().strip();
        String newBankName = form.getBankName().strip();
        String newAccountNo = form.getAccountNo().strip();
        boolean bankChanged = this.bankChanged(supplier, newAccountName, newBankName, newAccountNo);

        SupplierSyncPreviewVO preview = new SupplierSyncPreviewVO();
        preview.setSupplierId(supplier.getId());
        preview.setSupplierVersion(supplier.getVersion());
        preview.setPaymentAccountChanged(bankChanged);
        preview.setOldAccountName(supplier.getAccountName());
        preview.setOldBankName(supplier.getBankName());
        preview.setOldAccountNo(supplier.getAccountNo());
        preview.setNewAccountName(newAccountName);
        preview.setNewBankName(newBankName);
        preview.setNewAccountNo(newAccountNo);
        if (!bankChanged) {
            preview.setAffectedPayments(List.of());
            return preview;
        }
        List<PaymentOrder> eligible = this.findEligibleUnpaidPayments(supplier.getId(), false);
        preview.setAffectedPayments(this.buildSyncTargets(eligible));
        return preview;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SupplierVO update(SupplierVO form) {
        support.requireUser();
        String hash = form.getRequestId() == null ? null : this.hashUpdate(form);
        PurchaseChange existing = purchaseChangeService.lockAndCheckRequest(form.getRequestId(), hash);
        if (existing != null) {
            return this.detail(existing.getTargetId());
        }
        Supplier locked = super.baseMapper.selectForUpdate(form.getId());
        Assert.isNull(locked, "purchase.supplier.not-found", "供应商不存在或已删除");
        boolean versionConflict = !Objects.equals(locked.getVersion(), form.getVersion());
        Assert.isTrue(versionConflict, "purchase.supplier.version-conflict", "供应商资料已更新，请重新读取后确认");

        String newName = form.getName().strip();
        String newContactName = StringUtils.trimToNull(form.getContactName());
        String newContactPhone = StringUtils.trimToNull(form.getContactPhone());
        String newAccountName = form.getAccountName().strip();
        String newBankName = form.getBankName().strip();
        String newAccountNo = form.getAccountNo().strip();
        boolean bankChanged = this.bankChanged(locked, newAccountName, newBankName, newAccountNo);

        List<PaymentOrder> eligible = bankChanged
                ? this.findEligibleUnpaidPayments(locked.getId(), true)
                : List.of();
        if (bankChanged && !eligible.isEmpty()) {
            Assert.isNull(form.getSyncUnpaidPayments(), "purchase.supplier.sync-choice-required",
                    "存在已生成且尚未付款的供应商付款单，请确认是否同步修改收款资料");
        }
        if (bankChanged && Boolean.TRUE.equals(form.getSyncUnpaidPayments()) && !eligible.isEmpty()) {
            boolean missingTargets = form.getSyncTargets() == null || form.getSyncTargets().isEmpty();
            Assert.isTrue(missingTargets, "purchase.supplier.sync-targets-required",
                    "确认同步未付款单时必须提交预览确认的付款单清单与版本");
            this.verifySyncTargets(eligible, form.getSyncTargets());
        } else if (bankChanged && form.getSyncTargets() != null) {
            this.verifySyncTargets(eligible, form.getSyncTargets());
        }

        PurchaseChangeSnapshot before = this.snapshotSupplier(locked, null, null);
        // 使用 UpdateWrapper 显式写入，允许清空联系人与联系电话为 null。
        LambdaUpdateWrapper<Supplier> supplierUpdate = Wrappers.lambdaUpdate();
        supplierUpdate.eq(Supplier::getId, locked.getId());
        supplierUpdate.set(Supplier::getName, newName);
        supplierUpdate.set(Supplier::getContactName, newContactName);
        supplierUpdate.set(Supplier::getContactPhone, newContactPhone);
        supplierUpdate.set(Supplier::getAccountName, newAccountName);
        supplierUpdate.set(Supplier::getBankName, newBankName);
        supplierUpdate.set(Supplier::getAccountNo, newAccountNo);
        Supplier versionCarrier = new Supplier();
        versionCarrier.setVersion(locked.getVersion());
        int updated = super.baseMapper.update(versionCarrier, supplierUpdate);
        Assert.isTrue(updated != 1, "purchase.supplier.version-conflict", "供应商资料已更新，请重新读取后确认");

        List<String> affectedNumbers = new ArrayList<>();
        if (bankChanged && Boolean.TRUE.equals(form.getSyncUnpaidPayments()) && !eligible.isEmpty()) {
            Map<Long, PurchaseOrder> orderByPurchase = this.loadOrderByPayments(eligible);
            for (PaymentOrder payment : eligible) {
                PurchaseChangeSnapshot paymentBefore = support.snapshotPayment(payment, BigDecimal.ZERO);
                PaymentOrder paymentPatch = new PaymentOrder();
                paymentPatch.setId(payment.getId());
                paymentPatch.setVersion(payment.getVersion());
                paymentPatch.setAccountName(newAccountName);
                paymentPatch.setBankName(newBankName);
                paymentPatch.setAccountNo(newAccountNo);
                int paymentUpdated = paymentOrderMapper.updateById(paymentPatch);
                Assert.isTrue(paymentUpdated != 1, "purchase.supplier.sync-list-changed",
                        "受影响的未付款单列表或状态已变化，请重新预览并确认");
                payment.setAccountName(newAccountName);
                payment.setBankName(newBankName);
                payment.setAccountNo(newAccountNo);
                payment.setVersion(paymentPatch.getVersion());
                affectedNumbers.add(payment.getPaymentNumber());

                PurchaseOrder order = orderByPurchase.get(payment.getPurchaseOrderId());
                Long purchaseOrderId = order == null ? null : order.getId();
                Long orderId = order == null ? null : order.getOrderId();
                PurchaseChangeSnapshot paymentAfter = support.snapshotPayment(payment, BigDecimal.ZERO);
                purchaseChangeService.append(purchaseOrderId, orderId, PurchaseEnum.ChangeTarget.PAYMENT,
                        payment.getId(), payment.getVersion(), PurchaseEnum.ChangeAction.SYNC_PAYEE_ACCOUNT,
                        paymentBefore, paymentAfter, null, null);
            }
        } else if (bankChanged && !eligible.isEmpty()) {
            for (PaymentOrder payment : eligible) {
                affectedNumbers.add(payment.getPaymentNumber());
            }
        }

        Supplier latest = super.baseMapper.selectById(locked.getId());
        PurchaseChangeSnapshot after = this.snapshotSupplier(latest,
                bankChanged ? form.getSyncUnpaidPayments() : null,
                affectedNumbers.isEmpty() ? null : affectedNumbers);
        purchaseChangeService.append(null, null, PurchaseEnum.ChangeTarget.SUPPLIER, latest.getId(),
                latest.getVersion(), PurchaseEnum.ChangeAction.UPDATE, before, after, form.getRequestId(), hash);
        return this.detail(latest.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SupplierVO changeStatus(SupplierVO form) {
        support.requireUser();
        Supplier locked = super.baseMapper.selectForUpdate(form.getId());
        Assert.isNull(locked, "purchase.supplier.not-found", "供应商不存在或已删除");
        boolean versionConflict = !Objects.equals(locked.getVersion(), form.getVersion());
        Assert.isTrue(versionConflict, "purchase.supplier.version-conflict", "供应商资料已更新，请重新读取后确认");
        boolean unchanged = Objects.equals(locked.getStatus(), form.getStatus());
        Assert.isTrue(unchanged, "purchase.supplier.status-unchanged", "供应商已是目标状态，请重新读取后确认");

        PurchaseChangeSnapshot before = this.snapshotSupplier(locked, null, null);
        Supplier patch = new Supplier();
        patch.setId(locked.getId());
        patch.setVersion(locked.getVersion());
        patch.setStatus(form.getStatus());
        int updated = super.baseMapper.updateById(patch);
        Assert.isTrue(updated != 1, "purchase.supplier.version-conflict", "供应商资料已更新，请重新读取后确认");

        Supplier latest = super.baseMapper.selectById(locked.getId());
        PurchaseChangeSnapshot after = this.snapshotSupplier(latest, null, null);
        purchaseChangeService.append(null, null, PurchaseEnum.ChangeTarget.SUPPLIER, latest.getId(),
                latest.getVersion(), PurchaseEnum.ChangeAction.CHANGE_STATUS, before, after, null, null);
        return this.detail(latest.getId());
    }

    @Override
    public IPage<PurchaseChangeVO> changes(Long supplierId, Integer pageNum, Integer pageSize) {
        Supplier supplier = super.baseMapper.selectById(supplierId);
        Assert.isNull(supplier, "purchase.supplier.not-found", "供应商不存在或已删除");
        return purchaseChangeService.listBySupplier(supplierId, pageNum, pageSize);
    }

    /**
     * 只筛选有效、从未实付（postedCount=0）且无待核对结果（unknownCount=0）的供应商直付付款单。
     */
    private List<PaymentOrder> findEligibleUnpaidPayments(Long supplierId, boolean lock) {
        List<PaymentOrder> active;
        if (lock) {
            active = paymentOrderMapper.selectActiveSupplierPaymentsForUpdate(supplierId);
        } else {
            LambdaQueryWrapper<PaymentOrder> query = Wrappers.lambdaQuery();
            query.eq(PaymentOrder::getSourceType, PaymentEnum.SourceType.PURCHASE.getCode());
            query.eq(PaymentOrder::getPayeeId, supplierId);
            query.eq(PaymentOrder::getStatus, PurchaseEnum.PaymentStatus.ACTIVE.getCode());
            query.orderByAsc(PaymentOrder::getId);
            active = paymentOrderMapper.selectList(query);
        }
        if (active.isEmpty()) {
            return List.of();
        }
        Map<Long, PaymentNetStats> stats = support.loadNetStats(
                active.stream().map(PaymentOrder::getId).toList());
        List<PaymentOrder> eligible = new ArrayList<>();
        for (PaymentOrder payment : active) {
            PaymentNetStats stat = stats.get(payment.getId());
            boolean hasPosted = stat != null && stat.getPostedCount() != null && stat.getPostedCount() > 0;
            boolean hasUnknown = stat != null && stat.getUnknownCount() != null && stat.getUnknownCount() > 0;
            if (!hasPosted && !hasUnknown) {
                eligible.add(payment);
            }
        }
        return eligible;
    }

    private void verifySyncTargets(List<PaymentOrder> eligible, List<SupplierPaymentSyncTargetVO> targets) {
        if (eligible.size() != targets.size()) {
            Assert.isTrue(true, "purchase.supplier.sync-list-changed",
                    "受影响的未付款单列表或状态已变化，请重新预览并确认");
        }
        Map<Long, Integer> expected = new HashMap<>();
        for (SupplierPaymentSyncTargetVO target : targets) {
            expected.put(target.getPaymentId(), target.getVersion());
        }
        for (PaymentOrder payment : eligible) {
            Integer expectedVersion = expected.get(payment.getId());
            boolean mismatch = expectedVersion == null || !expectedVersion.equals(payment.getVersion());
            Assert.isTrue(mismatch, "purchase.supplier.sync-list-changed",
                    "受影响的未付款单列表或状态已变化，请重新预览并确认");
        }
    }

    private List<SupplierPaymentSyncTargetVO> buildSyncTargets(List<PaymentOrder> payments) {
        if (payments.isEmpty()) {
            return List.of();
        }
        Map<Long, PurchaseOrder> orderByPurchase = this.loadOrderByPayments(payments);
        List<SupplierPaymentSyncTargetVO> list = new ArrayList<>();
        for (PaymentOrder payment : payments) {
            SupplierPaymentSyncTargetVO target = new SupplierPaymentSyncTargetVO();
            target.setPaymentId(payment.getId());
            target.setVersion(payment.getVersion());
            target.setPaymentNumber(payment.getPaymentNumber());
            PurchaseOrder order = orderByPurchase.get(payment.getPurchaseOrderId());
            if (order != null) {
                target.setPurchaseOrderId(order.getId());
                target.setPurchaseNumber(order.getPurchaseNumber());
            }
            target.setPaymentStage(payment.getPaymentStage());
            target.setAmount(payment.getAmount());
            target.setAccountName(payment.getAccountName());
            target.setBankName(payment.getBankName());
            target.setAccountNo(payment.getAccountNo());
            list.add(target);
        }
        return list;
    }

    private Map<Long, PurchaseOrder> loadOrderByPayments(List<PaymentOrder> payments) {
        List<Long> purchaseIds = payments.stream()
                .map(PaymentOrder::getPurchaseOrderId).filter(Objects::nonNull).distinct().toList();
        if (purchaseIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, PurchaseOrder> orderMap = new HashMap<>();
        for (PurchaseOrder order : purchaseOrderMapper.selectByIds(purchaseIds)) {
            orderMap.put(order.getId(), order);
        }
        return orderMap;
    }

    private boolean bankChanged(Supplier supplier, String accountName, String bankName, String accountNo) {
        return !Objects.equals(supplier.getAccountName(), accountName)
                || !Objects.equals(supplier.getBankName(), bankName)
                || !Objects.equals(supplier.getAccountNo(), accountNo);
    }

    private PurchaseChangeSnapshot snapshotSupplier(Supplier supplier, Boolean syncChoice, List<String> affected) {
        PurchaseChangeSnapshot snapshot = new PurchaseChangeSnapshot();
        snapshot.setId(supplier.getId());
        snapshot.setVersion(supplier.getVersion());
        snapshot.setStatus(supplier.getStatus());
        snapshot.setCounterpartyId(supplier.getId());
        snapshot.setCounterpartyName(supplier.getName());
        snapshot.setContactName(supplier.getContactName());
        snapshot.setContactPhone(supplier.getContactPhone());
        snapshot.setAccountName(supplier.getAccountName());
        snapshot.setBankName(supplier.getBankName());
        snapshot.setAccountNo(supplier.getAccountNo());
        snapshot.setSyncUnpaidPayments(syncChoice);
        snapshot.setAffectedNumbers(affected);
        return snapshot;
    }

    private String hashCreate(SupplierVO form) {
        return PurchaseSubmissionHash.hash(Arrays.asList(
                "SUPPLIER_CREATE", form.getName().strip(), StringUtils.trimToNull(form.getContactName()),
                StringUtils.trimToNull(form.getContactPhone()), form.getAccountName().strip(),
                form.getBankName().strip(), form.getAccountNo().strip()
        ));
    }

    private String hashUpdate(SupplierVO form) {
        List<Object> targetDigest = null;
        if (form.getSyncTargets() != null) {
            List<SupplierPaymentSyncTargetVO> sorted = new ArrayList<>(form.getSyncTargets());
            sorted.sort(Comparator.comparing(SupplierPaymentSyncTargetVO::getPaymentId));
            targetDigest = new ArrayList<>(sorted.size());
            for (SupplierPaymentSyncTargetVO target : sorted) {
                targetDigest.add(Arrays.asList(target.getPaymentId(), target.getVersion()));
            }
        }
        return PurchaseSubmissionHash.hash(Arrays.asList(
                "SUPPLIER_UPDATE", form.getId(), form.getVersion(), form.getName().strip(),
                StringUtils.trimToNull(form.getContactName()), StringUtils.trimToNull(form.getContactPhone()),
                form.getAccountName().strip(), form.getBankName().strip(), form.getAccountNo().strip(),
                form.getSyncUnpaidPayments(), targetDigest
        ));
    }

    private void likeIgnoreCase(LambdaQueryWrapper<Supplier> criteria, String column, String raw) {
        String keyword = StringUtils.trimToNull(raw);
        if (keyword != null) {
            criteria.apply("STRPOS(LOWER(" + column + "), LOWER({0})) > 0", keyword);
        }
    }
}
