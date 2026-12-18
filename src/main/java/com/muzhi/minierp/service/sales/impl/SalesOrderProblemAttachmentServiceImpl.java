package com.muzhi.minierp.service.sales.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.muzhi.minierp.entity.sales.SalesOrderProblemAttachment;
import com.muzhi.minierp.entity.system.Attachment;
import com.muzhi.minierp.enums.OssModelEnum;
import com.muzhi.minierp.mapper.sales.SalesOrderProblemAttachmentMapper;
import com.muzhi.minierp.model.UserPrincipal;
import com.muzhi.minierp.security.SecurityUtils;
import com.muzhi.minierp.service.sales.ISalesOrderProblemAttachmentService;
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
 * 问题说明、处理及核对依据附件关联及授权预览服务实现。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Service
@RequiredArgsConstructor
public class SalesOrderProblemAttachmentServiceImpl
        extends ServiceImpl<SalesOrderProblemAttachmentMapper, SalesOrderProblemAttachment>
        implements ISalesOrderProblemAttachmentService {

    private final IAttachmentService attachmentService;

    @Override
    public List<Long> validateAttachments(List<Long> attachmentIds, List<Long> retainedIds) {
        if (attachmentIds == null) {
            return null;
        }
        Set<Long> ordered = new LinkedHashSet<>();
        for (Long id : attachmentIds) {
            boolean invalid = id == null || id <= 0 || !ordered.add(id);
            Assert.isTrue(invalid, "order.problem.attachment-invalid", "问题单附件无效或重复");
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
        String prefix = OssModelEnum.ORDER_PROBLEM_ATTACHMENT.getPrefix() + "/";
        Set<Long> retained = retainedIds == null ? Set.of() : new HashSet<>(retainedIds);
        for (Long id : ids) {
            Attachment attachment = files.get(id);
            boolean incomplete = attachment == null || attachment.getObjectKey() == null
                    || !attachment.getObjectKey().startsWith(prefix)
                    || attachment.getFileSize() == null || attachment.getFileSize() <= 0;
            Assert.isTrue(incomplete, "order.problem.attachment-invalid", "附件必须为上传成功的问题订单附件");
            boolean newFile = !retained.contains(id);
            boolean denied = newFile && (userId == null || !userId.equals(attachment.getCreateUser()));
            Assert.isTrue(denied, "order.problem.attachment-denied", "新增问题单附件只能关联当前账号上传的文件");
        }
        return ids;
    }

    @Override
    public List<Long> activeAttachmentIds(Long problemId) {
        LambdaQueryWrapper<SalesOrderProblemAttachment> query = Wrappers.lambdaQuery();
        query.eq(SalesOrderProblemAttachment::getProblemId, problemId);
        query.orderByAsc(SalesOrderProblemAttachment::getSortOrder, SalesOrderProblemAttachment::getId);
        List<SalesOrderProblemAttachment> links = super.baseMapper.selectList(query);
        return links.stream().map(SalesOrderProblemAttachment::getAttachmentId).toList();
    }

    @Override
    public void replaceAttachments(Long problemId, List<Long> attachmentIds) {
        LambdaQueryWrapper<SalesOrderProblemAttachment> query = Wrappers.lambdaQuery();
        query.eq(SalesOrderProblemAttachment::getProblemId, problemId);
        query.orderByAsc(SalesOrderProblemAttachment::getSortOrder, SalesOrderProblemAttachment::getId);
        List<SalesOrderProblemAttachment> existing = super.baseMapper.selectList(query);
        Map<Long, SalesOrderProblemAttachment> byFile = new HashMap<>();
        for (SalesOrderProblemAttachment link : existing) {
            byFile.put(link.getAttachmentId(), link);
        }
        Set<Long> target = new HashSet<>(attachmentIds);
        for (SalesOrderProblemAttachment link : existing) {
            if (!target.contains(link.getAttachmentId())) {
                super.baseMapper.deleteById(link.getId());
            }
        }
        int sortOrder = 0;
        for (Long attachmentId : attachmentIds) {
            SalesOrderProblemAttachment current = byFile.get(attachmentId);
            if (current != null) {
                if (!Objects.equals(current.getSortOrder(), sortOrder)) {
                    LambdaUpdateWrapper<SalesOrderProblemAttachment> update = Wrappers.lambdaUpdate();
                    update.eq(SalesOrderProblemAttachment::getId, current.getId());
                    update.set(SalesOrderProblemAttachment::getSortOrder, sortOrder);
                    super.baseMapper.update(null, update);
                }
                sortOrder++;
                continue;
            }
            SalesOrderProblemAttachment link = new SalesOrderProblemAttachment();
            link.setId(IdWorker.getId());
            link.setProblemId(problemId);
            link.setAttachmentId(attachmentId);
            link.setSortOrder(sortOrder);
            link.setIsDeleted(false);
            super.baseMapper.insert(link);
            sortOrder++;
        }
    }

    @Override
    public List<AttachmentVO> listViewsByProblem(Long problemId) {
        List<Long> attachmentIds = this.activeAttachmentIds(problemId);
        if (attachmentIds.isEmpty()) {
            return List.of();
        }
        List<Attachment> attachments = attachmentService.listByIds(attachmentIds);
        Map<Long, Attachment> files = new HashMap<>();
        for (Attachment attachment : attachments) {
            files.put(attachment.getId(), attachment);
        }
        Map<Long, String> urls = attachmentService.getAuthorizedUrls(attachmentIds);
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
