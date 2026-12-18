package com.muzhi.minierp.mapper.finance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.muzhi.minierp.entity.finance.SalesPayroll;
import com.muzhi.minierp.vo.finance.PersonnelPayoutStatVO;
import com.muzhi.minierp.vo.finance.SalesPayrollQueryVO;
import com.muzhi.minierp.vo.finance.SalesPayrollVO;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * <p>
 * 销售工资发放单 Mapper 接口。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public interface SalesPayrollMapper extends BaseMapper<SalesPayroll> {

    /**
     * 在写事务内锁定单张工资发放单。
     */
    SalesPayroll selectForUpdate(@Param("id") Long id);

    /**
     * 按销售员和发放月锁定正常工资单。
     */
    SalesPayroll selectNormalForUpdate(@Param("salespersonId") Long salespersonId,
            @Param("payoutMonth") LocalDate payoutMonth);

    /**
     * 按销售员和发放月读取正常工资单。
     */
    SalesPayroll selectNormal(@Param("salespersonId") Long salespersonId,
            @Param("payoutMonth") LocalDate payoutMonth);

    /**
     * 锁定同一个人同一发放月的生成过程。
     */
    int lockPersonMonth(@Param("salespersonId") Long salespersonId,
            @Param("payoutMonth") LocalDate payoutMonth);

    /**
     * 按操作人和请求键串行处理人工提交。
     */
    int lockRequest(@Param("userId") Long userId, @Param("requestId") UUID requestId);

    /**
     * 分页查询授权范围内的工资单及派生实付进度。
     */
    IPage<SalesPayrollVO> selectPayrollPage(IPage<SalesPayrollVO> page,
            @Param("query") SalesPayrollQueryVO query,
            @Param("payoutMonth") LocalDate payoutMonth,
            @Param("scopeSalespersonId") Long scopeSalespersonId);

    /**
     * 按与列表一致筛选条件汇总工资单数量和金额。
     */
    PersonnelPayoutStatVO selectPayrollStat(@Param("query") SalesPayrollQueryVO query,
            @Param("payoutMonth") LocalDate payoutMonth,
            @Param("scopeSalespersonId") Long scopeSalespersonId);

    /**
     * 读取某发放月正常工资单（用于月度结果汇总）。
     */
    List<SalesPayroll> selectNormalByMonth(@Param("payoutMonth") LocalDate payoutMonth);
}
