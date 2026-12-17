package com.muzhi.minierp.service.finance;

import com.muzhi.minierp.entity.finance.PersonnelPayoutChange;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 人员发放操作历史及生成失败记录，只追加，失败不生成半份发放单 服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public interface IPersonnelPayoutChangeService extends IService<PersonnelPayoutChange> {

}
