package com.muzhi.minierp.vo.purchase;

import com.muzhi.minierp.entity.purchase.PurchaseOrderReceipt;
import com.muzhi.minierp.vo.system.AttachmentVO;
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
 * 收货验收请求与展示对象。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = PurchaseOrderReceipt.class)
public class PurchaseOrderReceiptVO extends PurchaseOrderReceipt {

    @Serial
    private static final long serialVersionUID = 7291837461293847122L;

    /**
     * 所属采购单 ID。
     */
    private Long purchaseOrderId;

    /**
     * 逐项实收与质量结果。
     */
    private List<PurchaseOrderReceiptItemVO> items;

    /**
     * 提交关联的验收凭证附件 ID。
     */
    private List<Long> attachmentIds;

    /**
     * 验收凭证附件列表。
     */
    private List<AttachmentVO> attachments;

    /**
     * 人工提交幂等键。
     */
    private UUID requestId;

    /**
     * 登记人显示名称。
     */
    private String creatorName;
}
