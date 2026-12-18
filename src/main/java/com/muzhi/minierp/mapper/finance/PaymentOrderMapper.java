package com.muzhi.minierp.mapper.finance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.muzhi.minierp.entity.finance.FundTransaction;
import com.muzhi.minierp.entity.finance.PaymentOrder;
import com.muzhi.minierp.entity.purchase.PurchaseOrder;
import com.muzhi.minierp.model.finance.PaymentNetStats;
import com.muzhi.minierp.vo.finance.PaymentOrderStatVO;
import com.muzhi.minierp.vo.finance.PaymentOrderVO;
import com.muzhi.minierp.vo.finance.PurchasePayableStatVO;
import com.muzhi.minierp.vo.finance.PurchasePayableVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * 统一付款单查询、锁与资金流水聚合 Mapper 接口
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
public interface PaymentOrderMapper extends BaseMapper<PaymentOrder> {

    /**
     * 在写事务内锁定单张付款单。
     */
    PaymentOrder selectForUpdate(@Param("id") Long id);

    /**
     * 按付款单 ID 升序锁定同一采购单关联的全部付款单。
     */
    List<PaymentOrder> selectByPurchaseOrderForUpdate(@Param("purchaseOrderId") Long purchaseOrderId);

    /**
     * 按付款单 ID 升序锁定同一来源业务单据关联的全部付款单。
     */
    List<PaymentOrder> selectBySourceForUpdate(@Param("sourceType") String sourceType,
            @Param("sourceId") Long sourceId);

    /**
     * 按付款单 ID 升序锁定指定供应商名下全部有效的供应商直付付款单。
     */
    List<PaymentOrder> selectActiveSupplierPaymentsForUpdate(@Param("supplierId") Long supplierId);

    /**
     * 沿公司资金流水链统计各付款单的实际执行净额、待核对笔数和历史已入账笔数。
     */
    List<PaymentNetStats> selectNetStats(@Param("paymentIds") List<Long> paymentIds);

    /**
     * 沿原执行记录及退款/冲正/重记链查询单张付款单的全部资金流水记录。
     */
    List<FundTransaction> selectPaymentTransactions(@Param("paymentId") Long paymentId);

    /**
     * 数据库分页查询统一付款单，筛选、权限、关键字及派生执行状态均下推至数据库。
     */
    IPage<PaymentOrder> selectPaymentOrderPage(IPage<PaymentOrder> page,
            @Param("query") PaymentOrderVO query,
            @Param("keyword") String keyword,
            @Param("payeeName") String payeeName,
            @Param("execStatus") String execStatus,
            @Param("finance") boolean finance,
            @Param("hasPaymentQuery") boolean hasPaymentQuery,
            @Param("currentUserId") Long currentUserId,
            @Param("salespersonId") Long salespersonId);

    /**
     * 按与列表相同筛选条件及数据权限聚合付款单统计。
     */
    PaymentOrderStatVO selectPaymentOrderStat(
            @Param("query") PaymentOrderVO query,
            @Param("keyword") String keyword,
            @Param("payeeName") String payeeName,
            @Param("execStatus") String execStatus,
            @Param("finance") boolean finance,
            @Param("hasPaymentQuery") boolean hasPaymentQuery,
            @Param("currentUserId") Long currentUserId,
            @Param("salespersonId") Long salespersonId);

    /**
     * 数据库分页查询采购货款聚合主体（已审批采购单），筛选、权限及派生核销状态下推至数据库。
     */
    IPage<PurchaseOrder> selectPayablePage(IPage<PurchaseOrder> page,
            @Param("query") PurchasePayableVO query,
            @Param("keyword") String keyword,
            @Param("writeoffStatus") String writeoffStatus,
            @Param("finance") boolean finance,
            @Param("currentUserId") Long currentUserId,
            @Param("salespersonId") Long salespersonId);

    /**
     * 按与采购货款列表相同筛选条件及数据权限聚合有效应付统计。
     */
    PurchasePayableStatVO selectPayableStat(
            @Param("query") PurchasePayableVO query,
            @Param("keyword") String keyword,
            @Param("writeoffStatus") String writeoffStatus,
            @Param("finance") boolean finance,
            @Param("currentUserId") Long currentUserId,
            @Param("salespersonId") Long salespersonId);
}
