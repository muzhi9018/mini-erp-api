package com.muzhi.minierp.service.purchase;

import com.baomidou.mybatisplus.extension.service.IService;
import com.muzhi.minierp.entity.purchase.PurchaseAttachment;
import com.muzhi.minierp.enums.PurchaseEnum;
import com.muzhi.minierp.vo.system.AttachmentVO;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * <p>
 * 采购凭证关联，报销补正不覆盖审批原件，实付回单由公司资金模块保存 服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
public interface IPurchaseAttachmentService extends IService<PurchaseAttachment> {

    /**
     * 替换指定对象的采购凭证（用于草稿、验收或票据更新），允许保留已关联到同采购的历史附件。
     */
    List<Long> replace(PurchaseEnum.AttachmentTarget targetType, Long targetId, List<Long> attachmentIds,
            Set<Long> allowedExistingIds);

    /**
     * 追加采购凭证，不覆盖已有记录（用于报销补正）。
     */
    List<Long> append(PurchaseEnum.AttachmentTarget targetType, Long targetId, List<Long> attachmentIds);

    /**
     * 承接原版本凭证关联到新版本目标（变更承接验收或票据时使用）。
     */
    List<Long> copyLinks(PurchaseEnum.AttachmentTarget targetType, Long sourceTargetId, Long destTargetId);

    /**
     * 读取指定目标的有序附件 ID 列表。
     */
    List<Long> listAttachmentIds(PurchaseEnum.AttachmentTarget targetType, Long targetId);

    /**
     * 读取指定目标的附件展示列表（含临时授权预览地址）。
     */
    List<AttachmentVO> listViews(PurchaseEnum.AttachmentTarget targetType, Long targetId);

    /**
     * 批量读取多个目标的附件展示映射。
     */
    Map<Long, List<AttachmentVO>> mapViews(PurchaseEnum.AttachmentTarget targetType, Collection<Long> targetIds);
}
