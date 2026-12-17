package com.muzhi.minierp.service.finance;

import com.baomidou.mybatisplus.extension.service.IService;
import com.muzhi.minierp.entity.finance.FundTransactionAttachment;
import com.muzhi.minierp.vo.system.AttachmentVO;

import java.util.List;

/**
 * <p>
 * 公司资金记录的结算凭证、回单及核对依据 服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
public interface IFundTransactionAttachmentService extends IService<FundTransactionAttachment> {

    /**
     * 校验附件上传结果、类型和归属后，按顺序追加到资金记录，保留已有凭证。
     */
    void append(Long transactionId, List<Long> attachmentIds);

    /**
     * 从已锁定核验的订单完结记录复制结算凭证到资金流水，不再校验上传人登录身份。
     */
    void appendVerified(Long transactionId, List<Long> attachmentIds, String expectedPrefix);

    /**
     * 读取资金记录的凭证附件及授权访问地址。
     */
    List<AttachmentVO> listByTransaction(Long transactionId);
}
