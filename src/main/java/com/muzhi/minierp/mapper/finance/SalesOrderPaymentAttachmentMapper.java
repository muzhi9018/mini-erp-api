package com.muzhi.minierp.mapper.finance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.muzhi.minierp.entity.finance.SalesOrderPaymentAttachment;

/**
 * <p>
 * 收款凭证附件关联，每笔收款至少一份成功上传的附件由应用在提交时校验 Mapper 接口
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
public interface SalesOrderPaymentAttachmentMapper extends BaseMapper<SalesOrderPaymentAttachment> {

}
