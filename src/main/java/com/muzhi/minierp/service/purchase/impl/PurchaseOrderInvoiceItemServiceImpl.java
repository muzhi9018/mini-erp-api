package com.muzhi.minierp.service.purchase.impl;

import com.muzhi.minierp.entity.purchase.PurchaseOrderInvoiceItem;
import com.muzhi.minierp.mapper.purchase.PurchaseOrderInvoiceItemMapper;
import com.muzhi.minierp.service.purchase.IPurchaseOrderInvoiceItemService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 逐行保存票面数量和单价，供采购、验收、票据比对 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Service
public class PurchaseOrderInvoiceItemServiceImpl extends ServiceImpl<PurchaseOrderInvoiceItemMapper, PurchaseOrderInvoiceItem> implements IPurchaseOrderInvoiceItemService {

}
