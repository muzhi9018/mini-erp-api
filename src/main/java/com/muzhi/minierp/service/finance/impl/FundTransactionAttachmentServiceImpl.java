package com.muzhi.minierp.service.finance.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.muzhi.minierp.entity.finance.FundTransactionAttachment;
import com.muzhi.minierp.entity.system.Attachment;
import com.muzhi.minierp.enums.OssModelEnum;
import com.muzhi.minierp.mapper.finance.FundTransactionAttachmentMapper;
import com.muzhi.minierp.model.UserPrincipal;
import com.muzhi.minierp.security.SecurityUtils;
import com.muzhi.minierp.service.finance.IFundTransactionAttachmentService;
import com.muzhi.minierp.service.system.IAttachmentService;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.system.AttachmentVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * <p>
 * 公司资金凭证关联及授权读取服务。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Service
@RequiredArgsConstructor
public class FundTransactionAttachmentServiceImpl extends ServiceImpl<FundTransactionAttachmentMapper, FundTransactionAttachment>
        implements IFundTransactionAttachmentService {

    private final IAttachmentService attachmentService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void append(Long transactionId, List<Long> attachmentIds) {
        if (attachmentIds == null || attachmentIds.isEmpty()) {
            return;
        }
        Set<Long> orderedIds = new LinkedHashSet<>();
        for (Long attachmentId : attachmentIds) {
            boolean invalid = attachmentId == null || attachmentId <= 0;
            Assert.isTrue(invalid, "finance.fund.attachment-invalid", "资金凭证附件无效");
            orderedIds.add(attachmentId);
        }
        this.validateAttachments(new ArrayList<>(orderedIds));
        this.appendLinks(transactionId, new ArrayList<>(orderedIds));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void appendVerified(Long transactionId, List<Long> attachmentIds, String expectedPrefix) {
        if (attachmentIds == null || attachmentIds.isEmpty()) {
            return;
        }
        Set<Long> orderedIds = new LinkedHashSet<>();
        for (Long attachmentId : attachmentIds) {
            boolean invalid = attachmentId == null || attachmentId <= 0;
            Assert.isTrue(invalid, "finance.fund.attachment-invalid", "资金凭证附件无效");
            orderedIds.add(attachmentId);
        }
        List<Long> ids = new ArrayList<>(orderedIds);
        List<Attachment> attachments = attachmentService.listByIds(ids);
        Assert.isTrue(attachments.size() != ids.size(), "system.attachment.not-found",
                "附件不存在或已删除");
        String prefix = expectedPrefix + "/";
        for (Attachment attachment : attachments) {
            boolean incomplete = attachment.getObjectKey() == null
                    || !attachment.getObjectKey().startsWith(prefix)
                    || attachment.getFileSize() == null || attachment.getFileSize() <= 0;
            Assert.isTrue(incomplete, "finance.fund.attachments-required", "订单结算凭证无效");
        }
        this.appendLinks(transactionId, ids);
    }

    private void appendLinks(Long transactionId, List<Long> orderedIds) {
        LambdaQueryWrapper<FundTransactionAttachment> query = Wrappers.lambdaQuery();
        query.eq(FundTransactionAttachment::getTransactionId, transactionId);
        query.orderByAsc(FundTransactionAttachment::getSortOrder, FundTransactionAttachment::getId);
        List<FundTransactionAttachment> links = super.baseMapper.selectList(query);
        Set<Long> linked = new HashSet<>();
        int sortOrder = 0;
        for (FundTransactionAttachment link : links) {
            linked.add(link.getAttachmentId());
            sortOrder = Math.max(sortOrder, link.getSortOrder() + 1);
        }
        for (Long attachmentId : orderedIds) {
            if (linked.contains(attachmentId)) {
                continue;
            }
            FundTransactionAttachment link = new FundTransactionAttachment();
            link.setId(IdWorker.getId());
            link.setTransactionId(transactionId);
            link.setAttachmentId(attachmentId);
            link.setSortOrder(sortOrder);
            link.setIsDeleted(false);
            super.baseMapper.insert(link);
            sortOrder++;
        }
    }

    @Override
    public List<AttachmentVO> listByTransaction(Long transactionId) {
        LambdaQueryWrapper<FundTransactionAttachment> query = Wrappers.lambdaQuery();
        query.eq(FundTransactionAttachment::getTransactionId, transactionId);
        query.orderByAsc(FundTransactionAttachment::getSortOrder, FundTransactionAttachment::getId);
        List<FundTransactionAttachment> links = super.baseMapper.selectList(query);
        if (links.isEmpty()) {
            return List.of();
        }
        List<Long> attachmentIds = links.stream().map(FundTransactionAttachment::getAttachmentId).distinct().toList();
        List<Attachment> attachments = attachmentService.listByIds(attachmentIds);
        Map<Long, Attachment> files = new HashMap<>();
        for (Attachment attachment : attachments) {
            files.put(attachment.getId(), attachment);
        }
        Map<Long, String> urls = attachmentService.getAuthorizedUrls(attachmentIds);
        List<AttachmentVO> views = new ArrayList<>();
        for (FundTransactionAttachment link : links) {
            Attachment attachment = files.get(link.getAttachmentId());
            if (attachment == null) {
                continue;
            }
            AttachmentVO view = BeanConvertUtils.convert(attachment, AttachmentVO.class);
            view.setPreviewUrl(urls.get(attachment.getId()));
            views.add(view);
        }
        return views;
    }

    /**
     * 新凭证只能关联当前登录账号上传成功的公司资金凭证，避免凭附件 ID 读取他人私有文件。
     */
    private void validateAttachments(List<Long> attachmentIds) {
        List<Attachment> attachments = attachmentService.listByIds(attachmentIds);
        Assert.isTrue(attachments.size() != attachmentIds.size(), "system.attachment.not-found",
                "附件不存在或已删除");
        UserPrincipal user = SecurityUtils.getCurrentUser();
        Long userId = user == null ? null : user.getId();
        String prefix = OssModelEnum.FUND_TRANSACTION_VOUCHER.getPrefix() + "/";
        for (Attachment attachment : attachments) {
            boolean incomplete = attachment.getObjectKey() == null || !attachment.getObjectKey().startsWith(prefix)
                    || attachment.getFileSize() == null || attachment.getFileSize() <= 0;
            Assert.isTrue(incomplete, "finance.fund.attachments-required", "请上传有效的公司资金凭证");
            boolean denied = userId == null || !userId.equals(attachment.getCreateUser());
            Assert.isTrue(denied, "finance.fund.attachment-denied", "只能关联当前账号上传的公司资金凭证");
        }
    }
}
