package com.muzhi.minierp.service.sales.impl;

import com.muzhi.minierp.entity.sales.SalesOrderProblemRevision;
import com.muzhi.minierp.mapper.sales.SalesOrderProblemRevisionMapper;
import com.muzhi.minierp.service.sales.ISalesOrderProblemRevisionService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 问题单财务版本，待确认变更保留原生效版本，重新确认后仅新版本生效 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Service
public class SalesOrderProblemRevisionServiceImpl extends ServiceImpl<SalesOrderProblemRevisionMapper, SalesOrderProblemRevision> implements ISalesOrderProblemRevisionService {

}
