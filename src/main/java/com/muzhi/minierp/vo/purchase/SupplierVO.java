package com.muzhi.minierp.vo.purchase;

import com.muzhi.minierp.entity.purchase.Supplier;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;
import java.util.UUID;

/**
 * <p>
 * 供应商档案请求、查询与展示对象。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = Supplier.class)
public class SupplierVO extends Supplier {

    @Serial
    private static final long serialVersionUID = 8894127305629012741L;

    /**
     * 修改收款资料时是否同步已生成且尚无实付的有效供应商付款单。
     */
    private Boolean syncUnpaidPayments;

    /**
     * 前端预览确认时看到的受影响未付款单及版本列表，用于服务端防漂移核对。
     */
    private List<SupplierPaymentSyncTargetVO> syncTargets;

    /**
     * 人工提交幂等键。
     */
    private UUID requestId;

    /**
     * 创建人显示名称。
     */
    private String creatorName;
}
