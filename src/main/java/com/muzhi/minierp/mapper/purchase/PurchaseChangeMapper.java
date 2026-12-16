package com.muzhi.minierp.mapper.purchase;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.muzhi.minierp.entity.purchase.PurchaseChange;

/**
 * <p>
 * 供应商及采购各环节操作历史，只追加，单次提交仅主记录保存请求键 Mapper 接口
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
public interface PurchaseChangeMapper extends BaseMapper<PurchaseChange> {

}
