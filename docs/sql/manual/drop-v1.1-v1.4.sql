-- 仅供手动重建。提交后将永久删除 public 下 v1.1.0 至 v1.4.0 的业务表及其数据，包括仍存在的旧名表。
-- 执行前请核对目标库并备份。保留 v1.0.0 基础表，遇到外部依赖时整批回滚。
BEGIN;

-- v1.4.0（2 张）
DROP TABLE IF EXISTS public.sales_order_posting_failure;
DROP TABLE IF EXISTS public.sales_order_completion_attachment;

-- v1.3.0（12 张）
DROP TABLE IF EXISTS public.purchase_change;
DROP TABLE IF EXISTS public.purchase_attachment;
DROP TABLE IF EXISTS public.purchase_order_invoice_item;
DROP TABLE IF EXISTS public.purchase_order_invoice;
DROP TABLE IF EXISTS public.purchase_order_receipt_item;
DROP TABLE IF EXISTS public.purchase_order_receipt;
DROP TABLE IF EXISTS public.payment_order;
DROP TABLE IF EXISTS public.reimbursement_order;
DROP TABLE IF EXISTS public.purchase_order_item;
DROP TABLE IF EXISTS public.purchase_order_revision;
DROP TABLE IF EXISTS public.purchase_order;
DROP TABLE IF EXISTS public.supplier;

-- v1.2.0（6 张）
DROP TABLE IF EXISTS public.company_account_reconciliation;
DROP TABLE IF EXISTS public.fund_transaction_attachment;
DROP TABLE IF EXISTS public.fund_transaction;
DROP TABLE IF EXISTS public.company_account_opening;
DROP TABLE IF EXISTS public.company_account_change;
DROP TABLE IF EXISTS public.company_account;

-- v1.1.0（27 张）
DROP TABLE IF EXISTS public.sales_order_change;
DROP TABLE IF EXISTS public.sales_order_completion;
DROP TABLE IF EXISTS public.sales_order_cost;
DROP TABLE IF EXISTS public.sales_order_payment_attachment;
DROP TABLE IF EXISTS public.sales_order_payment;
DROP TABLE IF EXISTS public.sales_order_item;
DROP TABLE IF EXISTS public.sales_order;
DROP TABLE IF EXISTS public.cost_item;
DROP TABLE IF EXISTS public.payment_account;
DROP TABLE IF EXISTS public.team_profile_change;
DROP TABLE IF EXISTS public.salesperson;
DROP TABLE IF EXISTS public.agent;
DROP TABLE IF EXISTS public.quotation_template_item;
DROP TABLE IF EXISTS public.quotation_template;
DROP TABLE IF EXISTS public.quotation_item;
DROP TABLE IF EXISTS public.quotation;
DROP TABLE IF EXISTS public.product_snapshot_image;
DROP TABLE IF EXISTS public.product_snapshot_spec;
DROP TABLE IF EXISTS public.product_snapshot;
DROP TABLE IF EXISTS public.product_sku_spec_value;
DROP TABLE IF EXISTS public.product_sku;
DROP TABLE IF EXISTS public.product_spec_value;
DROP TABLE IF EXISTS public.product_spec;
DROP TABLE IF EXISTS public.product_image;
DROP TABLE IF EXISTS public.product;
DROP TABLE IF EXISTS public.product_unit;
DROP TABLE IF EXISTS public.product_category;

-- 兼容改名前的销售订单及采购单从表。新旧表并存时两者都会删除。
DROP TABLE IF EXISTS public.order_posting_failure;
DROP TABLE IF EXISTS public.order_completion_attachment;
DROP TABLE IF EXISTS public.purchase_invoice_item;
DROP TABLE IF EXISTS public.purchase_invoice;
DROP TABLE IF EXISTS public.purchase_receipt_item;
DROP TABLE IF EXISTS public.purchase_receipt;
DROP TABLE IF EXISTS public.purchase_item;
DROP TABLE IF EXISTS public.purchase_revision;
DROP TABLE IF EXISTS public.order_completion;
DROP TABLE IF EXISTS public.order_cost;
DROP TABLE IF EXISTS public.order_payment_attachment;
DROP TABLE IF EXISTS public.order_payment;

COMMIT;
