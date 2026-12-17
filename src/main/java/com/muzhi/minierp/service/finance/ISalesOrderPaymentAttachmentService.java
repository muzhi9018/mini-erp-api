package com.muzhi.minierp.service.finance;

import com.muzhi.minierp.entity.finance.SalesOrderPaymentAttachment;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 收款凭证附件关联，每笔收款至少一份成功上传的附件由应用在提交时校验 服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
public interface ISalesOrderPaymentAttachmentService extends IService<SalesOrderPaymentAttachment> {

}
