package com.muzhi.minierp.mapper.purchase;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.muzhi.minierp.entity.purchase.PurchaseAttachment;

/**
 * <p>
 * 采购凭证关联，报销补正不覆盖审批原件，实付回单由公司资金模块保存 Mapper 接口
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
public interface PurchaseAttachmentMapper extends BaseMapper<PurchaseAttachment> {

}
