package com.muzhi.minierp.service.finance.impl;

import com.muzhi.minierp.entity.finance.CompanyAccountChange;
import com.muzhi.minierp.mapper.finance.CompanyAccountChangeMapper;
import com.muzhi.minierp.service.finance.ICompanyAccountChangeService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 公司账户各版完整资料快照，创建时写第零版，编辑及启停时追加 服务实现类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Service
public class CompanyAccountChangeServiceImpl extends ServiceImpl<CompanyAccountChangeMapper, CompanyAccountChange> implements ICompanyAccountChangeService {

}
