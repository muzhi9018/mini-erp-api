package com.muzhi.minierp.service.finance;

import com.baomidou.mybatisplus.extension.service.IService;
import com.muzhi.minierp.entity.finance.CompanyAccountOpening;
import com.muzhi.minierp.vo.finance.CompanyAccountOpeningVO;

/**
 * <p>
 * 每个公司账户仅一次确认期初，未确认时无记录，后续差额单独记账 服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
public interface ICompanyAccountOpeningService extends IService<CompanyAccountOpening> {

    /**
     * 读取账户启账信息，未启账时明确返回 opened 为 false。
     */
    CompanyAccountOpeningVO detail(Long accountId);

    /**
     * 确认账户期初余额及启账截止时点，每个账户仅允许一次。
     */
    CompanyAccountOpeningVO confirm(CompanyAccountOpeningVO form);
}
