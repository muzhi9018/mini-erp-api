package com.muzhi.minierp.service.sales;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.muzhi.minierp.entity.finance.SalesOrderPayment;
import com.muzhi.minierp.entity.finance.SalesOrderPaymentAttachment;
import com.muzhi.minierp.entity.sales.SalesOrderChange;
import com.muzhi.minierp.enums.DefaultRoleEnum;
import com.muzhi.minierp.enums.OrderEnum;
import com.muzhi.minierp.mapper.finance.SalesOrderPaymentAttachmentMapper;
import com.muzhi.minierp.mapper.sales.SalesOrderChangeMapper;
import com.muzhi.minierp.model.sales.SalesOrderChangeSnapshot;
import com.muzhi.minierp.security.SecurityUtils;
import com.muzhi.minierp.service.system.IAttachmentService;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.finance.SalesOrderPaymentVO;
import com.muzhi.minierp.vo.sales.SalesOrderChangeVO;
import com.muzhi.minierp.vo.system.AttachmentVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 在单据写事务内追加变更快照，不保存临时凭证地址。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Component
@RequiredArgsConstructor
public class SalesOrderChangeRecorder {

    private final SalesOrderChangeMapper changeMapper;

    private final IAttachmentService attachmentService;

    private final SalesOrderPaymentAttachmentMapper attachmentMapper;

    /**
     * 保留收款当时的账户明细和有序凭证标识。
     */
    public SalesOrderChangeSnapshot snapshot(SalesOrderPayment payment) {
        LambdaQueryWrapper<SalesOrderPaymentAttachment> query = Wrappers.lambdaQuery();
        query.eq(SalesOrderPaymentAttachment::getPaymentId, payment.getId());
        query.orderByAsc(SalesOrderPaymentAttachment::getSortOrder, SalesOrderPaymentAttachment::getId);
        List<SalesOrderPaymentAttachment> links = attachmentMapper.selectList(query);
        List<Long> ids = links.stream().map(SalesOrderPaymentAttachment::getAttachmentId).toList();
        SalesOrderChangeSnapshot data = BeanConvertUtils.convert(payment, SalesOrderChangeSnapshot.class);
        return data.asPayment(ids);
    }

    /**
     * 收款变更按收款自身版本记录。
     */
    public void payment(SalesOrderPayment payment, OrderEnum.ChangeAction action, SalesOrderChangeSnapshot before) {
        SalesOrderChangeSnapshot after = this.snapshot(payment);
        this.append(payment.getOrderId(), OrderEnum.ChangeTarget.PAYMENT, payment.getId(),
                payment.getVersion(), action, before, after);
    }

    /**
     * 订单及商品行共用订单版本，操作人由审计填充器写入。
     */
    public void append(Long orderId, OrderEnum.ChangeTarget target, Long targetId, Integer version,
            OrderEnum.ChangeAction action, SalesOrderChangeSnapshot before, SalesOrderChangeSnapshot after) {
        SalesOrderChange change = new SalesOrderChange();
        change.setOrderId(orderId);
        change.setTargetType(target.getCode());
        change.setTargetId(targetId);
        change.setTargetVersion(version);
        change.setAction(action.getCode());
        change.setOperatorRoleCode(SecurityUtils.getCurrentUser().getRoleCode());
        change.setBeforeData(before);
        change.setAfterData(after);
        changeMapper.insert(change);
    }

    /**
     * 调用方已校验订单范围，代理只读订单与商品行变更。
     */
    public IPage<SalesOrderChangeVO> history(Long orderId, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<SalesOrderChange> query = Wrappers.lambdaQuery();
        query.eq(SalesOrderChange::getOrderId, orderId);
        if (SecurityUtils.currentRole() == DefaultRoleEnum.AGENT) {
            query.ne(SalesOrderChange::getTargetType, OrderEnum.ChangeTarget.PAYMENT.getCode());
        }
        query.orderByDesc(SalesOrderChange::getGmtCreate, SalesOrderChange::getId);
        Page<SalesOrderChange> page = new Page<>(pageNum, pageSize);
        changeMapper.selectPage(page, query);
        List<Long> ids = new ArrayList<>();
        IPage<SalesOrderChangeVO> result = page.convert(change -> this.view(change, ids));
        if (!ids.isEmpty()) {
            List<Long> unique = ids.stream().distinct().toList();
            Map<Long, String> urls = attachmentService.getAuthorizedUrls(unique);
            for (SalesOrderChangeVO view : result.getRecords()) {
                this.attach(view.beforePayment(), urls);
                this.attach(view.afterPayment(), urls);
            }
        }
        return result;
    }

    private SalesOrderChangeVO view(SalesOrderChange change, List<Long> ids) {
        SalesOrderChangeSnapshot before = change.getBeforeData();
        SalesOrderChangeSnapshot after = change.getAfterData();
        boolean payment = OrderEnum.ChangeTarget.PAYMENT.getCode().equals(change.getTargetType());
        boolean cancel = OrderEnum.ChangeAction.CANCEL.getCode().equals(change.getAction());
        boolean remark = OrderEnum.ChangeAction.UPDATE_REMARK.getCode().equals(change.getAction());
        SalesOrderPaymentVO previous = payment && before != null
                ? BeanConvertUtils.convert(before, SalesOrderPaymentVO.class)
                : null;
        SalesOrderPaymentVO current = payment && after != null
                ? BeanConvertUtils.convert(after, SalesOrderPaymentVO.class)
                : null;
        if (previous != null && previous.getAttachmentIds() != null) {
            ids.addAll(previous.getAttachmentIds());
        }
        if (current != null && current.getAttachmentIds() != null) {
            ids.addAll(current.getAttachmentIds());
        }
        return new SalesOrderChangeVO(
                change.getId(), change.getOrderId(), change.getTargetType(), change.getTargetId(),
                change.getTargetVersion(), change.getAction(), change.getCreateUser(), null,
                change.getOperatorRoleCode(), change.getGmtCreate(),
                remark && before != null ? before.getRemark() : null,
                remark && after != null ? after.getRemark() : null,
                cancel && before != null ? before.getStatus() : null,
                cancel && after != null ? after.getCancelReason() : null,
                previous, current
        );
    }

    private void attach(SalesOrderPaymentVO payment, Map<Long, String> urls) {
        if (payment == null || payment.getAttachmentIds() == null) {
            return;
        }
        List<AttachmentVO> files = new ArrayList<>();
        for (Long id : payment.getAttachmentIds()) {
            AttachmentVO file = new AttachmentVO();
            file.setId(id);
            file.setPreviewUrl(urls.get(id));
            files.add(file);
        }
        payment.setAttachments(files);
    }
}
