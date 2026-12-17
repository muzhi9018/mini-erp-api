package com.muzhi.minierp.service.purchase.impl;

import com.muzhi.minierp.entity.purchase.PurchaseOrderReceiptItem;
import com.muzhi.minierp.mapper.purchase.PurchaseOrderReceiptItemMapper;
import com.muzhi.minierp.service.purchase.IPurchaseOrderReceiptItemService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 逐项实际收货与规格质量结果，允许短少、超收和零实收 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Service
public class PurchaseOrderReceiptItemServiceImpl extends ServiceImpl<PurchaseOrderReceiptItemMapper, PurchaseOrderReceiptItem> implements IPurchaseOrderReceiptItemService {

}
