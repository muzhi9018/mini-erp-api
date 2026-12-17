package com.muzhi.minierp.service.finance.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.muzhi.minierp.entity.finance.SalesOrderCompletionAttachment;
import com.muzhi.minierp.entity.system.Attachment;
import com.muzhi.minierp.enums.OssModelEnum;
import com.muzhi.minierp.mapper.finance.SalesOrderCompletionAttachmentMapper;
import com.muzhi.minierp.model.UserPrincipal;
import com.muzhi.minierp.security.SecurityUtils;
import com.muzhi.minierp.service.finance.ISalesOrderCompletionAttachmentService;
import com.muzhi.minierp.service.system.IAttachmentService;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.system.AttachmentVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * <p>
 * 完结结算凭证关联实现，凭证归属与用途按订单结算凭证规则独立校验。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Service
@RequiredArgsConstructor
public class SalesOrderCompletionAttachmentServiceImpl
        extends ServiceImpl<SalesOrderCompletionAttachmentMapper, SalesOrderCompletionAttachment>
        implements ISalesOrderCompletionAttachmentService {

    private final IAttachmentService attachmentService;

    @Override
    public List<Long> validateSettlementAttachments(List<Long> attachmentIds, List<Long> retainedIds) {
        if (attachmentIds == null) {
            return null;
        }
        Set<Long> ordered = new LinkedHashSet<>();
        for (Long id : attachmentIds) {
            boolean invalid = id == null || id <= 0 || !ordered.add(id);
            Assert.isTrue(invalid, "order.completion.attachment-invalid", "结算凭证无效或重复");
        }
        if (ordered.isEmpty()) {
            return List.of();
        }
        List<Long> ids = new ArrayList<>(ordered);
        List<Attachment> attachments = attachmentService.listByIds(ids);
        Assert.isTrue(attachments.size() != ids.size(), "system.attachment.not-found", "附件不存在或已删除");
        Map<Long, Attachment> files = new HashMap<>();
        for (Attachment attachment : attachments) {
            files.put(attachment.getId(), attachment);
        }
        UserPrincipal user = SecurityUtils.getCurrentUser();
        Long userId = user == null ? null : user.getId();
        String prefix = OssModelEnum.ORDER_SETTLEMENT_VOUCHER.getPrefix() + "/";
        Set<Long> retained = retainedIds == null ? Set.of() : new HashSet<>(retainedIds);
        for (Long id : ids) {
            Attachment attachment = files.get(id);
            boolean incomplete = attachment == null || attachment.getObjectKey() == null
                    || !attachment.getObjectKey().startsWith(prefix)
                    || attachment.getFileSize() == null || attachment.getFileSize() <= 0;
            Assert.isTrue(incomplete, "order.completion.attachment-invalid",
                    "结算凭证必须为上传成功的订单结算凭证");
            boolean newFile = !retained.contains(id);
            boolean denied = newFile && (userId == null || !userId.equals(attachment.getCreateUser()));
            Assert.isTrue(denied, "order.completion.attachment-denied",
                    "新增结算凭证只能关联当前账号上传的文件");
        }
        return ids;
    }

    @Override
    public List<Long> activeAttachmentIds(Long completionId) {
        LambdaQueryWrapper<SalesOrderCompletionAttachment> query = Wrappers.lambdaQuery();
        query.eq(SalesOrderCompletionAttachment::getCompletionId, completionId);
        query.orderByAsc(SalesOrderCompletionAttachment::getSortOrder,
                SalesOrderCompletionAttachment::getId);
        List<SalesOrderCompletionAttachment> links = super.baseMapper.selectList(query);
        return links.stream().map(SalesOrderCompletionAttachment::getAttachmentId).toList();
    }

    @Override
    public void replaceAttachments(Long completionId, List<Long> attachmentIds) {
        LambdaQueryWrapper<SalesOrderCompletionAttachment> query = Wrappers.lambdaQuery();
        query.eq(SalesOrderCompletionAttachment::getCompletionId, completionId);
        query.orderByAsc(SalesOrderCompletionAttachment::getSortOrder,
                SalesOrderCompletionAttachment::getId);
        List<SalesOrderCompletionAttachment> existing = super.baseMapper.selectList(query);
        Map<Long, SalesOrderCompletionAttachment> byFile = new HashMap<>();
        for (SalesOrderCompletionAttachment link : existing) {
            byFile.put(link.getAttachmentId(), link);
        }
        Set<Long> target = new HashSet<>(attachmentIds);
        for (SalesOrderCompletionAttachment link : existing) {
            if (!target.contains(link.getAttachmentId())) {
                super.baseMapper.deleteById(link.getId());
            }
        }
        int sortOrder = 0;
        for (Long attachmentId : attachmentIds) {
            SalesOrderCompletionAttachment current = byFile.get(attachmentId);
            if (current != null) {
                if (!Objects.equals(current.getSortOrder(), sortOrder)) {
                    LambdaUpdateWrapper<SalesOrderCompletionAttachment> update = Wrappers.lambdaUpdate();
                    update.eq(SalesOrderCompletionAttachment::getId, current.getId());
                    update.set(SalesOrderCompletionAttachment::getSortOrder, sortOrder);
                    super.baseMapper.update(null, update);
                }
                sortOrder++;
                continue;
            }
            SalesOrderCompletionAttachment link = new SalesOrderCompletionAttachment();
            link.setId(IdWorker.getId());
            link.setCompletionId(completionId);
            link.setAttachmentId(attachmentId);
            link.setSortOrder(sortOrder);
            link.setIsDeleted(false);
            super.baseMapper.insert(link);
            sortOrder++;
        }
    }

    @Override
    public List<AttachmentVO> attachmentViews(List<Long> attachmentIds) {
        if (attachmentIds == null || attachmentIds.isEmpty()) {
            return List.of();
        }
        List<Long> unique = attachmentIds.stream().distinct().toList();
        List<Attachment> attachments = attachmentService.listByIds(unique);
        Map<Long, Attachment> files = new HashMap<>();
        for (Attachment attachment : attachments) {
            files.put(attachment.getId(), attachment);
        }
        Map<Long, String> urls = attachmentService.getAuthorizedUrls(unique);
        List<AttachmentVO> views = new ArrayList<>();
        for (Long id : attachmentIds) {
            Attachment attachment = files.get(id);
            if (attachment == null) {
                continue;
            }
            AttachmentVO view = BeanConvertUtils.convert(attachment, AttachmentVO.class);
            view.setPreviewUrl(urls.get(id));
            views.add(view);
        }
        return views;
    }
}
