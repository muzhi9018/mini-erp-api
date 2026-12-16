package com.muzhi.minierp.service.purchase;

import com.muzhi.minierp.entity.purchase.PurchaseChange;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 供应商及采购各环节操作历史，只追加，单次提交仅主记录保存请求键 服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
public interface IPurchaseChangeService extends IService<PurchaseChange> {

}
