package com.muzhi.minierp.mapper.team;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.muzhi.minierp.entity.team.Salesperson;
import com.muzhi.minierp.vo.team.*;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 * 销售员档案 Mapper。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-02
 */
public interface SalespersonMapper extends BaseMapper<Salesperson> {

    /**
     * 在生成工资事务内锁定销售档案。
     */
    Salesperson selectForUpdate(@Param("id") Long id);

    /**
     * 分页读取明确字段及当前关联展示信息。
     */
    IPage<SalespersonVO> findByPage(IPage<SalespersonVO> page, @Param("query") TeamProfileQueryVO query);

    /**
     * 读取未删除的档案详情。
     */
    SalespersonVO detail(@Param("id") Long id);

    /**
     * 本人名单只投影五个白名单字段，所有过滤和计数先限定代理。
     */
    IPage<SalespersonVO> mySalespeople(IPage<SalespersonVO> page, @Param("agentId") Long agentId,
            @Param("query") TeamProfileQueryVO query);
}
