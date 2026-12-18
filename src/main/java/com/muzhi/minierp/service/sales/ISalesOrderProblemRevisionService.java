package com.muzhi.minierp.service.sales;

import com.baomidou.mybatisplus.extension.service.IService;
import com.muzhi.minierp.entity.sales.SalesOrderProblemRevision;
import com.muzhi.minierp.vo.sales.SalesOrderProblemRevisionVO;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 问题单财务版本查询与锁服务类。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public interface ISalesOrderProblemRevisionService extends IService<SalesOrderProblemRevision> {

    /**
     * 按 ID 升序锁定指定问题单的全部财务版本。
     */
    List<SalesOrderProblemRevision> lockByProblem(Long problemId);

    /**
     * 批量按问题单 ID 查询当前生效（CONFIRMED）财务版本。
     */
    Map<Long, SalesOrderProblemRevision> findConfirmedByProblemIds(Collection<Long> problemIds);

    /**
     * 批量按问题单 ID 查询当前待确认（DRAFT）财务版本。
     */
    Map<Long, SalesOrderProblemRevision> findDraftByProblemIds(Collection<Long> problemIds);

    /**
     * 判断指定问题单集合中哪些已发生过财务确认（用于原订单锁定判断）。
     */
    Map<Long, Boolean> findEverConfirmedByProblemIds(Collection<Long> problemIds);

    /**
     * 按时间倒序读取指定问题单的全部财务版本及损失组成明细。
     */
    List<SalesOrderProblemRevisionVO> listViewsByProblem(Long problemId, String salespersonName);

    /**
     * 将单个财务版本组装为展示对象（含损失明细与计划公司承担）。
     */
    SalesOrderProblemRevisionVO buildView(SalesOrderProblemRevision revision, String salespersonName);
}
