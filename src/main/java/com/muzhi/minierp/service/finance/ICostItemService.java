package com.muzhi.minierp.service.finance;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.muzhi.minierp.entity.finance.CostItem;
import com.muzhi.minierp.vo.finance.CostItemVO;

import java.util.List;

/**
 * <p>
 * 订单可选用的人工成本项目配置，另保留唯一的系统采购成本项 服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
public interface ICostItemService extends IService<CostItem> {

    /**
     * 分页查询成本项，名称模糊匹配并可按状态筛选。
     */
    IPage<CostItemVO> listByPage(CostItemVO query, Integer pageNum, Integer pageSize);

    /**
     * 读取启用的人工成本项，系统采购成本项不能手工选用。
     */
    List<CostItemVO> options();

    /**
     * 新增人工成本项，启用范围内名称唯一。
     */
    CostItemVO create(CostItemVO form);

    /**
     * 按期望版本修改人工成本项，系统项不可改写。
     */
    CostItemVO update(CostItemVO form);

    /**
     * 按期望版本启用或停用人工成本项。
     */
    CostItemVO changeStatus(CostItemVO form);

    /**
     * 确保存在唯一、启用的系统采购成本项，供全新安装及升级库启动时初始化。
     */
    void initializeSystemPurchaseItem();
}
