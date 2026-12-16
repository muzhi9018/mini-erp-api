package com.muzhi.minierp.service.finance;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.muzhi.minierp.entity.finance.FundTransaction;
import com.muzhi.minierp.vo.finance.FundTransactionRefundStateVO;
import com.muzhi.minierp.vo.finance.FundTransactionSourceVO;
import com.muzhi.minierp.vo.finance.FundTransactionStatVO;
import com.muzhi.minierp.vo.finance.FundTransactionVO;
import com.muzhi.minierp.vo.system.AttachmentVO;

import java.util.List;

/**
 * <p>
 * 公司 CNY 资金来源及处理结果，仅 POSTED 为资金流水，已入账记录只追加更正 服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
public interface IFundTransactionService extends IService<FundTransaction> {

    /**
     * 分页查询正式资金流水，仅 POSTED 记录，按余额查询权限决定是否返回余额字段。
     */
    IPage<FundTransactionVO> list(FundTransactionVO query, Integer pageNum, Integer pageSize);

    /**
     * 按与列表完全相同的筛选条件统计收入、支出、净额及笔数。
     */
    FundTransactionStatVO stat(FundTransactionVO query);

    /**
     * 读取单笔已入账流水详情及凭证附件，余额字段按权限返回。
     */
    FundTransactionVO detail(Long id);

    /**
     * 写操作成功后返回本次资金记录结果，不额外要求流水查询权限，余额仍按权限隐藏。
     */
    FundTransactionVO operationDetail(Long id);

    /**
     * 回查来源单据及关联销售订单，订单范围按当前角色校验。
     */
    FundTransactionSourceVO source(Long id);

    /**
     * 查询原资金记录的真实退款记录及剩余可退金额。
     */
    FundTransactionRefundStateVO refundState(Long id);

    /**
     * 读取正式资金流水关联的凭证附件。
     */
    List<AttachmentVO> attachments(Long transactionId);

    /**
     * 向正式资金流水追加凭证附件，保留原凭证及顺序。
     */
    List<AttachmentVO> linkAttachments(Long transactionId, List<Long> attachmentIds);
}
