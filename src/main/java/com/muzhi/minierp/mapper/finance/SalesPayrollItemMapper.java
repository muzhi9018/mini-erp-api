package com.muzhi.minierp.mapper.finance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.muzhi.minierp.entity.finance.SalesPayrollItem;
import com.muzhi.minierp.vo.finance.SalesPayrollItemVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * 销售工资逐单来源 Mapper 接口。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public interface SalesPayrollItemMapper extends BaseMapper<SalesPayrollItem> {

    /**
     * 锁定原工资明细，供正向补发核对已发与在途补发。
     */
    SalesPayrollItem selectForUpdate(@Param("id") Long id);

    /**
     * 读取工资单逐单来源及冻结应得金额。
     */
    List<SalesPayrollItemVO> selectViewsByPayrollId(@Param("payrollId") Long payrollId);
}
