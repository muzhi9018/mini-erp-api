# F2 采购至付款后端接口联调说明

业务规则以设计仓库的[开发落地执行方案（F2 C1～C4）](../../../Design/mini-erp-design/docs/decisions/delivery-plan.md)、[采购与供应商主需求](../../../Design/mini-erp-design/docs/requirements/purchasing-management/purchase-supplier-management-plan.md)、[供应商档案](../../../Design/mini-erp-design/docs/requirements/purchasing-management/suppliers.md)、[采购单、审批与取消](../../../Design/mini-erp-design/docs/requirements/purchasing-management/purchase-orders.md)、[收货验收、核票与采购完成](../../../Design/mini-erp-design/docs/requirements/purchasing-management/purchase-fulfillment.md)、[采购报销](../../../Design/mini-erp-design/docs/requirements/finance-management/purchase-reimbursements.md)及[付款管理与供应商应付](../../../Design/mini-erp-design/docs/requirements/finance-management/payments.md)为准；存储与事务约束见[F2 采购至付款存储约定](purchase-storage.md)，公司资金记账复用[F1 公司资金接口联调](company-funds-api.md)。

本阶段基于 `docs/sql/v1.3.0.sql` 的最新 F2 12 张表落地 C1～C4 后端接口：报销使用独立的 `reimbursement_order`，统一付款使用 `payment_order`（直接保存 `purchaseOrderId`、`revisionId`、`paymentStage`），供应商应付不再有独立持久化实体，数据库不保留 `purchase_payable`、`purchase_payment`、`purchase_reimbursement`。后续 F3 订单入账、F4 人员发放（`PAYROLL`/`COMMISSION`）及 F5 订单赔付（`COMPENSATION`）已分别扩展接入，详见 [F3 契约](f3-completion-posting-api.md)、[F4 契约](f4-personnel-payout-api.md) 与 [F5 契约](f5-problem-compensation-api.md)。

## 1. 通用约定

- 所有接口使用 ERP 登录态，响应统一为 `JsonResult<T>`；失败读取 `message`（按请求语言返回国际化文案）。
- 分页接口统一使用 `pageNum`、`pageSize`（默认 `1`、`15`），返回 `IPage<T>`（读取 `data.records` 与 `data.total`）。
- 业务 ID 在前端保持字符串；金额币种固定为 `CNY`，小计与总额最多两位小数，单价最多六位小数；手工无 SKU 明细数量最多两位小数且单位选填，带入 SKU 明细数量精度由服务端按 `product_snapshot.quantity_scale` 校验，绝不由客户端指定精度。
- 业务日期（`businessDate`、`receivedDate`、`invoiceDate`、报销 `expenseDate`）为 `YYYY-MM-DD`，按 `Asia/Taipei` 自然日解释；时间戳（`advancedAt`、`occurredAt`）为带时区的 ISO-8601。
- 乐观锁版本 `version`（及 `revisionVersion`、`approvedRevisionVersion`、`transactionVersion`）在提交时必传；冲突时刷新最新数据重新核对，禁止静默覆盖版本重试。
- 人工提交幂等使用 `requestId`（UUID）+ 规范化内容 SHA-256 摘要，保存在 `purchase_change(create_user, request_id)`：同账号同 `requestId` 且内容一致返回原结果，内容不一致以 `purchase.request-conflict` 拒绝。
- 凭证上传先调用 `POST /attachment/upload`：
  - 垫付原件、报销补正凭证、收货验收凭证、采购票据凭证传 `model=PURCHASE_VOUCHER`；
  - 实际支付银行回单与真实退款凭证沿用 F1 的 `model=FUND_TRANSACTION_VOUCHER`。
  - 服务端校验文件上传成功及账号归属（更新同一单据时允许保留原已关联凭证），返回临时授权预览地址。

## 2. 权限与角色数据范围

### 2.1 权限码清单

报销接口统一使用 `/reimbursementOrder` 与 `finance-manager:reimbursement-order:*` 权限码，付款管理（含采购货款应付聚合视图 `/paymentOrder/payable/*`）统一使用 `/paymentOrder` 与 `finance-manager:payment-order:*` 权限码。

| 权限码 | 用途 | 角色约束 |
| --- | --- | --- |
| `purchase-manager:supplier:query` | 供应商列表、详情、选项与变更历史 | 按权限控制，不硬编码角色 |
| `purchase-manager:supplier:create` | 新增供应商档案 | 有权限即可操作（不限定角色） |
| `purchase-manager:supplier:update` | 修改供应商档案、预览及确认同步未付款单 | 有权限即可操作（不限定角色） |
| `purchase-manager:supplier:change-status` | 启用/停用供应商 | 有权限即可操作（不限定角色） |
| `purchase-manager:purchase-order:query` | 采购列表、详情、验收详情、票据详情与历史 | 财务/管理员看全部；采购人看本人；销售看本人订单关联采购 |
| `purchase-manager:purchase-order:create` | 采购选单、订单明细带入、新建草稿（`id` 为空）、新建直接提交（`id` 为空） | 选单与带入遵循当前角色订单可见范围；编辑已有采购单须用 `update` |
| `purchase-manager:purchase-order:update` | 编辑已有草稿（`id` 非空）、草稿提交/驳回补正（`id` 非空）、维护第三方单号、显式解除取消订单关联 | 本单采购人、财务或管理员；不可凭 `update` 新建采购或发起已审批变更 |
| `purchase-manager:purchase-order:review` | 采购首次审批/驳回、变更审批/驳回、已确认成本留痕更正 | 仅当前角色为财务/管理员/超级管理员 |
| `purchase-manager:purchase-order:change` | 已审批采购提交变更审批（仅接受此权限，不接受仅持 `update`） | 本单采购人、财务或管理员 |
| `purchase-manager:purchase-order:cancel` | 取消无实际业务的采购单 | 本单采购人、财务或管理员 |
| `purchase-manager:purchase-order:receipt` | 登记/更新收货验收及异常 | 本单采购人、财务或管理员 |
| `purchase-manager:purchase-order:invoice` | 登记/补正采购票据（采购与报销共用） | 本单采购人、财务或管理员 |
| `purchase-manager:purchase-order:invoice-check` | 财务核票及三单匹配 | 仅当前角色为财务/管理员/超级管理员 |
| `finance-manager:reimbursement-order:query` | 报销单列表、统计、详情 | 财务/管理员看全部；其他身份仅本人报销 |
| `finance-manager:reimbursement-order:supplement` | 补正垫付凭证 | 报销员工本人、财务或管理员 |
| `finance-manager:reimbursement-order:review` | 财务报销核对通过/驳回 | 仅当前角色为财务/管理员/超级管理员 |
| `finance-manager:payment-order:query` | 付款管理（「付款汇总」「员工报销」「采购货款/供应商应付」）列表、统计、详情、留痕 | 财务/管理员看全部；员工仅本人报销付款；其他按可读采购范围 |
| `finance-manager:payment-order:execute` | 执行实付、登记结果待核对、核实原交易成功/未扣款 | 仅当前角色为财务/管理员/超级管理员 |

### 2.2 敏感字段与跨模块隔离

- 同一账号兼任销售与财务时，按当前激活角色判定，绝不把财务权限合并到销售角色；销售发起后须切换到财务/管理员角色才能审批采购、核对报销、核票或执行付款。
- 敏感收款资料（`accountName`、`bankName`、`accountNo`）按收款对象严格隔离脱敏，采购详情、供应商应付、历史快照、订单历史与付款入口口径一致：
  - **供应商收款资料**：财务/管理员，或拥有 `supplier:query` / `payment-order:query` 时返回；其余角色自动裁剪为 `null`。
  - **员工个人收款资料**：**仅财务/管理员或员工本人**可见；拥有 `supplier:query` / 非财务 `payment-order:query` 均不会返回他人个人银行账户。脱敏不影响合法采购凭证预览。
- 付款入口范围隔离：仅持有 `finance-manager:reimbursement-order:query`（无 `payment-order:query`）时，调用 `/paymentOrder/list`、`/stat`、`/detail`、`/changes` 只返回/允许访问**本人**的员工报销付款单，不得访问供应商付款或他人员工付款。
- 付款单详情与报销详情中的资金流水 `balanceBefore`、`balanceAfter` 仍受 F1 `finance-manager:company-account:balance-query` 控制，无余额查询权限时返回 `null`。
- 越权查看他人采购单或他人销售订单统一返回不存在（`purchase.order.not-found` / `order.not-found`），不泄露记录存在性；关联订单销售查看他人发起的采购时可读，但发起修改/取消/验收/补票返回 403。

## 3. C1 供应商与采购审批接口

### 3.1 供应商档案（`/supplier`）

| 方法与路径 | 入参 | 返回 `data` | 说明 |
| --- | --- | --- | --- |
| `GET /supplier/list` | `name`、`contactName`、`contactPhone`、`accountName`、`bankName`、`accountNo`、`status`、分页 | `IPage<SupplierVO>` | 支持模糊搜索 |
| `GET /supplier/detail?id=` | `id` | `SupplierVO` | 详情含乐观锁 `version` |
| `GET /supplier/options` | 无 | `List<SupplierVO>` | 仅返回 `ENABLED` 供应商，按权限裁剪收款账号 |
| `POST /supplier/create` | `SupplierVO`（必填 `name`、`accountName`、`bankName`、`accountNo`，可选 `contactName`、`contactPhone`、`requestId`） | `SupplierVO` | 允许同名或同账号，保留账号前导零 |
| `POST /supplier/update/preview-sync` | `SupplierVO`（含 `id`、`version` 及拟修改字段） | `SupplierSyncPreviewVO` | 仅列有效、从未实付且无待核对结果的供应商付款单，目标字段 `paymentStage` |
| `POST /supplier/update` | `SupplierVO`（含 `id`、`version`、`syncUnpaidPayments`、`syncTargets`、`requestId`） | `SupplierVO` | 收款资料变化且存在未付款单时 `syncUnpaidPayments` 必填；选择 `syncUnpaidPayments=true` 时**必须**提交完整预览确认的 `syncTargets`（含每条 `paymentId` 与 `version`，缺失报 `purchase.supplier.sync-targets-required`，漂移报 `purchase.supplier.sync-list-changed`，并纳入 `requestId` 内容摘要）；支持显式清空 `contactName` / `contactPhone` |
| `POST /supplier/change/status` | `SupplierVO`（`id`、`version`、`status`） | `SupplierVO` | 停用仅阻止新采购/新换供应商，不影响在途采购与付款 |
| `GET /supplier/changes?supplierId=` | `supplierId`、分页 | `IPage<PurchaseChangeVO>` | 保留同步选择、涉及单号及前后快照 |

### 3.2 采购单、选单与唯一审批（`/purchaseOrder`）

| 方法与路径 | 入参 | 返回 `data` | 说明 |
| --- | --- | --- | --- |
| `GET /purchaseOrder/order/options` | `keyword`、`salespersonId`、`currency`、`status`、分页 | `IPage<PurchaseOrderOptionVO>` | 遵循当前角色订单范围；默认开放订单，含 `activePurchaseCount` |
| `GET /purchaseOrder/order/items?orderId=` | `orderId` | `List<PurchaseOrderSourceItemVO>` | 返回 SKU 快照 `quantityScale`（无 SKU 为 2），**不返回销售单价** |
| `POST /purchaseOrder/draft/save` | `PurchaseOrderVO` | `PurchaseOrderVO` | 新建（需 `create`）或编辑（需 `update`）草稿，不分配正式采购单号；关联/换绑销售订单按 ID 升序先锁销售订单再锁采购单，锁后复核归属与未完结/未取消状态 |
| `POST /purchaseOrder/submit` | `PurchaseOrderVO`（必填 `requestId`） | `PurchaseOrderVO` | 新建提交（需 `create`）、草稿提交或驳回补正（需 `update`）；关联/换绑同样按稳定锁序锁销售订单并复核归属与状态；首次提交按台北日期分配 `PO-YYYYMMDD-0001`（超 9999 自然扩位），驳回补正沿用原号 |
| `POST /purchaseOrder/approve` | `PurchaseOrderVO`（`id`、`revisionId`、`revisionVersion`，可选 `orderId`、`reviewComment`、`requestId`） | `PurchaseOrderVO` | 唯一业务审批（兼容首次审批与变更审批），同步递增主单 `version`；不创建独立应付实体；首次通过且有实垫时自动生成一张待核对 `reimbursement_order`；直付按约定生成 `payment_order`（`sourceType=PURCHASE`）。变更审批作废被金额/收款/条件变更替代的未实付旧供应商付款单并按新条件重生成（保留已实付）；仅供应商 ID/名称及明细来源、规格、数量实质未变时才承接验收，金额/单价亦未变时才承接核票；仅员工、垫付金额、费用日期或垫付凭证变化时重新核对报销 |
| `POST /purchaseOrder/reject` | `PurchaseOrderVO`（`id`、`revisionId`、`revisionVersion`、`rejectReason`，可选 `orderId`） | `PurchaseOrderVO` | 驳回首次提交或采购变更并递增主单 `version`；变更驳回后自动解除下游暂停 |
| `POST /purchaseOrder/externalNumber/update` | `PurchaseOrderVO`（`id`、`version`、`externalNumber`） | `PurchaseOrderVO` | 单独维护第三方单号，不触发重新审批，记录前后值 |
| `GET /purchaseOrder/list` | `PurchaseOrderVO` 筛选条件、分页 | `IPage<PurchaseOrderVO>` | 支持关键字、订单号、供应商、审批/验收/核票/核销状态、独立采购、创建时间筛选 |
| `GET /purchaseOrder/detail?id=` | `id` | `PurchaseOrderVO` | 返回完整版本历史、明细、附件、聚合 `payable`、报销 `reimbursement`（`ReimbursementOrderVO`）、统一付款 `payments`（`List<PaymentOrderVO>`）、验收、票据、成本与闭环阻断 |
| `GET /purchaseOrder/changes?purchaseOrderId=` | `purchaseOrderId`、分页 | `IPage<PurchaseChangeVO>` | 全链路操作历史 |

从订单详情审批时，打开弹窗再读取单张采购详情，确认 `orderId` 仍与页面订单一致，并使用 `openRevision.id` 和 `openRevision.version`。通过和驳回均可提交页面的 `orderId`，服务在锁内核对当前关联，已解除或不一致时返回 `purchase.order.version-conflict`。采购模块和旧客户端可省略该字段。审批须有 `purchase-manager:purchase-order:review` 且当前角色为财务、管理员或超级管理员。

首次或变更通过可填 `reviewComment`。原文最多 1024 个 Unicode 码点，不允许空字符。去除首尾空白后为空或未传时存为 `NULL`，幂等摘要与旧客户端一致。相同 `requestId` 更改意见或传入与原记录不符的订单 ID 会被拒绝。驳回仍须填 `rejectReason`。通过结果和详情从 `currentRevision.reviewComment`、`revisions[].reviewComment` 读取，历史从 `APPROVE`、`CHANGE_APPROVE` 的 `afterData.reviewComment` 读取，原变更原因仍在 `afterData.reason`。

## 4. C2 应付聚合、独立报销与统一付款接口

### 4.1 采购货款供应商应付聚合查询（`/paymentOrder/payable`）

供应商应付保留为财务查询业务，不落独立持久化表；查询主体从已审批采购单出发，关联当前批准版本、统一付款单及实际资金流水，未生成付款单的已审批采购也展示，并按 `purchase_order_id` 聚合付款计划与实际净额，避免多表直接关联重复累计。

| 方法与路径 | 入参 | 返回 `data` | 说明 |
| --- | --- | --- | --- |
| `GET /paymentOrder/payable/list` | `keyword`、`supplierId`、`supplierName`、`writeoffStatus`、分页 | `IPage<PurchasePayableVO>` | 对应付款管理「采购货款」页签；要求采购已有批准版本，已取消采购保留历史并标 `VOIDED`；使用 `finance-manager:payment-order:query` 权限 |
| `GET /paymentOrder/payable/stat` | 同 `list` 筛选条件 | `PurchasePayableStatVO` | 全量筛选口径统计应付总额、计划核销、实际核销、未核销、未结清/已结清/已作废笔数及供应商累计已收；使用 `finance-manager:payment-order:query` 权限 |
| `GET /paymentOrder/payable/detail` | `id` 或 `purchaseOrderId`（均传**采购单 ID**） | `PurchasePayableVO` | 返回账面全额、已安排、实际核销、未核销、供应商累计已收、`payments` 及仅含可执行供应商阶段的 `executableSupplierPayments`；使用 `finance-manager:payment-order:query` 权限 |

`PurchasePayableVO` 字段：`id`（等于 `purchaseOrderId`）、`purchaseOrderId`、`revisionId`、`payableNumber`（沿用 `AP-` 加采购单号）、`status`（`ACTIVE`/`VOIDED`）、`purchaseNumber`、`externalNumber`、`orderId`、`orderNumber`、`supplierId`、`supplierName`、`totalAmount`、`advanceAmount`、`directAmount`、`paymentTerm`、`depositAmount`、`invoiceRequired`、`plannedWriteoffAmount`、`paidAmount`、`unpaidAmount`、`companyReimbursedAmount`、`companyDirectPaidAmount`、`supplierCumulativeReceived`、`writeoffStatus`、`receiptStatus`、`invoiceStatus`、`hasPendingChange`、`hasUnknownPayment`、`payments`、`executableSupplierPayments`。关联付款使用统一 `PaymentOrderVO`，字段与 `/paymentOrder` 一致。

核销口径：

- `paidAmount`（有效核销）= 同采购全部统一付款单（报销 `REIMBURSEMENT` + 直付 `PURCHASE`）在 F1 公司资金流水链中 `POSTED` 金额求和取反；
- `unpaidAmount` = `totalAmount - paidAmount`（生成付款单只增加 `plannedWriteoffAmount`，绝不扣减 `unpaidAmount`）；
- `supplierCumulativeReceived` = 批准实垫额 + 公司已直付供应商净额（公司报销员工不重复计入供应商已收）；
- `plannedWriteoffAmount` = 同采购全部 `ACTIVE` 统一付款单金额合计，不得超过批准全额。

### 4.2 独立报销单（`/reimbursementOrder`）

报销是独立财务业务，当前唯一实现类型为采购报销（`reimbursementType=PURCHASE`）；模型保留来源、员工、金额、费用日期等通用字段以支持后续其他费用报销，本期不开放手工创建、差旅或办公报销。采购审批通过且有实际垫付时自动生成，报销单独立保存核对快照；员工、金额、费用日期取自批准版本（`sourceRevisionId`）。

| 方法与路径 | 入参/筛选 | 返回 `data` | 说明 |
| --- | --- | --- | --- |
| `GET /reimbursementOrder/list` | `keyword`（报销单号或采购单号）、`employeeId`、`status`、分页 | `IPage<ReimbursementOrderVO>` | 非财务员工仅查本人报销；保留历史作废记录 |
| `GET /reimbursementOrder/stat` | 同 `list` 筛选条件 | `ReimbursementOrderStatVO` | `totalAmount` 为非作废报销金额合计，`reimbursedAmount` 仅计实际支付净额，另含 `pendingCount`、`rejectedCount`、`totalCount` |
| `GET /reimbursementOrder/detail?id=` | `id` | `ReimbursementOrderVO` | 分别返回来源批准版本原始垫付凭证 `advanceAttachments`、补正凭证 `supplementAttachments`、关联员工付款单及实付流水 `transactions` |
| `POST /reimbursementOrder/supplement` | `id`、`version`、`attachmentIds`、可选 `requestId` | `ReimbursementOrderVO` | 追加补正凭证到 `reimbursement_order.id`，不覆盖审批原件；驳回态自动回到 `PENDING`，金额、员工、费用日期保持锁定 |
| `POST /reimbursementOrder/review/approve` | `id`、`version`、`accountName`、`bankName`、`accountNo`、可选 `requestId` | `ReimbursementOrderVO` | 核对来源采购、批准版本、员工、金额、费用日期与收款资料后生成/更新 `sourceType=REIMBURSEMENT` 的统一付款单（`purchaseOrderId`、`revisionId` 锁定，`paymentStage=null`），不等待收货或票据，不出账 |
| `POST /reimbursementOrder/review/reject` | `id`、`version`、`rejectReason` | `ReimbursementOrderVO` | 驳回并留存原因；只有待核对报销单可以通过、驳回或补正 |

`ReimbursementOrderVO` 继承 `ReimbursementOrder` 实体字段：`id`、`reimbursementNumber`、`reimbursementType`、`sourceType`、`sourceId`、`sourceRevisionId`、`employeeId`、`employeeName`、`amount`、`expenseDate`、`description`、`status`、`reviewedBy`、`reviewRoleCode`、`reviewedAt`、`rejectReason`、`version`；附加展示字段：`purchaseOrderId`、`purchaseNumber`、`orderId`、`orderNumber`、`advancedAt`、`paidAmount`、`unpaidAmount`、`hasPendingChange`、`hasUnknownPayment`、`paymentId`、`paymentNumber`、`paymentStatus`、`executionStatus`、`executable`、`accountName`、`bankName`、`accountNo`（按权限脱敏）、`advanceAttachments`、`supplementAttachments`、`attachmentIds`、`invoiceStatus`、`invoiceNumber`、`reviewerName`、`transactions`、`requestId`、`keyword`。

### 4.3 统一付款单（`/paymentOrder`）

统一付款主表 `payment_order` 直接保存付款单号、来源（`sourceType`/`sourceId`）、采购归属（`purchaseOrderId`/`revisionId`）、直付阶段（`paymentStage`）、金额、收款对象、收款资料快照、状态（`ACTIVE`/`VOIDED`）与乐观锁版本；不再维护 `purchase_payment` 关联表、`releasedAt` 或 `payableId`。来源枚举：`REIMBURSEMENT`（员工报销）、`PURCHASE`（采购直付）、`COMPENSATION`（F5 订单赔付，支持分笔，见 [F5 契约](f5-problem-compensation-api.md)）、`PAYROLL`（F4 销售工资，仅整单，见 [F4 契约](f4-personnel-payout-api.md)）、`COMMISSION`（F4 代理佣金，仅整单，见 [F4 契约](f4-personnel-payout-api.md)）；直付阶段枚举：`FULL` / `DEPOSIT` / `BALANCE`，已删除 `EMPLOYEE` 阶段，员工报销统一按 `sourceType=REIMBURSEMENT` 判断。

采购直付新生成的阶段付款单（如验收后的尾款）按产品 2026-12-19 确认口径使用供应商当前最新有效收款户名、银行及账号快照；金额、付款对象、批准版本及阶段保持不变。已生成单据仅在供应商保存时明确选择同步且尚未实付时更新，已付事实与历史回执不回溯修改。

| 方法与路径 | 入参/筛选 | 返回 `data` | 说明 |
| --- | --- | --- | --- |
| `GET /paymentOrder/list` | `tab`（`ALL`/`EMPLOYEE`/`SUPPLIER`）、`sourceType`、`sourceId`、`purchaseOrderId`、`revisionId`、`paymentStage`、`keyword`、`payeeName`、`payeeId`、`executionStatus`、分页 | `IPage<PaymentOrderVO>` | 以 `payment_order` 为主表的付款汇总；`tab=EMPLOYEE` 或 `sourceType=REIMBURSEMENT` 筛选员工报销，`tab=SUPPLIER` 或 `sourceType=PURCHASE` 筛选供应商直付；不再接受 `payableId`/`stage` |
| `GET /paymentOrder/stat` | 同 `list` 筛选条件 | `PaymentOrderStatVO` | 按全量筛选口径返回各执行状态笔数、当前可执行数量（含可继续分笔的部分已支付单）、员工/供应商可执行数量及锁定/实付/剩余金额 |
| `GET /paymentOrder/detail?id=` | `id` | `PaymentOrderVO` | 统一付款单详情，含 `purchaseOrderId`/`revisionId`/`paymentStage`、`transactions` 全部资金执行、待核对、失败、退回及冲正重记链 |
| `POST /paymentOrder/execute` | `PaymentOrderExecuteVO`（`paymentId`、`version`、`accountId`、`amount`、`occurredAt`、`attachmentIds`、`requestId`、可选 `remark`） | `PaymentOrderVO` | 执行支付，复用 F1 `IFundPostingService.postPayment`；付款流水 `source_detail_id=payment_order.id`、`source_number=payment_order.payment_number`。支持分笔、并发乐观锁、幂等及整笔回滚 |
| `POST /paymentOrder/unknown/record` | `PaymentOrderExecuteVO`（必填 `reason`，`attachmentIds` 可选） | `PaymentOrderVO` | 登记结果待核对，不扣余额，阻止重付、变更、取消及更正冲正 |
| `POST /paymentOrder/unknown/confirm-success` | `paymentId`、`version`、`transactionId`、`transactionVersion`、可选 `attachmentIds`、`requestId` | `PaymentOrderVO` | 锁内复核来源、阶段额度、应付未核销额及有效支付回单后按原交易补记一次 |
| `POST /paymentOrder/unknown/confirm-failed` | `paymentId`、`version`、`transactionId`、`transactionVersion`、`reason`、可选 `requestId` | `PaymentOrderVO` | 核实未扣款转 `FAILED` 后允许新执行 ID 重试 |
| `GET /paymentOrder/changes?paymentId=` | `paymentId`、分页 | `IPage<PurchaseChangeVO>` | 付款单操作与执行留痕 |

`PaymentOrderVO` 继承 `PaymentOrder` 实体字段：`id`、`paymentNumber`、`sourceType`、`sourceId`、`purchaseOrderId`、`revisionId`、`paymentStage`、`amount`、`payeeId`、`payeeName`、`accountName`、`bankName`、`accountNo`（按权限脱敏）、`status`、`version`；附加展示字段：`sourceNumber`、`sourceStatus`、`purchaseNumber`、`payableNumber`、`reimbursementNumber`、`orderId`、`orderNumber`、`netPaidAmount`、`remainingAmount`、`hasUnknownTransaction`、`hasPendingChange`、`executionStatus`、`executable`、`blockReason`、`latestTransactionId`、`latestExecutionId`、`transactions`、`tab`、`keyword`。已移除旧嵌套对象 `purchasePayment`、`payableId`、`stage`、`releasedAt`。

付款单作废只更新 `payment_order.status=VOIDED`，不维护 `released_at`；已付清付款单仍保持 `ACTIVE`，防止重复生成。不再提供旧 `/purchasePayment/*` 兼容路径，所有入口统一使用 `/paymentOrder/*`。

执行入口在同一事务内按全局锁顺序锁定销售订单、`purchase_order`（采购共同核销控制点）、有效 `reimbursement_order` 及该采购全部 `payment_order`（按 ID 升序）后校验当前批准版、来源报销单、报销员工、金额、核对状态、付款阶段、收款身份、当前有效计划额度、累计实际付款净额、重复生成/提交、采购变更与取消状态、结果待核对状态；每次实付不得超过本付款单剩余额度及采购未核销剩余，禁止信任客户端传入关联关系。

F1 资金退款与更正联动：

- 对采购付款产生的 `POSTED` 流水调用 F1 `/fundTransaction/refund`、`/fundTransaction/reverse`、`/fundTransaction/correct` 时，`PurchaseFundGuard`（已作为 `FundPostingServiceImpl` 必需构造依赖注入）会先按全局锁顺序锁定采购来源与 `payment_order`，校验无待审变更；其中冲正（`reverse`）与更正（`correct`）在采购存在 `UNKNOWN` 待核对记录时一律以 `purchase.payment.unknown-pending` 拒绝，更正调增金额时复核不得超出该付款阶段剩余额及采购应付未核销额；成功后自动递增 `payment_order.version` 并追加 `FUND_REFUND` / `FUND_REVERSE` / `FUND_CORRECT` 留痕，实付净额即时联动回写。

## 5. C3 收货验收、核票与订单侧汇总接口

### 5.1 收货验收（`/purchaseReceipt`）

| 方法与路径 | 入参 | 返回 `data` | 说明 |
| --- | --- | --- | --- |
| `GET /purchaseReceipt/detail?purchaseOrderId=` | `purchaseOrderId` | `PurchaseOrderReceiptVO` | 未登记返回 `null`（表示待收货） |
| `POST /purchaseReceipt/save` | `PurchaseOrderReceiptVO`（`purchaseOrderId`、更新时必填 `version`、`receivedDate`、全量 `items`、异常时必填 `remark`、可选 `attachmentIds`/`requestId`） | `PurchaseOrderReceiptVO` | 关联销售订单已完结时以 `purchase.order.sales-order-completed` 拒绝；任一行数量不符或 `qualityPassed=false` 存为 `EXCEPTION`（不记成本、不触发付款，且若当前票据为 `MATCHED` 自动降级回 `WAIT_RECEIPT` 并留痕）；全部相符为 `ACCEPTED`，自动触发三单重匹配、按约定生成尾款/验收后全款，并对未取消未完结关联订单按 `purchase_order_id` 单次归集一条 `sales_order_cost`（重复验收复用，不重复记成本） |

### 5.2 采购票据与核票（`/purchaseInvoice`）

| 方法与路径 | 入参 | 返回 `data` | 说明 |
| --- | --- | --- | --- |
| `GET /purchaseInvoice/detail?purchaseOrderId=` | `purchaseOrderId` | `PurchaseOrderInvoiceVO` | 未登记返回 `null`（表示待补票） |
| `POST /purchaseInvoice/save` | `PurchaseOrderInvoiceVO`（`purchaseOrderId`、更新时必填 `version`、`invoiceNumber`、`invoiceDate`、`companyName`、`supplierName`、`totalAmount`、非空 `attachmentIds`、全量 `items`） | `PurchaseOrderInvoiceVO` | 关联销售订单已完结时以 `purchase.order.sales-order-completed` 拒绝；校验票面全额等于明细小计之和；进入 `PENDING` 待核对（若曾为见票预付生成付款单，未重新核过前付款单同步失活不可执行），不重审已通过报销或改动实付 |
| `POST /purchaseInvoice/check` | `PurchaseOrderInvoiceVO`（**必填 `id`（当前票据记录 ID）**、`purchaseOrderId`、`version`、可选 `headerMatched`、`differenceReason`） | `PurchaseOrderInvoiceVO` | 关联销售订单已完结时拒绝；按 `id` + `version` 严格绑定当前批准版票据记录，旧页面携带已被变更替换的历史票据 ID 时以 `purchase.invoice.id-mismatch` 拒绝；财务核对并三单匹配：不一致为 `MISMATCH`，资料一致未验收为 `WAIT_RECEIPT`（先付见票条件在此放行），已验收通过为 `MATCHED`（验收后/尾款见票条件在此放行） |

### 5.3 订单侧采购汇总与完结门槛

| 方法与路径 | 入参 | 返回 `data` | 说明 |
| --- | --- | --- | --- |
| `GET /purchaseOrder/order/summary?orderId=` | `orderId` | `OrderPurchaseSummaryVO` | 按订单可见范围返回 `purchases`、数量与金额汇总、采购维度的 `completable` 和 `blockers`，不返回银行账号 |
| `GET /purchaseOrder/order/changes?orderId=` | `orderId`、分页 | `IPage<PurchaseChangeVO>` | 订单侧双向回查采购操作及解除关联轨迹 |

汇总金额均为 CNY。列表保留未编号草稿、待审批、已驳回及其他未闭环采购。已取消采购只作历史展示，已解除关联从 `order/changes` 回查，两者均不参与有效采购金额、数量及阻断。原订单已归集的历史来源成本仍保留在 `totalConfirmedCostAmount`。

| 位置 | 字段与口径 |
| --- | --- |
| 汇总 | `totalAmount` = `totalApprovedAmount`（仅当前批准总额）+ `totalUnapprovedAmount`（无批准版的预计总额）。原先用 `totalApprovedAmount` 展示全部金额的调用方改读 `totalAmount` |
| 汇总 | `totalPaidAmount` 为已实付净额，`totalFormalUnpaidAmount` 为逐张已批准采购的剩余未付之和 |
| 单行 | `createUser` 为采购创建人 ID，`purchaserName` 为创建时姓名快照。归属只辅助显示操作，服务仍校验权限 |
| 单行 | `revisionStatus`、`totalAmount`、`advanceAmount`（员工垫付）、`directAmount`（公司直付约定额）优先取批准版。变更待审时 `hasPendingChange=true`，拟变更金额不重复计入 |
| 单行 | `paidAmount` = `companyReimbursedAmount`（已付员工）+ `companyDirectPaidAmount`（已付供应商），按资金流水净额统计。`unpaidAmount` 为正式剩余未付。无批准版时这四项均为 0 |
| 单行 | `writeoffStatus`、`hasUnknownPayment`、`receiptStatus`、`invoiceStatus` 分别表示核销、结果待核对、验收和核票情况。`confirmedCostAmount` 是已归集成本，`closed` 为整单闭环标志 |

完结阻断门控（`PurchaseCompletionGate`）已作为 `SalesOrderCompletionServiceImpl` 必需构造依赖注入，预览与提交均在销售订单锁内按 ID 升序锁定关联采购复核，且 `SalesOrderMapper.selectFinanceVersion` 生成的 `previewVersion` 已完整覆盖关联 `purchase_order`、`purchase_order_revision`、`reimbursement_order`、`payment_order`（含 `purchase_order_id`/`revision_id`/`payment_stage`/收款快照/状态/版本）、`purchase_order_receipt`、`purchase_order_invoice` 与对应 `fund_transaction`（预览后换票重新核对或调整采购依据均会使旧 `previewVersion` 失效）：

- 无关联采购、独立采购及按规则取消的无业务采购均不阻断完结；
- 存在任一有效关联采购未满足以下全部条件时，以 `purchase.order.completion-blocked` 拒绝完结：已有批准版、无待审批变更、应付已结清（`unpaidAmount=0`）、无 `UNKNOWN` 付款、验收通过（`ACCEPTED`）、票据三单匹配完成（`MATCHED`）、来源成本已归集且金额与当前批准总额一致。

## 6. C4 采购变更、取消与解除关联接口

| 方法与路径 | 入参 | 返回 `data` | 说明 |
| --- | --- | --- | --- |
| `POST /purchaseOrder/change/submit` | `PurchaseOrderVO`（`id`、`approvedRevisionId`、`approvedRevisionVersion`、`changeReason`、`requestId` 及新版完整采购资料） | `PurchaseOrderVO` | 仅接受 `purchase-manager:purchase-order:change`；提交时递增主单 `version` 保护取消入口；校验实付保护（按净额校验总额/垫付/直付/订金/尾款下限；**只要发生过历史实付 `hasEverPosted` 即锁定对应员工、供应商及直付阶段结构，全额退回后亦不可更换对象或阶段**；无 `UNKNOWN` 付款；关联订单未完结）；待审期间暂停下游所有报销、付款、验收、核票及订单完结 |
| `POST /purchaseOrder/cancel` | `PurchaseOrderVO`（`id`、`version`、`cancelReason`） | `PurchaseOrderVO` | 锁内复核主单最新 `version`（审批、驳回或变更后旧版本一律拒绝）及各版无实际垫付、无公司实付、无 `UNKNOWN`、无收货验收记录、无来源成本且关联订单未完结；幂等终止未执行审批、作废未执行报销与付款待办（只更新 `payment_order.status=VOIDED`），无资金流水，排除订单完结检查 |
| `POST /purchaseOrder/unlinkOrder` | `PurchaseOrderVO`（`id`、`version`、可选 `remark`） | `PurchaseOrderVO` | 仅关联销售订单已 `CANCELLED` 时允许显式解除；置空主表 `order_id`，采购与原订单双向留痕，保留明细带入来源及快照（草稿或驳回单解除后继续提交时保留原带入来源与快照，禁止引入或复制历史未包含的订单明细）、既有实付及历史成本，不迁成本或改绑订单 |
| `POST /purchaseOrder/cost/reconcile` | `PurchaseOrderVO`（`id`、`costReconcileReason`） | `PurchaseOrderVO` | 采购变更导致批准总额与已确认 `sales_order_cost` 不一致时，由财务留痕更正至当前批准总额；必须同时满足当前仍关联未取消/未完结销售订单（已解除关联报 `purchase.cost.order-unlinked`）、成本归属当前关联订单（`purchase.cost.order-mismatch`）且当前批准版已验收通过（`purchase.cost.receipt-not-accepted`），更正后方可完结 |

## 7. 前端联调与配合清单

1. **权限与菜单配置**：权限编码本次未变化，继续按第 2.1 节授权；菜单/路由需将报销相关请求前缀由 `/purchaseReimbursement` 调整为 `/reimbursementOrder`，付款全部使用 `/paymentOrder`（移除旧 `/purchasePayment` 调用）。销售角色严禁直接授予 `review`、`invoice-check`、`execute`。
2. **文件上传模型**：采购垫付原件、报销补正凭证、验收凭证、票据附件统一使用 `model=PURCHASE_VOUCHER` 上传；出纳执行支付回单与退款凭证沿用 `model=FUND_TRANSACTION_VOUCHER`。
3. **供应商收款资料同步弹窗**：编辑供应商提交前如收款户名/银行/账号发生变化，先调用 `POST /supplier/update/preview-sync`；`affectedPayments` 项使用 `paymentStage` 标识阶段；当 `affectedPayments` 非空时弹窗展示旧/新资料及受影响单号，要求用户显式选择“同步修改”（`syncUnpaidPayments=true`，此时**必传**预览返回的完整 `syncTargets` 含 `paymentId` 与 `version`）或“仅修改供应商档案”（`syncUnpaidPayments=false`）；更新允许清空联系人与联系电话。
4. **采购明细精度与订单带入**：选单调用 `GET /purchaseOrder/order/options` 与 `GET /purchaseOrder/order/items`；SKU 带入行按服务端返回的 `quantityScale` 校验小数位，手工行最多 2 位小数且允许单位为空；不展示或带入订单销售单价。
5. **独立报销业务与字段**：报销列表/详情/补正/核对统一调用 `/reimbursementOrder/list|stat|detail|supplement|review/approve|review/reject`。报销金额字段为 `amount`，费用日期 `expenseDate`，来源采购 `sourceId`（采购单 ID），依据版本 `sourceRevisionId`；审批原件读取 `advanceAttachments`，补正凭证读取 `supplementAttachments`。财务核对通过时采集并核对员工收款户名、开户银行、账号（保留前导零）；「付款管理 › 员工报销」页签调用 `GET /paymentOrder/list?tab=EMPLOYEE`，「采购货款」调用 `/paymentOrder/payable/list`，从应付发起支付只展示 `executableSupplierPayments` 供明确选定阶段付款单。
6. **统一付款接口与字段迁移**：付款汇总、员工报销页签改用 `/paymentOrder/list?tab=ALL` / `?tab=EMPLOYEE`；详情、执行支付、结果待核对、确认成功/失败、付款记录回查及采购货款聚合查询统一调用 `/paymentOrder/*`（应付查询路径为 `/paymentOrder/payable/list|stat|detail`）。列表/详情直接读取 `purchaseOrderId`、`revisionId`、`paymentStage`（报销付款为 `null`）以及 `sourceType`、`sourceId`、`sourceNumber`、`sourceStatus`、`purchaseNumber`、`payableNumber`、`reimbursementNumber`；旧响应中的 `purchasePayment` 嵌套对象、`payableId`、`stage`、`releasedAt` 已移除。来源筛选值改为 `REIMBURSEMENT` / `PURCHASE`。页签角标与顶部统计调用 `/paymentOrder/stat`，采购货款统计调用 `/paymentOrder/payable/stat`。
7. **应付详情参数**：`GET /paymentOrder/payable/detail?id=` 的 `id` 即采购单 ID，也可传 `purchaseOrderId`（响应 `id` 与 `purchaseOrderId` 相同），响应 `payableNumber` 为 `AP-` 加采购单号；`payments` 为统一 `PaymentOrderVO` 列表。
8. **结果待核对、核票身份与并发提示**：遇到 `UNKNOWN` 付款时在付款单、应付及报销入口禁用「执行支付」，引导操作「核对原结果」（`/paymentOrder/unknown/confirm-success` 或 `/paymentOrder/unknown/confirm-failed`）；核票提交 `POST /purchaseInvoice/check` 必须同时携带当前票据的 `id` 与 `version`（收到 `purchase.invoice.id-mismatch` 或 `version-conflict` 时刷新最新票据重新核对）；所有写入提交携带页面当前 `version` 和单次生成的 UUID `requestId`，超时重试沿用同一 `requestId`，内容修改或版本冲突刷新后重新生成 `requestId`。
9. **订单详情与完结阻断**：订单详情接入 `GET /purchaseOrder/order/summary` 展示有效关联采购、三项进度、已确认成本及 `blockers`，当 `completable=false` 时直接提示各条阻断原因，并在历史变更区接入 `GET /purchaseOrder/order/changes` 展示解除关联轨迹。
10. **部署初始化检查**：启用验收归集成本前，须确保 `cost_item` 表存在唯一一条 `source = 'PURCHASE' AND status = 'ENABLED' AND is_deleted = false` 的系统项（「采购成本」）；部署最新 `v1.3.0.sql` / `schema.sql` 后不再存在 `purchase_payable`、`purchase_payment`、`purchase_reimbursement` 表。

## 11. F4 人员发放复用付款补充

`payment_order` 的 `PAYROLL`/`COMMISSION` 来源已由 F4 接入：来源发放单复核通过后生成唯一有效付款单，`purchase_order_id`/`revision_id`/`payment_stage` 为空，不写 `purchase_change`；人员来源仅允许整单全额一次支付，要求额外提交 `sourceVersion`，执行/待核对确认后写唯一 `PAID` 人员历史。`/paymentOrder/list|stat|detail` 新增 `PAYROLL`「员工薪资」与 `COMMISSION`「代理佣金」页签；`/paymentOrder/changes` 对采购来源仍返回采购历史（`recordType=PURCHASE`），对人员来源返回真实人员发放历史（`recordType` 为 `PAYROLL`/`COMMISSION`）。采购直付与员工报销的分笔、阶段、审批和核销规则不变。完整契约、权限码及字段说明见 [f4-personnel-payout-api.md](f4-personnel-payout-api.md)。
