package com.muzhi.minierp.service.finance.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.muzhi.minierp.entity.finance.CompanyAccount;
import com.muzhi.minierp.entity.finance.CompanyAccountChange;
import com.muzhi.minierp.entity.finance.FundTransaction;
import com.muzhi.minierp.entity.finance.PaymentOrder;
import com.muzhi.minierp.entity.sales.SalesOrder;
import com.muzhi.minierp.entity.sales.SalesOrderProblem;
import com.muzhi.minierp.entity.system.SysUser;
import com.muzhi.minierp.enums.FinanceEnum;
import com.muzhi.minierp.enums.HttpStatus;
import com.muzhi.minierp.enums.PaymentEnum;
import com.muzhi.minierp.mapper.finance.CompanyAccountChangeMapper;
import com.muzhi.minierp.mapper.finance.CompanyAccountMapper;
import com.muzhi.minierp.mapper.finance.FundTransactionMapper;
import com.muzhi.minierp.mapper.finance.PaymentOrderMapper;
import com.muzhi.minierp.mapper.sales.SalesOrderMapper;
import com.muzhi.minierp.mapper.sales.SalesOrderProblemMapper;
import com.muzhi.minierp.mapper.system.SysUserMapper;
import com.muzhi.minierp.model.finance.CompanyAccountSnapshot;
import com.muzhi.minierp.security.SecurityUtils;
import com.muzhi.minierp.service.finance.IFundTransactionAttachmentService;
import com.muzhi.minierp.service.finance.IFundTransactionService;
import com.muzhi.minierp.service.finance.FundTransactionEligibility;
import com.muzhi.minierp.service.sales.ISalesOrderService;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.finance.FundTransactionRefundStateVO;
import com.muzhi.minierp.vo.finance.FundTransactionSourceVO;
import com.muzhi.minierp.vo.finance.FundTransactionStatVO;
import com.muzhi.minierp.vo.finance.FundTransactionVO;
import com.muzhi.minierp.vo.system.AttachmentVO;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * <p>
 * 公司资金流水查询、统计、来源回查、凭证及真实退款进度服务。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Service
@RequiredArgsConstructor
public class FundTransactionServiceImpl extends ServiceImpl<FundTransactionMapper, FundTransaction> implements IFundTransactionService {

    private static final String LEDGER_QUERY_AUTHORITY = "finance-manager:fund-transaction:query";

    private static final String BALANCE_QUERY_AUTHORITY = "finance-manager:company-account:balance-query";

    private static final String REFUND_AUTHORITY = "finance-manager:fund-transaction:refund";

    private static final String CORRECT_AUTHORITY = "finance-manager:fund-transaction:correct";

    private static final String OPENING_AUTHORITY = "finance-manager:company-account:opening";

    private final CompanyAccountMapper companyAccountMapper;

    private final CompanyAccountChangeMapper companyAccountChangeMapper;

    private final SalesOrderMapper salesOrderMapper;

    private final PaymentOrderMapper paymentOrderMapper;

    private final SalesOrderProblemMapper salesOrderProblemMapper;

    private final SysUserMapper sysUserMapper;

    private final ISalesOrderService salesOrderService;

    private final IFundTransactionAttachmentService fundTransactionAttachmentService;

    private final FundTransactionEligibility transactionEligibility;

    @Override
    public IPage<FundTransactionVO> list(FundTransactionVO query, Integer pageNum, Integer pageSize) {
        this.requireLedgerAuthority();
        FundTransactionVO normalized = this.normalizeQuery(query);
        OffsetDateTime occurredFrom = this.dayStart(normalized.getOccurredFrom());
        OffsetDateTime occurredTo = this.dayEndExclusive(normalized.getOccurredTo());
        OffsetDateTime postedFrom = this.dayStart(normalized.getPostedFrom());
        OffsetDateTime postedTo = this.dayEndExclusive(normalized.getPostedTo());
        Page<FundTransactionVO> page = new Page<>(pageNum, pageSize);
        IPage<FundTransactionVO> result = super.baseMapper.selectLedgerPage(page, normalized,
                occurredFrom, occurredTo, postedFrom, postedTo);
        this.enrich(result.getRecords(), true);
        return result;
    }

    @Override
    public FundTransactionStatVO stat(FundTransactionVO query) {
        this.requireLedgerAuthority();
        FundTransactionVO normalized = this.normalizeQuery(query);
        OffsetDateTime occurredFrom = this.dayStart(normalized.getOccurredFrom());
        OffsetDateTime occurredTo = this.dayEndExclusive(normalized.getOccurredTo());
        OffsetDateTime postedFrom = this.dayStart(normalized.getPostedFrom());
        OffsetDateTime postedTo = this.dayEndExclusive(normalized.getPostedTo());
        FundTransactionStatVO stat = super.baseMapper.selectLedgerStat(normalized,
                occurredFrom, occurredTo, postedFrom, postedTo);
        if (stat == null) {
            stat = new FundTransactionStatVO();
            stat.setIncome(BigDecimal.ZERO);
            stat.setExpense(BigDecimal.ZERO);
            stat.setNet(BigDecimal.ZERO);
            stat.setCount(0L);
        }
        return stat;
    }

    @Override
    public FundTransactionVO detail(Long id) {
        this.requireLedgerAuthority();
        return this.operationDetail(id);
    }

    @Override
    public FundTransactionVO operationDetail(Long id) {
        FundTransaction transaction = this.loadPosted(id);
        FundTransactionVO view = BeanConvertUtils.convert(transaction, FundTransactionVO.class);
        List<FundTransactionVO> views = new ArrayList<>();
        views.add(view);
        this.enrich(views, true);
        if (this.canReadOperationAttachments()) {
            view.setAttachments(fundTransactionAttachmentService.listByTransaction(id));
        } else {
            view.setAttachments(List.of());
        }
        return view;
    }

    @Override
    public FundTransactionSourceVO source(Long id) {
        this.requireLedgerAuthority();
        FundTransaction transaction = this.loadPosted(id);
        FundTransactionSourceVO view = new FundTransactionSourceVO();
        view.setTransactionId(transaction.getId());
        view.setTransactionType(transaction.getTransactionType());
        view.setSourceId(transaction.getSourceId());
        view.setSourceNumber(transaction.getSourceNumber());
        view.setSourceDetailId(transaction.getSourceDetailId());
        view.setOrderId(transaction.getOrderId());
        view.setCounterparty(transaction.getCounterparty());
        view.setOriginalTransactionId(transaction.getOriginalTransactionId());
        if (transaction.getOrderId() != null) {
            SalesOrder order = salesOrderService.requireReadable(transaction.getOrderId());
            view.setOrderId(order.getId());
            view.setOrderNumber(order.getOrderNumber());
            view.setCustomerName(order.getCustomerName());
            view.setOrderStatus(order.getStatus());
            view.setOrderCurrency(order.getCurrency());
        }
        if (transaction.getSourceDetailId() != null) {
            PaymentOrder payment = paymentOrderMapper.selectById(transaction.getSourceDetailId());
            if (payment != null && PaymentEnum.SourceType.COMPENSATION.getCode().equals(payment.getSourceType())) {
                SalesOrderProblem problem = salesOrderProblemMapper.selectById(payment.getSourceId());
                if (problem != null) {
                    view.setProblemId(problem.getId());
                    view.setProblemNumber(problem.getProblemNumber());
                }
            }
        }
        return view;
    }

    @Override
    public FundTransactionRefundStateVO refundState(Long id) {
        boolean refundAllowed = SecurityUtils.hasAuthority(LEDGER_QUERY_AUTHORITY)
                || SecurityUtils.hasAuthority(REFUND_AUTHORITY);
        if (!refundAllowed) {
            throw new AccessDeniedException(HttpStatus.FORBIDDEN.getI18nCode());
        }
        FundTransaction transaction = this.loadPosted(id);
        FundTransactionRefundStateVO state = new FundTransactionRefundStateVO();
        state.setTransactionId(id);
        state.setRefunds(List.of());
        state.setRefundedAmount(BigDecimal.ZERO);
        state.setRemainingAmount(BigDecimal.ZERO);
        state.setRefundable(false);
        FundTransaction effective = transactionEligibility.resolveEffective(transaction);
        if (effective == null) {
            state.setOriginalAmount(transaction.getAmount() == null ? null : transaction.getAmount().abs());
            return state;
        }
        if (!transactionEligibility.isRefundEligible(effective)) {
            state.setEffectiveTransactionId(effective.getId());
            state.setOriginalAmount(effective.getAmount() == null ? null : effective.getAmount().abs());
            return state;
        }
        List<FundTransaction> refunds = super.baseMapper.selectRefunds(effective.getId());
        BigDecimal refunded = BigDecimal.ZERO;
        List<FundTransactionVO> refundViews = new ArrayList<>();
        for (FundTransaction refund : refunds) {
            refunded = refunded.add(refund.getAmount().abs());
            refundViews.add(BeanConvertUtils.convert(refund, FundTransactionVO.class));
        }
        BigDecimal originalAmount = effective.getAmount() == null ? BigDecimal.ZERO : effective.getAmount().abs();
        BigDecimal remaining = originalAmount.subtract(refunded);
        if (remaining.signum() < 0) {
            remaining = BigDecimal.ZERO;
        }
        boolean refundable = originalAmount.signum() > 0 && remaining.signum() > 0;
        this.enrich(refundViews, false);
        state.setEffectiveTransactionId(effective.getId());
        state.setOriginalAmount(originalAmount);
        state.setRefundedAmount(refunded);
        state.setRemainingAmount(remaining);
        state.setRefundable(refundable);
        state.setRefunds(refundViews);
        return state;
    }

    @Override
    public List<AttachmentVO> attachments(Long transactionId) {
        this.requireLedgerAuthority();
        this.loadPosted(transactionId);
        return fundTransactionAttachmentService.listByTransaction(transactionId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<AttachmentVO> linkAttachments(Long transactionId, List<Long> attachmentIds) {
        SecurityUtils.requireFinanceRole();
        boolean linkAllowed = SecurityUtils.hasAuthority(CORRECT_AUTHORITY)
                || SecurityUtils.hasAuthority(REFUND_AUTHORITY);
        if (!linkAllowed) {
            throw new AccessDeniedException(HttpStatus.FORBIDDEN.getI18nCode());
        }
        this.loadPosted(transactionId);
        Assert.isEmpty(attachmentIds, "finance.fund.attachments-required", "请提交需要关联的凭证附件");
        fundTransactionAttachmentService.append(transactionId, attachmentIds);
        return fundTransactionAttachmentService.listByTransaction(transactionId);
    }

    private FundTransaction loadPosted(Long id) {
        FundTransaction transaction = super.baseMapper.selectById(id);
        Assert.isNull(transaction, "finance.fund.transaction-not-found", "资金流水不存在或已删除");
        boolean posted = FinanceEnum.TransactionStatus.POSTED.getCode().equals(transaction.getStatus());
        Assert.isTrue(!posted, "finance.fund.transaction-not-found", "资金流水不存在或未入账");
        return transaction;
    }

    private void requireLedgerAuthority() {
        if (!SecurityUtils.hasAuthority(LEDGER_QUERY_AUTHORITY)) {
            throw new AccessDeniedException(HttpStatus.FORBIDDEN.getI18nCode());
        }
    }

    private boolean canReadOperationAttachments() {
        return SecurityUtils.hasAuthority(LEDGER_QUERY_AUTHORITY)
                || SecurityUtils.hasAuthority(CORRECT_AUTHORITY)
                || SecurityUtils.hasAuthority(REFUND_AUTHORITY)
                || SecurityUtils.hasAuthority(OPENING_AUTHORITY);
    }

    private FundTransactionVO normalizeQuery(FundTransactionVO query) {
        FundTransactionVO result = query == null ? new FundTransactionVO() : query;
        result.setLedgerNumber(StringUtils.trimToNull(result.getLedgerNumber()));
        result.setSourceNumber(StringUtils.trimToNull(result.getSourceNumber()));
        result.setOrderNumber(StringUtils.trimToNull(result.getOrderNumber()));
        result.setCounterparty(StringUtils.trimToNull(result.getCounterparty()));
        if (result.getTransactionType() != null) {
            result.setTransactionType(StringUtils.trimToNull(result.getTransactionType()));
            Assert.isNull(FinanceEnum.TransactionType.ofCode(result.getTransactionType()),
                    "finance.fund.transaction-type-invalid", "资金类型无效");
        }
        if (result.getAccountId() != null) {
            boolean invalid = result.getAccountId() <= 0;
            Assert.isTrue(invalid, "finance.fund.id-invalid", "业务 ID 必须大于 0");
        }
        LocalDate occurredFrom = result.getOccurredFrom();
        LocalDate occurredTo = result.getOccurredTo();
        boolean occurredInvalid = occurredFrom != null && occurredTo != null && occurredFrom.isAfter(occurredTo);
        Assert.isTrue(occurredInvalid, "finance.fund.date-range-invalid", "实际发生日期范围无效");
        LocalDate postedFrom = result.getPostedFrom();
        LocalDate postedTo = result.getPostedTo();
        boolean postedInvalid = postedFrom != null && postedTo != null && postedFrom.isAfter(postedTo);
        Assert.isTrue(postedInvalid, "finance.fund.date-range-invalid", "系统入账日期范围无效");
        return result;
    }

    private OffsetDateTime dayStart(LocalDate date) {
        if (date == null) {
            return null;
        }
        return date.atStartOfDay(ZoneId.of("Asia/Taipei")).toOffsetDateTime();
    }

    private OffsetDateTime dayEndExclusive(LocalDate date) {
        if (date == null) {
            return null;
        }
        return date.plusDays(1).atStartOfDay(ZoneId.of("Asia/Taipei")).toOffsetDateTime();
    }

    /**
     * 批量补充账户快照名称、订单号与人员名称，并按权限裁剪余额字段。
     */
    private void enrich(List<FundTransactionVO> views, boolean balanceRequested) {
        if (views.isEmpty()) {
            return;
        }
        Set<Long> accountIds = new HashSet<>();
        Set<Integer> accountVersions = new HashSet<>();
        Set<Long> orderIds = new HashSet<>();
        Set<Long> userIds = new HashSet<>();
        for (FundTransactionVO view : views) {
            if (view.getAccountId() != null) {
                accountIds.add(view.getAccountId());
            }
            if (view.getAccountVersion() != null) {
                accountVersions.add(view.getAccountVersion());
            }
            if (view.getOrderId() != null) {
                orderIds.add(view.getOrderId());
            }
            if (view.getCreateUser() != null) {
                userIds.add(view.getCreateUser());
            }
            if (view.getConfirmedBy() != null) {
                userIds.add(view.getConfirmedBy());
            }
        }
        Map<String, CompanyAccountSnapshot> snapshots = new HashMap<>();
        if (!accountIds.isEmpty() && !accountVersions.isEmpty()) {
            LambdaQueryWrapper<CompanyAccountChange> changeQuery = Wrappers.lambdaQuery();
            changeQuery.in(CompanyAccountChange::getAccountId, accountIds);
            changeQuery.in(CompanyAccountChange::getAccountVersion, accountVersions);
            List<CompanyAccountChange> changes = companyAccountChangeMapper.selectList(changeQuery);
            for (CompanyAccountChange change : changes) {
                String key = change.getAccountId() + "#" + change.getAccountVersion();
                snapshots.put(key, change.getAfterData());
            }
        }
        Map<Long, String> accountTitles = new HashMap<>();
        if (!accountIds.isEmpty()) {
            List<CompanyAccount> accounts = companyAccountMapper.selectByIds(accountIds);
            for (CompanyAccount account : accounts) {
                accountTitles.put(account.getId(), account.getTitle());
            }
        }
        Map<Long, String> orderNumbers = new HashMap<>();
        if (!orderIds.isEmpty()) {
            List<SalesOrder> orders = salesOrderMapper.selectByIds(orderIds);
            for (SalesOrder order : orders) {
                orderNumbers.put(order.getId(), order.getOrderNumber());
            }
        }
        Map<Long, String> userNames = new HashMap<>();
        if (!userIds.isEmpty()) {
            List<SysUser> users = sysUserMapper.selectByIds(userIds);
            for (SysUser user : users) {
                String name = StringUtils.isNotBlank(user.getRealName()) ? user.getRealName() : user.getUsername();
                userNames.put(user.getId(), name);
            }
        }
        boolean showBalance = balanceRequested && SecurityUtils.hasAuthority(BALANCE_QUERY_AUTHORITY);
        for (FundTransactionVO view : views) {
            String key = view.getAccountId() + "#" + view.getAccountVersion();
            CompanyAccountSnapshot snapshot = snapshots.get(key);
            if (snapshot != null) {
                view.setAccountTitle(snapshot.getTitle());
            } else if (view.getAccountId() != null) {
                view.setAccountTitle(accountTitles.get(view.getAccountId()));
            }
            if (view.getOrderId() != null) {
                view.setOrderNumber(orderNumbers.get(view.getOrderId()));
            }
            view.setCreatorName(userNames.get(view.getCreateUser()));
            view.setConfirmerName(userNames.get(view.getConfirmedBy()));
            if (!showBalance) {
                view.setBalanceBefore(null);
                view.setBalanceAfter(null);
            }
        }
    }
}
