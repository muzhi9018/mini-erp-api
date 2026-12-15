package com.muzhi.minierp.vo.sales;

import com.muzhi.minierp.entity.sales.SalesOrderItem;
import com.muzhi.minierp.vo.product.ProductSnapshotVO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 订单商品行及系统商品行的冻结展示资料。
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = SalesOrderItem.class, convertGenerate = false)
public class SalesOrderItemVO extends SalesOrderItem {

    @Serial
    private static final long serialVersionUID = -7241745238651861681L;

    /**
     * 新选系统商品行的 SKU ID，读取存量行时由快照来源回填
     */
    private Long skuId;

    /**
     * 新选商品确认的商品版本
     */
    private Integer productVersion;

    /**
     * 新选商品确认的 SKU 行版本
     */
    private Integer skuVersion;

    /**
     * 系统商品行的历史快照，手动录入行为空
     */
    private ProductSnapshotVO snapshot;
}
