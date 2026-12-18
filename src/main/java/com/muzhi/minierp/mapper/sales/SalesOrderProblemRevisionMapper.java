package com.muzhi.minierp.mapper.sales;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.muzhi.minierp.entity.sales.SalesOrderProblemRevision;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * 问题单财务版本查询与锁 Mapper 接口
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public interface SalesOrderProblemRevisionMapper extends BaseMapper<SalesOrderProblemRevision> {

    /**
     * 按 ID 升序锁定指定问题单的全部财务版本。
     */
    List<SalesOrderProblemRevision> selectByProblemForUpdate(@Param("problemId") Long problemId);
}
