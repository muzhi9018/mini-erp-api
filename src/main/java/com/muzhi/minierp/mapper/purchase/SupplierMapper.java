package com.muzhi.minierp.mapper.purchase;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.muzhi.minierp.entity.purchase.Supplier;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 * 供应商档案，允许同名或相同收款账号 Mapper 接口
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
public interface SupplierMapper extends BaseMapper<Supplier> {

    /**
     * 在写事务内锁定供应商档案。
     */
    Supplier selectForUpdate(@Param("id") Long id);
}
