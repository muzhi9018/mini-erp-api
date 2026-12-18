package com.muzhi.minierp.service.sales;

import com.baomidou.mybatisplus.extension.service.IService;
import com.muzhi.minierp.entity.sales.SalesOrderProblemLossItem;
import com.muzhi.minierp.model.sales.ProblemLossItemSnapshot;
import com.muzhi.minierp.vo.sales.SalesOrderProblemLossItemVO;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 问题单损失组成明细校验、保存及引用核对服务类。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public interface ISalesOrderProblemLossItemService extends IService<SalesOrderProblemLossItem> {

    /**
     * 校验损失组成明细合计、新增计损金额及已计损来源真实性、归属与可引用余额，返回规范化新增计损金额。
     */
    BigDecimal validateAndCalculateNewLoss(Long orderId, Long excludeProblemId,
            List<SalesOrderProblemLossItemVO> items, BigDecimal lossAmount, BigDecimal expectedNewLossAmount,
            boolean strictConfirm);

    /**
     * 替换指定财务版本的损失组成明细并按提交顺序保存。
     */
    List<SalesOrderProblemLossItem> replaceItems(Long revisionId, List<SalesOrderProblemLossItemVO> items);

    /**
     * 读取指定财务版本的有序损失明细。
     */
    List<SalesOrderProblemLossItem> listByRevision(Long revisionId);

    /**
     * 批量按财务版本 ID 读取有序损失明细展示视图。
     */
    Map<Long, List<SalesOrderProblemLossItemVO>> listViewsByRevisions(Collection<Long> revisionIds);

    /**
     * 检查是否存在其他未作废问题单的有效确认版本引用了本问题单的损失明细。
     */
    boolean hasConfirmedReferencesToProblem(Long problemId);

    /**
     * 查询引用了本问题单当前生效版本损失明细的其他有效问题单号列表。
     */
    List<String> listReferencingProblemNumbers(Long problemId);

    /**
     * 计算指定损失明细列表对应的最大可赔付额度（区分新增损失、未付款来源与已占用/已实付/待核对来源）。
     */
    BigDecimal calculateMaxCompensableAmount(Long orderId, Long currentProblemId,
            List<SalesOrderProblemLossItemVO> items);

    /**
     * 校验问题单确认/变更赔付总额不超过同源最大可赔付额度，同时校验不破坏引用本问题单的其他问题单赔付池。
     */
    void validateCompensationSources(Long orderId, Long currentProblemId,
            List<SalesOrderProblemLossItemVO> items, BigDecimal candidateNewLossAmount,
            BigDecimal candidateCompensationAmount, BigDecimal currentProblemPaymentOccupied);

    /**
     * 校验当前问题单新版本不删除、替换或过度降低已被其他有效问题单引用的来源明细，返回旧明细 ID 到候选明细下标的映射。
     */
    Map<Long, Integer> validateAndMapReferencedItemsForChange(Long problemId, Long confirmedRevisionId,
            List<SalesOrderProblemLossItemVO> candidateItems);

    /**
     * 在财务变更重新确认同事务内，将同订单其他有效问题单对旧生效版本明细的引用重绑定至新生效版本对应明细。
     */
    void rebindReferencedItemsOnReconfirm(Long orderId, Long problemId, Long oldConfirmedRevisionId,
            List<SalesOrderProblemLossItem> newConfirmedItems);

    /**
     * 将损失明细转换为操作历史快照。
     */
    List<ProblemLossItemSnapshot> toSnapshots(List<SalesOrderProblemLossItem> items);
}
