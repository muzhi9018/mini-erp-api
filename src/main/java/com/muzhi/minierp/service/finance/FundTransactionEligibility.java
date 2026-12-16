package com.muzhi.minierp.service.finance;

import com.muzhi.minierp.entity.finance.FundTransaction;
import com.muzhi.minierp.enums.FinanceEnum;
import com.muzhi.minierp.mapper.finance.FundTransactionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Set;

/**
 * <p>
 * 公司资金流水的有效更正链解析与真实收付来源资格判断，供退款、更正和查询共用。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
@Component
@RequiredArgsConstructor
public class FundTransactionEligibility {

    private final FundTransactionMapper fundTransactionMapper;

    /**
     * 沿重记链查找当前有效收付记录，仅冲正无重记时返回空。
     */
    public FundTransaction resolveEffective(FundTransaction transaction) {
        if (transaction == null) {
            return null;
        }
        FundTransaction current = transaction;
        Set<Long> visited = new HashSet<>();
        while (true) {
            if (!visited.add(current.getId())) {
                return null;
            }
            FundTransaction reversal = fundTransactionMapper.selectByOriginalAndType(current.getId(),
                    FinanceEnum.TransactionType.REVERSAL.getCode());
            FundTransaction replacement = fundTransactionMapper.selectByOriginalAndType(current.getId(),
                    FinanceEnum.TransactionType.REPLACEMENT.getCode());
            if (replacement != null) {
                current = replacement;
                continue;
            }
            if (reversal != null) {
                return null;
            }
            return current;
        }
    }

    /**
     * 沿原记录链追溯到真实收付来源，冲正或重记无有效来源时返回空。
     */
    public FundTransaction resolveRoot(FundTransaction transaction) {
        if (transaction == null) {
            return null;
        }
        FundTransaction current = transaction;
        Set<Long> visited = new HashSet<>();
        while (true) {
            if (!visited.add(current.getId())) {
                return null;
            }
            FinanceEnum.TransactionType type = FinanceEnum.TransactionType.ofCode(current.getTransactionType());
            if (type != FinanceEnum.TransactionType.REPLACEMENT) {
                return current;
            }
            if (current.getOriginalTransactionId() == null) {
                return null;
            }
            current = fundTransactionMapper.selectById(current.getOriginalTransactionId());
            if (current == null) {
                return null;
            }
        }
    }

    /**
     * 真实收付来源白名单：订单结算、付款执行、工资发放和代理发放。
     */
    public boolean isRealFundSource(FundTransaction transaction) {
        if (transaction == null) {
            return false;
        }
        FinanceEnum.TransactionType type = FinanceEnum.TransactionType.ofCode(transaction.getTransactionType());
        return type == FinanceEnum.TransactionType.ORDER_SETTLEMENT
                || type == FinanceEnum.TransactionType.PAYMENT
                || type == FinanceEnum.TransactionType.PAYROLL
                || type == FinanceEnum.TransactionType.COMMISSION;
    }

    /**
     * 当前有效记录是否可作为真实退款来源，重记必须追溯到真实收付原始类型。
     */
    public boolean isRefundEligible(FundTransaction effective) {
        if (effective == null
                || !FinanceEnum.TransactionStatus.POSTED.getCode().equals(effective.getStatus())
                || effective.getAmount() == null
                || effective.getAmount().signum() == 0) {
            return false;
        }
        FinanceEnum.TransactionType type = FinanceEnum.TransactionType.ofCode(effective.getTransactionType());
        if (type == FinanceEnum.TransactionType.REFUND
                || type == FinanceEnum.TransactionType.REVERSAL
                || type == FinanceEnum.TransactionType.OPENING_ADJUSTMENT) {
            return false;
        }
        if (type == FinanceEnum.TransactionType.REPLACEMENT) {
            FundTransaction root = this.resolveRoot(effective);
            return this.isRealFundSource(root);
        }
        return this.isRealFundSource(effective);
    }

    /**
     * 是否可以作为记账冲正或更正重记的来源，期初调整、退款和冲正不支持再次更正。
     */
    public boolean isCorrectionEligible(FundTransaction original) {
        if (original == null
                || !FinanceEnum.TransactionStatus.POSTED.getCode().equals(original.getStatus())
                || original.getAmount() == null
                || original.getAmount().signum() == 0) {
            return false;
        }
        FinanceEnum.TransactionType type = FinanceEnum.TransactionType.ofCode(original.getTransactionType());
        if (type == FinanceEnum.TransactionType.REFUND
                || type == FinanceEnum.TransactionType.REVERSAL
                || type == FinanceEnum.TransactionType.OPENING_ADJUSTMENT) {
            return false;
        }
        if (type == FinanceEnum.TransactionType.REPLACEMENT) {
            return this.isRealFundSource(this.resolveRoot(original));
        }
        return this.isRealFundSource(original);
    }
}
