package com.muzhi.minierp.service.finance.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.muzhi.minierp.entity.finance.SalesOrderPayment;
import com.muzhi.minierp.entity.finance.SalesOrderPaymentAttachment;
import com.muzhi.minierp.entity.finance.SalesOrderPaymentRefund;
import com.muzhi.minierp.entity.finance.SalesOrderPaymentRefundAttachment;
import com.muzhi.minierp.entity.finance.PaymentAccount;
import com.muzhi.minierp.entity.sales.SalesOrder;
import com.muzhi.minierp.entity.system.Attachment;
import com.muzhi.minierp.entity.system.SysUser;
import com.muzhi.minierp.enums.CurrencyEnum;
import com.muzhi.minierp.enums.DefaultRoleEnum;
import com.muzhi.minierp.enums.OrderEnum;
import com.muzhi.minierp.enums.OssModelEnum;
import com.muzhi.minierp.exception.BusinessException;
import com.muzhi.minierp.mapper.finance.SalesOrderPaymentAttachmentMapper;
import com.muzhi.minierp.mapper.finance.SalesOrderPaymentMapper;
import com.muzhi.minierp.mapper.finance.SalesOrderPaymentRefundAttachmentMapper;
import com.muzhi.minierp.mapper.finance.SalesOrderPaymentRefundMapper;
import com.muzhi.minierp.mapper.finance.PaymentAccountMapper;
import com.muzhi.minierp.mapper.sales.SalesOrderMapper;
import com.muzhi.minierp.mapper.system.SysUserMapper;
import com.muzhi.minierp.model.SalespersonIdentity;
import com.muzhi.minierp.model.UserPrincipal;
import com.muzhi.minierp.model.sales.SalesOrderChangeSnapshot;
import com.muzhi.minierp.security.SecurityUtils;
import com.muzhi.minierp.service.finance.ISalesOrderPaymentService;
import com.muzhi.minierp.service.purchase.PurchaseSubmissionHash;
import com.muzhi.minierp.service.sales.ISalesOrderService;
import com.muzhi.minierp.service.sales.SalesOrderChangeRecorder;
import com.muzhi.minierp.service.sales.SubmissionHash;
import com.muzhi.minierp.service.system.IAttachmentService;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.finance.SalesOrderPaymentRefundVO;
import com.muzhi.minierp.vo.finance.SalesOrderPaymentVO;
import com.muzhi.minierp.vo.system.AttachmentVO;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Arrays;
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
public class SalesOrderPaymentServiceImpl extends ServiceImpl<SalesOrderPaymentMapper, SalesOrderPayment> implements ISalesOrderPaymentService {

    /**
     * 财务直接录入权限，命中时收款保存即生效。
     */
    private static final String FINANCE_CREATE_AUTHORITY = "finance-manager:sales-order-payment:create";

    /**
     * 收款审核查询权限，审核人可直接读取单笔收款详情。
     */
    private static final String REVIEW_QUERY_AUTHORITY = "finance-manager:sales-order-payment:query";

    private final SalesOrderChangeRecorder changes;

    private final SalesOrderPaymentAttachmentMapper salesOrderPaymentAttachmentMapper;

    private final SalesOrderPaymentRefundMapper salesOrderPaymentRefundMapper;

    private final SalesOrderPaymentRefundAttachmentMapper salesOrderPaymentRefundAttachmentMapper;

    private final PaymentAccountMapper paymentAccountMapper;

    private final SysUserMapper sysUserMapper;

    private final IAttachmentService attachmentService;

    private final ISalesOrderService salesOrderService;

    private final SalesOrderMapper salesOrderMapper;

    @Override
    public IPage<SalesOrderPaymentVO> findByOrder(Long orderId, Integer pageNum, Integer pageSize) {
        this.checkReceiptAccess();
        SalesOrder order = salesOrderService.requireReadable(orderId);
        LambdaQueryWrapper<SalesOrderPayment> criteria = Wrappers.lambdaQuery();
        criteria.eq(SalesOrderPayment::getOrderId, orderId);
        criteria.orderByDesc(SalesOrderPayment::getGmtCreate, SalesOrderPayment::getId);
        Page<SalesOrderPayment> page = new Page<>(pageNum, pageSize);
        Page<SalesOrderPayment> result = super.baseMapper.selectPage(page, criteria);
        List<SalesOrderPaymentVO> views = new ArrayList<>();
        for (SalesOrderPayment payment : result.getRecords()) {
            views.add(this.view(payment, order));
        }
        this.enrichAttachments(views);
        this.enrichUsers(views);
        this.enrichProviderRefundSummary(views, false);
        Page<SalesOrderPaymentVO> viewPage = new Page<>(pageNum, pageSize, result.getTotal());
        viewPage.setRecords(views);
        return viewPage;
    }

    @Override
    public IPage<SalesOrderPaymentVO> reviewPage(SalesOrderPaymentVO query, Integer pageNum, Integer pageSize) {
        SecurityUtils.requireFinanceRole();
        if (query == null) {
            query = new SalesOrderPaymentVO();
        }
        query.setOrderNumber(StringUtils.trimToNull(query.getOrderNumber()));
        query.setCustomerName(StringUtils.trimToNull(query.getCustomerName()));
        query.setRecorderName(StringUtils.trimToNull(query.getRecorderName()));
        Page<SalesOrderPaymentVO> page = new Page<>(pageNum, pageSize);
        IPage<SalesOrderPaymentVO> result = super.baseMapper.selectReviewPage(page, query);
        this.enrichAttachments(result.getRecords());
        this.enrichProviderRefundSummary(result.getRecords(), false);
        return result;
    }

    @Override
    public SalesOrderPaymentVO detail(Long id) {
        this.checkReceiptAccess();
        SalesOrderPayment payment = this.load(id);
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
    private SalesOrderPaymentVO readView(Long id, SalesOrder order) {
        SalesOrderPayment payment = this.load(id);
        SalesOrderPaymentVO view = this.view(payment, order);
        List<SalesOrderPaymentVO> views = List.of(view);
        this.enrichAttachments(views);
        this.enrichUsers(views);
        this.enrichProviderRefundSummary(views, true);
        return view;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalesOrderPaymentVO create(SalesOrderPaymentVO form) {
        boolean finance = SecurityUtils.isFinanceRole();
        Long userId = this.currentUserId();
        salesOrderMapper.lockRequest(userId, form.getRequestId());
        SalesOrder order = salesOrderService.lockOrder(form.getOrderId());
        this.checkWriter(order);
        String hash = SubmissionHash.digest(form);
        LambdaQueryWrapper<SalesOrderPayment> retry = Wrappers.lambdaQuery();
        retry.eq(SalesOrderPayment::getCreateUser, userId);
        retry.eq(SalesOrderPayment::getRequestId, form.getRequestId());
        SalesOrderPayment existing = super.baseMapper.selectOne(retry);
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
        this.validatePaymentAmount(form.getAmount());
        this.checkReceivableLimit(order, form.getAmount(), BigDecimal.ZERO);

        SalesOrderPayment payment = new SalesOrderPayment();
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
            SalesOrderPaymentAttachment link = new SalesOrderPaymentAttachment();
            link.setId(IdWorker.getId());
            link.setPaymentId(paymentId);
            link.setAttachmentId(attachmentId);
            link.setSortOrder(sortOrder);
            link.setIsDeleted(false);
            salesOrderPaymentAttachmentMapper.insert(link);
            sortOrder++;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalesOrderPaymentVO approve(SalesOrderPaymentVO reference) {
        SecurityUtils.requireFinanceRole();
        SalesOrderPayment payment = this.reviewable(reference.getId());
        SalesOrder order = salesOrderService.lockOrder(payment.getOrderId());
        payment = super.baseMapper.selectForUpdate(payment.getId());
        Assert.isNull(payment, "order.payment.not-found", "收款记录不存在或已删除");
        this.checkPending(payment, order);
        this.checkVersion(payment, reference);
        this.checkApprovalReceivableLimit(order, payment.getAmount());
        SalesOrderChangeSnapshot before = changes.snapshot(payment);

        LambdaUpdateWrapper<SalesOrderPayment> update = Wrappers.lambdaUpdate();
        update.eq(SalesOrderPayment::getId, payment.getId());
        update.eq(SalesOrderPayment::getStatus, OrderEnum.PaymentStatus.PENDING.getCode());
        update.set(SalesOrderPayment::getStatus, OrderEnum.PaymentStatus.EFFECTIVE.getCode());
        update.set(SalesOrderPayment::getReviewedBy, this.currentUserId());
        update.set(SalesOrderPayment::getReviewedAt, OffsetDateTime.now());
        SalesOrderPayment audit = new SalesOrderPayment();
        audit.setVersion(reference.getVersion());
        int updated = super.baseMapper.update(audit, update);
        Assert.isTrue(updated != 1, "order.payment.version-conflict", "收款已更新，请重新核对后审核");
        salesOrderService.refreshPaymentStatus(order);
        SalesOrderPayment saved = this.load(payment.getId());
        changes.payment(saved, OrderEnum.ChangeAction.APPROVE, before);
        return this.readView(payment.getId(), order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalesOrderPaymentVO reject(SalesOrderPaymentVO reference) {
        SecurityUtils.requireFinanceRole();
        SalesOrderPayment payment = this.reviewable(reference.getId());
        SalesOrder order = salesOrderService.lockOrder(payment.getOrderId());
        payment = super.baseMapper.selectForUpdate(payment.getId());
        Assert.isNull(payment, "order.payment.not-found", "收款记录不存在或已删除");
        this.checkPending(payment, order);
        this.checkVersion(payment, reference);
        SalesOrderChangeSnapshot before = changes.snapshot(payment);

        LambdaUpdateWrapper<SalesOrderPayment> update = Wrappers.lambdaUpdate();
        update.eq(SalesOrderPayment::getId, payment.getId());
        update.eq(SalesOrderPayment::getStatus, OrderEnum.PaymentStatus.PENDING.getCode());
        update.set(SalesOrderPayment::getStatus, OrderEnum.PaymentStatus.REJECTED.getCode());
        update.set(SalesOrderPayment::getReviewedBy, this.currentUserId());
        update.set(SalesOrderPayment::getReviewedAt, OffsetDateTime.now());
        update.set(SalesOrderPayment::getRejectReason, reference.getRejectReason().strip());
        SalesOrderPayment audit = new SalesOrderPayment();
        audit.setVersion(reference.getVersion());
        int updated = super.baseMapper.update(audit, update);
        Assert.isTrue(updated != 1, "order.payment.version-conflict", "收款已更新，请重新核对后审核");
        SalesOrderPayment saved = this.load(payment.getId());
        changes.payment(saved, OrderEnum.ChangeAction.REJECT, before);
        return this.readView(payment.getId(), order);
    }

    /**
     * 审核前读取记录并锁定订单，先锁订单再锁收款，避免与完结事务逆序加锁。
     */
    private SalesOrderPayment reviewable(Long id) {
        SalesOrderPayment payment = this.load(id);
        boolean pending = OrderEnum.PaymentStatus.PENDING.getCode().equals(payment.getStatus());
        Assert.isTrue(!pending, "order.payment.not-pending", "该收款已处理，请刷新后确认");
        return payment;
    }

    private void checkPending(SalesOrderPayment payment, SalesOrder order) {
        this.checkOpen(order);
        boolean pending = OrderEnum.PaymentStatus.PENDING.getCode().equals(payment.getStatus());
        Assert.isTrue(!pending, "order.payment.not-pending", "该收款已处理，请刷新后确认");
    }

    /**
     * 补正只允许原销售录入路径提交，被驳回记录只能补正一次且同属一张订单。
     */
    private void checkCorrection(SalesOrderPayment payment, boolean finance) {
        Long previousId = payment.getPreviousPaymentId();
        if (previousId == null) {
            return;
        }
        Assert.isTrue(finance, "order.payment.previous-invalid", "补正必须由原录入销售员提交");
        SalesOrderPayment previous = super.baseMapper.selectById(previousId);
        Assert.isNull(previous, "order.payment.previous-invalid", "被补正的收款记录不存在");
        boolean invalid = !this.currentUserId().equals(previous.getCreateUser())
                || !previous.getOrderId().equals(payment.getOrderId())
                || !OrderEnum.PaymentStatus.REJECTED.getCode().equals(previous.getStatus())
                || !OrderEnum.PaymentSource.SALESPERSON.getCode().equals(previous.getSource());
        Assert.isTrue(invalid, "order.payment.previous-invalid", "只能补正本人被驳回的收款记录");
        LambdaQueryWrapper<SalesOrderPayment> query = Wrappers.lambdaQuery();
        query.eq(SalesOrderPayment::getPreviousPaymentId, previousId);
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

    private void applyAccount(SalesOrderPayment payment, PaymentAccount account) {
        payment.setPaymentAccountId(account.getId());
        payment.setAccountTitle(account.getTitle());
        payment.setAccountNo(account.getAccountNo());
        payment.setAccountName(account.getAccountName());
        payment.setBankCode(account.getBankCode());
        payment.setBankName(account.getBankName());
        payment.setBranchName(account.getBranchName());
    }

    private SalesOrderPayment load(Long id) {
        SalesOrderPayment payment = super.baseMapper.selectById(id);
        Assert.isNull(payment, "order.payment.not-found", "收款记录不存在或已删除");
        return payment;
    }

    private SalesOrderPaymentVO view(SalesOrderPayment payment, SalesOrder order) {
        SalesOrderPaymentVO view = BeanConvertUtils.convert(payment, SalesOrderPaymentVO.class);
        view.setOrderNumber(order.getOrderNumber());
        view.setCustomerName(order.getCustomerName());
        view.setOrderStatus(order.getStatus());
        view.setOrderCurrency(order.getCurrency());
        return view;
    }

    /**
     * 一次读取整页收款的凭证关联、附件名称和授权地址。
     */
    private void enrichAttachments(List<SalesOrderPaymentVO> views) {
        if (views.isEmpty()) {
            return;
        }
        List<Long> paymentIds = views.stream().map(SalesOrderPaymentVO::getId).toList();
        LambdaQueryWrapper<SalesOrderPaymentAttachment> query = Wrappers.lambdaQuery();
        query.in(SalesOrderPaymentAttachment::getPaymentId, paymentIds);
        query.orderByAsc(SalesOrderPaymentAttachment::getSortOrder, SalesOrderPaymentAttachment::getId);
        List<SalesOrderPaymentAttachment> links = salesOrderPaymentAttachmentMapper.selectList(query);
        List<Long> attachmentIds = links.stream().map(SalesOrderPaymentAttachment::getAttachmentId).distinct().toList();
        Map<Long, Attachment> attachments = new HashMap<>();
        if (!attachmentIds.isEmpty()) {
            for (Attachment attachment : attachmentService.listByIds(attachmentIds)) {
                attachments.put(attachment.getId(), attachment);
            }
        }
        Map<Long, String> urls = attachmentService.getAuthorizedUrls(attachmentIds);
        Map<Long, List<AttachmentVO>> grouped = new HashMap<>();
        for (SalesOrderPaymentAttachment link : links) {
            Attachment attachment = attachments.get(link.getAttachmentId());
            if (attachment == null) {
                continue;
            }
            AttachmentVO view = BeanConvertUtils.convert(attachment, AttachmentVO.class);
            view.setPreviewUrl(urls.get(attachment.getId()));
            grouped.computeIfAbsent(link.getPaymentId(), key -> new ArrayList<>()).add(view);
        }
        for (SalesOrderPaymentVO view : views) {
            view.setAttachments(grouped.getOrDefault(view.getId(), List.of()));
        }
    }

    /**
     * 批量补入录人与审核人显示名称，避免逐笔查询。
     */
    private void enrichUsers(List<SalesOrderPaymentVO> views) {
        List<Long> userIds = new ArrayList<>();
        for (SalesOrderPaymentVO view : views) {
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
        for (SalesOrderPaymentVO view : views) {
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
                || !this.hasAuthority("sales-manager:sales-order:payment-create");
        Assert.isTrue(denied, "order.payment.denied", "只能为本人所属的订单录入收款");
    }

    private void checkOpen(SalesOrder order) {
        boolean closed = OrderEnum.Status.COMPLETED.getCode().equals(order.getStatus())
                || OrderEnum.Status.CANCELLED.getCode().equals(order.getStatus());
        Assert.isTrue(closed, "order.closed", "订单已取消或完结，不能执行此操作");
    }

    /**
     * 订单币种应收为上限，已生效与其他待审核收款均占用额度，修改待审时排除自身旧金额。
     * 提交、直录及修改均在订单行锁内调用，保证并发提交按顺序复核。
     */
    private void checkReceivableLimit(SalesOrder order, BigDecimal amount, BigDecimal selfPendingAmount) {
        BigDecimal receivable = order.getTotalAmount().add(order.getTaxAmount());
        BigDecimal effectiveTotal = super.baseMapper.selectAmountTotal(order.getId(),
                OrderEnum.PaymentStatus.EFFECTIVE.getCode());
        BigDecimal pendingTotal = super.baseMapper.selectAmountTotal(order.getId(),
                OrderEnum.PaymentStatus.PENDING.getCode());
        BigDecimal effective = effectiveTotal == null ? BigDecimal.ZERO : effectiveTotal;
        BigDecimal pending = pendingTotal == null ? BigDecimal.ZERO : pendingTotal;
        pending = pending.subtract(selfPendingAmount);
        BigDecimal remaining = receivable.subtract(effective).subtract(pending);
        this.assertReceivableLimit(amount, remaining);
    }

    /**
     * 审核通过时只按已生效金额复核，其他待审不因本次通过而生效，但后续每次通过仍重新校验。
     */
    private void checkApprovalReceivableLimit(SalesOrder order, BigDecimal amount) {
        BigDecimal receivable = order.getTotalAmount().add(order.getTaxAmount());
        BigDecimal effectiveTotal = super.baseMapper.selectAmountTotal(order.getId(),
                OrderEnum.PaymentStatus.EFFECTIVE.getCode());
        BigDecimal effective = effectiveTotal == null ? BigDecimal.ZERO : effectiveTotal;
        BigDecimal remaining = receivable.subtract(effective);
        this.assertReceivableLimit(amount, remaining);
    }

    private void assertReceivableLimit(BigDecimal amount, BigDecimal remaining) {
        boolean exceeds = amount.compareTo(remaining) > 0;
        String remainingText = remaining.max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP).toPlainString();
        Assert.isTrue(exceeds, "order.payment.amount-exceeds-receivable",
                "本次收款金额超过订单剩余可收金额 {0}",
                remainingText);
    }

    private void validatePaymentAmount(BigDecimal amount) {
        boolean invalid = amount == null || amount.signum() <= 0
                || amount.compareTo(CurrencyEnum.AMOUNT_UPPER_EXCLUSIVE) >= 0
                || amount.stripTrailingZeros().scale() > 2;
        Assert.isTrue(invalid, "order.payment.amount-invalid", "收款金额必须大于 0，最多两位小数");
    }

    private void checkVersion(SalesOrderPayment payment, SalesOrderPaymentVO form) {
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
    public SalesOrderPaymentVO updatePending(SalesOrderPaymentVO form) {
        SalesOrder order = salesOrderService.lockOrder(form.getOrderId());
        this.checkWriter(order);
        SalesOrderPayment payment = super.baseMapper.selectForUpdate(form.getId());
        boolean invalid = payment == null || !order.getId().equals(payment.getOrderId());
        Assert.isTrue(invalid, "order.payment.not-found", "收款记录不存在或已删除");
        this.checkPending(payment, order);
        this.checkVersion(payment, form);
        boolean changedCategory = !payment.getCategory().equals(form.getCategory());
        Assert.isTrue(changedCategory, "order.payment.category-invalid", "收款分类不可更改");
        this.validatePaymentAmount(form.getAmount());
        this.checkReceivableLimit(order, form.getAmount(), payment.getAmount());
        SalesOrderChangeSnapshot before = changes.snapshot(payment);

        List<Long> ids = form.getAttachmentIds();
        List<Long> retained = before.getAttachmentIds() == null ? List.of() : before.getAttachmentIds();
        List<Long> added = ids.stream().filter(id -> !retained.contains(id)).toList();
        if (!added.isEmpty()) {
            this.validateVoucherAttachments(added);
        }
        SalesOrderPayment patch = new SalesOrderPayment();
        patch.setVersion(payment.getVersion());
        patch.setAmount(form.getAmount());
        patch.setPaidAt(form.getPaidAt());
        LambdaUpdateWrapper<SalesOrderPayment> update = Wrappers.lambdaUpdate();
        if (!payment.getPaymentAccountId().equals(form.getPaymentAccountId())) {
            PaymentAccount account = this.enabledAccount(form.getPaymentAccountId());
            this.applyAccount(patch, account);
            if (account.getBankCode() == null) {
                update.set(SalesOrderPayment::getBankCode, null);
            }
            if (account.getBranchName() == null) {
                update.set(SalesOrderPayment::getBranchName, null);
            }
        }
        update.eq(SalesOrderPayment::getId, payment.getId());
        update.eq(SalesOrderPayment::getStatus, OrderEnum.PaymentStatus.PENDING.getCode());
        update.set(SalesOrderPayment::getRemark, form.getRemark());
        int updated = super.baseMapper.update(patch, update);
        Assert.isTrue(updated != 1, "order.payment.version-conflict", "收款已更新，请重新核对后审核");

        if (!ids.equals(retained)) {
            LambdaQueryWrapper<SalesOrderPaymentAttachment> links = Wrappers.lambdaQuery();
            links.eq(SalesOrderPaymentAttachment::getPaymentId, payment.getId());
            salesOrderPaymentAttachmentMapper.delete(links);
            this.linkAttachments(payment.getId(), ids);
        }
        SalesOrderPayment saved = this.load(payment.getId());
        changes.payment(saved, OrderEnum.ChangeAction.UPDATE, before);
        return this.readView(payment.getId(), order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalesOrderPaymentRefundVO recordProviderRefund(SalesOrderPaymentRefundVO form) {
        SecurityUtils.requireFinanceRole();
        UserPrincipal actor = SecurityUtils.getCurrentUser();
        Assert.isNull(actor, "order.authentication-required", "请先登录后再操作");
        Long userId = actor.getId();
        salesOrderMapper.lockRequest(userId, form.getRequestId());

        List<Long> attachmentIds = form.getAttachmentIds().stream().distinct().toList();
        String hash = PurchaseSubmissionHash.hash(Arrays.asList(
                "PROVIDER_REFUND",
                form.getPaymentId(),
                StringUtils.trimToNull(form.getCurrency()),
                PurchaseSubmissionHash.amount(form.getAmount()),
                PurchaseSubmissionHash.instant(form.getRefundedAt()),
                StringUtils.trimToNull(form.getReason()),
                StringUtils.trimToNull(form.getRemark()),
                attachmentIds
        ));

        LambdaQueryWrapper<SalesOrderPaymentRefund> retryQuery = Wrappers.lambdaQuery();
        retryQuery.eq(SalesOrderPaymentRefund::getCreateUser, userId);
        retryQuery.eq(SalesOrderPaymentRefund::getRequestId, form.getRequestId());
        SalesOrderPaymentRefund existing = salesOrderPaymentRefundMapper.selectOne(retryQuery);
        if (existing != null) {
            boolean conflict = !hash.equals(existing.getRequestHash());
            Assert.isTrue(conflict, "order.request-conflict", "该提交标识已用于其他内容");
            return this.buildSingleProviderRefundView(existing);
        }

        SalesOrderPayment snapshot = this.load(form.getPaymentId());
        SalesOrder order = salesOrderService.lockOrder(snapshot.getOrderId());
        SalesOrderPayment payment = super.baseMapper.selectForUpdate(snapshot.getId());
        Assert.isNull(payment, "order.payment.not-found", "收款记录不存在或已删除");
        boolean effective = OrderEnum.PaymentStatus.EFFECTIVE.getCode().equals(payment.getStatus());
        Assert.isTrue(!effective, "order.payment.refund-not-effective",
                "只有已生效的客户收款才能登记服务商侧原币退款核对记录");

        String requestedCurrency = StringUtils.trimToNull(form.getCurrency());
        if (requestedCurrency != null) {
            boolean currencyMismatch = !requestedCurrency.equals(order.getCurrency());
            Assert.isTrue(currencyMismatch, "order.payment.refund-currency-mismatch",
                    "服务商侧原币退款币种必须与原订单销售币种一致，不能自动换算");
        }

        boolean beforePaidAt = form.getRefundedAt().isBefore(payment.getPaidAt());
        Assert.isTrue(beforePaidAt, "order.payment.refund-time-before-payment",
                "服务商侧退款时间不能早于原客户收款时间");

        LambdaQueryWrapper<SalesOrderPaymentRefund> sumQuery = Wrappers.lambdaQuery();
        sumQuery.eq(SalesOrderPaymentRefund::getPaymentId, payment.getId());
        List<SalesOrderPaymentRefund> priorRefunds = salesOrderPaymentRefundMapper.selectList(sumQuery);
        BigDecimal alreadyRefunded = BigDecimal.ZERO;
        for (SalesOrderPaymentRefund prior : priorRefunds) {
            if (prior.getAmount() != null) {
                alreadyRefunded = alreadyRefunded.add(prior.getAmount());
            }
        }
        BigDecimal remaining = payment.getAmount().subtract(alreadyRefunded);
        boolean exceeds = form.getAmount().compareTo(remaining) > 0;
        Assert.isTrue(exceeds, "order.payment.refund-exceeds",
                "本次服务商侧原币退款金额超过该笔收款剩余可核对退款金额 {0}",
                remaining.setScale(2, RoundingMode.HALF_UP));

        this.validateVoucherAttachments(attachmentIds);

        SalesOrderPaymentRefund refund = new SalesOrderPaymentRefund();
        refund.setId(IdWorker.getId());
        refund.setOrderId(order.getId());
        refund.setPaymentId(payment.getId());
        refund.setCurrency(order.getCurrency());
        refund.setAmount(form.getAmount().setScale(2, RoundingMode.HALF_UP));
        refund.setRefundedAt(form.getRefundedAt());
        refund.setPaymentAccountId(payment.getPaymentAccountId());
        refund.setAccountTitle(payment.getAccountTitle());
        refund.setAccountNo(payment.getAccountNo());
        refund.setAccountName(payment.getAccountName());
        refund.setBankCode(payment.getBankCode());
        refund.setBankName(payment.getBankName());
        refund.setBranchName(payment.getBranchName());
        refund.setReason(form.getReason().strip());
        refund.setRemark(StringUtils.trimToNull(form.getRemark()));
        refund.setOperatorRoleCode(actor.getRoleCode());
        refund.setRequestId(form.getRequestId());
        refund.setRequestHash(hash);
        refund.setIsDeleted(false);
        salesOrderPaymentRefundMapper.insert(refund);

        int sortOrder = 0;
        for (Long attachmentId : attachmentIds) {
            SalesOrderPaymentRefundAttachment link = new SalesOrderPaymentRefundAttachment();
            link.setId(IdWorker.getId());
            link.setRefundId(refund.getId());
            link.setAttachmentId(attachmentId);
            link.setSortOrder(sortOrder);
            link.setIsDeleted(false);
            salesOrderPaymentRefundAttachmentMapper.insert(link);
            sortOrder++;
        }

        SalesOrderPaymentRefund saved = salesOrderPaymentRefundMapper.selectById(refund.getId());
        return this.buildProviderRefundViews(List.of(saved), order, Map.of(payment.getId(), payment)).get(0);
    }

    @Override
    public List<SalesOrderPaymentRefundVO> listProviderRefunds(Long orderId, Long paymentId) {
        this.checkReceiptAccess();
        SalesOrder order;
        LambdaQueryWrapper<SalesOrderPaymentRefund> query = Wrappers.lambdaQuery();
        if (paymentId != null) {
            SalesOrderPayment payment = this.load(paymentId);
            order = this.requirePaymentReadableOrder(payment.getOrderId());
            query.eq(SalesOrderPaymentRefund::getPaymentId, paymentId);
        } else {
            order = this.requirePaymentReadableOrder(orderId);
            query.eq(SalesOrderPaymentRefund::getOrderId, order.getId());
        }
        query.orderByDesc(SalesOrderPaymentRefund::getRefundedAt, SalesOrderPaymentRefund::getId);
        List<SalesOrderPaymentRefund> refunds = salesOrderPaymentRefundMapper.selectList(query);
        if (refunds.isEmpty()) {
            return List.of();
        }
        List<Long> paymentIds = refunds.stream().map(SalesOrderPaymentRefund::getPaymentId).distinct().toList();
        Map<Long, SalesOrderPayment> paymentById = new HashMap<>();
        for (SalesOrderPayment payment : super.baseMapper.selectByIds(paymentIds)) {
            paymentById.put(payment.getId(), payment);
        }
        return this.buildProviderRefundViews(refunds, order, paymentById);
    }

    private SalesOrder requirePaymentReadableOrder(Long orderId) {
        if (SecurityUtils.isFinanceRole() && this.hasAuthority(REVIEW_QUERY_AUTHORITY)) {
            SalesOrder order = salesOrderMapper.selectById(orderId);
            Assert.isNull(order, "order.not-found", "订单不存在或已删除");
            return order;
        }
        return salesOrderService.requireReadable(orderId);
    }

    private SalesOrderPaymentRefundVO buildSingleProviderRefundView(SalesOrderPaymentRefund refund) {
        SalesOrder order = salesOrderMapper.selectById(refund.getOrderId());
        SalesOrderPayment payment = super.baseMapper.selectById(refund.getPaymentId());
        Map<Long, SalesOrderPayment> paymentById = payment == null ? Map.of() : Map.of(payment.getId(), payment);
        return this.buildProviderRefundViews(List.of(refund), order, paymentById).get(0);
    }

    private void enrichProviderRefundSummary(List<SalesOrderPaymentVO> views, boolean includeList) {
        if (views == null || views.isEmpty()) {
            return;
        }
        List<Long> paymentIds = views.stream().map(SalesOrderPaymentVO::getId).filter(Objects::nonNull).toList();
        if (paymentIds.isEmpty()) {
            return;
        }
        LambdaQueryWrapper<SalesOrderPaymentRefund> query = Wrappers.lambdaQuery();
        query.in(SalesOrderPaymentRefund::getPaymentId, paymentIds);
        query.orderByDesc(SalesOrderPaymentRefund::getRefundedAt, SalesOrderPaymentRefund::getId);
        List<SalesOrderPaymentRefund> allRefunds = salesOrderPaymentRefundMapper.selectList(query);
        Map<Long, BigDecimal> refundedByPayment = new HashMap<>();
        Map<Long, List<SalesOrderPaymentRefund>> groupedRefunds = new HashMap<>();
        for (SalesOrderPaymentRefund refund : allRefunds) {
            BigDecimal amt = refund.getAmount() == null ? BigDecimal.ZERO : refund.getAmount();
            refundedByPayment.merge(refund.getPaymentId(), amt, BigDecimal::add);
            groupedRefunds.computeIfAbsent(refund.getPaymentId(), key -> new ArrayList<>()).add(refund);
        }
        for (SalesOrderPaymentVO view : views) {
            BigDecimal refunded = refundedByPayment.getOrDefault(view.getId(), BigDecimal.ZERO)
                    .setScale(2, RoundingMode.HALF_UP);
            view.setProviderRefundedAmount(refunded);
            if (OrderEnum.PaymentStatus.EFFECTIVE.getCode().equals(view.getStatus()) && view.getAmount() != null) {
                BigDecimal rem = view.getAmount().subtract(refunded);
                if (rem.signum() < 0) {
                    rem = BigDecimal.ZERO;
                }
                view.setProviderRemainingRefundableAmount(rem.setScale(2, RoundingMode.HALF_UP));
            } else {
                view.setProviderRemainingRefundableAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            }
            if (includeList) {
                List<SalesOrderPaymentRefund> list = groupedRefunds.getOrDefault(view.getId(), List.of());
                if (list.isEmpty()) {
                    view.setProviderRefunds(List.of());
                } else {
                    SalesOrder order = salesOrderMapper.selectById(view.getOrderId());
                    SalesOrderPayment payment = super.baseMapper.selectById(view.getId());
                    Map<Long, SalesOrderPayment> paymentMap = payment == null
                            ? Map.of() : Map.of(payment.getId(), payment);
                    view.setProviderRefunds(this.buildProviderRefundViews(list, order, paymentMap));
                }
            }
        }
    }

    private List<SalesOrderPaymentRefundVO> buildProviderRefundViews(List<SalesOrderPaymentRefund> refunds,
            SalesOrder order, Map<Long, SalesOrderPayment> paymentById) {
        if (refunds == null || refunds.isEmpty()) {
            return List.of();
        }
        List<Long> refundIds = refunds.stream().map(SalesOrderPaymentRefund::getId).toList();
        LambdaQueryWrapper<SalesOrderPaymentRefundAttachment> attQuery = Wrappers.lambdaQuery();
        attQuery.in(SalesOrderPaymentRefundAttachment::getRefundId, refundIds);
        attQuery.orderByAsc(SalesOrderPaymentRefundAttachment::getSortOrder, SalesOrderPaymentRefundAttachment::getId);
        List<SalesOrderPaymentRefundAttachment> links = salesOrderPaymentRefundAttachmentMapper.selectList(attQuery);
        List<Long> attachmentIds = links.stream().map(SalesOrderPaymentRefundAttachment::getAttachmentId).distinct().toList();
        Map<Long, Attachment> attachmentById = new HashMap<>();
        if (!attachmentIds.isEmpty()) {
            for (Attachment attachment : attachmentService.listByIds(attachmentIds)) {
                attachmentById.put(attachment.getId(), attachment);
            }
        }
        Map<Long, String> urls = attachmentIds.isEmpty() ? Map.of() : attachmentService.getAuthorizedUrls(attachmentIds);
        Map<Long, List<AttachmentVO>> attViewsByRefund = new HashMap<>();
        for (SalesOrderPaymentRefundAttachment link : links) {
            Attachment attachment = attachmentById.get(link.getAttachmentId());
            if (attachment == null) {
                continue;
            }
            AttachmentVO av = BeanConvertUtils.convert(attachment, AttachmentVO.class);
            av.setPreviewUrl(urls.get(attachment.getId()));
            attViewsByRefund.computeIfAbsent(link.getRefundId(), key -> new ArrayList<>()).add(av);
        }
        List<Long> userIds = refunds.stream().map(SalesOrderPaymentRefund::getCreateUser)
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, String> userNames = new HashMap<>();
        if (!userIds.isEmpty()) {
            for (SysUser user : sysUserMapper.selectByIds(userIds)) {
                String name = StringUtils.isNotBlank(user.getRealName()) ? user.getRealName() : user.getUsername();
                userNames.put(user.getId(), name);
            }
        }
        List<SalesOrderPaymentRefundVO> result = new ArrayList<>();
        for (SalesOrderPaymentRefund refund : refunds) {
            SalesOrderPaymentRefundVO vo = BeanConvertUtils.convert(refund, SalesOrderPaymentRefundVO.class);
            if (vo.getAmount() != null) {
                vo.setAmount(vo.getAmount().setScale(2, RoundingMode.HALF_UP));
            }
            if (order != null) {
                vo.setOrderNumber(order.getOrderNumber());
                vo.setCustomerName(order.getCustomerName());
            }
            SalesOrderPayment payment = paymentById.get(refund.getPaymentId());
            if (payment != null) {
                vo.setPaymentCategory(payment.getCategory());
                vo.setPaymentAmount(payment.getAmount() == null ? null : payment.getAmount().setScale(2, RoundingMode.HALF_UP));
            }
            vo.setOperatorName(userNames.get(refund.getCreateUser()));
            vo.setAttachments(attViewsByRefund.getOrDefault(refund.getId(), List.of()));
            result.add(vo);
        }
        return result;
    }

    private void checkReceiptAccess() {
        if (SecurityUtils.currentRole() == DefaultRoleEnum.AGENT) {
            throw new AccessDeniedException("order.payment.denied");
        }
    }
}
