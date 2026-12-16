package com.muzhi.minierp.service.purchase.impl;

import com.muzhi.minierp.entity.purchase.PurchaseChange;
import com.muzhi.minierp.mapper.purchase.PurchaseChangeMapper;
import com.muzhi.minierp.service.purchase.IPurchaseChangeService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 供应商及采购各环节操作历史，只追加，单次提交仅主记录保存请求键 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Service
public class PurchaseChangeServiceImpl extends ServiceImpl<PurchaseChangeMapper, PurchaseChange> implements IPurchaseChangeService {

}
