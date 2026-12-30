package com.muzhi.minierp.controller.purchase;

import com.muzhi.minierp.enums.CurrencyEnum;
import com.muzhi.minierp.enums.OrderEnum;
import com.muzhi.minierp.enums.PaymentEnum;
import com.muzhi.minierp.enums.PurchaseEnum;
import com.muzhi.minierp.enums.ReimbursementEnum;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.vo.finance.PaymentOrderExecuteVO;
import com.muzhi.minierp.vo.finance.PaymentOrderVO;
import com.muzhi.minierp.vo.finance.PurchasePayableVO;
import com.muzhi.minierp.vo.finance.ReimbursementOrderVO;
import com.muzhi.minierp.vo.purchase.PurchaseOrderInvoiceItemVO;
import com.muzhi.minierp.vo.purchase.PurchaseOrderInvoiceVO;
import com.muzhi.minierp.vo.purchase.PurchaseOrderItemVO;
import com.muzhi.minierp.vo.purchase.PurchaseOrderOptionVO;
import com.muzhi.minierp.vo.purchase.PurchaseOrderVO;
import com.muzhi.minierp.vo.purchase.SupplierPaymentSyncTargetVO;
import com.muzhi.minierp.vo.purchase.PurchaseOrderReceiptItemVO;
import com.muzhi.minierp.vo.purchase.PurchaseOrderReceiptVO;
import com.muzhi.minierp.vo.purchase.SupplierVO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * <p>
 * F2 供应商、采购单、报销、应付、付款、验收与票据 HTTP 边界入参校验。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-16
 */
public final class PurchaseValidation {

    private PurchaseValidation() {
    }

    public static void id(Long id) {
        boolean invalid = id == null || id <= 0;
        Assert.isTrue(invalid, "purchase.id-invalid", "业务 ID 必须大于 0");
    }

    public static void version(Integer version) {
        boolean invalid = version == null || version < 0 || version == Integer.MAX_VALUE;
        Assert.isTrue(invalid, "purchase.version-required", "请提交有效的记录版本");
    }

    public static void page(Integer pageNum, Integer pageSize) {
        Assert.isTrue(pageNum == null || pageNum <= 0, "pagination.page-num-invalid", "当前页必须大于0");
        Assert.isTrue(pageSize == null || pageSize <= 0, "pagination.page-size-invalid", "每页数量必须大于0");
    }

    public static void text(String value, int maximum) {
        boolean invalid = value != null
                && (value.codePointCount(0, value.length()) > maximum || value.indexOf(0) >= 0);
        Assert.isTrue(invalid, "purchase.text-too-long", "文本不能超过 {0} 个字符或包含空字符", maximum);
    }

    public static void required(String value, int maximum, String code, String message) {
        boolean missing = value == null || value.isBlank();
        Assert.isTrue(missing, code, message);
        PurchaseValidation.text(value, maximum);
    }

    public static void requestId(UUID requestId) {
        Assert.isNull(requestId, "purchase.request-required", "请提供本次提交的唯一标识");
    }

    public static void supplier(SupplierVO form, boolean updating) {
        Assert.isNull(form, "purchase.supplier.form-required", "请提交供应商档案资料");
        if (updating) {
            PurchaseValidation.id(form.getId());
            PurchaseValidation.version(form.getVersion());
            if (form.getSyncTargets() != null) {
                Set<Long> seen = new HashSet<>();
                for (SupplierPaymentSyncTargetVO target : form.getSyncTargets()) {
                    Assert.isNull(target, "purchase.payment.not-found", "同步付款单目标无效");
                    PurchaseValidation.id(target.getPaymentId());
                    PurchaseValidation.version(target.getVersion());
                    boolean dup = !seen.add(target.getPaymentId());
                    Assert.isTrue(dup, "purchase.supplier.sync-list-changed", "同步付款单列表存在重复项");
                }
            }
        }
        PurchaseValidation.required(form.getName(), 128, "purchase.supplier.name-required", "请填写供应商名称");
        PurchaseValidation.text(form.getContactName(), 64);
        PurchaseValidation.text(form.getContactPhone(), 64);
        PurchaseValidation.required(form.getAccountName(), 128, "purchase.supplier.account-name-required", "请填写收款户名");
        PurchaseValidation.required(form.getBankName(), 128, "purchase.supplier.bank-required", "请填写开户银行");
        PurchaseValidation.required(form.getAccountNo(), 64, "purchase.supplier.account-no-required", "请填写收款账号");
    }

    public static void supplierQuery(SupplierVO query) {
        if (query == null) {
            return;
        }
        PurchaseValidation.text(query.getName(), 128);
        PurchaseValidation.text(query.getContactName(), 64);
        PurchaseValidation.text(query.getContactPhone(), 64);
        PurchaseValidation.text(query.getAccountName(), 128);
        PurchaseValidation.text(query.getBankName(), 128);
        PurchaseValidation.text(query.getAccountNo(), 64);
        if (query.getStatus() != null) {
            Assert.isNull(OrderEnum.ConfigStatus.ofCode(query.getStatus()), "purchase.status-invalid",
                    "状态必须为 ENABLED 或 DISABLED");
        }
    }

    public static void supplierStatus(SupplierVO form) {
        Assert.isNull(form, "purchase.supplier.form-required", "请提交供应商档案资料");
        PurchaseValidation.id(form.getId());
        PurchaseValidation.version(form.getVersion());
        Assert.isNull(OrderEnum.ConfigStatus.ofCode(form.getStatus()), "purchase.status-invalid",
                "状态必须为 ENABLED 或 DISABLED");
    }

    public static void orderOptionQuery(PurchaseOrderOptionVO query) {
        if (query == null) {
            return;
        }
        PurchaseValidation.text(query.getKeyword(), 128);
        if (query.getSalespersonId() != null) {
            PurchaseValidation.id(query.getSalespersonId());
        }
        if (query.getStatus() != null) {
            Assert.isNull(OrderEnum.Status.ofCode(query.getStatus()), "purchase.status-invalid", "订单状态无效");
        }
    }

    /**
     * 校验采购草稿、提交及变更表单的静态字段、明细格式和拆分逻辑。
     */
    public static void purchaseForm(PurchaseOrderVO form, boolean requireRequestId, boolean isChange) {
        Assert.isNull(form, "purchase.order.form-required", "请提交采购单资料");
        if (requireRequestId) {
            PurchaseValidation.requestId(form.getRequestId());
        }
        if (isChange) {
            PurchaseValidation.id(form.getId());
            PurchaseValidation.id(form.getApprovedRevisionId());
            PurchaseValidation.version(form.getApprovedRevisionVersion());
            PurchaseValidation.required(form.getChangeReason(), 1024, "purchase.change.reason-required",
                    "请填写采购变更原因");
        } else {
            if (form.getId() != null) {
                PurchaseValidation.id(form.getId());
                PurchaseValidation.version(form.getVersion());
            }
            if (form.getRevisionId() != null) {
                PurchaseValidation.id(form.getRevisionId());
                PurchaseValidation.version(form.getRevisionVersion());
            }
        }
        if (form.getOrderId() != null) {
            PurchaseValidation.id(form.getOrderId());
        }
        PurchaseValidation.text(form.getExternalNumber(), 128);
        Assert.isNull(form.getBusinessDate(), "purchase.order.business-date-required", "请填写采购业务日期");
        Assert.isNull(form.getSupplierId(), "purchase.order.supplier-required", "请选择供应商");
        PurchaseValidation.id(form.getSupplierId());
        PurchaseValidation.text(form.getRemark(), 1024);

        List<PurchaseOrderItemVO> items = form.getItems();
        Assert.isEmpty(items, "purchase.order.items-required", "请至少填写一条采购明细");
        BigDecimal total = BigDecimal.ZERO;
        BigDecimal maxQuantity = new BigDecimal("100000000000000");
        for (int index = 0; index < items.size(); index++) {
            int pos = index + 1;
            PurchaseOrderItemVO item = items.get(index);
            Assert.isNull(item, "purchase.order.items-required", "采购明细不能为空");
            PurchaseValidation.required(item.getProductName(), 256, "purchase.item.name-required",
                    "第 {0} 行采购项名称不能为空");
            PurchaseValidation.text(item.getSpecification(), 512);
            PurchaseValidation.text(item.getUnitName(), 32);
            if (item.getOrderItemId() != null) {
                PurchaseValidation.id(item.getOrderItemId());
            } else {
                Assert.isTrue(item.getSnapshotId() != null, "purchase.item.snapshot-not-allowed",
                        "第 {0} 行手工采购项不能指定 SKU 快照", pos);
            }
            BigDecimal qty = item.getQuantity();
            boolean qtyInvalid = qty == null || qty.signum() <= 0 || qty.compareTo(maxQuantity) >= 0;
            Assert.isTrue(qtyInvalid, "purchase.item.quantity-invalid",
                    "第 {0} 行数量必须大于 0 且在合法范围内", pos);
            if (item.getOrderItemId() == null) {
                boolean manualScaleExceeded = qty.stripTrailingZeros().scale() > 2;
                Assert.isTrue(manualScaleExceeded, "purchase.item.quantity-scale",
                        "第 {0} 行数量最多支持 {1} 位小数", pos, 2);
            } else {
                boolean maxScaleExceeded = qty.stripTrailingZeros().scale() > 6;
                Assert.isTrue(maxScaleExceeded, "purchase.item.quantity-scale",
                        "第 {0} 行数量最多支持 {1} 位小数", pos, 6);
            }
            BigDecimal price = item.getUnitPrice();
            boolean priceInvalid = price == null || price.signum() < 0
                    || price.compareTo(maxQuantity) >= 0
                    || price.stripTrailingZeros().scale() > 6;
            Assert.isTrue(priceInvalid, "purchase.item.price-invalid",
                    "第 {0} 行采购单价不能为负，最多六位小数", pos);
            BigDecimal line = qty.multiply(price).setScale(2, java.math.RoundingMode.HALF_UP);
            total = total.add(line);
        }
        boolean totalInvalid = total.signum() <= 0 || total.compareTo(CurrencyEnum.AMOUNT_UPPER_EXCLUSIVE) >= 0;
        Assert.isTrue(totalInvalid, "purchase.order.total-invalid", "采购总额必须大于 0");

        BigDecimal advance = form.getAdvanceAmount() == null ? BigDecimal.ZERO : form.getAdvanceAmount();
        boolean advanceInvalid = advance.signum() < 0
                || advance.compareTo(total) > 0
                || advance.stripTrailingZeros().scale() > 2;
        Assert.isTrue(advanceInvalid, "purchase.order.advance-invalid",
                "员工实际垫付金额须在 0 与采购总额之间，最多两位小数");

        if (advance.signum() > 0) {
            Assert.isNull(form.getEmployeeId(), "purchase.order.employee-required", "请选择实际垫付员工");
            PurchaseValidation.id(form.getEmployeeId());
            Assert.isNull(form.getAdvancedAt(), "purchase.order.advanced-at-required", "请填写实际垫付时间");
            boolean future = form.getAdvancedAt().isAfter(OffsetDateTime.now());
            Assert.isTrue(future, "purchase.order.advanced-at-future", "实际垫付时间不能晚于当前时间");
            PurchaseValidation.attachmentIds(form.getAdvanceAttachmentIds(), true);
        } else {
            boolean hasUnexpectedAdvance = form.getEmployeeId() != null
                    || form.getAdvancedAt() != null
                    || (form.getAdvanceAttachmentIds() != null && !form.getAdvanceAttachmentIds().isEmpty());
            Assert.isTrue(hasUnexpectedAdvance, "purchase.order.advance-field-not-allowed",
                    "未垫付时不能填写垫付员工、垫付时间或垫付凭证");
        }

        BigDecimal direct = total.subtract(advance);
        BigDecimal deposit = form.getDepositAmount() == null ? BigDecimal.ZERO : form.getDepositAmount();
        if (direct.signum() == 0) {
            boolean hasDirectConfig = form.getPaymentTerm() != null
                    || deposit.signum() != 0
                    || Boolean.TRUE.equals(form.getInvoiceRequired());
            Assert.isTrue(hasDirectConfig, "purchase.order.payment-term-not-allowed",
                    "全额垫付时不能设置供应商直付约定");
        } else {
            Assert.isNull(form.getPaymentTerm(), "purchase.order.payment-term-required", "请选择供应商直付约定");
            PurchaseEnum.PaymentTerm term = PurchaseEnum.PaymentTerm.ofCode(form.getPaymentTerm());
            Assert.isNull(term, "purchase.order.payment-term-invalid", "供应商直付约定无效");
            if (term == PurchaseEnum.PaymentTerm.SPLIT) {
                boolean depositInvalid = deposit.signum() <= 0
                        || deposit.compareTo(direct) >= 0
                        || deposit.stripTrailingZeros().scale() > 2;
                Assert.isTrue(depositInvalid, "purchase.order.deposit-invalid",
                        "订金金额必须大于 0 且小于公司直付金额，最多两位小数");
            } else {
                boolean depositNotAllowed = deposit.signum() != 0;
                Assert.isTrue(depositNotAllowed, "purchase.order.deposit-not-allowed",
                        "仅订金加尾款约定允许填写订金金额");
            }
        }
    }

    public static void purchaseQuery(PurchaseOrderVO query) {
        if (query == null) {
            return;
        }
        PurchaseValidation.text(query.getKeyword(), 128);
        PurchaseValidation.text(query.getOrderNumber(), 64);
        PurchaseValidation.text(query.getSupplierName(), 128);
        if (query.getOrderId() != null) {
            PurchaseValidation.id(query.getOrderId());
        }
        if (query.getSupplierId() != null) {
            PurchaseValidation.id(query.getSupplierId());
        }
        if (query.getRevisionStatus() != null) {
            Assert.isNull(PurchaseEnum.RevisionStatus.ofCode(query.getRevisionStatus()),
                    "purchase.status-invalid", "审批状态无效");
        }
        if (query.getReceiptStatus() != null) {
            Assert.isNull(PurchaseEnum.ReceiptStatus.ofCode(query.getReceiptStatus()),
                    "purchase.status-invalid", "验收状态无效");
        }
        if (query.getInvoiceStatus() != null) {
            Assert.isNull(PurchaseEnum.InvoiceStatus.ofCode(query.getInvoiceStatus()),
                    "purchase.status-invalid", "票据状态无效");
        }
        if (query.getWriteoffStatus() != null) {
            Assert.isNull(PurchaseEnum.PayableWriteoffStatus.ofCode(query.getWriteoffStatus()),
                    "purchase.status-invalid", "核销状态无效");
        }
        LocalDate from = query.getCreatedFrom();
        LocalDate to = query.getCreatedTo();
        boolean rangeInvalid = from != null && to != null && from.isAfter(to);
        Assert.isTrue(rangeInvalid, "purchase.date-range-invalid", "日期范围无效");
    }

    public static void review(PurchaseOrderVO form, boolean rejecting) {
        Assert.isNull(form, "purchase.order.form-required", "请提交审批信息");
        PurchaseValidation.id(form.getId());
        PurchaseValidation.id(form.getRevisionId());
        PurchaseValidation.version(form.getRevisionVersion());
        if (form.getOrderId() != null) {
            PurchaseValidation.id(form.getOrderId());
        }
        if (rejecting) {
            PurchaseValidation.required(form.getRejectReason(), 1024, "purchase.order.reject-reason-required",
                    "请填写驳回原因");
        } else {
            PurchaseValidation.text(form.getReviewComment(), 1024);
        }
    }

    public static void externalNumber(PurchaseOrderVO form) {
        Assert.isNull(form, "purchase.order.form-required", "请提交第三方单号资料");
        PurchaseValidation.id(form.getId());
        PurchaseValidation.version(form.getVersion());
        PurchaseValidation.text(form.getExternalNumber(), 128);
    }

    public static void cancel(PurchaseOrderVO form) {
        Assert.isNull(form, "purchase.order.form-required", "请提交取消资料");
        PurchaseValidation.id(form.getId());
        PurchaseValidation.version(form.getVersion());
        PurchaseValidation.required(form.getCancelReason(), 1024, "purchase.cancel.reason-required",
                "请填写采购取消原因");
    }

    public static void unlinkOrder(PurchaseOrderVO form) {
        Assert.isNull(form, "purchase.order.form-required", "请提交解除关联信息");
        PurchaseValidation.id(form.getId());
        PurchaseValidation.version(form.getVersion());
        PurchaseValidation.text(form.getRemark(), 1024);
    }

    public static void costReconcile(PurchaseOrderVO form) {
        Assert.isNull(form, "purchase.order.form-required", "请提交采购成本更正资料");
        PurchaseValidation.id(form.getId());
        PurchaseValidation.required(form.getCostReconcileReason(), 1024, "purchase.cost.reconcile-reason-required",
                "请填写采购成本更正原因");
    }

    public static void reimbursementQuery(ReimbursementOrderVO query) {
        if (query == null) {
            return;
        }
        PurchaseValidation.text(query.getKeyword(), 128);
        if (query.getEmployeeId() != null) {
            PurchaseValidation.id(query.getEmployeeId());
        }
        if (query.getStatus() != null) {
            Assert.isNull(ReimbursementEnum.Status.ofCode(query.getStatus()),
                    "purchase.status-invalid", "报销状态无效");
        }
    }

    public static void reimbursementSupplement(ReimbursementOrderVO form) {
        Assert.isNull(form, "purchase.order.form-required", "请提交补正垫付凭证信息");
        PurchaseValidation.id(form.getId());
        PurchaseValidation.version(form.getVersion());
        PurchaseValidation.attachmentIds(form.getAttachmentIds(), true);
    }

    public static void reimbursementApprove(ReimbursementOrderVO form) {
        Assert.isNull(form, "purchase.order.form-required", "请提交报销核对信息");
        PurchaseValidation.id(form.getId());
        PurchaseValidation.version(form.getVersion());
        PurchaseValidation.required(form.getAccountName(), 128, "purchase.reimbursement.payee-account-required",
                "请核对并填写员工收款户名");
        PurchaseValidation.required(form.getBankName(), 128, "purchase.reimbursement.payee-account-required",
                "请核对并填写员工开户银行");
        PurchaseValidation.required(form.getAccountNo(), 64, "purchase.reimbursement.payee-account-required",
                "请核对并填写员工收款账号");
    }

    public static void reimbursementReject(ReimbursementOrderVO form) {
        Assert.isNull(form, "purchase.order.form-required", "请提交报销驳回信息");
        PurchaseValidation.id(form.getId());
        PurchaseValidation.version(form.getVersion());
        PurchaseValidation.required(form.getRejectReason(), 1024, "purchase.reimbursement.reject-reason-required",
                "请填写报销驳回原因");
    }

    public static void payableQuery(PurchasePayableVO query) {
        if (query == null) {
            return;
        }
        PurchaseValidation.text(query.getKeyword(), 128);
        PurchaseValidation.text(query.getSupplierName(), 128);
        if (query.getSupplierId() != null) {
            PurchaseValidation.id(query.getSupplierId());
        }
        if (query.getPurchaseOrderId() != null) {
            PurchaseValidation.id(query.getPurchaseOrderId());
        }
        if (query.getWriteoffStatus() != null) {
            Assert.isNull(PurchaseEnum.PayableWriteoffStatus.ofCode(query.getWriteoffStatus()),
                    "purchase.status-invalid", "核销状态无效");
        }
    }

    public static void paymentQuery(PaymentOrderVO query) {
        if (query == null) {
            return;
        }
        PurchaseValidation.text(query.getKeyword(), 128);
        PurchaseValidation.text(query.getPayeeName(), 128);
        if (query.getPayeeId() != null) {
            PurchaseValidation.id(query.getPayeeId());
        }
        if (query.getPurchaseOrderId() != null) {
            PurchaseValidation.id(query.getPurchaseOrderId());
        }
        if (query.getRevisionId() != null) {
            PurchaseValidation.id(query.getRevisionId());
        }
        if (query.getSourceId() != null) {
            PurchaseValidation.id(query.getSourceId());
        }
        if (query.getSourceType() != null) {
            Assert.isNull(PaymentEnum.SourceType.ofCode(query.getSourceType()),
                    "purchase.payment.source-type-invalid", "付款来源类型无效");
        }
        if (query.getTab() != null) {
            Assert.isNull(PurchaseEnum.PaymentTab.ofCode(query.getTab()),
                    "purchase.payment.tab-invalid", "付款页签筛选参数无效");
        }
        if (query.getPaymentStage() != null) {
            Assert.isNull(PaymentEnum.PaymentStage.ofCode(query.getPaymentStage()),
                    "purchase.payment.stage-invalid", "付款阶段编码无效");
        }
        if (query.getExecutionStatus() != null) {
            Assert.isNull(PurchaseEnum.PaymentExecutionStatus.ofCode(query.getExecutionStatus()),
                    "purchase.status-invalid", "付款状态无效");
        }
    }

    public static void paymentExecute(PaymentOrderExecuteVO form, boolean unknownMode) {
        Assert.isNull(form, "purchase.payment.form-required", "请提交付款执行资料");
        PurchaseValidation.requestId(form.getRequestId());
        PurchaseValidation.id(form.getPaymentId());
        PurchaseValidation.version(form.getVersion());
        PurchaseValidation.id(form.getAccountId());
        PurchaseValidation.positiveAmount(form.getAmount(), "finance.fund.amount-positive-invalid",
                "付款金额必须大于 0，最多两位小数");
        Assert.isNull(form.getOccurredAt(), "finance.fund.occurred-at-required", "请填写实际发生时间");
        boolean future = form.getOccurredAt().isAfter(OffsetDateTime.now());
        Assert.isTrue(future, "finance.fund.occurred-at-future", "实际发生时间不能晚于当前时间");
        PurchaseValidation.text(form.getRemark(), 1024);
        if (form.getSourceVersion() != null) {
            PurchaseValidation.version(form.getSourceVersion());
        }
        if (unknownMode) {
            PurchaseValidation.required(form.getReason(), 1024, "finance.fund.reason-required",
                    "请填写结果待核对原因");
            PurchaseValidation.paymentAttachmentIds(form.getAttachmentIds(), false);
        } else {
            PurchaseValidation.paymentAttachmentIds(form.getAttachmentIds(), true);
        }
    }

    public static void paymentConfirmUnknown(PaymentOrderExecuteVO form, boolean failed) {
        Assert.isNull(form, "purchase.payment.form-required", "请提交核实原交易资料");
        PurchaseValidation.id(form.getPaymentId());
        PurchaseValidation.version(form.getVersion());
        PurchaseValidation.id(form.getTransactionId());
        PurchaseValidation.version(form.getTransactionVersion());
        if (form.getSourceVersion() != null) {
            PurchaseValidation.version(form.getSourceVersion());
        }
        if (failed) {
            PurchaseValidation.required(form.getReason(), 1024, "finance.fund.reason-required",
                    "请填写确认未扣款原因");
        } else {
            PurchaseValidation.paymentAttachmentIds(form.getAttachmentIds(), false);
        }
    }

    public static void receiptSave(PurchaseOrderReceiptVO form) {
        Assert.isNull(form, "purchase.receipt.form-required", "请提交收货验收资料");
        PurchaseValidation.id(form.getPurchaseOrderId());
        if (form.getVersion() != null) {
            PurchaseValidation.version(form.getVersion());
        }
        Assert.isNull(form.getReceivedDate(), "purchase.receipt.date-required", "请填写实际收货日期");
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Taipei"));
        Assert.isTrue(form.getReceivedDate().isAfter(today), "purchase.receipt.date-future", "实际收货日期不能晚于今日");
        PurchaseValidation.text(form.getRemark(), 1024);
        PurchaseValidation.attachmentIds(form.getAttachmentIds(), false);
        Assert.isEmpty(form.getItems(), "purchase.receipt.items-required", "请逐项填写全部采购明细的实收结果");
        BigDecimal maxQty = new BigDecimal("100000000000000");
        Set<Long> seen = new HashSet<>();
        for (PurchaseOrderReceiptItemVO item : form.getItems()) {
            Assert.isNull(item, "purchase.receipt.items-required", "验收明细不能为空");
            PurchaseValidation.id(item.getPurchaseItemId());
            boolean dup = !seen.add(item.getPurchaseItemId());
            Assert.isTrue(dup, "purchase.receipt.item-mismatch", "验收明细存在重复采购行");
            BigDecimal qty = item.getQuantity();
            boolean qtyInvalid = qty == null || qty.signum() < 0
                    || qty.compareTo(maxQty) >= 0
                    || qty.stripTrailingZeros().scale() > 6;
            Assert.isTrue(qtyInvalid, "purchase.receipt.quantity-invalid", "实收数量不能为负，最多六位小数");
            Assert.isNull(item.getQualityPassed(), "purchase.receipt.quality-required",
                    "请明确每项明细的规格及质量是否符合");
        }
    }

    public static void invoiceSave(PurchaseOrderInvoiceVO form) {
        Assert.isNull(form, "purchase.invoice.form-required", "请提交票据资料");
        PurchaseValidation.id(form.getPurchaseOrderId());
        if (form.getVersion() != null) {
            PurchaseValidation.version(form.getVersion());
        }
        PurchaseValidation.required(form.getInvoiceNumber(), 128, "purchase.invoice.number-required", "请填写票据原编号");
        Assert.isNull(form.getInvoiceDate(), "purchase.invoice.date-required", "请填写开票日期");
        PurchaseValidation.required(form.getCompanyName(), 256, "purchase.invoice.company-required", "请填写公司抬头");
        PurchaseValidation.required(form.getSupplierName(), 128, "purchase.invoice.supplier-required",
                "请填写票面供应商名称");
        PurchaseValidation.positiveAmount(form.getTotalAmount(), "purchase.invoice.total-mismatch",
                "票面全额必须大于 0，最多两位小数");
        PurchaseValidation.attachmentIds(form.getAttachmentIds(), true);
        Assert.isEmpty(form.getItems(), "purchase.invoice.items-required", "请逐项填写全部采购明细的票面信息");
        BigDecimal maxVal = new BigDecimal("100000000000000");
        Set<Long> seen = new HashSet<>();
        BigDecimal sum = BigDecimal.ZERO;
        for (PurchaseOrderInvoiceItemVO item : form.getItems()) {
            Assert.isNull(item, "purchase.invoice.items-required", "票据明细不能为空");
            PurchaseValidation.id(item.getPurchaseItemId());
            boolean dup = !seen.add(item.getPurchaseItemId());
            Assert.isTrue(dup, "purchase.invoice.item-mismatch", "票据明细存在重复采购行");
            BigDecimal qty = item.getQuantity();
            boolean qtyInvalid = qty == null || qty.signum() < 0
                    || qty.compareTo(maxVal) >= 0
                    || qty.stripTrailingZeros().scale() > 6;
            Assert.isTrue(qtyInvalid, "purchase.item.quantity-invalid", "票面数量不能为负，最多六位小数");
            BigDecimal price = item.getUnitPrice();
            boolean priceInvalid = price == null || price.signum() < 0
                    || price.compareTo(maxVal) >= 0
                    || price.stripTrailingZeros().scale() > 6;
            Assert.isTrue(priceInvalid, "purchase.item.price-invalid", "票面单价不能为负，最多六位小数");
            BigDecimal line = qty.multiply(price).setScale(2, java.math.RoundingMode.HALF_UP);
            sum = sum.add(line);
        }
        boolean totalMismatch = sum.compareTo(form.getTotalAmount()) != 0;
        Assert.isTrue(totalMismatch, "purchase.invoice.total-mismatch", "票面全额必须等于全部票据明细小计之和");
    }

    public static void invoiceCheck(PurchaseOrderInvoiceVO form) {
        Assert.isNull(form, "purchase.invoice.form-required", "请提交核票资料");
        PurchaseValidation.id(form.getId());
        PurchaseValidation.id(form.getPurchaseOrderId());
        PurchaseValidation.version(form.getVersion());
        if (Boolean.FALSE.equals(form.getHeaderMatched())) {
            PurchaseValidation.required(form.getDifferenceReason(), 1024, "purchase.invoice.check-reason-required",
                    "核对抬头或附件不符时请填写差异原因");
        } else {
            PurchaseValidation.text(form.getDifferenceReason(), 1024);
        }
    }

    private static void paymentAttachmentIds(List<Long> ids, boolean required) {
        if (required) {
            Assert.isEmpty(ids, "finance.fund.attachments-required", "请至少提交一份凭证");
        }
        if (ids == null) {
            return;
        }
        Set<Long> seen = new HashSet<>();
        for (Long id : ids) {
            boolean invalid = id == null || id <= 0 || !seen.add(id);
            Assert.isTrue(invalid, "finance.fund.attachment-invalid", "凭证附件无效或重复");
        }
    }

    public static void attachmentIds(List<Long> ids, boolean required) {
        if (required) {
            Assert.isEmpty(ids, "purchase.attachments-required", "请至少上传一份有效的采购凭证");
        }
        if (ids == null) {
            return;
        }
        Set<Long> seen = new HashSet<>();
        for (Long id : ids) {
            boolean invalid = id == null || id <= 0 || !seen.add(id);
            Assert.isTrue(invalid, "purchase.attachment-invalid", "采购凭证附件无效或重复");
        }
    }

    public static void positiveAmount(BigDecimal value, String code, String message) {
        boolean invalid = value == null || value.signum() <= 0
                || value.compareTo(CurrencyEnum.AMOUNT_UPPER_EXCLUSIVE) >= 0
                || value.stripTrailingZeros().scale() > 2;
        Assert.isTrue(invalid, code, message);
    }
}
