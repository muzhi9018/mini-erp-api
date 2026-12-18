package com.muzhi.minierp.mapper.sales;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.muzhi.minierp.entity.sales.SalesOrderProblemLossItem;
import com.muzhi.minierp.model.sales.ProblemLossItemReference;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 * <p>
 * 问题单损失组成明细与引用金额校验 Mapper 接口
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public interface SalesOrderProblemLossItemMapper extends BaseMapper<SalesOrderProblemLossItem> {

    /**
     * 统计其他未作废问题单当前有效版本已引用指定来源的累计金额。
     */
    BigDecimal selectConfirmedReferencedAmount(@Param("sourceType") String sourceType,
            @Param("sourceId") Long sourceId,
            @Param("excludeProblemId") Long excludeProblemId);

    /**
     * 统计其他未作废问题单当前有效版本通过采购单或其归集成本已引用同一采购单的累计金额，防双重引用。
     */
    BigDecimal selectConfirmedReferencedPurchaseAmount(@Param("purchaseOrderId") Long purchaseOrderId,
            @Param("excludeProblemId") Long excludeProblemId);

    /**
     * 统计是否存在其他未作废问题单的有效确认版本引用了本问题单当前生效版本的损失明细。
     */
    Long countConfirmedReferencesToProblem(@Param("problemId") Long problemId);

    /**
     * 查询引用了本问题单当前生效版本损失明细的其他有效问题单号列表。
     */
    List<String> selectReferencingProblemNumbers(@Param("problemId") Long problemId);

    /**
     * 按来源明细汇总指定财务版本被其他未作废问题单当前有效版本引用的金额及关联问题单号。
     */
    List<ProblemLossItemReference> selectConfirmedReferencesByRevision(@Param("revisionId") Long revisionId,
            @Param("excludeProblemId") Long excludeProblemId);

    /**
     * 财务变更重新确认时，将同订单其他未作废问题单有效/待确认版本对旧明细的引用重绑定至新确认版本明细。
     */
    int rebindProblemItemReferences(@Param("orderId") Long orderId,
            @Param("oldItemId") Long oldItemId,
            @Param("newItemId") Long newItemId);
}
