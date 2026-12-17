package com.muzhi.minierp.vo.purchase;

import com.muzhi.minierp.entity.purchase.PurchaseOrderInvoice;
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
 * 采购票据登记、核对与展示对象。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = PurchaseOrderInvoice.class)
public class PurchaseOrderInvoiceVO extends PurchaseOrderInvoice {

    @Serial
    private static final long serialVersionUID = 6182937461829374611L;

    /**
     * 所属采购单 ID。
     */
    private Long purchaseOrderId;

    /**
     * 财务核票时确认抬头、日期、编号及凭证原件是否相符；为空默认相符，仍执行全部字段及明细比对。
     */
    private Boolean headerMatched;

    /**
     * 逐项票面数量、单价和小计。
     */
    private List<PurchaseOrderInvoiceItemVO> items;

    /**
     * 提交关联的票据附件 ID。
     */
    private List<Long> attachmentIds;

    /**
     * 票据附件列表。
     */
    private List<AttachmentVO> attachments;

    /**
     * 人工提交幂等键。
     */
    private UUID requestId;

    private String creatorName;

    private String checkerName;
}
