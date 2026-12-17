package com.muzhi.minierp.service.purchase;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.muzhi.minierp.entity.purchase.PurchaseOrder;
import com.muzhi.minierp.vo.purchase.OrderPurchaseSummaryVO;
import com.muzhi.minierp.vo.purchase.PurchaseChangeVO;
import com.muzhi.minierp.vo.purchase.PurchaseOrderOptionVO;
import com.muzhi.minierp.vo.purchase.PurchaseOrderSourceItemVO;
import com.muzhi.minierp.vo.purchase.PurchaseOrderVO;

import java.util.List;

/**
 * <p>
 * 采购单，创建者即实际采购人，审批资料按版保存 服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
public interface IPurchaseOrderService extends IService<PurchaseOrder> {

    /**
     * 采购选单的分页销售订单列表，遵循当前角色的订单访问范围。
     */
    IPage<PurchaseOrderOptionVO> orderOptions(PurchaseOrderOptionVO query, Integer pageNum, Integer pageSize);

    /**
     * 读取销售订单可带入采购的明细行，含 SKU 快照精度但不带入销售单价。
     */
    List<PurchaseOrderSourceItemVO> orderItems(Long orderId);

    /**
     * 保存采购草稿（新建或修改未审批草稿），不分配正式采购单号。
     */
    PurchaseOrderVO saveDraft(PurchaseOrderVO form);

    /**
     * 提交采购审批（支持直接提交、草稿提交及驳回补正），首次提交串行取号并幂等防重。
     */
    PurchaseOrderVO submit(PurchaseOrderVO form);

    /**
     * 财务或管理员执行唯一业务审批（兼容首次审批与变更审批），锁定金额拆分并生成下游单据。
     */
    PurchaseOrderVO approve(PurchaseOrderVO form);

    /**
     * 财务或管理员驳回待审批版本（首次审批或变更审批），变更驳回后恢复原版下游。
     */
    PurchaseOrderVO reject(PurchaseOrderVO form);

    /**
     * 维护第三方采购单号，不重走采购审批，记录前后值历史。
     */
    PurchaseOrderVO updateExternalNumber(PurchaseOrderVO form);

    /**
     * 发起已审批采购的变更审批，待审期间暂停下游，校验实付保护与阶段顺序锁定。
     */
    PurchaseOrderVO submitChange(PurchaseOrderVO form);

    /**
     * 无实际垫付、实付、待核对交易、收货验收及成本时按原因取消采购，幂等终止未执行待办。
     */
    PurchaseOrderVO cancel(PurchaseOrderVO form);

    /**
     * 销售订单取消后显式解除采购与原订单的当前关联，保留原关联与明细追溯历史。
     */
    PurchaseOrderVO unlinkOrder(PurchaseOrderVO form);

    /**
     * 采购变更导致批准总额与已确认订单成本不一致时，由财务留痕更正同源订单成本。
     */
    PurchaseOrderVO reconcileCost(PurchaseOrderVO form);

    /**
     * 分页查询采购单列表，按当前角色数据范围裁剪。
     */
    IPage<PurchaseOrderVO> list(PurchaseOrderVO query, Integer pageNum, Integer pageSize);

    /**
     * 读取采购单完整详情（审批版本、明细、应付、报销、付款、验收、票据与阻断状态）。
     */
    PurchaseOrderVO detail(Long id);

    /**
     * 分页查询单张采购单全链路操作历史。
     */
    IPage<PurchaseChangeVO> changes(Long purchaseOrderId, Integer pageNum, Integer pageSize);

    /**
     * 查询销售订单侧的有效关联采购、进度、已确认成本及完结阻断原因。
     */
    OrderPurchaseSummaryVO orderSummary(Long orderId);

    /**
     * 查询销售订单侧的采购操作及解除关联历史。
     */
    IPage<PurchaseChangeVO> orderPurchaseChanges(Long orderId, Integer pageNum, Integer pageSize);
}
