package com.muzhi.minierp.mapper.finance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.muzhi.minierp.entity.finance.CostItem;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * <p>
 * 订单可选用的人工成本项目配置，另保留唯一的系统采购成本项 Mapper 接口
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
public interface CostItemMapper extends BaseMapper<CostItem> {

    /**
     * 查询系统采购成本项，包含逻辑删除记录以核对唯一索引占用。
     */
    @Select("SELECT * FROM cost_item WHERE source = 'PURCHASE' LIMIT 1")
    CostItem selectSystemPurchaseItem();

    /**
     * 修复被停用或逻辑删除的系统采购成本项，供启动完整性初始化使用。
     */
    @Update("UPDATE cost_item SET status = 'ENABLED', is_deleted = false, gmt_modified = CURRENT_TIMESTAMP WHERE id = #{id}")
    int enableSystemPurchaseItem(@Param("id") Long id);
}
