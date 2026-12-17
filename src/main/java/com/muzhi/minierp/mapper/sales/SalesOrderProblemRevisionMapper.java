package com.muzhi.minierp.mapper.sales;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.muzhi.minierp.entity.sales.SalesOrderProblemRevision;

/**
 * <p>
 * 问题单财务版本，待确认变更保留原生效版本，重新确认后仅新版本生效 Mapper 接口
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public interface SalesOrderProblemRevisionMapper extends BaseMapper<SalesOrderProblemRevision> {

}
