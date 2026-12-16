package com.muzhi.minierp.service.purchase.impl;

import com.muzhi.minierp.entity.purchase.PurchaseAttachment;
import com.muzhi.minierp.mapper.purchase.PurchaseAttachmentMapper;
import com.muzhi.minierp.service.purchase.IPurchaseAttachmentService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 采购凭证关联，报销补正不覆盖审批原件，实付回单由公司资金模块保存 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Service
public class PurchaseAttachmentServiceImpl extends ServiceImpl<PurchaseAttachmentMapper, PurchaseAttachment> implements IPurchaseAttachmentService {

}
