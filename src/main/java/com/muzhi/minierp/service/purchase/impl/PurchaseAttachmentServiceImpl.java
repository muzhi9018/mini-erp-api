package com.muzhi.minierp.service.purchase.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.muzhi.minierp.entity.purchase.PurchaseAttachment;
import com.muzhi.minierp.entity.system.Attachment;
import com.muzhi.minierp.enums.OssModelEnum;
import com.muzhi.minierp.enums.PurchaseEnum;
import com.muzhi.minierp.mapper.purchase.PurchaseAttachmentMapper;
import com.muzhi.minierp.model.UserPrincipal;
import com.muzhi.minierp.security.SecurityUtils;
import com.muzhi.minierp.service.purchase.IPurchaseAttachmentService;
import com.muzhi.minierp.service.system.IAttachmentService;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.system.AttachmentVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * <p>
 * 采购凭证关联，报销补正不覆盖审批原件，实付回单由公司资金模块保存 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Service
@RequiredArgsConstructor
public class PurchaseAttachmentServiceImpl extends ServiceImpl<PurchaseAttachmentMapper, PurchaseAttachment> implements IPurchaseAttachmentService {

    private final IAttachmentService attachmentService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<Long> replace(PurchaseEnum.AttachmentTarget targetType, Long targetId, List<Long> attachmentIds,
            Set<Long> allowedExistingIds) {
        List<Long> ordered = this.deduplicate(attachmentIds);
        Set<Long> existing = new HashSet<>(this.listAttachmentIds(targetType, targetId));
        if (allowedExistingIds != null) {
            existing.addAll(allowedExistingIds);
        }
        this.validateAttachments(ordered, existing);

        LambdaQueryWrapper<PurchaseAttachment> deleteQuery = Wrappers.lambdaQuery();
        deleteQuery.eq(PurchaseAttachment::getTargetType, targetType.getCode());
        deleteQuery.eq(PurchaseAttachment::getTargetId, targetId);
        super.baseMapper.delete(deleteQuery);

        int sortOrder = 0;
        for (Long attachmentId : ordered) {
            PurchaseAttachment link = new PurchaseAttachment();
            link.setId(IdWorker.getId());
            link.setTargetType(targetType.getCode());
            link.setTargetId(targetId);
            link.setAttachmentId(attachmentId);
            link.setSortOrder(sortOrder);
            link.setIsDeleted(false);
            super.baseMapper.insert(link);
            sortOrder++;
        }
        return ordered;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<Long> append(PurchaseEnum.AttachmentTarget targetType, Long targetId, List<Long> attachmentIds) {
        List<Long> ordered = this.deduplicate(attachmentIds);
        if (ordered.isEmpty()) {
            return this.listAttachmentIds(targetType, targetId);
        }
        LambdaQueryWrapper<PurchaseAttachment> query = Wrappers.lambdaQuery();
        query.eq(PurchaseAttachment::getTargetType, targetType.getCode());
        query.eq(PurchaseAttachment::getTargetId, targetId);
        query.orderByAsc(PurchaseAttachment::getSortOrder, PurchaseAttachment::getId);
        List<PurchaseAttachment> currentLinks = super.baseMapper.selectList(query);
        Set<Long> alreadyLinked = new HashSet<>();
        int nextSort = 0;
        for (PurchaseAttachment link : currentLinks) {
            alreadyLinked.add(link.getAttachmentId());
            nextSort = Math.max(nextSort, link.getSortOrder() + 1);
        }
        this.validateAttachments(ordered, alreadyLinked);
        for (Long attachmentId : ordered) {
            if (alreadyLinked.contains(attachmentId)) {
                continue;
            }
            PurchaseAttachment link = new PurchaseAttachment();
            link.setId(IdWorker.getId());
            link.setTargetType(targetType.getCode());
            link.setTargetId(targetId);
            link.setAttachmentId(attachmentId);
            link.setSortOrder(nextSort);
            link.setIsDeleted(false);
            super.baseMapper.insert(link);
            nextSort++;
        }
        return this.listAttachmentIds(targetType, targetId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<Long> copyLinks(PurchaseEnum.AttachmentTarget targetType, Long sourceTargetId, Long destTargetId) {
        List<Long> sourceIds = this.listAttachmentIds(targetType, sourceTargetId);
        int sortOrder = 0;
        for (Long attachmentId : sourceIds) {
            PurchaseAttachment link = new PurchaseAttachment();
            link.setId(IdWorker.getId());
            link.setTargetType(targetType.getCode());
            link.setTargetId(destTargetId);
            link.setAttachmentId(attachmentId);
            link.setSortOrder(sortOrder);
            link.setIsDeleted(false);
            super.baseMapper.insert(link);
            sortOrder++;
        }
        return sourceIds;
    }

    @Override
    public List<Long> listAttachmentIds(PurchaseEnum.AttachmentTarget targetType, Long targetId) {
        if (targetId == null) {
            return List.of();
        }
        LambdaQueryWrapper<PurchaseAttachment> query = Wrappers.lambdaQuery();
        query.eq(PurchaseAttachment::getTargetType, targetType.getCode());
        query.eq(PurchaseAttachment::getTargetId, targetId);
        query.orderByAsc(PurchaseAttachment::getSortOrder, PurchaseAttachment::getId);
        List<PurchaseAttachment> links = super.baseMapper.selectList(query);
        return links.stream().map(PurchaseAttachment::getAttachmentId).toList();
    }

    @Override
    public List<AttachmentVO> listViews(PurchaseEnum.AttachmentTarget targetType, Long targetId) {
        if (targetId == null) {
            return List.of();
        }
        Map<Long, List<AttachmentVO>> mapped = this.mapViews(targetType, List.of(targetId));
        return mapped.getOrDefault(targetId, List.of());
    }

    @Override
    public Map<Long, List<AttachmentVO>> mapViews(PurchaseEnum.AttachmentTarget targetType, Collection<Long> targetIds) {
        if (targetIds == null || targetIds.isEmpty()) {
            return Map.of();
        }
        LambdaQueryWrapper<PurchaseAttachment> query = Wrappers.lambdaQuery();
        query.eq(PurchaseAttachment::getTargetType, targetType.getCode());
        query.in(PurchaseAttachment::getTargetId, targetIds);
        query.orderByAsc(PurchaseAttachment::getSortOrder, PurchaseAttachment::getId);
        List<PurchaseAttachment> links = super.baseMapper.selectList(query);
        if (links.isEmpty()) {
            return Map.of();
        }
        List<Long> attachmentIds = links.stream().map(PurchaseAttachment::getAttachmentId).distinct().toList();
        List<Attachment> attachments = attachmentService.listByIds(attachmentIds);
        Map<Long, Attachment> byId = new HashMap<>();
        for (Attachment attachment : attachments) {
            byId.put(attachment.getId(), attachment);
        }
        Map<Long, String> urls = attachmentService.getAuthorizedUrls(attachmentIds);
        Map<Long, List<AttachmentVO>> result = new HashMap<>();
        for (PurchaseAttachment link : links) {
            Attachment attachment = byId.get(link.getAttachmentId());
            if (attachment == null) {
                continue;
            }
            AttachmentVO view = BeanConvertUtils.convert(attachment, AttachmentVO.class);
            view.setPreviewUrl(urls.get(attachment.getId()));
            result.computeIfAbsent(link.getTargetId(), key -> new ArrayList<>()).add(view);
        }
        return result;
    }

    private List<Long> deduplicate(List<Long> attachmentIds) {
        if (attachmentIds == null || attachmentIds.isEmpty()) {
            return List.of();
        }
        Set<Long> ordered = new LinkedHashSet<>();
        for (Long attachmentId : attachmentIds) {
            boolean invalid = attachmentId == null || attachmentId <= 0;
            Assert.isTrue(invalid, "purchase.attachment-invalid", "采购凭证附件无效或重复");
            ordered.add(attachmentId);
        }
        return new ArrayList<>(ordered);
    }

    /**
     * 新关联的采购凭证必须由当前账号上传且属于 PURCHASE_VOUCHER 前缀，防止凭 ID 读取他人私有文件。
     */
    private void validateAttachments(List<Long> attachmentIds, Set<Long> allowedExistingIds) {
        if (attachmentIds.isEmpty()) {
            return;
        }
        List<Attachment> attachments = attachmentService.listByIds(attachmentIds);
        Assert.isTrue(attachments.size() != attachmentIds.size(), "system.attachment.not-found", "附件不存在或已删除");
        UserPrincipal user = SecurityUtils.getCurrentUser();
        Long userId = user == null ? null : user.getId();
        String prefix = OssModelEnum.PURCHASE_VOUCHER.getPrefix() + "/";
        for (Attachment attachment : attachments) {
            boolean incomplete = attachment.getObjectKey() == null
                    || !attachment.getObjectKey().startsWith(prefix)
                    || attachment.getFileSize() == null
                    || attachment.getFileSize() <= 0;
            Assert.isTrue(incomplete, "purchase.attachments-required", "请至少上传一份有效的采购凭证");
            boolean alreadyAllowed = allowedExistingIds != null && allowedExistingIds.contains(attachment.getId());
            if (!alreadyAllowed) {
                boolean denied = userId == null || !userId.equals(attachment.getCreateUser());
                Assert.isTrue(denied, "purchase.attachment-denied", "只能关联当前账号上传的采购凭证");
            }
        }
    }
}
