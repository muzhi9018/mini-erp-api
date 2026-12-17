package com.muzhi.minierp.mapper.finance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.muzhi.minierp.entity.finance.PersonnelPayoutChange;

/**
 * <p>
 * 人员发放操作历史及生成失败记录，只追加，失败不生成半份发放单 Mapper 接口
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public interface PersonnelPayoutChangeMapper extends BaseMapper<PersonnelPayoutChange> {

}
