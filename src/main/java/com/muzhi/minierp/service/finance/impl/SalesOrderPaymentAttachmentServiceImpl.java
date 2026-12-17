package com.muzhi.minierp.service.finance.impl;

import com.muzhi.minierp.entity.finance.SalesOrderPaymentAttachment;
import com.muzhi.minierp.mapper.finance.SalesOrderPaymentAttachmentMapper;
import com.muzhi.minierp.service.finance.ISalesOrderPaymentAttachmentService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 收款凭证附件关联，每笔收款至少一份成功上传的附件由应用在提交时校验 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
@Service
public class SalesOrderPaymentAttachmentServiceImpl extends ServiceImpl<SalesOrderPaymentAttachmentMapper, SalesOrderPaymentAttachment> implements ISalesOrderPaymentAttachmentService {

}
