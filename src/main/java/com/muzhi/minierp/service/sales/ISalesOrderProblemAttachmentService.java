package com.muzhi.minierp.service.sales;

import com.baomidou.mybatisplus.extension.service.IService;
import com.muzhi.minierp.entity.sales.SalesOrderProblemAttachment;
import com.muzhi.minierp.vo.system.AttachmentVO;

import java.util.List;

/**
 * <p>
 * 问题说明、处理及核对依据附件服务类，实际赔付回单由资金流水关联。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public interface ISalesOrderProblemAttachmentService extends IService<SalesOrderProblemAttachment> {

    /**
     * 校验提交的问题单附件列表，保留已关联附件并校验新增附件归属与对象前缀。
     */
    List<Long> validateAttachments(List<Long> attachmentIds, List<Long> retainedIds);

    /**
     * 按展示顺序读取问题单当前有效的附件 ID 列表。
     */
    List<Long> activeAttachmentIds(Long problemId);

    /**
     * 按目标顺序替换问题单有效附件关联。
     */
    void replaceAttachments(Long problemId, List<Long> attachmentIds);

    /**
     * 读取问题单有序附件详情与临时授权预览地址。
     */
    List<AttachmentVO> listViewsByProblem(Long problemId);
}
