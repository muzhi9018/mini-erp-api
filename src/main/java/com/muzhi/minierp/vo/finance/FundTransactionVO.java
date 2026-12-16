package com.muzhi.minierp.vo.finance;

import com.muzhi.minierp.entity.finance.FundTransaction;
import com.muzhi.minierp.vo.system.AttachmentVO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.time.LocalDate;
import java.util.List;

/**
 * 公司资金流水查询、详情及人工操作共用模型。
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = FundTransaction.class, convertGenerate = false)
public class FundTransactionVO extends FundTransaction {

    @Serial
    private static final long serialVersionUID = -3911289195194527706L;

    /**
     * 资金记录当时的公司账户名称快照，仅读取时补充
     */
    private String accountTitle;

    /**
     * 关联销售订单号，仅读取时补充
     */
    private String orderNumber;

    /**
     * 登记人显示名称，仅读取时补充
     */
    private String creatorName;

    /**
     * 确认人显示名称，仅读取时补充
     */
    private String confirmerName;

    /**
     * 实际发生日期筛选起始，含当天
     */
    private LocalDate occurredFrom;

    /**
     * 实际发生日期筛选结束，含当天
     */
    private LocalDate occurredTo;

    /**
     * 系统入账日期筛选起始，含当天
     */
    private LocalDate postedFrom;

    /**
     * 系统入账日期筛选结束，含当天
     */
    private LocalDate postedTo;

    /**
     * 提交时关联或追加的凭证附件 ID，按顺序保存
     */
    private List<Long> attachmentIds;

    /**
     * 读取详情时返回的凭证附件及授权访问地址
     */
    private List<AttachmentVO> attachments;
}
