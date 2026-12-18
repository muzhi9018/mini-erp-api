package com.muzhi.minierp.service.finance;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.muzhi.minierp.entity.finance.AgentPayout;
import com.muzhi.minierp.vo.finance.AgentPayoutPreviewVO;
import com.muzhi.minierp.vo.finance.AgentPayoutQueryVO;
import com.muzhi.minierp.vo.finance.AgentPayoutVO;
import com.muzhi.minierp.vo.finance.PersonnelPayoutActionVO;
import com.muzhi.minierp.vo.finance.PersonnelPayoutChangeVO;
import com.muzhi.minierp.vo.finance.PersonnelPayoutGenerateVO;
import com.muzhi.minierp.vo.finance.PersonnelPayoutStatVO;
import com.muzhi.minierp.vo.finance.PersonnelPayoutSupplementVO;

/**
 * <p>
 * 代理佣金发放单预览、生成、核对、复核、补发及查询服务。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public interface IAgentPayoutService extends IService<AgentPayout> {

    IPage<AgentPayoutVO> list(AgentPayoutQueryVO query, Integer pageNum, Integer pageSize);

    PersonnelPayoutStatVO stat(AgentPayoutQueryVO query);

    AgentPayoutVO detail(Long id);

    /**
     * 按月预览代理佣金及已有发放单、失败记录。
     */
    AgentPayoutPreviewVO preview(String payoutMonth);

    /**
     * 财务或管理员为单个代理生成缺失佣金发放单。
     */
    AgentPayoutVO generate(PersonnelPayoutGenerateVO form);

    AgentPayoutVO updateAccount(AgentPayoutVO form);

    AgentPayoutVO submit(PersonnelPayoutActionVO form);

    AgentPayoutVO reject(PersonnelPayoutActionVO form);

    AgentPayoutVO approve(PersonnelPayoutActionVO form);

    AgentPayoutVO supplement(PersonnelPayoutSupplementVO form);

    IPage<PersonnelPayoutChangeVO> changes(Long id, Integer pageNum, Integer pageSize);
}
