package com.muzhi.minierp.service.finance.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.muzhi.minierp.entity.finance.OrderPayment;
import com.muzhi.minierp.entity.finance.OrderPaymentAttachment;
import com.muzhi.minierp.entity.finance.PaymentAccount;
import com.muzhi.minierp.entity.sales.SalesOrder;
import com.muzhi.minierp.entity.system.Attachment;
import com.muzhi.minierp.entity.system.SysUser;
import com.muzhi.minierp.enums.DefaultRoleEnum;
import com.muzhi.minierp.enums.OrderEnum;
import com.muzhi.minierp.enums.OssModelEnum;
import com.muzhi.minierp.exception.BusinessException;
import com.muzhi.minierp.mapper.finance.OrderPaymentAttachmentMapper;
import com.muzhi.minierp.mapper.finance.OrderPaymentMapper;
import com.muzhi.minierp.mapper.finance.PaymentAccountMapper;
import com.muzhi.minierp.mapper.sales.SalesOrderMapper;
import com.muzhi.minierp.mapper.system.SysUserMapper;
import com.muzhi.minierp.model.SalespersonIdentity;
import com.muzhi.minierp.model.UserPrincipal;
import com.muzhi.minierp.model.sales.SalesOrderChangeSnapshot;
import com.muzhi.minierp.security.SecurityUtils;
import com.muzhi.minierp.service.finance.IOrderPaymentService;
import com.muzhi.minierp.service.sales.ISalesOrderService;
import com.muzhi.minierp.service.sales.OrderChangeRecorder;
import com.muzhi.minierp.service.sales.SubmissionHash;
import com.muzhi.minierp.service.system.IAttachmentService;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.finance.OrderPaymentVO;
import com.muzhi.minierp.vo.system.AttachmentVO;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 收款录入、财务审核及订单收齐状态联动服务。
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
@Service
@RequiredArgsConstructor
public class OrderPaymentServiceImpl extends ServiceImpl<OrderPaymentMapper, OrderPayment> implements IOrderPaymentService {

    /**
     * 财务直接录入权限，命中时收款保存即生效。
     */
    private static final String FINANCE_CREATE_AUTHORITY = "finance-manager:order-payment:create";

    /**
     * 收款审核查询权限，审核人可直接读取单笔收款详情。
     */
    private static final String REVIEW_QUERY_AUTHORITY = "finance-manager:payment-review:query";

    private final OrderChangeRecorder changes;

    private final OrderPaymentAttachmentMapper orderPaymentAttachmentMapper;

    private final PaymentAccountMapper paymentAccountMapper;

    private final SysUserMapper sysUserMapper;

    private final IAttachmentService attachmentService;

    private final ISalesOrderService salesOrderService;

    private final SalesOrderMapper salesOrderMapper;

    @Override
    public IPage<OrderPaymentVO> findByOrder(Long orderId, Integer pageNum, Integer pageSize) {
        this.checkReceiptAccess();
        SalesOrder order = salesOrderService.requireReadable(orderId);
        LambdaQueryWrapper<OrderPayment> criteria = Wrappers.lambdaQuery();
        criteria.eq(OrderPayment::getOrderId, orderId);
        criteria.orderByDesc(OrderPayment::getGmtCreate, OrderPayment::getId);
        Page<OrderPayment> page = new Page<>(pageNum, pageSize);
        Page<OrderPayment> result = super.baseMapper.selectPage(page, criteria);
        List<OrderPaymentVO> views = new ArrayList<>();
        for (OrderPayment payment : result.getRecords()) {
            views.add(this.view(payment, order));
        }
        this.enrichAttachments(views);
        this.enrichUsers(views);
        Page<OrderPaymentVO> viewPage = new Page<>(pageNum, pageSize, result.getTotal());
        viewPage.setRecords(views);
        return viewPage;
    }

    @Override
    public IPage<OrderPaymentVO> reviewPage(OrderPaymentVO query, Integer pageNum, Integer pageSize) {
        SecurityUtils.requireFinanceRole();
        if (query == null) {
            query = new OrderPaymentVO();
        }
        query.setOrderNumber(StringUtils.trimToNull(query.getOrderNumber()));
        query.setCustomerName(StringUtils.trimToNull(query.getCustomerName()));
        query.setRecorderName(StringUtils.trimToNull(query.getRecorderName()));
        Page<OrderPaymentVO> page = new Page<>(pageNum, pageSize);
        IPage<OrderPaymentVO> result = super.baseMapper.selectReviewPage(page, query);
        this.enrichAttachments(result.getRecords());
        return result;
    }

    @Override
    public OrderPaymentVO detail(Long id) {
        this.checkReceiptAccess();
        OrderPayment payment = this.load(id);
        SalesOrder order;
        if (SecurityUtils.isFinanceRole() && this.hasAuthority(REVIEW_QUERY_AUTHORITY)) {
            order = salesOrderMapper.selectById(payment.getOrderId());
            Assert.isNull(order, "order.not-found", "订单不存在或已删除");
        } else {
            order = salesOrderService.requireReadable(payment.getOrderId());
        }
        return this.readView(id, order);
    }

    /**
     * 写事务内直接组装返回结果，不再按读取范围重复校验。
     */
    private OrderPaymentVO readView(Long id, SalesOrder order) {
        OrderPayment payment = this.load(id);
        OrderPaymentVO view = this.view(payment, order);
        List<OrderPaymentVO> views = List.of(view);
        this.enrichAttachments(views);
        this.enrichUsers(views);
        return view;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderPaymentVO create(OrderPaymentVO form) {
        boolean finance = SecurityUtils.isFinanceRole();
        Long userId = this.currentUserId();
        salesOrderMapper.lockRequest(userId, form.getRequestId());
        SalesOrder order = salesOrderService.lockOrder(form.getOrderId());
        this.checkWriter(order);
        String hash = SubmissionHash.digest(form);
        LambdaQueryWrapper<OrderPayment> retry = Wrappers.lambdaQuery();
        retry.eq(OrderPayment::getCreateUser, userId);
        retry.eq(OrderPayment::getRequestId, form.getRequestId());
        OrderPayment existing = super.baseMapper.selectOne(retry);
        if (existing != null) {
            boolean conflict = !order.getId().equals(existing.getOrderId()) || !hash.equals(existing.getRequestHash());
            Assert.isTrue(conflict, "order.request-conflict", "该提交标识已用于其他内容");
            return this.readView(existing.getId(), order);
        }
        this.checkOpen(order);
        PaymentAccount account = this.enabledAccount(form.getPaymentAccountId());
        OrderEnum.PaymentMethod method = OrderEnum.PaymentMethod.ofCode(order.getPaymentMethod());
        OrderEnum.PaymentCategory category = OrderEnum.PaymentCategory.ofCode(form.getCategory());
        Assert.isNull(method, "order.payment-method-invalid", "订单付款方式无效");
        Assert.isNull(category, "order.payment.category-invalid", "收款分类无效");
        boolean mismatch = !OrderEnum.PaymentCategory.allowed(method, category);
        Assert.isTrue(mismatch, "order.payment.category-invalid", "收款分类必须匹配订单付款方式");

        OrderPayment payment = new OrderPayment();
        payment.setId(IdWorker.getId());
        payment.setVersion(0);
        payment.setRequestId(form.getRequestId());
        payment.setRequestHash(hash);
        payment.setOrderId(order.getId());
        payment.setCategory(category.getCode());
        payment.setAmount(form.getAmount());
        payment.setPaidAt(form.getPaidAt() == null ? OffsetDateTime.now() : form.getPaidAt());
        this.applyAccount(payment, account);
        payment.setSource(finance
                ? OrderEnum.PaymentSource.FINANCE.getCode()
                : OrderEnum.PaymentSource.SALESPERSON.getCode());
        payment.setStatus(finance
                ? OrderEnum.PaymentStatus.EFFECTIVE.getCode()
                : OrderEnum.PaymentStatus.PENDING.getCode());
        payment.setRemark(form.getRemark());
        payment.setPreviousPaymentId(form.getPreviousPaymentId());
        payment.setIsDeleted(false);
        if (finance) {
            // 财务直接录入保存即生效，不伪造人工审核记录。
            payment.setReviewedAt(OffsetDateTime.now());
        }
        this.checkCorrection(payment, finance);

        List<Long> attachmentIds = form.getAttachmentIds().stream().distinct().toList();
        this.validateVoucherAttachments(attachmentIds);
        try {
            super.baseMapper.insert(payment);
        } catch (DuplicateKeyException e) {
            throw new BusinessException("order.payment.previous-corrected", "该驳回记录已补正，不能重复提交", e);
        }
        this.linkAttachments(payment.getId(), attachmentIds);
        changes.payment(payment, OrderEnum.ChangeAction.CREATE, null);
        if (finance) {
            salesOrderService.refreshPaymentStatus(order);
        }
        return this.readView(payment.getId(), order);
    }

    private void linkAttachments(Long paymentId, List<Long> attachmentIds) {
        int sortOrder = 0;
        for (Long attachmentId : attachmentIds) {
            OrderPaymentAttachment link = new OrderPaymentAttachment();
            link.setId(IdWorker.getId());
            link.setPaymentId(paymentId);
            link.setAttachmentId(attachmentId);
            link.setSortOrder(sortOrder);
            link.setIsDeleted(false);
            orderPaymentAttachmentMapper.insert(link);
            sortOrder++;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderPaymentVO approve(OrderPaymentVO reference) {
        SecurityUtils.requireFinanceRole();
        OrderPayment payment = this.reviewable(reference.getId());
        SalesOrder order = salesOrderService.lockOrder(payment.getOrderId());
        payment = super.baseMapper.selectForUpdate(payment.getId());
        Assert.isNull(payment, "order.payment.not-found", "收款记录不存在或已删除");
        this.checkPending(payment, order);
        this.checkVersion(payment, reference);
        SalesOrderChangeSnapshot before = changes.snapshot(payment);

        LambdaUpdateWrapper<OrderPayment> update = Wrappers.lambdaUpdate();
        update.eq(OrderPayment::getId, payment.getId());
        update.eq(OrderPayment::getStatus, OrderEnum.PaymentStatus.PENDING.getCode());
        update.set(OrderPayment::getStatus, OrderEnum.PaymentStatus.EFFECTIVE.getCode());
        update.set(OrderPayment::getReviewedBy, this.currentUserId());
        update.set(OrderPayment::getReviewedAt, OffsetDateTime.now());
        OrderPayment audit = new OrderPayment();
        audit.setVersion(reference.getVersion());
        int updated = super.baseMapper.update(audit, update);
        Assert.isTrue(updated != 1, "order.payment.version-conflict", "收款已更新，请重新核对后审核");
        salesOrderService.refreshPaymentStatus(order);
        OrderPayment saved = this.load(payment.getId());
        changes.payment(saved, OrderEnum.ChangeAction.APPROVE, before);
        return this.readView(payment.getId(), order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderPaymentVO reject(OrderPaymentVO reference) {
        SecurityUtils.requireFinanceRole();
        OrderPayment payment = this.reviewable(reference.getId());
        SalesOrder order = salesOrderService.lockOrder(payment.getOrderId());
        payment = super.baseMapper.selectForUpdate(payment.getId());
        Assert.isNull(payment, "order.payment.not-found", "收款记录不存在或已删除");
        this.checkPending(payment, order);
        this.checkVersion(payment, reference);
        SalesOrderChangeSnapshot before = changes.snapshot(payment);

        LambdaUpdateWrapper<OrderPayment> update = Wrappers.lambdaUpdate();
        update.eq(OrderPayment::getId, payment.getId());
        update.eq(OrderPayment::getStatus, OrderEnum.PaymentStatus.PENDING.getCode());
        update.set(OrderPayment::getStatus, OrderEnum.PaymentStatus.REJECTED.getCode());
        update.set(OrderPayment::getReviewedBy, this.currentUserId());
        update.set(OrderPayment::getReviewedAt, OffsetDateTime.now());
        update.set(OrderPayment::getRejectReason, reference.getRejectReason().strip());
        OrderPayment audit = new OrderPayment();
        audit.setVersion(reference.getVersion());
        int updated = super.baseMapper.update(audit, update);
        Assert.isTrue(updated != 1, "order.payment.version-conflict", "收款已更新，请重新核对后审核");
        OrderPayment saved = this.load(payment.getId());
        changes.payment(saved, OrderEnum.ChangeAction.REJECT, before);
        return this.readView(payment.getId(), order);
    }

    /**
     * 审核前读取记录并锁定订单，先锁订单再锁收款，避免与完结事务逆序加锁。
     */
    private OrderPayment reviewable(Long id) {
        OrderPayment payment = this.load(id);
        boolean pending = OrderEnum.PaymentStatus.PENDING.getCode().equals(payment.getStatus());
        Assert.isTrue(!pending, "order.payment.not-pending", "该收款已处理，请刷新后确认");
        return payment;
    }

    private void checkPending(OrderPayment payment, SalesOrder order) {
        this.checkOpen(order);
        boolean pending = OrderEnum.PaymentStatus.PENDING.getCode().equals(payment.getStatus());
        Assert.isTrue(!pending, "order.payment.not-pending", "该收款已处理，请刷新后确认");
    }

    /**
     * 补正只允许原销售录入路径提交，被驳回记录只能补正一次且同属一张订单。
     */
    private void checkCorrection(OrderPayment payment, boolean finance) {
        Long previousId = payment.getPreviousPaymentId();
        if (previousId == null) {
            return;
        }
        Assert.isTrue(finance, "order.payment.previous-invalid", "补正必须由原录入销售员提交");
        OrderPayment previous = super.baseMapper.selectById(previousId);
        Assert.isNull(previous, "order.payment.previous-invalid", "被补正的收款记录不存在");
        boolean invalid = !this.currentUserId().equals(previous.getCreateUser())
                || !previous.getOrderId().equals(payment.getOrderId())
                || !OrderEnum.PaymentStatus.REJECTED.getCode().equals(previous.getStatus())
                || !OrderEnum.PaymentSource.SALESPERSON.getCode().equals(previous.getSource());
        Assert.isTrue(invalid, "order.payment.previous-invalid", "只能补正本人被驳回的收款记录");
        LambdaQueryWrapper<OrderPayment> query = Wrappers.lambdaQuery();
        query.eq(OrderPayment::getPreviousPaymentId, previousId);
        boolean corrected = super.baseMapper.exists(query);
        Assert.isTrue(corrected, "order.payment.previous-corrected", "该驳回记录已补正，不能重复提交");
    }

    /**
     * 新收款只关联当前账号上传的凭证，禁止凭附件 ID 获取他人的私有文件。
     */
    private void validateVoucherAttachments(List<Long> attachmentIds) {
        List<Attachment> attachments = attachmentService.listByIds(attachmentIds);
        Assert.isTrue(attachments.size() != attachmentIds.size(), "system.attachment.not-found", "附件不存在或已删除");
        Long userId = this.currentUserId();
        String prefix = OssModelEnum.ORDER_PAYMENT_VOUCHER.getPrefix() + "/";
        for (Attachment attachment : attachments) {
            boolean incomplete = attachment.getObjectKey() == null || !attachment.getObjectKey().startsWith(prefix)
                    || attachment.getFileSize() == null
                    || attachment.getFileSize() <= 0;
            Assert.isTrue(incomplete, "order.payment.attachments-required", "每笔收款至少上传一份凭证");
            boolean denied = userId == null || !userId.equals(attachment.getCreateUser());
            Assert.isTrue(denied, "order.payment.attachment-denied", "只能关联当前账号上传的收款凭证");
        }
    }

    private void applyAccount(OrderPayment payment, PaymentAccount account) {
        payment.setPaymentAccountId(account.getId());
        payment.setAccountTitle(account.getTitle());
        payment.setAccountNo(account.getAccountNo());
        payment.setAccountName(account.getAccountName());
        payment.setBankCode(account.getBankCode());
        payment.setBankName(account.getBankName());
        payment.setBranchName(account.getBranchName());
    }

    private OrderPayment load(Long id) {
        OrderPayment payment = super.baseMapper.selectById(id);
        Assert.isNull(payment, "order.payment.not-found", "收款记录不存在或已删除");
        return payment;
    }

    private OrderPaymentVO view(OrderPayment payment, SalesOrder order) {
        OrderPaymentVO view = BeanConvertUtils.convert(payment, OrderPaymentVO.class);
        view.setOrderNumber(order.getOrderNumber());
        view.setCustomerName(order.getCustomerName());
        view.setOrderStatus(order.getStatus());
        view.setOrderCurrency(order.getCurrency());
        return view;
    }

    /**
     * 一次读取整页收款的凭证关联、附件名称和授权地址。
     */
    private void enrichAttachments(List<OrderPaymentVO> views) {
        if (views.isEmpty()) {
            return;
        }
        List<Long> paymentIds = views.stream().map(OrderPaymentVO::getId).toList();
        LambdaQueryWrapper<OrderPaymentAttachment> query = Wrappers.lambdaQuery();
        query.in(OrderPaymentAttachment::getPaymentId, paymentIds);
        query.orderByAsc(OrderPaymentAttachment::getSortOrder, OrderPaymentAttachment::getId);
        List<OrderPaymentAttachment> links = orderPaymentAttachmentMapper.selectList(query);
        List<Long> attachmentIds = links.stream().map(OrderPaymentAttachment::getAttachmentId).distinct().toList();
        Map<Long, Attachment> attachments = new HashMap<>();
        if (!attachmentIds.isEmpty()) {
            for (Attachment attachment : attachmentService.listByIds(attachmentIds)) {
                attachments.put(attachment.getId(), attachment);
            }
        }
        Map<Long, String> urls = attachmentService.getAuthorizedUrls(attachmentIds);
        Map<Long, List<AttachmentVO>> grouped = new HashMap<>();
        for (OrderPaymentAttachment link : links) {
            Attachment attachment = attachments.get(link.getAttachmentId());
            if (attachment == null) {
                continue;
            }
            AttachmentVO view = BeanConvertUtils.convert(attachment, AttachmentVO.class);
            view.setPreviewUrl(urls.get(attachment.getId()));
            grouped.computeIfAbsent(link.getPaymentId(), key -> new ArrayList<>()).add(view);
        }
        for (OrderPaymentVO view : views) {
            view.setAttachments(grouped.getOrDefault(view.getId(), List.of()));
        }
    }

    /**
     * 批量补入录人与审核人显示名称，避免逐笔查询。
     */
    private void enrichUsers(List<OrderPaymentVO> views) {
        List<Long> userIds = new ArrayList<>();
        for (OrderPaymentVO view : views) {
            if (view.getCreateUser() != null) {
                userIds.add(view.getCreateUser());
            }
            if (view.getReviewedBy() != null) {
                userIds.add(view.getReviewedBy());
            }
        }
        if (userIds.isEmpty()) {
            return;
        }
        Map<Long, String> names = new HashMap<>();
        for (SysUser user : sysUserMapper.selectByIds(userIds.stream().distinct().toList())) {
            String name = StringUtils.isNotBlank(user.getRealName()) ? user.getRealName() : user.getUsername();
            names.put(user.getId(), name);
        }
        for (OrderPaymentVO view : views) {
            view.setRecorderName(names.get(view.getCreateUser()));
            view.setReviewerName(names.get(view.getReviewedBy()));
        }
    }

    private Long currentUserId() {
        UserPrincipal user = SecurityUtils.getCurrentUser();
        return user == null ? null : user.getId();
    }

    private boolean hasAuthority(String authority) {
        UserPrincipal user = SecurityUtils.getCurrentUser();
        return user != null && user.getAuthorities().stream()
                .anyMatch(item -> authority.equals(item.getAuthority()));
    }

    private void checkWriter(SalesOrder order) {
        if (SecurityUtils.isFinanceRole()) {
            Assert.isTrue(!this.hasAuthority(FINANCE_CREATE_AUTHORITY), "order.payment.denied", "无权录入收款");
            return;
        }
        SalespersonIdentity identity = SecurityUtils.getCurrentSalesperson();
        boolean denied = !identity.getId().equals(order.getSalespersonId())
                || !this.hasAuthority("sales-manager:order:payment-create");
        Assert.isTrue(denied, "order.payment.denied", "只能为本人所属的订单录入收款");
    }

    private void checkOpen(SalesOrder order) {
        boolean closed = OrderEnum.Status.COMPLETED.getCode().equals(order.getStatus())
                || OrderEnum.Status.CANCELLED.getCode().equals(order.getStatus());
        Assert.isTrue(closed, "order.closed", "订单已取消或完结，不能执行此操作");
    }

    private void checkVersion(OrderPayment payment, OrderPaymentVO form) {
        boolean stale = !Objects.equals(payment.getVersion(), form.getVersion());
        Assert.isTrue(stale, "order.payment.version-conflict", "收款已更新，请重新核对后审核");
    }

    private PaymentAccount enabledAccount(Long id) {
        LambdaQueryWrapper<PaymentAccount> query = Wrappers.lambdaQuery();
        query.eq(PaymentAccount::getId, id);
        query.last("FOR SHARE");
        PaymentAccount account = paymentAccountMapper.selectOne(query);
        Assert.isNull(account, "order.payment.account-required", "请选择收款账户");
        boolean disabled = !OrderEnum.ConfigStatus.ENABLED.getCode().equals(account.getStatus());
        Assert.isTrue(disabled, "order.payment.account-unavailable", "收款账户已停用，请选择其他账户");
        return account;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderPaymentVO updatePending(OrderPaymentVO form) {
        SalesOrder order = salesOrderService.lockOrder(form.getOrderId());
        this.checkWriter(order);
        OrderPayment payment = super.baseMapper.selectForUpdate(form.getId());
        boolean invalid = payment == null || !order.getId().equals(payment.getOrderId());
        Assert.isTrue(invalid, "order.payment.not-found", "收款记录不存在或已删除");
        this.checkPending(payment, order);
        this.checkVersion(payment, form);
        boolean changedCategory = !payment.getCategory().equals(form.getCategory());
        Assert.isTrue(changedCategory, "order.payment.category-invalid", "收款分类不可更改");
        SalesOrderChangeSnapshot before = changes.snapshot(payment);

        List<Long> ids = form.getAttachmentIds();
        List<Long> retained = before.getAttachmentIds() == null ? List.of() : before.getAttachmentIds();
        List<Long> added = ids.stream().filter(id -> !retained.contains(id)).toList();
        if (!added.isEmpty()) {
            this.validateVoucherAttachments(added);
        }
        OrderPayment patch = new OrderPayment();
        patch.setVersion(payment.getVersion());
        patch.setAmount(form.getAmount());
        patch.setPaidAt(form.getPaidAt());
        LambdaUpdateWrapper<OrderPayment> update = Wrappers.lambdaUpdate();
        if (!payment.getPaymentAccountId().equals(form.getPaymentAccountId())) {
            PaymentAccount account = this.enabledAccount(form.getPaymentAccountId());
            this.applyAccount(patch, account);
            if (account.getBankCode() == null) {
                update.set(OrderPayment::getBankCode, null);
            }
            if (account.getBranchName() == null) {
                update.set(OrderPayment::getBranchName, null);
            }
        }
        update.eq(OrderPayment::getId, payment.getId());
        update.eq(OrderPayment::getStatus, OrderEnum.PaymentStatus.PENDING.getCode());
        update.set(OrderPayment::getRemark, form.getRemark());
        int updated = super.baseMapper.update(patch, update);
        Assert.isTrue(updated != 1, "order.payment.version-conflict", "收款已更新，请重新核对后审核");

        if (!ids.equals(retained)) {
            LambdaQueryWrapper<OrderPaymentAttachment> links = Wrappers.lambdaQuery();
            links.eq(OrderPaymentAttachment::getPaymentId, payment.getId());
            orderPaymentAttachmentMapper.delete(links);
            this.linkAttachments(payment.getId(), ids);
        }
        OrderPayment saved = this.load(payment.getId());
        changes.payment(saved, OrderEnum.ChangeAction.UPDATE, before);
        return this.readView(payment.getId(), order);
    }

    private void checkReceiptAccess() {
        if (SecurityUtils.currentRole() == DefaultRoleEnum.AGENT) {
            throw new AccessDeniedException("order.payment.denied");
        }
    }
}
