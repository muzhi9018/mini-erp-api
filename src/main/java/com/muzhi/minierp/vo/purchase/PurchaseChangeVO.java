package com.muzhi.minierp.vo.purchase;

import com.muzhi.minierp.entity.purchase.PurchaseChange;
import com.muzhi.minierp.vo.system.AttachmentVO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * <p>
 * 供应商及采购操作历史展示对象，附带操作人名称与按权限授权的历史凭证视图。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = PurchaseChange.class)
public class PurchaseChangeVO extends PurchaseChange {

    @Serial
    private static final long serialVersionUID = 7823410982347109283L;

    private String operatorName;

    /**
     * 历史记录来源类型：PURCHASE=采购及付款历史，PAYROLL=工资发放历史，COMMISSION=代理佣金发放历史。
     */
    private String recordType;

    private List<AttachmentVO> beforeAttachments;

    private List<AttachmentVO> afterAttachments;
}
