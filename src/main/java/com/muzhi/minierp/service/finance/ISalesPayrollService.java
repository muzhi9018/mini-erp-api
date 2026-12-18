package com.muzhi.minierp.service.finance;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.muzhi.minierp.entity.finance.SalesPayroll;
import com.muzhi.minierp.vo.finance.PersonnelPayoutActionVO;
import com.muzhi.minierp.vo.finance.PersonnelPayoutChangeVO;
import com.muzhi.minierp.vo.finance.PersonnelPayoutGenerateVO;
import com.muzhi.minierp.vo.finance.PersonnelPayoutStatVO;
import com.muzhi.minierp.vo.finance.PersonnelPayoutSupplementVO;
import com.muzhi.minierp.vo.finance.SalesPayrollQueryVO;
import com.muzhi.minierp.vo.finance.SalesPayrollMonthVO;
import com.muzhi.minierp.vo.finance.SalesPayrollVO;

import java.util.UUID;

/**
 * <p>
 * 销售工资发放单生成、核对、复核、补发及查询服务。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public interface ISalesPayrollService extends IService<SalesPayroll> {

    /**
     * 分页查询当前角色范围内的工资发放单。
     */
    IPage<SalesPayrollVO> list(SalesPayrollQueryVO query, Integer pageNum, Integer pageSize);

    /**
     * 按与列表相同条件统计全部筛选结果。
     */
    PersonnelPayoutStatVO stat(SalesPayrollQueryVO query);

    /**
     * 读取工资发放单详情及来源和回执。
     */
    SalesPayrollVO detail(Long id);

    /**
     * 读取发放月生成结果、缺失人员及失败记录。
     */
    SalesPayrollMonthVO month(String payoutMonth);

    /**
     * 财务或管理员为单个销售员生成缺失工资单，已存在则返回原单。
     */
    SalesPayrollVO generate(PersonnelPayoutGenerateVO form);

    /**
     * 维护发放单收款资料快照。
     */
    SalesPayrollVO updateAccount(SalesPayrollVO form);

    /**
     * 提交复核。
     */
    SalesPayrollVO submit(PersonnelPayoutActionVO form);

    /**
     * 复核退回并记录原因。
     */
    SalesPayrollVO reject(PersonnelPayoutActionVO form);

    /**
     * 复核通过并同事务建立唯一有效统一付款单。
     */
    SalesPayrollVO approve(PersonnelPayoutActionVO form);

    /**
     * 对原正常工资单逐单证明增量后生成正向补发单。
     */
    SalesPayrollVO supplement(PersonnelPayoutSupplementVO form);

    /**
     * 分页查询发放单操作、复核及失败历史。
     */
    IPage<PersonnelPayoutChangeVO> changes(Long id, Integer pageNum, Integer pageSize);

    /**
     * 自动任务触发当前发放月缺失工资生成，只补缺不覆盖已有单。
     */
    void generateMonthlyAuto();

    /**
     * 按操作人和请求键回查既有工资单（供付款历史回执使用）。
     */
    SalesPayroll findByRequest(Long userId, UUID requestId);
}
