# F2 采购至付款存储约定

对应[交付计划 C1～C4](../../../Design/mini-erp-design/docs/decisions/delivery-plan.md)、[采购与供应商](../../../Design/mini-erp-design/docs/requirements/purchasing-management/purchase-supplier-management-plan.md)、[采购报销](../../../Design/mini-erp-design/docs/requirements/finance-management/purchase-reimbursements.md)和[付款管理](../../../Design/mini-erp-design/docs/requirements/finance-management/payments.md)。本文约定数据库约束和后续 Service 的事务边界。

## 安装与升级

空库可直接使用 [schema.sql](sql/schema.sql)，也可按[版本顺序](order-storage.md#安装)重建。分版本建库时，[v1.1.0.sql](sql/v1.1.0.sql) 创建 `sales_order_cost` 表及其 `purchase_order_id` 唯一索引。[v1.3.0.sql](sql/v1.3.0.sql) 新增 F2 采购至付款共 12 张表：`supplier`、`purchase_order`、`purchase_order_revision`、`purchase_order_item`、独立报销表 `reimbursement_order`、统一付款表 `payment_order`、`purchase_order_receipt`、`purchase_order_receipt_item`、`purchase_order_invoice`、`purchase_order_invoice_item`、`purchase_attachment`、`purchase_change`。数据库不保留 `purchase_payable`、`purchase_payment`、`purchase_reimbursement` 表。

[v1.3.0.sql](sql/v1.3.0.sql) 创建 `purchase_order_revision` 时已包含可空的 `review_comment varchar(1024)`。旧库如缺少该列，需单独补列，无需回填。首次与变更审批通过时，意见随版本保存，同一事务写入 `purchase_change.after_data.reviewComment`，与变更原因和驳回原因分开。

保留已有 `sales_order_cost` 表时，v1.3.0 不会补建 `uk_sales_order_cost_purchase_source`。若缺少该索引，先用以下查询核实重复来源，处理后再按 v1.1.0 的定义补建索引。

```sql
SELECT purchase_order_id, count(*)
FROM sales_order_cost
WHERE purchase_order_id IS NOT NULL
GROUP BY purchase_order_id
HAVING count(*) > 1;
```

脚本不写业务数据。应用启动时由 `SystemDefaultDataRunner` 调用 `ICostItemService.initializeSystemPurchaseItem()` 自动初始化唯一、启用的系统采购成本项「采购成本」；全新库与升级库均在启动时补齐，已有项被停用或逻辑删除时恢复启用。若已存在同名启用人工成本项，启动会明确失败，须先人工核实处理，不按名称重分类历史成本。系统项不可通过普通配置编辑、停用或删除。启用验收归集前也可执行以下查询核对，应返回唯一一条启用且未删除的系统项。

```sql
SELECT id, name, status, is_deleted
FROM cost_item
WHERE source = 'PURCHASE';
```

## 表与关联

沿用 F0、F1 的逻辑关联。主键由应用生成。Service 在同一事务中核对所属采购、版本及状态，明细和附件随所属记录校验版本。下表中每个版本均指 `purchase_order_revision.id`，与乐观锁 `version` 分开。

| 表 | 关联与唯一性 |
| --- | --- |
| `supplier` | 名称、联系方式、收款户名、银行、文本账号和启停状态。允许同名同账号 |
| `purchase_order_revision`、`purchase_order_item` | 一个采购最多一个当前批准版和一个草稿或待审版。供应商快照、垫付、直付条件及独立明细随版保存 |
| `reimbursement_order` | 员工报销单独立业务表，保存报销单号、费用类别与来源业务及版本、报销员工、金额、费用日期、事由、核对状态及乐观锁版本。采购报销来源为采购单及批准版本，同一采购最多一张未作废报销单 |
| `payment_order` | 统一付款主表，保存付款单号、来源类型及来源 ID、采购单 ID、批准版本 ID、直付阶段、金额、收款对象与收款资料快照、状态及乐观锁版本。来源为 `REIMBURSEMENT`、`PURCHASE`、`COMPENSATION`、`PAYROLL`、`COMMISSION`；采购直付阶段为 `FULL`/`DEPOSIT`/`BALANCE`，报销付款阶段为空 |
| `purchase_order` | 稳定的采购 ID、正式号、第三方单号、创建人、可空销售订单 ID、取消信息及乐观锁版本；同时作为采购应付汇总与共同核销的并发控制点 |
| `purchase_order_receipt`、`purchase_order_receipt_item` | 每版一份收货记录，逐行保存实收及规格质量结果。无记录为待收货 |
| `purchase_order_invoice`、`purchase_order_invoice_item` | 每版一份票据，逐行独立保存票面数量、单价和小计。无记录为待补票，采购和报销共用 |
| `purchase_attachment` | 垫付原件关联审批版本，补正关联报销单，验收与票据分别关联各自记录。回单沿用 F1 |
| `purchase_change` | 按对象及乐观锁版本追加角色、操作、前后快照与请求键。按采购和销售订单双向回查 |

## 审批、变更与历史

应用校验收款资料非空白、变更及取消原因、审批字段组合、异常和差异说明。数据库保留关键状态、金额边界、实垫员工及发生时间、有效记录唯一性。

- 采购人取 `purchase_order.create_user`，维护人不改变归属。持久化草稿按完整采购资料保存，未填齐的表单暂存在客户端。首次提交按台北业务日串行取号，含已取消单，流水超过 9999 自然扩位。驳回保留旧版，补正沿用采购 ID 和正式号。第三方单号单独更新主表及历史。
- 无 SKU 的数量最多两位。带入 SKU 时按原 `sales_order_item.snapshot_id` 取 `product_snapshot.quantity_scale`，不得由客户端指定精度。单价沿用商品及订单的六位上限，小计逐行四舍五入到分。提交前校验原始精度、至少一行、总额等于小计之和、有实垫时凭证齐全。固定 CNY，直付额由总额减实垫计算。数据库校验订金非负且不超过直付额。提交分期采购时由应用进一步校验订金大于零且小于直付额，保证留有尾款。
- 首次通过不创建单独应付实体，采购货款按已审批采购单与当前批准版本聚合展示；审批通过且有实际垫付时自动生成一张待核对的 `reimbursement_order`（`reimbursement_type=PURCHASE`、`source_type=PURCHASE`、`source_id=purchase_order.id`、`source_revision_id=approved_revision.id`），员工、金额、费用日期取自批准版本并独立保存核对快照。变更用 `previous_revision_id` 引用当前批准版。待审期间暂停下游，驳回后继续原版。通过时先将原版置为 `SUPERSEDED`，再批准新版。未执行且被替代的付款单在同一事务将 `payment_order.status` 置为 `VOIDED`，不维护其他释放字段；已支付、部分支付及结果待核对的付款单不得作废。有实付的原单保留身份、回单与阶段顺序，调整额度不得低于各阶段净额。只有员工、实垫金额、费用日期或垫付凭证改变才重新核对报销，补正追加在 `reimbursement_order.id` 下，不覆盖原审批凭证。
- 供应商停用仅限制新选。修改收款资料时锁定供应商和受影响付款，重新核对列表与版本。按确认结果只同步有效、从未实付且无待核对结果的供应商付款。记录选择、涉及单号和前后值，禁止覆盖部分已付、已付及结果待核对的资料。
- 人工请求先鉴权，再按 `(create_user, request_id)` 回查主操作，摘要不同拒绝。一次提交只在主记录保存键，其余对象各写一条历史。操作快照含明细、附件 ID、结果及关联单号，历史凭证仍按原业务权限读取。敏感收款资料按对象授权返回。数据库回滚后单独记录失败原因与重试结果，不占用成功请求键。

## 核销与 F1 资金

员工报销核对通过生成 `payment_order`（`source_type=REIMBURSEMENT`、`source_id=reimbursement_order.id`、`purchase_order_id=来源采购单ID`、`revision_id=对应批准版本ID`、`payment_stage=NULL`），无需先验收或到票。直付按约定生成 `payment_order`（`source_type=PURCHASE`、`source_id=purchase_order.id`、`purchase_order_id=purchase_order.id`、`revision_id=对应批准版本ID`、`payment_stage=FULL`/`DEPOSIT`/`BALANCE`）。非采购报销未来允许 `purchase_order_id`、`revision_id`、`payment_stage` 全部为空。先付款及订金在审批后满足时间条件，后付全款及尾款须验收通过。约定须票时仅约束全款或尾款，预付可用 `WAIT_RECEIPT`。核对员工和收款资料后把收款快照写入 `payment_order`。生成仅占计划额度。

1. 需要销售订单锁时先锁订单，再锁 `purchase_order` 作为采购共同核销控制点，再锁有效 `reimbursement_order` 及该采购全部 `payment_order`（按 ID 升序），涉及资金账户时再按 F1 顺序锁账户。移除对已删除应付表的行锁依赖。所有入口复用同一 `payment_order`。复核当前身份、版本、批准资料、报销来源与核对状态、收款对象、来源、阶段条件和原交易结果。同一采购所有有效付款计划累计不超批准全额，本次实付不超付款单剩余及采购未核销剩余。
2. 复用 [F1 统一记账](company-funds-api.md#8-统一资金记账能力与后续接入点)。每次分笔执行分配一个独立执行 ID 给 `fund_transaction.source_id`，类型为 `PAYMENT`，`source_detail_id` 为 `payment_order.id`，`source_number` 为 `payment_order.payment_number`。按 F1 顺序锁账户，凭证、记账和付款历史同事务提交。把执行 ID 和资金记录 ID 写入付款历史，超时回查原执行。
3. `UNKNOWN` 保留原交易并阻止重付、变更和取消。确认成功按原记录补记一次，确认未扣款转 `FAILED` 后才能用新执行 ID 重试。退款及更正入口也须先锁采购来源并复核额度，不能只更新账户。
4. 按付款单号和 ID 找到原执行，沿 `original_transaction_id` 纳入真实退回、冲正、重记链。只对 `POSTED` 有符号金额求和后取反得到实付净额。采购货款聚合、报销、付款进度共用该结果，不维护多份已付余额。供应商累计已收只加员工实垫和公司直付；付款单已付清仍保持 `ACTIVE`，防止重复生成。

例如批准 100 元，报销 30、订金 20、尾款 50 均已生成时，未核销仍为 100。三笔依次实际支付后，未核销依次为 70、50、0，供应商累计已收为 100。

## 验收、核票与订单检查

- 逐项核对当前版本的明细归属和覆盖范围。实收短少、超收或质量异常可记录，须说明，处理后更新原验收并留痕。核票检查附件、编号、日期、公司抬头、供应商、逐行数量与单价、票面全额和小计合计。采购人登记后待财务核对，资料一致但未验收为 `WAIT_RECEIPT`，有差异为 `MISMATCH`，验收通过再比对为 `MATCHED`。变更影响匹配依据时重新跟进，原版记录保留。依据不变时按新明细对应关系承接原核对结果并留痕。
- 验收通过时锁定关联销售订单，确认未取消且未完结后，按采购 ID 归集一条全额 `sales_order_cost`。重复验收复用同源成本。若变更后金额与已确认成本不符，阻止完结并走留痕更正。独立采购、已解除关联或原订单已取消时不新增成本。
- 销售订单取消不撤销采购。显式解除时将主表 `order_id` 置空，历史 `order_id` 保存原订单，保留带入明细、成本及资金来源。取消采购须在锁内复核各版实际垫付、公司实付、待核对交易、收货验收、来源成本和订单完结状态。任一存在即拒绝。允许时保留取消前快照并终止未执行待办，不生成冲账。
- F3 按 `order_id` 查询未取消的全部关联采购。每张都须有批准版、无待审变更、有效应付已结清、无待核对实付、验收通过、票据匹配且来源成本已确认。缺记录不能当作已完成。无关联采购时跳过采购检查。完结提交需重新锁定并核实，预览版本覆盖上述依据。
