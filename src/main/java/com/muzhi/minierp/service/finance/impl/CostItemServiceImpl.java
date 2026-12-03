package com.muzhi.minierp.service.finance.impl;

import com.muzhi.minierp.entity.finance.CostItem;
import com.muzhi.minierp.mapper.finance.CostItemMapper;
import com.muzhi.minierp.service.finance.ICostItemService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 订单可选用的人工成本项目配置，另保留唯一的系统采购成本项 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
@Service
public class CostItemServiceImpl extends ServiceImpl<CostItemMapper, CostItem> implements ICostItemService {

}
