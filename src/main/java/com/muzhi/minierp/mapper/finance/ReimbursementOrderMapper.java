package com.muzhi.minierp.mapper.finance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.muzhi.minierp.entity.finance.ReimbursementOrder;
import com.muzhi.minierp.vo.finance.ReimbursementOrderStatVO;
import com.muzhi.minierp.vo.finance.ReimbursementOrderVO;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 * 员工报销单查询与锁 Mapper 接口
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
public interface ReimbursementOrderMapper extends BaseMapper<ReimbursementOrder> {

    /**
     * 在写事务内锁定报销单。
     */
    ReimbursementOrder selectForUpdate(@Param("id") Long id);

    /**
     * 按采购单 ID 锁定当前未作废的有效报销单。
     */
    ReimbursementOrder selectActiveByPurchaseOrderForUpdate(@Param("purchaseOrderId") Long purchaseOrderId);

    /**
     * 数据库分页查询报销单，筛选、权限及关键字下推至数据库。
     */
    IPage<ReimbursementOrder> selectReimbursementOrderPage(IPage<ReimbursementOrder> page,
            @Param("query") ReimbursementOrderVO query,
            @Param("keyword") String keyword,
            @Param("finance") boolean finance,
            @Param("currentUserId") Long currentUserId);

    /**
     * 按与报销列表相同筛选条件及数据权限聚合报销统计。
     */
    ReimbursementOrderStatVO selectReimbursementOrderStat(
            @Param("query") ReimbursementOrderVO query,
            @Param("keyword") String keyword,
            @Param("finance") boolean finance,
            @Param("currentUserId") Long currentUserId);
}
