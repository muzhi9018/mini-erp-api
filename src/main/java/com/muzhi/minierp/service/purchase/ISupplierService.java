package com.muzhi.minierp.service.purchase;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.muzhi.minierp.entity.purchase.Supplier;
import com.muzhi.minierp.vo.purchase.PurchaseChangeVO;
import com.muzhi.minierp.vo.purchase.SupplierSyncPreviewVO;
import com.muzhi.minierp.vo.purchase.SupplierVO;

import java.util.List;

/**
 * <p>
 * 供应商档案，允许同名或相同收款账号 服务类
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
public interface ISupplierService extends IService<Supplier> {

    /**
     * 分页查询供应商档案。
     */
    IPage<SupplierVO> list(SupplierVO query, Integer pageNum, Integer pageSize);

    /**
     * 查询供应商详情。
     */
    SupplierVO detail(Long id);

    /**
     * 查询启用状态的供应商选项列表，按权限裁剪银行敏感字段。
     */
    List<SupplierVO> options();

    /**
     * 新增供应商档案，必须填齐名称和收款资料，允许同名或相同收款账号。
     */
    SupplierVO create(SupplierVO form);

    /**
     * 预览修改收款资料时受影响的未付款有效供应商付款单。
     */
    SupplierSyncPreviewVO previewSync(SupplierVO form);

    /**
     * 修改供应商档案，并在收款资料变更时按确认选择同步未付款单。
     */
    SupplierVO update(SupplierVO form);

    /**
     * 启用或停用供应商，停用仅限制后续新选，不影响在途业务。
     */
    SupplierVO changeStatus(SupplierVO form);

    /**
     * 分页查询供应商资料及同步操作历史。
     */
    IPage<PurchaseChangeVO> changes(Long supplierId, Integer pageNum, Integer pageSize);
}
