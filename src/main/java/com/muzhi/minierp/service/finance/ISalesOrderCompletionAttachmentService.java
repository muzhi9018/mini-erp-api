package com.muzhi.minierp.service.finance;

import com.muzhi.minierp.entity.finance.SalesOrderCompletionAttachment;
import com.baomidou.mybatisplus.extension.service.IService;
import com.muzhi.minierp.vo.system.AttachmentVO;

import java.util.List;

/**
 * <p>
 * 完结结算凭证关联，负责凭证上传归属校验、有效关联读取、按顺序替换及授权展示。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public interface ISalesOrderCompletionAttachmentService extends IService<SalesOrderCompletionAttachment> {

    /**
     * 校验结算凭证存在、上传成功且用途正确；新增凭证须当前账号上传，保留的原凭证允许复核。
     * 入参为空时返回空，原样返回 null 表示调用方未提交附件。
     */
    List<Long> validateSettlementAttachments(List<Long> attachmentIds, List<Long> retainedIds);

    /**
     * 读取完结记录当前有效凭证 ID，按展示顺序返回。
     */
    List<Long> activeAttachmentIds(Long completionId);

    /**
     * 将完结记录有效凭证替换为目标顺序集合，移除项逻辑删除并保留修订快照中的原凭证标识。
     */
    void replaceAttachments(Long completionId, List<Long> attachmentIds);

    /**
     * 按给定顺序读取附件及授权访问地址，已删除附件不返回。
     */
    List<AttachmentVO> attachmentViews(List<Long> attachmentIds);
}
