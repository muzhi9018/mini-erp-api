package com.muzhi.minierp.service.team.impl;

import com.muzhi.minierp.entity.team.Salesperson;
import com.muzhi.minierp.mapper.team.SalespersonMapper;
import com.muzhi.minierp.service.team.ISalespersonService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 销售员独立业务档案，保存当前所属代理及逐人分配配置，首版仅启停不删除 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-02
 */
@Service
public class SalespersonServiceImpl extends ServiceImpl<SalespersonMapper, Salesperson> implements ISalespersonService {

}
