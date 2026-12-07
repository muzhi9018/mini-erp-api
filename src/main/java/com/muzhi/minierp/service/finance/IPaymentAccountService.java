package com.muzhi.minierp.service.finance;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.muzhi.minierp.entity.finance.PaymentAccount;
import com.muzhi.minierp.vo.finance.PaymentAccountVO;

import java.util.List;

/**
 * <p>
 * 财务维护的收款账户配置，停用后不能用于新收款，历史收款保留当时的账户快照 服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
public interface IPaymentAccountService extends IService<PaymentAccount> {

    /**
     * 分页查询配置，标题、账号、户名分别模糊匹配。
     */
    IPage<PaymentAccountVO> listByPage(PaymentAccountVO query, Integer pageNum, Integer pageSize);

    /**
     * 读取启用账户，供收款录入选择。
     */
    List<PaymentAccountVO> options();

    /**
     * 新增启用账户，初始版本为 0。
     */
    PaymentAccountVO create(PaymentAccountVO form);

    /**
     * 按期望版本修改账户资料。
     */
    PaymentAccountVO update(PaymentAccountVO form);

    /**
     * 按期望版本显式启用或停用账户。
     */
    PaymentAccountVO changeStatus(PaymentAccountVO form);
}
