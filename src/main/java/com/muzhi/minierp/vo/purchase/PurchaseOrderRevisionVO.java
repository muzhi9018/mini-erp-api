package com.muzhi.minierp.vo.purchase;

import com.muzhi.minierp.entity.purchase.PurchaseOrderRevision;
import com.muzhi.minierp.vo.system.AttachmentVO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.List;

/**
 * <p>
 * 采购审批版本展示对象，包含明细、垫付原件及直付拆分金额。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = PurchaseOrderRevision.class)
public class PurchaseOrderRevisionVO extends PurchaseOrderRevision {

    @Serial
    private static final long serialVersionUID = 5102938475610293841L;

    /**
     * 公司直付供应商金额（采购总额减员工实垫）。
     */
    private BigDecimal directAmount;

    /**
     * 订金加尾款模式下的尾款金额（直付额减订金），其他模式为空或零。
     */
    private BigDecimal balanceAmount;

    /**
     * 审批人显示名称。
     */
    private String reviewerName;

    /**
     * 采购明细行。
     */
    private List<PurchaseOrderItemVO> items;

    /**
     * 垫付原件附件 ID 列表。
     */
    private List<Long> advanceAttachmentIds;

    /**
     * 垫付原件附件视图（含授权临时地址）。
     */
    private List<AttachmentVO> advanceAttachments;
}
