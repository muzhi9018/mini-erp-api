package com.muzhi.minierp.service.purchase;

import com.baomidou.mybatisplus.extension.service.IService;
import com.muzhi.minierp.entity.purchase.PurchaseOrderInvoice;
import com.muzhi.minierp.vo.purchase.PurchaseOrderInvoiceVO;

/**
 * <p>
 * 每版采购共用的票据及核对结果，未登记表示待补票 服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
public interface IPurchaseOrderInvoiceService extends IService<PurchaseOrderInvoice> {

    /**
     * 查询当前批准采购版本的票据及核对结果，未登记返回空。
     */
    PurchaseOrderInvoiceVO detail(Long purchaseOrderId);

    /**
     * 登记或补正采购票据（采购与报销共用），进入待财务核对，不重审已通过报销或改动实付。
     */
    PurchaseOrderInvoiceVO save(PurchaseOrderInvoiceVO form);

    /**
     * 财务或管理员核对票据资料并执行三单匹配（WAIT_RECEIPT / MISMATCH / MATCHED），按约定联动供应商付款。
     */
    PurchaseOrderInvoiceVO check(PurchaseOrderInvoiceVO form);
}
