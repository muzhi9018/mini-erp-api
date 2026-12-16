package com.muzhi.minierp.mapper.finance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.muzhi.minierp.entity.finance.CompanyAccount;
import com.muzhi.minierp.vo.finance.CompanyAccountBalanceVO;
import com.muzhi.minierp.vo.finance.CompanyAccountVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * 公司内部人民币资金账户，独立于服务商收款账户 payment_account Mapper 接口
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
public interface CompanyAccountMapper extends BaseMapper<CompanyAccount> {

    /**
     * 在写事务内锁定公司账户，资金入账和核对均先取得此锁。
     */
    CompanyAccount selectForUpdate(@Param("id") Long id);

    /**
     * 批量读取账户启账信息与当前账面余额，未启账时 opened 为 false。
     */
    List<CompanyAccountBalanceVO> selectBalances(@Param("accountIds") List<Long> accountIds);

    /**
     * 按收款或付款用途读取已启账且启用的可选账户。
     */
    List<CompanyAccountVO> selectOptions(@Param("purpose") String purpose);
}
