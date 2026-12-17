package com.muzhi.minierp.vo.purchase;

import com.muzhi.minierp.entity.purchase.PurchaseOrderReceiptItem;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * <p>
 * 收货验收逐项明细请求与展示对象。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = PurchaseOrderReceiptItem.class)
public class PurchaseOrderReceiptItemVO extends PurchaseOrderReceiptItem {

    @Serial
    private static final long serialVersionUID = 3198274619283746191L;

    private String productName;

    private String specification;

    private String unitName;

    /**
     * 批准采购数量。
     */
    private BigDecimal orderedQuantity;
}
