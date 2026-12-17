# 订单与财务接口联调

业务规则以设计仓库的[订单功能需求与交互规划](../../../Design/mini-erp-design/docs/requirements/sales-management/order-management-plan.md)和[订单创建到完结](../../../Design/mini-erp-design/docs/workflows/order-to-completion.md)为准；表结构见[订单存储约定](order-storage.md)。本文定义后端 HTTP 契约、权限和实现口径。

所有接口使用 ERP 登录态，响应统一为 `JsonResult<T>`，先检查 `success`，失败提示读取 `message`。列表参数为 `pageNum`、`pageSize`，默认分别为 `1`、`15`，分页数据读取 `data.records`。业务 ID 在 JavaScript 中保持字符串，金额、数量为 JSON 数值。

## 1. 权限

通过现有菜单和角色权限配置下列权限。建表脚本不初始化权限。

| 权限码 | 含义 |
| --- | --- |
| `sales-manager:sales-order:cancel` | 取消范围内的未完结订单 |
| `sales-manager:sales-order:update` | 维护订单和商品行备注 |
| `sales-manager:sales-order:create` | 创建订单、报价转单、订单选品 |
| `sales-manager:sales-order:query` | 查询本人所属订单 |
| `sales-manager:sales-order:query-all` | 查询全部订单，财务操作订单时也需要 |
| `sales-manager:sales-order:payment-create` | 为本人订单录入收款，提交后待审核 |
| `finance-manager:sales-order-payment:create` | 财务录入收款，保存即生效，限当前财务或管理员身份 |
| `finance-manager:sales-order-payment:query` | 收款审核列表与单笔收款详情 |
| `finance-manager:sales-order-payment:review` | 收款通过、驳回 |
| `finance-manager:payment-account:query/create/update/status` | 收款账户查询、新增、编辑、启停 |
| `finance-manager:cost-item:query/create/update/status` | 成本项查询、新增、编辑、启停 |
| `finance-manager:sales-order-cost:query` | 查看订单成本、利润及已保存的完结记录 |
| `finance-manager:sales-order-cost:create` | 维护订单人工成本 |
| `finance-manager:sales-order-completion:create` | 完结预览与财务完结 |

销售以本人 `salesperson_id`、代理以建单时的 `agent_id` 限定范围，均使用 `sales-manager:sales-order:query`，可读取范围内的成本及完结结果。代理仅可读订单及商品行历史，无权读取逐笔收款、凭证或执行写操作。财务审核、成本、完结权限不自动获得订单读取范围，需另行授予 `sales-manager:sales-order:query-all`。

## 2. 订单接口

建单、报价转单、首次登记收款及驳回补正都必须传 `requestId`（UUID）。一次独立提交使用一个新值，超时重试保持提交内容和标识一致。相同账号在同一类单据中重试返回原单据，不重复执行。内容冲突时拒绝。

| 方法与路径 | 入参 | 返回的 `data` | 权限 |
| --- | --- | --- | --- |
| `GET /salesOrder/sku/options` | `ProductQueryVO`（分类、名称、SKU 关键词）及分页 | `IPage<ProductOptionVO>` | 订单创建 |
| `GET /salesOrder/ownership` | 无 | 当前销售、有效代理及比例和版本，保存时重新核对 | 订单创建 |
| `POST /salesOrder/remark` | `id`、`version`、可选 `remark` 及 `items: [{id, remark}]` | 更新后订单，实际变化的备注共用一次版本递增 | 订单维护 |
| `POST /salesOrder/cancel` | `id`、`version`、非空 `cancelReason`（最多 1024 字符） | 已取消订单，重复取消返回原结果 | 订单取消 |
| `GET /salesOrder/changes` | `orderId`、分页 | `IPage<SalesOrderChangeVO>`，按时间及 ID 倒序，收款快照含历史凭证 | 本人查询或全部查询 |
| `POST /salesOrder/create` | `SalesOrderVO` | 已保存的完整订单，含正式单号 | 订单创建 |
| `GET /salesOrder/list` | `SalesOrderVO` 筛选字段、分页 | `IPage<SalesOrderVO>`，不含 `items`，附收款合计 | 本人查询或全部查询 |
| `GET /salesOrder/detail?id=…` | 订单 ID | 主表字段、`items`、收款合计 | 本人查询或全部查询 |

选品复用商品选品接口：只返回启用商品和 SKU，允许零库存、缺参考售价和参考币种与本单不一致，由前端提示人工填写成交价。选项字段沿用 `ProductOptionVO`。

### 新建

订单来源由服务端判断：提交 `quotationId` 为报价转单，否则为直接建单。`source`、单号、归属、比例、快照、成交金额、状态和审计字段都不能由请求覆盖。

直接建单示例：

```json
{
  "requestId": "9a5de636-690b-4f92-83c6-148491ac7301",
  "paymentMethod": "DEPOSIT_BALANCE",
  "currency": "TWD",
  "invoiceType": "TAX_RATE",
  "taxRate": 5,
  "customerName": "演示客户",
  "contactName": "王女士",
  "contactPhone": "0900-000-000",
  "shippingRecipient": "王女士",
  "shippingPhone": "0900-000-000",
  "shippingAddress": "台北市演示路 1 号",
  "remark": "交期另行确认",
  "items": [
    {
      "skuId": "2193456789012345678",
      "productVersion": 0,
      "skuVersion": 0,
      "quantity": 2,
      "unitPrice": 139.00,
      "remark": "依客户要求贴标签"
    },
    {
      "productName": "现场安装服务",
      "specification": "含基础安装",
      "unitName": "次",
      "quantity": 1,
      "unitPrice": 80.00
    }
  ]
}
```

- 客户名称选填；联系人、联系电话、收货人、收货电话、收货地址选填，最多 64/64/512 字符。备注最多 1024 字符。
- 整单币种只允许 `CNY`、`TWD`，所有行沿用；不自动换汇。
- 系统 SKU 行必须提交 `skuId`、`productVersion`、`skuVersion`，保存时冻结当前版本快照；数量精度按快照校验。手动录入行必须填写商品名称，规格和单位选填，不创建商品档案。
- 每行数量大于 0，最多 14 位整数、6 位小数；成交单价必填、非负，最多 14 位整数、6 位小数。行金额按精确十进制四舍五入至两位后求和。直接建单不保存行优惠。
- `paymentMethod`：`DEPOSIT_BALANCE` 订金加尾款、`FULL` 全款、`CASH_ON_DELIVERY` 货到付款。
- `invoiceType`：`NONE` 不开票（税金为 0，不能提交税金点或非零税额）、`TAX_RATE` 按税金点（`taxRate` 为百分数，0～100，最多两位小数，服务端计算税额）、`TAX_AMOUNT` 直接税额（`taxAmount` 非负，最多两位小数）。

报价转单示例：

```json
{
  "requestId": "9a5de636-690b-4f92-83c6-148491ac7302",
  "quotationId": "2193456789012345678",
  "quotationVersion": 3,
  "paymentMethod": "FULL",
  "invoiceType": "NONE",
  "customerName": "演示客户",
  "shippingRecipient": "王女士",
  "shippingAddress": "台北市演示路 1 号"
}
```

转单只读取当前账号名下、未生成订单且版本一致的报价；商品行、快照、数量、单价、行优惠、整单优惠及最终报价金额按报价保存值承接，币种取原报价，请求中的 `items`、`currency`、`totalAmount` 被忽略。客户名称、联系人和联系电话、收货地址、备注未提交时沿用原报价，收货人、收货电话及付款、开票信息按本次填写保存。保存成功后报价标记为已生成订单并锁定修改、删除；失败或并发重复提交不会留下半张订单。

同一张报价最多生成一张订单（唯一索引兜底）。重复提交按「该报价已生成订单」处理。订单明细保留行原价、行折扣或行优惠后金额及行成交额；整单优惠不单独落库，`totalAmount` 直接取原最终报价金额，因此行成交额之和可能高于订单总售价。

### 单号与状态

- 单号格式 `SO-<年><MM><DD>-<流水>`，取 `Asia/Taipei` 当天；CNY 用公历年，TWD 用民国年；两种币种共用每日流水，从 `001` 开始，`999` 后为 `1000`。
- 创建后状态为 `RECEIVING`；`订单应收 = 总售价 + 税金` 为 0 时直接 `PENDING_COMPLETION`。
- 同币种已生效收款达到或超过应收时自动转 `PENDING_COMPLETION`；财务完结后为 `COMPLETED`。待审核与已驳回不计入。
- 订单及商品行只允许改备注。省略订单备注时保留，传空字符串清空。仅提交要改的商品行，行备注传空可清空。已完结、已取消仍可维护备注。
- 取消后为 `CANCELLED`，原收款统一为 `VOIDED`，保留 `statusBeforeVoid`、审核事实和凭证。订单返回 `confirmedBeforeCancel`，与当前生效合计分开。取消不退款、不解锁报价、不复用编号。

### 列表与详情

`GET /salesOrder/list` 筛选字段：`orderNumber`、`customerName`（分别匹配文本子串，同时填写时取交集，忽略大小写和首尾空白）、`status`、`currency`、`paymentMethod`、`salespersonId`、`agentId`、`createdFrom`、`createdTo`（台北创建日期，支持单边，包含起止当天）。按创建时间倒序。

返回每条补充：

| 字段 | 含义 |
| --- | --- |
| `receivableAmount` | 订单应收，等于总售价加税金 |
| `effectivePaymentAmount` | 已生效收款合计（订单币种） |
| `pendingPaymentAmount` | 待审核收款合计 |

`GET /salesOrder/detail` 返回主表业务字段和 `items`。系统商品行通过 `snapshot` 返回冻结的 `ProductSnapshotVO`（名称、规格、单位、图片，`skuId` 取快照来源 SKU），手动录入行使用行上的 `productName`、`specification`、`unitName`。成交金额、快照和历史名称不随当前商品资料变化。详情另补 `creatorName`（实际创建账号）和 `quotationNumber`（报价转入时的正式报价单号）。

## 3. 收款接口

| 方法与路径 | 入参 | 返回的 `data` | 权限 |
| --- | --- | --- | --- |
| `GET /orderPayment/list?orderId=…` | 订单 ID、分页 | `IPage<SalesOrderPaymentVO>` | 订单读取或收款审核查询 |
| `GET /orderPayment/review/page` | `orderNumber`、`customerName`、`recorderName`、`status`、分页 | `IPage<SalesOrderPaymentVO>` | 收款审核查询 |
| `GET /orderPayment/detail?id=…` | 收款 ID | `SalesOrderPaymentVO`，含凭证附件 | 订单读取或收款审核查询 |
| `POST /orderPayment/update` | 原登记字段和 `id`、`version`，无需 `requestId`，分类不可变 | 修改后的待审收款，凭证按提交顺序替换 | 销售或财务录入 |
| `POST /orderPayment/create` | `SalesOrderPaymentVO` | 保存后的收款 | 销售或财务录入 |
| `POST /orderPayment/approve` | `{id, version}` | 审核通过的收款 | 收款审核 |
| `POST /orderPayment/reject` | `{id, version, rejectReason}` | 已驳回的收款 | 收款审核 |

录入示例：

```json
{
  "requestId": "9a5de636-690b-4f92-83c6-148491ac7303",
  "orderId": "2193456789012345678",
  "category": "BALANCE",
  "amount": 500.00,
  "paidAt": "2026-12-03T10:00:00+08:00",
  "paymentAccountId": "2193456789012345679",
  "attachmentIds": ["2193456789012345680"],
  "remark": "尾款到账",
  "previousPaymentId": null
}
```

- 来源与初始状态由后端判断：财务或管理员角色具备 `finance-manager:sales-order-payment:create` 时按财务直接录入并立即生效；否则按销售录入，状态 `PENDING`。销售只能为本人所属订单录入。
- `category` 必须匹配付款方式：订金加尾款用 `DEPOSIT` / `BALANCE`；全款用 `FULL`；货到付款用 `CASH_ON_DELIVERY`。
- 金额大于 0、最多两位小数，币种固定为订单币种。`paidAt` 省略时取当前时间。
- 每笔必须选择启用账户，并提交至少一份由当前登录账号上传成功的凭证附件；上传接口为 `POST /attachment/upload`，`model` 传 `ORDER_PAYMENT_VOUCHER`，返回的附件 ID 用于 `attachmentIds`。
- 收款记录保存账户标题、账号、户名、银行、分行快照；账户之后改名或停用不改写历史。
- 补正：销售对本人被驳回的收款重新提交时传 `previousPaymentId`，新记录仍为 `PENDING`，被驳回记录只能补正一次；财务不能使用补正链。
- 审核通过和驳回均须回传打开审核页时该笔收款的 `version`，初始值 0 有效。版本冲突时重新加载收款详情并核对，禁止自动替换版本后重试。订单与收款各自使用独立的整数版本，完结预览仍使用字符串 `previewVersion`。
- 审核通过只累计一次；驳回必须填写 `rejectReason`（最多 512 字符）。订单已完结后不能新增收款或通过、驳回待审核收款。

返回字段在收款表字段外补充：`orderNumber`、`customerName`、`orderStatus`、`orderCurrency`、`recorderName`、`reviewerName`、`attachments`（`AttachmentVO` 列表，含 `previewUrl`）。`status`：`PENDING` / `EFFECTIVE` / `REJECTED`；`source`：`SALESPERSON` / `FINANCE`。

## 4. 收款账户接口

| 方法与路径 | 入参 | 返回的 `data` | 权限 |
| --- | --- | --- | --- |
| `GET /paymentAccount/options` | 无 | 启用账户列表 | 账户查询、销售或财务录入收款 |
| `GET /paymentAccount/list` | `title`、`accountNo`、`accountName`、`status`、分页 | `IPage<PaymentAccountVO>` | 账户查询 |
| `POST /paymentAccount/create` | 账户资料 | 新账户 | 账户新增 |
| `POST /paymentAccount/update` | 账户资料 + `id`、`version` | 更新后的账户 | 账户编辑 |
| `POST /paymentAccount/change/status` | `id`、`version`、`status` | 更新后的账户 | 账户启停 |

必填：`title` 128、`accountNo` 64、`accountName` 128、`bankName` 128；`bankCode` 32、`branchName` 128 选填。账号和银行代码按文本保存并保留前导零。列表三个文本条件各自模糊匹配，账号使用文本匹配。新增状态固定 `ENABLED`、版本为 0；编辑与启停校验期望版本，成功后版本递增。停用后不能用于新收款，历史收款快照不变。不提供删除。

## 5. 成本项与订单成本接口

| 方法与路径 | 入参 | 返回的 `data` | 权限 |
| --- | --- | --- | --- |
| `GET /costItem/options` | 无 | 启用的人工成本项 | 成本项查询或订单成本维护 |
| `GET /costItem/list` | `name`、`status`、`source`、分页 | `IPage<CostItemVO>` | 成本项查询 |
| `POST /costItem/create` | `name`、`description` | 新成本项 | 成本项新增 |
| `POST /costItem/update` | `id`、`version`、`name`、`description` | 更新后的成本项 | 成本项编辑 |
| `POST /costItem/change/status` | `id`、`version`、`status` | 更新后的成本项 | 成本项启停 |
| `GET /orderCost/list?orderId=…` | 订单 ID | `List<SalesOrderCostVO>` | 成本与利润查看 |
| `POST /orderCost/create` | `orderId`、`costItemId`、`amount`、`occurredAt`、`remark` | 新成本记录 | 订单成本维护 |

成本项名称必填、去除首尾空白，启用范围内不重名；`source` 为 `MANUAL` 或系统 `PURCHASE`。系统采购成本项需在[启用采购归集前初始化](purchase-storage.md#安装与升级)，不能通过普通配置编辑、停用或删除。停用成本项后不再供新增选择，历史记录保留名称快照。

订单成本只能选择启用的人工成本项，金额固定 CNY、大于 0、最多两位小数，同一成本项允许多条记录。`occurredAt` 省略时取当前时间，备注最多 1024 字符。订单已完结后不能增加成本。列表另补 `creatorName` 录入人显示名称。

## 6. 财务完结接口

| 方法与路径 | 入参 | 返回的 `data` | 权限 |
| --- | --- | --- | --- |
| `GET /orderCompletion/detail?orderId=…` | 订单 ID | `SalesOrderCompletionVO`，未完结时为 `null` | 成本与利润查看 |
| `POST /orderCompletion/preview` | `orderId`、`settlementAmount`、`referenceRate` | 计算的成本、汇率来源、利润和差异 | 财务完结 |
| `POST /orderCompletion/complete` | 原结算输入及预览返回的 `previewVersion` | 已保存的完结记录 | 财务完结 |

- 只有 `PENDING_COMPLETION` 订单可预览或提交完结；两者均在订单行锁内读取成本及收款。预览返回 `previewVersion`，正式提交必须原样回传并携带原结算输入；预览后成本或收款新增、审核或修改时，提交以 `order.completion.preview-changed` 国际化提示拒绝（提示仍从 `JsonResult.message` 读取），须重新预览、展示最新差异并由用户确认后再提交。缺少有效预览版本以 `order.completion.preview-required` 国际化提示拒绝。提交失败保留原状态。
- `settlementAmount` 为不含税 CNY 结算金额，必填、允许 0、非负、最多两位小数，不由收款金额自动换算。
- `referenceRate` 选填，方向为「1 单位订单售价币种 = 多少 CNY」，必须为正数、最多六位小数。填写时来源为 `MANUAL`；留空且总售价大于 0 时按 `结算金额 ÷ 总售价` 推导六位小数，来源 `DERIVED`；总售价为 0 或推导结果不为正时来源 `NOT_APPLICABLE` 且不保存汇率。
- `采购成本合计` 取来源 `PURCHASE` 的成本之和，`其他成本合计` 取其余成本之和；`总成本 = 采购成本 + 其他成本`；`利润 = 结算金额 - 总成本`，允许为负。税金不进入结算收入，也不再作为成本扣除。
- 返回在完结表字段外补充 `referenceDifferenceAmount`：按参考汇率折算订单总售价后的 CNY 金额与结算金额的差异，用于核对，不覆盖任何输入。`creatorName` 为完结人显示名称。
- 完结成功后订单改为 `COMPLETED`，并禁止再增加采购关联、成本、收款及通过待审核收款。有待审核收款时，预览和提交均被阻断。采购完结条件随采购模块接入。

## 7. 本轮边界

- 采购单主档、采购完成回写、预计采购金额与采购权限随采购模块实现；`sales_order_cost` 已预留 `PURCHASE` 来源和唯一索引。
- 不提供成交字段修改、删除、恢复、退款、撤销完结、错账冲正、客户档案、发货物流、库存扣减及提成计提。
- 附件类型、大小和数量上限沿用项目附件服务现状，正式策略待统一规范后补充。
