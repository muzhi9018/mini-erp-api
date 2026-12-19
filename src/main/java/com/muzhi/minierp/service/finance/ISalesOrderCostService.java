package com.muzhi.minierp.service.finance;

import com.baomidou.mybatisplus.extension.service.IService;
import com.muzhi.minierp.entity.finance.SalesOrderCost;
import com.muzhi.minierp.model.finance.OrderCostSummary;
import com.muzhi.minierp.vo.finance.SalesOrderCostVO;

import java.util.List;

/**
 * <p>
 * 订单已确认成本，人工成本与采购完成后自动归集的采购成本分开记录，均使用 CNY，
 * 负责成本读取、汇总及修订人工成本落库。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
public interface ISalesOrderCostService extends IService<SalesOrderCost> {

    /**
     * 读取订单已确认成本，采购成本与其他成本分开返回。
     */
    List<SalesOrderCostVO> findByOrder(Long orderId);

    /**
     * 将成本记录转换为展示视图，按当前请求语言本地化系统采购成本名称与自动归集摘要。
     */
    List<SalesOrderCostVO> toDisplayViews(List<SalesOrderCost> costs);

    /**
     * 新增人工成本，只能选择启用的人工成本项。
     */
    SalesOrderCostVO create(SalesOrderCostVO form);

    /**
     * 按 ID 升序读取订单当前有效成本，供内部汇总与历史明细回查，不重复校验当前账号订单范围。
     */
    List<SalesOrderCost> listEffectiveCosts(Long orderId);

    /**
     * 读取数据库当前有效成本并按采购来源与其他来源分别汇总。
     */
    OrderCostSummary summarizeCosts(Long orderId);

    /**
     * 汇总给定成本集合，采购来源只计入采购成本，供修订预览中尚未落库的候选成本使用。
     */
    OrderCostSummary summarize(List<SalesOrderCost> costs);

    /**
     * 根据修订提交的人工成本目标集合生成完整候选成本，不写入数据库。
     */
    List<SalesOrderCost> resolveRevisionCosts(Long orderId, List<SalesOrderCost> currentCosts,
            List<SalesOrderCostVO> manualCosts);

    /**
     * 保存修订提交的人工成本完整目标集合，采购来源成本保持只读，移除项逻辑删除。
     */
    void applyManualCosts(Long orderId, List<SalesOrderCost> currentCosts,
            List<SalesOrderCostVO> manualCosts);
}
