package com.muzhi.minierp.service.sales.impl;

import com.muzhi.minierp.entity.sales.SalesOrderProblemAttachment;
import com.muzhi.minierp.mapper.sales.SalesOrderProblemAttachmentMapper;
import com.muzhi.minierp.service.sales.ISalesOrderProblemAttachmentService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 问题说明、处理及核对依据附件，实际赔付回单由资金流水关联 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Service
public class SalesOrderProblemAttachmentServiceImpl extends ServiceImpl<SalesOrderProblemAttachmentMapper, SalesOrderProblemAttachment> implements ISalesOrderProblemAttachmentService {

}
