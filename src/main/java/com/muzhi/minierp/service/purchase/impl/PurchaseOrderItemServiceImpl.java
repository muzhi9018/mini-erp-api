package com.muzhi.minierp.service.purchase.impl;

import com.muzhi.minierp.entity.purchase.PurchaseOrderItem;
import com.muzhi.minierp.mapper.purchase.PurchaseOrderItemMapper;
import com.muzhi.minierp.service.purchase.IPurchaseOrderItemService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 按采购审批版本保存的独立明细，配送及包装等费用也按行记录 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Service
public class PurchaseOrderItemServiceImpl extends ServiceImpl<PurchaseOrderItemMapper, PurchaseOrderItem> implements IPurchaseOrderItemService {

}
