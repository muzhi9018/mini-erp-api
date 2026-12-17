package com.muzhi.minierp.vo.purchase;

import com.muzhi.minierp.entity.purchase.PurchaseOrderInvoiceItem;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * <p>
 * 采购票据逐项明细请求与展示对象。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = PurchaseOrderInvoiceItem.class)
public class PurchaseOrderInvoiceItemVO extends PurchaseOrderInvoiceItem {

    @Serial
    private static final long serialVersionUID = 4412983746129384111L;

    private String productName;

    private String specification;

    private String unitName;

    private BigDecimal orderedQuantity;

    private BigDecimal orderedUnitPrice;

    private BigDecimal orderedLineAmount;
}
