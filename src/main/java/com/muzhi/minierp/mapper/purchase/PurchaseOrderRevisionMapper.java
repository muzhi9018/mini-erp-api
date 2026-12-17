package com.muzhi.minierp.mapper.purchase;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.muzhi.minierp.entity.purchase.PurchaseOrderRevision;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 * 采购审批版本，保留当前批准资料、待审方案及历史版本 Mapper 接口
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
public interface PurchaseOrderRevisionMapper extends BaseMapper<PurchaseOrderRevision> {

    /**
     * 在写事务内锁定审批版本。
     */
    PurchaseOrderRevision selectForUpdate(@Param("id") Long id);
}
