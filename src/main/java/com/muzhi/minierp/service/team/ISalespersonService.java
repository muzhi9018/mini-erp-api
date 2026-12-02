package com.muzhi.minierp.service.team;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.muzhi.minierp.entity.team.Salesperson;
import com.muzhi.minierp.vo.team.*;

/**
 * <p>
 * 销售员档案业务服务，不提供删除入口。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-02
 */
public interface ISalespersonService extends IService<Salesperson> {

    /**
     * 分页查询授权范围内的档案，pageNum 为页码，pageSize 为每页数量。
     */
    IPage<SalespersonVO> findByPage(Integer pageNum, Integer pageSize, TeamProfileQueryVO query);

    /**
     * 读取档案详情并裁剪敏感字段。
     */
    SalespersonVO detail(Long id);

    /**
     * 新增档案及完整变化记录。
     */
    SalespersonVO create(SalespersonVO query);

    /**
     * 按期望版本保存资料及显式提交的配置、账号绑定。
     */
    SalespersonVO updateProfile(SalespersonVO query);

    /**
     * 按期望版本绑定、替换或解除账号，不修改基本资料。
     */
    SalespersonVO bindAccount(SalespersonVO query);

    /**
     * 按期望版本设置目标状态，不联动账号或其他档案。
     */
    SalespersonVO changeStatus(SalespersonVO query);

    /**
     * 仅修改销售员自身提成，不修改代理关系及两项分配。
     */
    SalespersonVO updateCommission(SalespersonVO query);
}
