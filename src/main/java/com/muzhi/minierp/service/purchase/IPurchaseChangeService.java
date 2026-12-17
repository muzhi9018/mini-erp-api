package com.muzhi.minierp.service.purchase;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.muzhi.minierp.entity.purchase.PurchaseChange;
import com.muzhi.minierp.enums.PurchaseEnum;
import com.muzhi.minierp.model.purchase.PurchaseChangeSnapshot;
import com.muzhi.minierp.vo.purchase.PurchaseChangeVO;

import java.util.UUID;

/**
 * <p>
 * 供应商及采购各环节操作历史，只追加，单次提交仅主记录保存请求键 服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
public interface IPurchaseChangeService extends IService<PurchaseChange> {

    /**
     * 按操作人与幂等键串行加锁并回查已成功主记录，摘要不一致时抛出冲突。
     */
    PurchaseChange lockAndCheckRequest(UUID requestId, String requestHash);

    /**
     * 追加一条操作历史，单次提交仅主操作携带 requestId 和 requestHash。
     */
    PurchaseChange append(Long purchaseOrderId, Long orderId, PurchaseEnum.ChangeTarget target,
            Long targetId, Integer targetVersion, PurchaseEnum.ChangeAction action,
            PurchaseChangeSnapshot beforeData, PurchaseChangeSnapshot afterData,
            UUID requestId, String requestHash);

    /**
     * 分页查询供应商档案操作历史。
     */
    IPage<PurchaseChangeVO> listBySupplier(Long supplierId, Integer pageNum, Integer pageSize);

    /**
     * 分页查询单张采购单的全链路操作历史，按对象类型脱敏银行账户。
     */
    IPage<PurchaseChangeVO> listByPurchaseOrder(Long purchaseOrderId, Integer pageNum, Integer pageSize,
            boolean allowSupplierBank);

    /**
     * 分页查询销售订单关联的采购操作及解除关联历史，按对象类型脱敏银行账户。
     */
    IPage<PurchaseChangeVO> listBySalesOrder(Long orderId, Integer pageNum, Integer pageSize,
            boolean allowSupplierBank);

    /**
     * 分页查询单张采购付款单的操作及执行留痕，按对象类型脱敏银行账户。
     */
    IPage<PurchaseChangeVO> listByPayment(Long paymentId, Integer pageNum, Integer pageSize,
            boolean allowSupplierBank);
}
