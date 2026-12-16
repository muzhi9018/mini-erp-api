package com.muzhi.minierp.service.purchase.impl;

import com.muzhi.minierp.entity.purchase.PurchaseRevision;
import com.muzhi.minierp.mapper.purchase.PurchaseRevisionMapper;
import com.muzhi.minierp.service.purchase.IPurchaseRevisionService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 采购审批版本，保留当前批准资料、待审方案及历史版本 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Service
public class PurchaseRevisionServiceImpl extends ServiceImpl<PurchaseRevisionMapper, PurchaseRevision> implements IPurchaseRevisionService {

}
