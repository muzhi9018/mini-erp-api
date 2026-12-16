package com.muzhi.minierp.service.purchase.impl;

import com.muzhi.minierp.entity.purchase.PurchaseInvoice;
import com.muzhi.minierp.mapper.purchase.PurchaseInvoiceMapper;
import com.muzhi.minierp.service.purchase.IPurchaseInvoiceService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 每版采购共用的票据及核对结果，未登记表示待补票 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Service
public class PurchaseInvoiceServiceImpl extends ServiceImpl<PurchaseInvoiceMapper, PurchaseInvoice> implements IPurchaseInvoiceService {

}
