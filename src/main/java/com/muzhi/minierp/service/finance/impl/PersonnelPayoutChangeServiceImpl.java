package com.muzhi.minierp.service.finance.impl;

import com.muzhi.minierp.entity.finance.PersonnelPayoutChange;
import com.muzhi.minierp.mapper.finance.PersonnelPayoutChangeMapper;
import com.muzhi.minierp.service.finance.IPersonnelPayoutChangeService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 人员发放操作历史及生成失败记录，只追加，失败不生成半份发放单 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Service
public class PersonnelPayoutChangeServiceImpl extends ServiceImpl<PersonnelPayoutChangeMapper, PersonnelPayoutChange> implements IPersonnelPayoutChangeService {

}
