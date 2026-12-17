package com.muzhi.minierp.service.purchase;

import com.baomidou.mybatisplus.extension.service.IService;
import com.muzhi.minierp.entity.purchase.PurchaseOrderReceipt;
import com.muzhi.minierp.vo.purchase.PurchaseOrderReceiptVO;

/**
 * <p>
 * 每版采购的收货验收，未登记表示待收货 服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
public interface IPurchaseOrderReceiptService extends IService<PurchaseOrderReceipt> {

    /**
     * 查询当前批准采购版本的收货验收记录，未登记返回空。
     */
    PurchaseOrderReceiptVO detail(Long purchaseOrderId);

    /**
     * 登记或更新收货验收（支持验收异常与处理后通过），通过时按采购来源只归集一次订单成本并联动后续付款及三单匹配。
     */
    PurchaseOrderReceiptVO save(PurchaseOrderReceiptVO form);
}
