package com.muzhi.minierp.service.purchase.impl;

import com.muzhi.minierp.entity.purchase.PurchaseReceipt;
import com.muzhi.minierp.mapper.purchase.PurchaseReceiptMapper;
import com.muzhi.minierp.service.purchase.IPurchaseReceiptService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 每版采购的收货验收，未登记表示待收货 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Service
public class PurchaseReceiptServiceImpl extends ServiceImpl<PurchaseReceiptMapper, PurchaseReceipt> implements IPurchaseReceiptService {

}
