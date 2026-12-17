package com.muzhi.minierp.service.finance;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.muzhi.minierp.entity.finance.ReimbursementOrder;
import com.muzhi.minierp.vo.finance.ReimbursementOrderStatVO;
import com.muzhi.minierp.vo.finance.ReimbursementOrderVO;

/**
 * <p>
 * 员工报销单独立核对、补正及付款生成服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
public interface IReimbursementOrderService extends IService<ReimbursementOrder> {

    /**
     * 分页查询报销单，非财务身份仅查看本人报销。
     */
    IPage<ReimbursementOrderVO> list(ReimbursementOrderVO query, Integer pageNum, Integer pageSize);

    /**
     * 按与列表相同的筛选和权限范围统计报销金额及已实付净额。
     */
    ReimbursementOrderStatVO stat(ReimbursementOrderVO query);

    /**
     * 查询单条报销详情（含来源版本垫付原件、补正凭证、关联员工付款单及实付流水）。
     */
    ReimbursementOrderVO detail(Long id);

    /**
     * 补正垫付凭证（员工本人、财务或管理员），不覆盖审批原件、不修改金额和身份。
     */
    ReimbursementOrderVO supplement(ReimbursementOrderVO form);

    /**
     * 财务或管理员核对通过并生成/更新员工报销付款单，不等待收货或发票，不出账。
     */
    ReimbursementOrderVO approve(ReimbursementOrderVO form);

    /**
     * 财务或管理员驳回报销核对，保留原因供补正垫付凭证。
     */
    ReimbursementOrderVO reject(ReimbursementOrderVO form);
}
