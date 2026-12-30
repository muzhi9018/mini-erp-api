# F3 订单完结、入账前修订、独立入账与提成查询接口契约

本文是 F3 后端正式接口与前端联调契约。业务目标以设计仓库的[订单完结与独立入账](../../../Design/mini-erp-design/docs/requirements/finance-management/order-posting.md)、[提成计算](../../../Design/mini-erp-design/docs/requirements/finance-management/commissions.md)、[订单到完结](../../../Design/mini-erp-design/docs/workflows/order-to-completion.md)和[计提到发放](../../../Design/mini-erp-design/docs/workflows/commission-to-payout.md)为准；数据库结构约束见[订单存储约定](order-storage.md)和[公司资金存储约定](company-funds-storage.md)。

## 1. 口径与通用约定

### 1.1 D4 已正式确认规则

以下口径已确认，不再列为待定事项：

```text
P = 服务商实际人民币结算金额 − 已确认采购成本 − 其他已确认订单成本
B = max(P, 0)
S = round6(B × 销售员提成比例)
A1 = round6(S × 代理从销售员提成分配比例)
A2 = round6(B × 代理从公司利润分配比例)
销售员最终应得 = round2(S − A1)
代理最终应得 = round2(A1 + A2)
公司最终利润 = round2(P − 销售员最终应得 − 代理最终应得)
```

- 全部使用 `BigDecimal` 和 `RoundingMode.HALF_UP`。S、A1、A2 中间值保留 6 位；销售净提成、代理佣金及公司最终利润保留 2 位；公司最终利润按最终两位金额求差，舍入尾差保留在公司最终利润。
- 数据库 `sales_order` 的三个比例字段按百分数存储，例如 `10` 表示 10%；计算时先换算为小数 `0.10` 再相乘，只除以 100 一次，禁止重复除以 100。
- 无冻结有效代理时，A1、A2、代理最终应得均为 0，两个代理比例不参与校验也不要求存在；销售员取得全部 S。
- `P <= 0` 时 S、A1、A2、销售净提成及代理应得均为 0，公司最终利润保留实际 P（可为负），正常完结、入账及记流水。
- `P > 0` 时允许合法比例组合导致公司最终利润为负；不截断人员应得、不新增比例合计上限、不增加审批或阻断。
- 提成比例只取订单建单冻结快照，禁止读取当前团队配置覆盖历史订单。
- 同一订单完结记录只生成一笔 `ORDER_SETTLEMENT` 收入流水和一套正式计提；`fund_transaction_id` 非空即冻结正式结果。
- F3 只形成正式计提来源，不实现工资单、代理佣金发放单、复核或人员实际付款；这些由 F4 负责。

### 1.2 HTTP、字段与精度

- 全部接口使用现有 ERP 登录态，返回统一 `JsonResult<T>`。前端先判断 `success`，失败读取 `message`（服务端按请求语言返回国际化提示）。
- 列表分页统一使用 `pageNum`、`pageSize`，默认 `1`、`15`，返回 `IPage<T>`，读取 `data.records` 与 `data.total`。
- 业务 ID 为雪花整数，序列化遵循项目全局 FastJSON 配置；前端必须保持字符串精度，不转为 JavaScript `Number`。
- 金额字段为 JSON 数值（`BigDecimal` 语义）。结算、成本、P、销售净提成、代理佣金、公司最终利润最多两位小数；S、A1、A2 最多六位小数。
- 时间字段为带时区的 ISO-8601，例如 `2026-10-31T15:00:00+08:00`；业务归属月份统一按 `Asia/Taipei` 解释。
- 月份筛选参数为 `YYYY-MM`。`completionMonth` 为订单完结月份（`sales_order_completion.gmt_create` 的台北月份）；`payoutMonth` 为完结月份次月，计划次月 15 日发放。
- 完结记录乐观锁 `version` 是整数，初始为 0，每次修订或成功入账递增。`previewVersion` 是 32 位小写十六进制来源摘要，不是版本号。
- 附件上传先调用 `POST /attachment/upload`，参数 `model=ORDER_SETTLEMENT_VOUCHER`。上传返回的附件 ID 才能用于完结/修订请求；不能引用其他上传人或错误用途的附件。

## 2. 权限、角色与数据范围

### 2.1 权限码

| 权限码 | 用途 | 角色与范围 |
| --- | --- | --- |
| `finance-manager:sales-order-completion:create` | 完结预览、正式完结 | 当前角色须为财务/管理员/超级管理员，并具有订单读取范围 |
| `finance-manager:sales-order-completion:revise` | 入账前修订预览、正式修订 | 当前财务/管理员，并具有订单读取范围 |
| `finance-manager:sales-order-completion:history` | 修订历史查询 | 当前财务/管理员，并具有订单读取范围 |
| `finance-manager:sales-order-completion:post` | 手动入账、失败重试、入账结果查询 | 当前财务/管理员，并具有订单读取范围 |
| `finance-manager:sales-order-completion:posting-query` | 入账失败历史查询、详情中展示最近失败原因 | 当前财务/管理员，并具有订单读取范围 |
| `finance-manager:sales-commission:query` | 销售提成列表、汇总、明细 | 财务/管理员看全部；销售角色仅有本人冻结销售归属；代理及其他角色拒绝 |
| `finance-manager:agent-commission:query` | 代理佣金列表、汇总、明细 | 财务/管理员看全部；代理角色仅有本人冻结代理归属；销售及其他角色拒绝 |
| 既有 `finance-manager:sales-order-cost:query`、`sales-manager:sales-order:query`、`sales-manager:sales-order:query-all` | 完结详情、资格及订单列表/详情读取 | 沿用既有订单范围 |
| 既有 `finance-manager:fund-transaction:query` | 完结详情返回关联收入流水 ID | 与订单范围同时校验，未授权时详情裁剪流水 ID |

现有项目通过系统菜单/角色权限管理维护权限资源，后端建表脚本不初始化菜单和角色授权。部署后由管理员在现有权限管理中将上述新权限码分别授予财务/管理员或对应角色；不要扩大既有角色的自动授权范围。上传接口仅要求登录，不新增独立上传权限。

### 2.2 数据范围与敏感字段

- 销售角色只能读取本人 `salesperson_id` 订单；代理角色只能读取建单时冻结 `agent_id` 的订单，当前“我的销售”关系不改变历史范围。无权限或不存在统一按 `order.not-found` 拒绝，不泄露存在性。
- 财务/管理员执行完结、修订、入账时，操作权限与订单读取范围分别校验；财务角色需同时具有订单全量查询范围才能操作目标订单。
- 完结详情对非财务角色裁剪：公司账户 ID/版本/名称/账号/户名/银行、结算说明、`fundTransactionId`、结算凭证 `attachmentIds`/`attachments`、失败记录及入账操作人均不返回；仍返回授权范围内的结算金额、成本、利润、提成结果、状态与时间。
- 财务角色可查看账户资料版本快照及结算凭证；`fundTransactionId` 仍只对有 `finance-manager:fund-transaction:query` 的财务返回，否则为 `null`。最近失败原因需 `posting-query`，否则仅返回 `hasPostingFailure=true`。
- 修订历史、失败记录、资金流水来源回查均独立校验权限，不能通过详情或普通备注历史绕过。

### 2.3 状态与操作对照

订单主状态保持现有 `RECEIVING`、`PENDING_COMPLETION`、`COMPLETED`、`CANCELLED`；入账进度由完结记录派生，不新增重叠持久化状态。

| 派生状态 `postingStatus` | 判定 | 允许操作（同时受上述权限与数据范围限制） |
| --- | --- | --- |
| 无（订单未完结或已取消） | 无有效 `sales_order_completion` | 按现有订单规则查看、收款、成本、取消、备注；不能修订/入账 |
| 待完结但资格被阻断 | 订单 `PENDING_COMPLETION`，`eligibility.completable=false` | 查看阻断与关联采购；不能预览/完结；按阻断处理依据 |
| `PENDING_POSTING` 已完结待入账 | `auto_post_at` 有值，`fund_transaction_id` 为空 | 查看、修订预览/提交、修订历史、手动入账、到期待自动入账；不可取消、收款、成本或采购写入 |
| `PENDING_POSTING` 且 `hasPostingFailure=true` | 同上且存在失败历史 | 除待入账操作外，可查看失败原因（需 `posting-query`）并调用 `POST /orderCompletion/post` 重试 |
| `POSTED` 已入账 | `auto_post_at` 与 `fund_transaction_id` 均有值 | 查看冻结结果、修订历史、失败历史、授权回查收入流水；修订、入账、普通财务写入拒绝 |
| `LEGACY` 历史完结 | `auto_post_at` 为空 | 保留历史只读查询；不参与 F3 修订、手动/自动入账、失败记录、正式计提及 F4 月结 |

`CANCELLED` 订单不形成完结记录或正式计提，保留已有收款作废与报价锁定规则。所有状态下允许按既有订单权限维护订单备注及商品行备注，备注不改变财务结果。

## 3. 订单完结与修订接口

所有路由位于既有 `SalesOrderCompletionController`，前缀 `/orderCompletion`。

### 3.1 完结资格与阻断查询

`GET /orderCompletion/eligibility?orderId={id}`

- 权限：订单查询、订单全量查询或订单成本查询；服务按订单数据范围裁剪。
- 返回 `OrderCompletionEligibilityVO`：
  - `orderId`、`orderNumber`、`orderStatus`、`completable`（Boolean）
  - `pendingPaymentCount`、`pendingPaymentAmount` 为本单全部未删除且状态为 `PENDING` 的收款笔数及原币金额合计。两项由数据库一起汇总，不依赖收款列表分页。无待审、已完结或已取消时均为 0。待审金额不计入有效收款。
  - `blockers`：`OrderCompletionBlockerVO[]`，每项含 `type`（`ORDER`/`PAYMENT`/`PURCHASE`）、`code`、`message`；采购阻断另带 `purchaseOrderId`、`purchaseNumber`
- 阻断包含：订单状态不可完结；原币有效收款不足；存在待审核收款；采购未审批、待处理变更、应付未结清、结果待核对付款、验收未通过、核票未完成、来源成本缺失或金额不一致。已按规则取消且无实际业务的采购不进入阻断；无关联采购不阻断。
- 该接口只读，不锁定或写入订单。

### 3.2 完结预览

`POST /orderCompletion/preview`

请求体复用 `SalesOrderCompletionVO`，必填字段：

| 字段 | 类型 | 必填 | 约束 |
| --- | --- | --- | --- |
| `orderId` | Long | 是 | 存在、未删除、当前账号范围内，状态 `PENDING_COMPLETION` |
| `settlementAmount` | BigDecimal | 是 | 固定 CNY，非负，最多两位小数，允许 0 |
| `accountId` | Long | 是 | 启用、已启账、用途允许收款的公司 CNY 账户；不能使用服务商收款账户 |
| `accountVersion` | Integer | 否（推荐） | 预览建议不传或传当前版本；传入时须与账户当前版本一致 |
| `settledAt` | OffsetDateTime | 是 | 实际结算时间；不晚于当前时间，且严格晚于账户启账截止时点 |
| `referenceRate` | BigDecimal | 否 | 正数、最多六位小数；1 单位订单售价币种折合 CNY；不覆盖 `settlementAmount` |
| `settlementRemark` | String | 否 | 最多 1024 字符 |
| `attachmentIds` | Long[] | 否 | 当前上传人上传成功的 `ORDER_SETTLEMENT_VOUCHER` 附件；同一有效关联不重复 |

返回 `SalesOrderCompletionVO` 的计算预览（不落库）：

- `orderId`、`orderAmount`、`settlementAmount`、`referenceRate`、`referenceRateSource`（`MANUAL`/`DERIVED`/`NOT_APPLICABLE`）、`referenceDifferenceAmount`
- `purchaseCostAmount`、`otherCostAmount`、`totalCostAmount`、`profitAmount`（P）、`commissionBase`（B）
- `grossCommission`（S，6 位）、`agentCommissionShare`（A1，6 位）、`agentProfitShare`（A2，6 位）
- `salespersonAmount`（销售净提成）、`agentAmount`（代理佣金）、`finalProfitAmount`（公司最终利润）
- `accountId`、`accountVersion`、`accountTitle`、`accountNo`、`accountName`、`bankName`、`branchName`
- `attachmentIds`、`attachments`（`AttachmentVO` 含临时 `previewUrl`）、`costs`（`SalesOrderCostVO[]`）
- `previewVersion`：提交完结必须原样回传的来源摘要

预览失败示例：资格阻断返回对应业务错误；`order.completion.payment-unpaid`、`order.pending-review`、`purchase.order.completion-blocked`、`order.completion.account-disabled`、`finance.company-account.not-opened`、`order.completion.settled-before-opening`、`order.completion.attachment-denied` 等。预览不会修改订单状态、账户余额、资金流水、正式计提或完结记录。

请求示例：

```json
{
  "orderId": "2193456789012345678",
  "settlementAmount": 2200.00,
  "accountId": "2193456789012345701",
  "settledAt": "2026-10-31T15:00:00+08:00",
  "settlementRemark": "服务商结算回单核对",
  "attachmentIds": ["2193456789012345702"]
}
```

### 3.3 正式完结

`POST /orderCompletion/complete`

- 请求字段同预览，额外必填 `previewVersion`（32 位小写十六进制）。
- 服务在事务内锁定订单、按 ID 顺序锁定有效关联采购并复核收款/待审/成本/采购，再重新计算并核对 `previewVersion`。预览后收款、采购、成本、账户资料或启账依据变化时以 `order.completion.preview-changed` 拒绝，须重新预览。
- 成功结果：订单 `COMPLETED`；保存唯一 `sales_order_completion`（`version=0`），原完结时间为 `gmtCreate`，`autoPostAt = gmtCreate` 按 `Asia/Taipei` 加 10 个自然日；保存结算凭证关联、成本、利润及提成预览、完结人/角色和来源摘要。
- 此时账户余额不变，不创建资金流水，不产生正式应付；`fundTransactionId` 为空，`postingStatus=PENDING_POSTING`。
- 重复提交不会生成第二条有效记录；状态已不是待完结时返回 `order.completion.not-pending`/`exists` 类错误。

请求示例在预览请求基础上增加：

```json
{
  "orderId": "2193456789012345678",
  "settlementAmount": 2200.00,
  "accountId": "2193456789012345701",
  "accountVersion": 0,
  "settledAt": "2026-10-31T15:00:00+08:00",
  "settlementRemark": "服务商结算回单核对",
  "attachmentIds": ["2193456789012345702"],
  "previewVersion": "0123456789abcdef0123456789abcdef"
}
```

### 3.4 入账前修订预览

`POST /orderCompletion/revise/preview`

- 仅 `PENDING_POSTING` 且 `autoPostAt` 非空、`fundTransactionId` 为空的 F3 完结记录可修订；历史完结 (`order.completion.legacy-locked`) 或已入账 (`order.completion.posted-locked`) 拒绝。
- 请求字段：`orderId`、`version`（当前完结版本，必填）、`settlementAmount`、`accountId`、`accountVersion`（可选）、`settledAt`、`referenceRate`、`settlementRemark`、`attachmentIds`、`manualCosts`、`revisionReason`（预览可空）。
- `attachmentIds` 省略/`null` 表示保留当前有效凭证；传数组表示替换为按顺序的目标集合，空数组表示移除全部有效凭证；新加入附件须当前账号上传且用途为 `ORDER_SETTLEMENT_VOUCHER`，保留原附件不再校验上传人。
- `manualCosts` 省略/`null` 表示保持现有人工成本；传数组表示订单人工成本的完整目标集合：带 `id` 的项必须属于本单人工成本（不能修改采购成本），无 `id` 的项新增，未出现在目标集合中的原人工成本被逻辑删除。每项字段 `costItemId`、`amount`、`occurredAt`、`remark`；金额大于 0、最多两位小数；新增或更换成本项必须是启用的人工成本项。采购成本始终从采购来源保留，不可通过人工成本修改。
- 返回计算预览，字段同完结预览，另含 `version`（当前完结版本）、`previewVersion`（修订绑定摘要，提交修订时必须原样回传）和候选 `costs`。不写入任何数据、不改变计划入账时间。

### 3.5 正式提交修订

`POST /orderCompletion/revise`

- 在修订预览请求基础上必填 `previewVersion` 和非空 `revisionReason`（最多 1024 字符，实际提交保存到后快照）。
- 事务内按订单 → 关联采购 → 完结记录 → 公司账户顺序加锁；核对仍为待入账、`version` 与预览摘要、账户、附件及人工成本；应用修订并重新计算、递增完结版本。
- 原 `gmtCreate`（原完结时间）、`autoPostAt`（原计划入账时间）、原完结人/角色、采购来源成本、销售/代理身份及三个比例快照均保持不变；不产生资金流水、不改变余额或正式计提。
- 同一事务替换有效凭证关联（旧关联逻辑删除但保留审计与快照）、更新成本、保存 `sales_order_change` 中 `COMPLETION / REVISE` 前后快照（结算金额、参考汇率及来源、账户及版本、结算时间、凭证顺序、成本明细及来源、P/S/A1/A2/净提成/代理佣金/公司利润、修订原因、版本）。
- 版本冲突返回 `order.completion.version-conflict`；预览后来源变化返回 `order.completion.preview-changed`。修订成功后 `version` 递增。

修订请求示例：

```json
{
  "orderId": "2193456789012345678",
  "version": 0,
  "settlementAmount": 2300.00,
  "accountId": "2193456789012345701",
  "accountVersion": 0,
  "settledAt": "2026-10-31T15:00:00+08:00",
  "settlementRemark": "服务商补充结算说明",
  "attachmentIds": ["2193456789012345703"],
  "manualCosts": [
    {
      "id": "2193456789012345704",
      "costItemId": "2193456789012345705",
      "amount": 1500.00,
      "remark": "修订后人工成本"
    },
    {
      "costItemId": "2193456789012345706",
      "amount": 100.00,
      "remark": "新增人工成本"
    }
  ],
  "revisionReason": "服务商补充结算及人工成本调整",
  "previewVersion": "abcdef0123456789abcdef0123456789"
}
```

### 3.6 完结详情、修订历史与状态摘要

`GET /orderCompletion/detail?orderId={id}`

- 返回 `SalesOrderCompletionVO`；未完结返回 `data=null`。字段包含完结记录实体全部字段、结算计算、`costs`、`attachments`、`accountTitle/accountNo/accountName/bankName/branchName`、`postingStatus`、`postingSource`、`postedAt`、`postedByName`、`hasPostingFailure`、`lastPostingFailure`、`revisionCount`、`canRevise`、`canPost`、`canRetryPosting`、`completionMonth`、`payoutMonth` 等（按第 2.2 节权限裁剪）。
- `postingSource`：`MANUAL` 或 `AUTO`（按关联收入流水角色编码 `SYSTEM` 判定自动）；`postedAt` 取资金流水 `postedAt`。
- `canRevise`/`canPost`/`canRetryPosting` 已结合当前角色、权限、记录状态和失败历史计算，前端仍须以接口返回的权限码为准控制按钮显示。

`GET /orderCompletion/revise/history?orderId={id}&pageNum=1&pageSize=15`

- 权限：`finance-manager:sales-order-completion:history` 且当前财务/管理员、订单可读。
- 返回 `IPage<OrderCompletionRevisionVO>`，按时间及 ID 倒序：`id`、`orderId`、`completionId`、`targetVersion`、`action`（`REVISE`）、`createUser`、`creatorName`、`operatorRoleCode`、`gmtCreate`、`beforeData`、`afterData`（`SalesOrderChangeSnapshot` 明确结构），以及按快照凭证顺序补充的 `beforeAttachments`、`afterAttachments`（`AttachmentVO` 授权地址）。旧附件仍可按快照 ID 回查，不能通过普通订单备注历史获取完整结算资料。

## 4. 手动入账、失败记录与自动入账

### 4.1 手动入账与重试

`POST /orderCompletion/post`

请求 `OrderPostingVO`：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `orderId` | Long | 是 | 目标销售订单 |
| `version` | Integer | 是 | 打开页面时完结记录版本；若记录已经成功入账，忽略旧版本直接返回原成功结果 |

- 仅当前财务/管理员、具有 `finance-manager:sales-order-completion:post` 且订单在读取范围内可执行。只允许对 `PENDING_POSTING` 生效；历史完结/未完结/取消拒绝。失败后重试使用同一接口并提交当前最新 `version`。
- 不接收金额、账户、提成、利润、附件 ID 或身份字段；实际入账金额、账户、发生时间、凭证只取自锁定的完结记录。
- 事务顺序：来源锁 → 订单 → 关联采购闭环/来源复核 → 完结记录 → 公司账户；复用 F1 `IFundPostingService.postOrderSettlement` 和统一余额、流水、唯一来源及凭证机制。
- 成功时同事务：写入唯一 `ORDER_SETTLEMENT` 收入流水（金额 = 服务商实际 CNY 结算金额，零金额也保留零流水）、增加公司账户余额、将已核验结算凭证复制到资金流水附件、重新计算并冻结最终成本/P/S/A1/A2/销售净提成/代理佣金/公司最终利润、回填 `fund_transaction_id`、递增完结版本，更新条件包含 `auto_post_at IS NOT NULL AND fund_transaction_id IS NULL AND version = 旧版本`，影响行数必须为 1。
- 已成功记录重复提交（含旧版本、响应丢失重试）在鉴权后直接返回当前已入账结果，不重复记账或计提；手动与自动并发也只能有一个成功事务。`SalesOrderCompletionVO.alreadyPosted` 区分结果：本次新入账为 `false`，此前已入账的幂等重放为 `true`，前端据此显示“已入账，无需重复操作”。
- 返回 `SalesOrderCompletionVO`（同完结详情，财务视角）。

典型响应字段：

```json
{
  "success": true,
  "data": {
    "id": "2193456789012345679",
    "orderId": "2193456789012345678",
    "version": 1,
    "postingStatus": "POSTED",
    "alreadyPosted": false,
    "postingSource": "MANUAL",
    "fundTransactionId": "2193456789012345710",
    "postedAt": "2026-11-10T10:00:00+08:00",
    "settlementAmount": 2200.00,
    "profitAmount": 600.00,
    "commissionBase": 600.00,
    "grossCommission": 60.000000,
    "agentCommissionShare": 12.000000,
    "agentProfitShare": 30.000000,
    "salespersonAmount": 48.00,
    "agentAmount": 42.00,
    "finalProfitAmount": 510.00
  }
}
```

### 4.2 入账结果与失败记录查询

`GET /orderCompletion/posting/result?orderId={id}`

- 返回 `SalesOrderCompletionVO`；用于列表/详情之外的显式结果回查。已入账返回冻结正式结果及授权流水信息；待入账返回预览；历史记录返回 `LEGACY`。

`GET /orderCompletion/posting/failure/list?orderId={id}&pageNum=1&pageSize=15`

- 权限：`finance-manager:sales-order-completion:posting-query`、当前财务/管理员、订单可读。
- 返回 `IPage<SalesOrderPostingFailureVO>`，倒序：`id`、`completionId`、`completionVersion`、`createRoleCode`（手动为当前角色编码，自动为 `SYSTEM`）、`createUser`（自动为空）、`operatorName`、`gmtCreate`（失败时间）、`failureReason`（可展示安全原因，不含 SQL/堆栈）。
- 失败记录只追加，不提供修改或删除接口；同一完结版本可多次失败，重试成功后原失败历史保留。

### 4.3 自动入账与失败恢复

- 默认启用定时任务 `OrderPostingJobs`，配置前缀 `order.posting`：
  - `enabled` 默认 `true`
  - `scan-interval-ms` 默认 `60000`
  - `batch-size` 默认 `100`
  - `max-batches` 默认 `100`
  - `retry-cooldown-seconds` 默认 `3600`（同版本失败后的自动重试冷却；手动重试不受限）
- 按 `auto_post_at <= 当前时间` 且 `fund_transaction_id IS NULL`、`auto_post_at IS NOT NULL` 分批（ID 游标）扫描；排除 `LEGACY` 历史记录；使用数据库保存的 `auto_post_at` 而非扫描缓存金额。
- 单笔记录使用独立事务重新读取并锁定最新版本；自动任务身份为 `SYSTEM`（不伪造登录用户、不依赖 HTTP 上下文）；单笔真实失败记录失败原因后继续处理其他订单；服务重启后到期未入账记录可被再次扫描补处理。
- 自动/手动共享同一事务内核和唯一来源防重。到期前不会自动入账；手动成功或已入账记录不会再次自动处理。修改不重置 `auto_post_at`。

### 4.4 失败分类与重试建议

- 参数格式错误、未授权、订单不可读、未完结、旧版本（非已成功记录）、预览/来源摘要仅需重新预览的情况，不视为真实入账执行失败；其中自动任务对因来源异常或业务状态阻断的到期记录记录失败原因，版本并发失效不误记为失败。
- 真实入账执行失败（账户状态/版本/余额、计提快照异常、凭证异常、数据库或唯一冲突等）主事务整体回滚，不改变余额、不留下部分流水或计提、不递增完结版本、不改计划入账时间；外层在独立事务追加失败记录。
- 手动失败后前端保留输入并提示 `message`；核对原因后调用 `POST /orderCompletion/post`，`version` 取最新详情版本。若已成功但响应丢失，则直接重查 `GET /orderCompletion/posting/result?orderId=…` 或重发旧请求，服务端返回原成功结果而非二次记账。
- 常见错误码：`order.completion.not-pending`、`order.completion.exists`、`order.completion.preview-required`、`order.completion.preview-changed`、`order.completion.payment-unpaid`、`order.pending-review`、`order.completion.account-disabled`、`order.completion.account-version-conflict`、`order.completion.settled-before-opening`、`order.completion.attachment-denied`、`order.completion.legacy-locked`、`order.completion.posted-locked`、`order.completion.version-conflict`、`order.completion.revise-reason-required`、`order.completion.manual-cost-not-found`、`order.completion.manual-cost-item-unavailable`、`order.posting.permission-denied`、`order.posting.version-conflict`、`order.posting.source-changed`、`order.posting.failed`。均通过 `JsonResult.message` 返回本地化提示。

## 5. 销售提成与代理佣金查询

两类查询使用同一 SQL 筛选口径，仅返回 `auto_post_at IS NOT NULL` 且 `fund_transaction_id IS NOT NULL` 的正式已入账完结记录；待入账、历史完结及失败尝试不会作为零计提混入。列表、汇总和明细使用相同权限与数据范围，汇总基于全部筛选结果而非当前页。

### 5.1 销售提成

| 方法与路径 | 入参 | 返回 |
| --- | --- | --- |
| `GET /salesCommission/list` | `CommissionQueryVO` 筛选 + `pageNum`、`pageSize` | `IPage<SalesCommissionVO>` |
| `GET /salesCommission/stat` | 同列表筛选（无分页） | `SalesCommissionStatVO` |
| `GET /salesCommission/detail?completionId={id}` | 完结记录 ID | `SalesCommissionVO`（含 `costs` 明细） |

权限 `finance-manager:sales-commission:query`。财务/管理员查全部；销售角色只查本人冻结 `salesperson_id`（当前销售档案须与登录账号匹配且启用），代理及其他角色即使获得权限也不得查询。

筛选字段：`orderNumber`（子串、忽略大小写）、`customerName`（子串）、`salespersonId`、`salespersonName`（子串）、`agentId`、`agentName`（子串）、`completionMonth`、`payoutMonth`、`commissionStatus`（当前仅支持 `CONFIRMED`）。`completionMonth` 与 `payoutMonth` 同时提供时取交集。

`SalesCommissionVO` 主要字段：`completionId`、`orderId`、`orderNumber`、`customerName`、`orderCurrency`、`salespersonId`、`salespersonName`、`agentId`、`agentName`、`completionTime`、`completionMonth`、`payoutMonth`、`postedAt`、`postingSource`、`orderAmount`、`settlementAmount`、`purchaseCostAmount`、`otherCostAmount`、`totalCostAmount`、`profitAmount`、`commissionBase`、三个比例快照、`grossCommission`、`agentCommissionShare`、`agentProfitShare`、`salespersonAmount`、`agentAmount`、`finalProfitAmount`、`completionVersion`、`commissionStatus`（`CONFIRMED`）、`costs`（明细接口返回）。

`SalesCommissionStatVO`：`count`、`profitAmount`、`commissionBase`、`grossCommission`、`agentCommissionShare`、`salespersonAmount`。求和金额中 S/A1 保留六位，其余两位；月汇总只累加逐单最终两位销售净提成。

### 5.2 代理佣金

| 方法与路径 | 入参 | 返回 |
| --- | --- | --- |
| `GET /agentCommission/list` | `CommissionQueryVO` 筛选 + `pageNum`、`pageSize` | `IPage<AgentCommissionVO>` |
| `GET /agentCommission/stat` | 同列表筛选（无分页） | `AgentCommissionStatVO` |
| `GET /agentCommission/detail?completionId={id}` | 完结记录 ID | `AgentCommissionVO`（含 `costs` 明细） |

权限 `finance-manager:agent-commission:query`。财务/管理员查全部；代理角色只查冻结 `agent_id` 为本人当前代理档案的已入账订单；销售及其他角色拒绝。无冻结代理的订单不返回代理佣金明细；有有效冻结代理但佣金为 0 的正式结果保留并返回 0。

筛选字段同销售提成（含关联销售员 `salespersonId/salespersonName` 与代理 `agentId/agentName`）。`AgentCommissionVO` 字段同 `SalesCommissionVO` 的计算依据，核心金额为 `agentCommissionShare`（A1）、`agentProfitShare`（A2）、`agentAmount`（A1+A2 两位）；代理汇总为 `AgentCommissionStatVO`：`count`、`agentCommissionShare`、`agentProfitShare`、`agentAmount`。F3 不返回/不伪造 F4 发放状态、工资单、佣金结算单或付款回执。

## 6. 订单列表与详情新增字段

`GET /salesOrder/list` 与 `GET /salesOrder/detail` 响应在既有字段基础上补充（无需逐条请求完结详情）：

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| `completionId` | Long | 完结记录 ID，未完结为空 |
| `postingStatus` | String | `LEGACY`/`PENDING_POSTING`/`POSTED`，未完结为空 |
| `postingSource` | String | `MANUAL`/`AUTO`，入账后返回 |
| `completionVersion` | Integer | 完结记录版本 |
| `completionTime` | OffsetDateTime | 原财务完结时间 |
| `autoPostAt` | OffsetDateTime | 计划自动入账时间 |
| `postedAt` | OffsetDateTime | 实际入账时间 |
| `grossCommission`、`salespersonAmount`、`agentAmount`、`finalProfitAmount` | BigDecimal | 待入账预览或已入账冻结结果（已入账为两位金额，S 六位） |
| `hasPostingFailure` | Boolean | 是否存在失败历史 |
| `canRevise`、`canPost`、`canRetryPosting` | Boolean | 当前登录角色权限下的操作依据，前端仍需结合状态显示 |

订单列表/详情不返回公司账户资料、结算凭证或资金流水详情；这些只在有权完结详情或订单完结区按权限获取。

## 7. F4 后续读取衔接

`ICommissionQueryService` 提供服务层只读能力（不新增 F3 HTTP 接口）：

- `boolean hasPendingPosting(YearMonth completionMonth)`：按台北完结月份检查是否仍有 F3 有效待入账记录（`auto_post_at IS NOT NULL AND fund_transaction_id IS NULL`），历史完结不计入。
- `List<SalesCommissionVO> listFormalSales(YearMonth completionMonth)`：返回该完结月份全部已正式入账的销售提成来源，保留 `completionId`、订单、冻结销售员及原始计算依据。
- `List<AgentCommissionVO> listFormalAgentCommissions(YearMonth completionMonth)`：返回该完结月份全部已入账且有冻结代理的代理佣金来源。
- `List<SalesCommissionTotalVO> summarizeSalesBySalesperson(YearMonth completionMonth)`：按冻结销售员汇总逐单最终两位销售净提成，字段 `salespersonId`、`salespersonName`、`orderCount`、`amount`。
- `List<AgentCommissionTotalVO> summarizeAgentByAgent(YearMonth completionMonth)`：按冻结代理汇总逐单最终两位代理佣金，字段 `agentId`、`agentName`、`orderCount`、`amount`。

F4 使用规则：发放月 `payoutMonth` 对应完结月 `payoutMonth.minusMonths(1)`（跨年同理）；生成工资/佣金前先调用 `hasPendingPosting` 阻断仍有待入账的月份；只使用正式已入账来源；工资、佣金发放单和支付状态由 F4 自己维护，F3 不提前生成。

## 8. 前端对接清单

1. **新增接口**：`GET /orderCompletion/eligibility`；`POST /orderCompletion/revise/preview`；`POST /orderCompletion/revise`；`GET /orderCompletion/revise/history`；`POST /orderCompletion/post`；`GET /orderCompletion/posting/result`；`GET /orderCompletion/posting/failure/list`；`GET /salesCommission/list|stat|detail`；`GET /agentCommission/list|stat|detail`。
2. **修改接口**：`POST /orderCompletion/preview` 与 `complete` 新增必填 `accountId`、`settledAt`，选填 `accountVersion`、`attachmentIds`、`settlementRemark`；`complete` 仍必填 `previewVersion`；`GET /orderCompletion/detail` 增加派生状态、权限裁剪及新字段；`GET /salesOrder/list|detail` 增加入账摘要字段。
3. **附件**：上传使用 `POST /attachment/upload?model=ORDER_SETTLEMENT_VOUCHER`；完结/修订只提交上传返回 ID；修订提交时回传目标完整顺序集合（省略表示保留，空数组表示清空）；不要使用 `FUND_TRANSACTION_VOUCHER` 替代结算凭证。
4. **版本与并发**：预览/修订预览返回 `previewVersion`，正式提交必须回传；修订提交同时回传 `version`；版本冲突或 `preview-changed` 时刷新最新详情重新核对并生成新预览，不静默覆盖版本。手动入账提交页面当前 `version`；若已入账的重复请求被旧版本拒绝/回查，展示原成功结果而非重复点击。
5. **金额展示**：S/A1/A2 按六位中间精度展示或由前端仅作格式展示，最终人员/公司金额由接口返回，不在前端重算；正利润分配超额可能出现负公司最终利润，不标为错误、不截断人员金额；0/亏损显示 0 提成及真实负利润。
6. **状态与操作**：列表/详情用 `postingStatus`、`hasPostingFailure`、`canRevise`、`canPost`、`canRetryPosting` 展示「完结订单」「修订入账前」「手动入账／重试入账」「查看失败原因」；已入账隐藏修订/入账并锁定财务输入；历史完结只读。销售/代理无权时隐藏操作并按裁剪字段展示。
7. **月份筛选**：完结月份决定提成归属及次月计划发放月份，实际入账时间独立展示；使用 `completionMonth` 与 `payoutMonth` 两个独立筛选，不要按入账月份归集提成。列表、统计和明细使用同一筛选条件，页头汇总读取 `/stat` 全量结果。
8. **凭证与字段权限**：非财务详情不显示公司账户、结算说明、结算凭证、失败原因或流水链接；完整修订历史仅 `history` 权限财务可读；资金流水回查需要 `fund-transaction:query` 且遵守订单范围。
9. **权限配置**：按第 2.1 节新增/分配权限码，销售角色不自动获得完结/修订/入账/全员提成管理权限；代理只能读取冻结归属订单及本人代理佣金查询；当前角色切换后重新读取页面权限与数据。
10. **契约位置**：本文；[订单接口](order-api.md)、[订单存储](order-storage.md)、[公司资金接口](company-funds-api.md)、[公司资金存储](company-funds-storage.md)、[采购接口](purchase-to-payment-api.md)与 SQL `docs/sql/schema.sql` / `v1.1.0.sql`～`v1.4.0.sql`。

## 9. 后端实现职责（非契约）

- 订单完结、完结预览、入账前修订、手动入账重试、到期自动入账扫描及修订历史查询统一由 `ISalesOrderCompletionService` / `SalesOrderCompletionServiceImpl` 承担；`OrderPostingJobs` 仅负责定时触发 `postDue`。
- 单笔正式入账保留独立事务组件 `OrderPostingTransactionService`：按来源锁 → 订单 → 关联采购 → 完结记录 → 公司账户顺序加锁，同一事务内生成收入流水、余额变化、凭证复制及冻结计提。
- 结算凭证校验、有效关联读取、按顺序替换及授权展示由 `ISalesOrderCompletionAttachmentService` / `SalesOrderCompletionAttachmentServiceImpl` 承担；统一资金记账复用其有效凭证读取能力。
- 订单成本读取、采购/其他成本汇总、修订人工成本目标校验与落库由 `ISalesOrderCostService` / `SalesOrderCostServiceImpl` 承担；采购来源成本只读且不重复计入其他成本。
- 公司账户可用性、启账状态、资料版本、启账截止时点、资料快照及统一资金记账的账户规则由 `ICompanyAccountService` / `CompanyAccountServiceImpl` 承担；完结结算输入时间等场景校验保留在完结业务中。
- 纯财务计算由无状态 `OrderProfitCalculator` 承担，完结预览、正式完结、修订预览、正式修订及最终入账共用同一公式。
- 入账失败历史由 `ISalesOrderPostingFailureService` / `SalesOrderPostingFailureServiceImpl` 以 `REQUIRES_NEW` 独立事务追加。
- `ICommissionQueryService` / `CommissionQueryServiceImpl` / `CommissionQueryMapper` 因销售与代理双身份数据范围、列表/汇总/明细一致筛选、完结月份归属及 F4 月度只读汇总需求独立保留，保持只读且不承载完结写入、资金记账或利润重算。

## 10. F4 联动补充

F4 已实现人员月度发放与统一付款；本节原有“F3 不返回/不伪造 F4 发放状态”的语义保持为 F3 快照不修改，但 F4 已在 `/salesCommission/list|stat|detail` 与 `/agentCommission/list|stat|detail` 只读补充 `payoutStatus`、`payrollId`/`payrollNumber`（或 `payoutId`/`payoutNumber`）及 `paidAmount`（仅提成/佣金部分，不含基本工资），不扩大原计提合计。完整契约见 [f4-personnel-payout-api.md](f4-personnel-payout-api.md)。
