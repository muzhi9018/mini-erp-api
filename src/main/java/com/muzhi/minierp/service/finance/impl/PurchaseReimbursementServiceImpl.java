package com.muzhi.minierp.service.finance.impl;

import com.muzhi.minierp.entity.finance.PurchaseReimbursement;
import com.muzhi.minierp.mapper.finance.PurchaseReimbursementMapper;
import com.muzhi.minierp.service.finance.IPurchaseReimbursementService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 采购垫付报销核对，付款进度通过员工付款单回查 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Service
public class PurchaseReimbursementServiceImpl extends ServiceImpl<PurchaseReimbursementMapper, PurchaseReimbursement> implements IPurchaseReimbursementService {

}
