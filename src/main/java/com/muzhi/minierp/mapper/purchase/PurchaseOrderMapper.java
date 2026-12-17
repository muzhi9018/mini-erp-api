package com.muzhi.minierp.mapper.purchase;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.muzhi.minierp.entity.purchase.PurchaseOrder;
import com.muzhi.minierp.entity.sales.SalesOrder;
import com.muzhi.minierp.vo.purchase.PurchaseOrderOptionVO;
import com.muzhi.minierp.vo.purchase.PurchaseOrderVO;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * <p>
 * 采购单，创建者即实际采购人，审批资料按版保存 Mapper 接口
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
public interface PurchaseOrderMapper extends BaseMapper<PurchaseOrder> {

    /**
     * 按操作账号与幂等键串行处理人工提交及并发重试。
     */
    int lockRequest(@Param("userId") Long userId, @Param("requestId") UUID requestId);

    /**
     * 按台北业务日串行分配采购正式单号流水。
     */
    int lockDailySequence(@Param("numberDate") LocalDate numberDate);

    /**
     * 读取指定业务日当前最大采购流水号（含已取消单，不复用）。
     */
    Integer selectMaxDailySequence(@Param("numberDate") LocalDate numberDate);

    /**
     * 在写事务内锁定采购单主记录。
     */
    PurchaseOrder selectForUpdate(@Param("id") Long id);

    /**
     * 按 ID 升序锁定指定销售订单关联的全部采购单。
     */
    List<PurchaseOrder> selectByOrderIdForUpdate(@Param("orderId") Long orderId);

    /**
     * 分页查询采购选单可选的销售订单，支持订单号、客户、联系人及商品名称跨表检索。
     */
    IPage<SalesOrder> selectOrderOptionPage(IPage<SalesOrder> page,
            @Param("query") PurchaseOrderOptionVO query,
            @Param("keyword") String keyword,
            @Param("scopeAgentId") Long scopeAgentId,
            @Param("scopeSalespersonId") Long scopeSalespersonId);

    /**
     * 按当前角色可见范围、跨表条件及派生验收/核票/核销状态分页查询采购单主记录。
     */
    IPage<PurchaseOrder> selectPurchaseOrderPage(IPage<PurchaseOrder> page,
            @Param("query") PurchaseOrderVO query,
            @Param("keyword") String keyword,
            @Param("orderNumber") String orderNumber,
            @Param("supplierName") String supplierName,
            @Param("restrictOwner") boolean restrictOwner,
            @Param("currentUserId") Long currentUserId,
            @Param("salespersonId") Long salespersonId,
            @Param("createdFrom") OffsetDateTime createdFrom,
            @Param("createdTo") OffsetDateTime createdTo);
}
