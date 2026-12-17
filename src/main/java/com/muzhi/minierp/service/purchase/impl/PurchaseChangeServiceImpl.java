package com.muzhi.minierp.service.purchase.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.muzhi.minierp.entity.purchase.PurchaseChange;
import com.muzhi.minierp.entity.system.Attachment;
import com.muzhi.minierp.entity.system.SysUser;
import com.muzhi.minierp.enums.FinanceEnum;
import com.muzhi.minierp.enums.PaymentEnum;
import com.muzhi.minierp.enums.PurchaseEnum;
import com.muzhi.minierp.mapper.purchase.PurchaseChangeMapper;
import com.muzhi.minierp.mapper.purchase.PurchaseOrderMapper;
import com.muzhi.minierp.mapper.system.SysUserMapper;
import com.muzhi.minierp.model.UserPrincipal;
import com.muzhi.minierp.model.purchase.PurchaseChangeSnapshot;
import com.muzhi.minierp.security.SecurityUtils;
import com.muzhi.minierp.service.purchase.IPurchaseChangeService;
import com.muzhi.minierp.service.system.IAttachmentService;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.purchase.PurchaseChangeVO;
import com.muzhi.minierp.vo.system.AttachmentVO;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * <p>
 * 供应商及采购各环节操作历史，只追加，单次提交仅主记录保存请求键 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Service
@RequiredArgsConstructor
public class PurchaseChangeServiceImpl extends ServiceImpl<PurchaseChangeMapper, PurchaseChange> implements IPurchaseChangeService {

    private final PurchaseOrderMapper purchaseOrderMapper;

    private final SysUserMapper sysUserMapper;

    private final IAttachmentService attachmentService;

    @Override
    public PurchaseChange lockAndCheckRequest(UUID requestId, String requestHash) {
        if (requestId == null) {
            return null;
        }
        UserPrincipal user = SecurityUtils.getCurrentUser();
        Long userId = user == null ? null : user.getId();
        Assert.isNull(userId, "purchase.request-required", "请先登录后再提交");
        purchaseOrderMapper.lockRequest(userId, requestId);
        LambdaQueryWrapper<PurchaseChange> query = Wrappers.lambdaQuery();
        query.eq(PurchaseChange::getCreateUser, userId);
        query.eq(PurchaseChange::getRequestId, requestId);
        PurchaseChange existing = super.baseMapper.selectOne(query);
        if (existing == null) {
            return null;
        }
        boolean conflict = !Objects.equals(requestHash, existing.getRequestHash());
        Assert.isTrue(conflict, "purchase.request-conflict", "该提交标识已用于其他内容");
        return existing;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PurchaseChange append(Long purchaseOrderId, Long orderId, PurchaseEnum.ChangeTarget target,
            Long targetId, Integer targetVersion, PurchaseEnum.ChangeAction action,
            PurchaseChangeSnapshot beforeData, PurchaseChangeSnapshot afterData,
            UUID requestId, String requestHash) {
        UserPrincipal user = SecurityUtils.getCurrentUser();
        Long userId = user == null ? null : user.getId();
        String roleCode = user == null ? FinanceEnum.SYSTEM_ROLE_CODE : user.getRoleCode();
        PurchaseChange change = new PurchaseChange();
        change.setId(IdWorker.getId());
        change.setCreateUser(userId);
        change.setUpdateUser(userId);
        change.setIsDeleted(false);
        change.setPurchaseOrderId(purchaseOrderId);
        change.setOrderId(orderId);
        change.setTargetType(target.getCode());
        change.setTargetId(targetId);
        change.setTargetVersion(targetVersion == null ? 0 : targetVersion);
        change.setAction(action.getCode());
        change.setOperatorRoleCode(roleCode);
        change.setBeforeData(beforeData);
        change.setAfterData(afterData == null ? new PurchaseChangeSnapshot() : afterData);
        change.setRequestId(requestId);
        change.setRequestHash(requestHash);
        super.baseMapper.insert(change);
        return change;
    }

    @Override
    public IPage<PurchaseChangeVO> listBySupplier(Long supplierId, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<PurchaseChange> query = Wrappers.lambdaQuery();
        query.eq(PurchaseChange::getTargetType, PurchaseEnum.ChangeTarget.SUPPLIER.getCode());
        query.eq(PurchaseChange::getTargetId, supplierId);
        query.orderByDesc(PurchaseChange::getGmtCreate, PurchaseChange::getId);
        return this.queryPage(query, pageNum, pageSize, true);
    }

    @Override
    public IPage<PurchaseChangeVO> listByPurchaseOrder(Long purchaseOrderId, Integer pageNum, Integer pageSize,
            boolean allowSupplierBank) {
        LambdaQueryWrapper<PurchaseChange> query = Wrappers.lambdaQuery();
        query.eq(PurchaseChange::getPurchaseOrderId, purchaseOrderId);
        query.orderByDesc(PurchaseChange::getGmtCreate, PurchaseChange::getId);
        return this.queryPage(query, pageNum, pageSize, allowSupplierBank);
    }

    @Override
    public IPage<PurchaseChangeVO> listBySalesOrder(Long orderId, Integer pageNum, Integer pageSize,
            boolean allowSupplierBank) {
        LambdaQueryWrapper<PurchaseChange> query = Wrappers.lambdaQuery();
        query.eq(PurchaseChange::getOrderId, orderId);
        query.orderByDesc(PurchaseChange::getGmtCreate, PurchaseChange::getId);
        return this.queryPage(query, pageNum, pageSize, allowSupplierBank);
    }

    @Override
    public IPage<PurchaseChangeVO> listByPayment(Long paymentId, Integer pageNum, Integer pageSize,
            boolean allowSupplierBank) {
        LambdaQueryWrapper<PurchaseChange> query = Wrappers.lambdaQuery();
        query.eq(PurchaseChange::getTargetType, PurchaseEnum.ChangeTarget.PAYMENT.getCode());
        query.eq(PurchaseChange::getTargetId, paymentId);
        query.orderByDesc(PurchaseChange::getGmtCreate, PurchaseChange::getId);
        return this.queryPage(query, pageNum, pageSize, allowSupplierBank);
    }

    private IPage<PurchaseChangeVO> queryPage(LambdaQueryWrapper<PurchaseChange> query, Integer pageNum,
            Integer pageSize, boolean allowSupplierBank) {
        Page<PurchaseChange> page = new Page<>(pageNum, pageSize);
        super.baseMapper.selectPage(page, query);
        boolean isFinance = SecurityUtils.isFinanceRole();
        UserPrincipal currentUser = SecurityUtils.getCurrentUser();
        Long currentUserId = currentUser == null ? null : currentUser.getId();
        List<PurchaseChangeVO> views = new ArrayList<>();
        Set<Long> userIds = new LinkedHashSet<>();
        Set<Long> attachmentIds = new LinkedHashSet<>();
        for (PurchaseChange record : page.getRecords()) {
            PurchaseChangeVO view = BeanConvertUtils.convert(record, PurchaseChangeVO.class);
            this.maskSnapshotBankIfNeeded(record.getTargetType(), view.getBeforeData(), allowSupplierBank, isFinance, currentUserId);
            this.maskSnapshotBankIfNeeded(record.getTargetType(), view.getAfterData(), allowSupplierBank, isFinance, currentUserId);
            if (record.getCreateUser() != null) {
                userIds.add(record.getCreateUser());
            }
            this.collectAttachments(view.getBeforeData(), attachmentIds);
            this.collectAttachments(view.getAfterData(), attachmentIds);
            views.add(view);
        }
        Map<Long, String> userNames = this.userNames(userIds);
        Map<Long, AttachmentVO> attachmentMap = this.attachmentViews(attachmentIds);
        for (PurchaseChangeVO view : views) {
            view.setOperatorName(userNames.get(view.getCreateUser()));
            view.setBeforeAttachments(this.resolveAttachments(view.getBeforeData(), attachmentMap));
            view.setAfterAttachments(this.resolveAttachments(view.getAfterData(), attachmentMap));
        }
        Page<PurchaseChangeVO> result = new Page<>(pageNum, pageSize, page.getTotal());
        result.setRecords(views);
        return result;
    }

    private void maskSnapshotBankIfNeeded(String targetType, PurchaseChangeSnapshot snapshot,
            boolean allowSupplierBank, boolean isFinance, Long currentUserId) {
        if (snapshot == null) {
            return;
        }
        boolean paymentTarget = PurchaseEnum.ChangeTarget.PAYMENT.getCode().equals(targetType);
        boolean reimbursementTarget = PurchaseEnum.ChangeTarget.REIMBURSEMENT.getCode().equals(targetType);
        boolean employeeBank = reimbursementTarget
                || (paymentTarget && PaymentEnum.SourceType.REIMBURSEMENT.getCode().equals(snapshot.getSourceType()));
        boolean allowed;
        if (employeeBank) {
            Long ownerId = snapshot.getCounterpartyId() != null
                    ? snapshot.getCounterpartyId()
                    : snapshot.getEmployeeId();
            allowed = isFinance || (currentUserId != null && Objects.equals(currentUserId, ownerId));
        } else if (paymentTarget && !PaymentEnum.SourceType.PURCHASE.getCode().equals(snapshot.getSourceType())) {
            allowed = isFinance;
        } else {
            allowed = allowSupplierBank;
        }
        if (!allowed) {
            this.maskBank(snapshot);
        }
    }

    private void maskBank(PurchaseChangeSnapshot snapshot) {
        if (snapshot == null) {
            return;
        }
        snapshot.setAccountName(null);
        snapshot.setBankName(null);
        snapshot.setAccountNo(null);
    }

    private void collectAttachments(PurchaseChangeSnapshot snapshot, Set<Long> ids) {
        if (snapshot == null || snapshot.getAttachmentIds() == null) {
            return;
        }
        for (Long id : snapshot.getAttachmentIds()) {
            if (id != null && id > 0) {
                ids.add(id);
            }
        }
    }

    private List<AttachmentVO> resolveAttachments(PurchaseChangeSnapshot snapshot, Map<Long, AttachmentVO> map) {
        if (snapshot == null || snapshot.getAttachmentIds() == null || snapshot.getAttachmentIds().isEmpty()) {
            return List.of();
        }
        List<AttachmentVO> list = new ArrayList<>();
        for (Long id : snapshot.getAttachmentIds()) {
            AttachmentVO view = map.get(id);
            if (view != null) {
                list.add(view);
            }
        }
        return list;
    }

    private Map<Long, AttachmentVO> attachmentViews(Set<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        List<Long> idList = new ArrayList<>(ids);
        List<Attachment> files = attachmentService.listByIds(idList);
        Map<Long, String> urls = attachmentService.getAuthorizedUrls(idList);
        Map<Long, AttachmentVO> result = new HashMap<>();
        for (Attachment file : files) {
            AttachmentVO view = BeanConvertUtils.convert(file, AttachmentVO.class);
            view.setPreviewUrl(urls.get(file.getId()));
            result.put(file.getId(), view);
        }
        return result;
    }

    private Map<Long, String> userNames(Set<Long> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, String> names = new HashMap<>();
        for (SysUser user : sysUserMapper.selectByIds(userIds)) {
            String name = StringUtils.isNotBlank(user.getRealName()) ? user.getRealName() : user.getUsername();
            names.put(user.getId(), name);
        }
        return names;
    }
}
