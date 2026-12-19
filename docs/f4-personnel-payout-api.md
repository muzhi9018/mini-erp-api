# F4 人员月度发放（E1 月度生成 / E2 复核发放）后端接口契约

本文是 F4 后端正式接口与 Web 联调交接文件。业务口径以设计仓库的 [月度发放](../../../Design/mini-erp-design/docs/requirements/finance-management/monthly-payouts.md)、[计提到发放](../../../Design/mini-erp-design/docs/workflows/commission-to-payout.md)、[付款管理](../../../Design/mini-erp-design/docs/requirements/finance-management/payments.md)、[资金流水](../../../Design/mini-erp-design/docs/requirements/finance-management/funds-ledger.md)、[角色与数据范围](../../../Design/mini-erp-design/docs/requirements/system-management/access-control.md) 及 [团队档案](../../../Design/mini-erp-design/docs/requirements/team-management/salesperson-agent-implementation-plan.md) 为准。F3 完结入账契约见 [f3-completion-posting-api.md](f3-completion-posting-api.md)，F1/F2 资金与采购契约见 [company-funds-api.md](company-funds-api.md) 与 [purchase-to-payment-api.md](purchase-to-payment-api.md)。

## 1. 交付范围与既有能力

- 复用已有数据库表 `sales_payroll`、`sales_payroll_item`、`agent_payout`、`agent_payout_item`、`personnel_payout_change`（`docs/sql/v1.5.0.sql` 与 `docs/sql/schema.sql` 已包含），本阶段**不新增表、不修改约束或索引**，也不需要存量迁移脚本。
- 复用 `payment_order`、`fund_transaction`、`fund_transaction_attachment`、`company_account` 等既有资金表；付款来源由 `payment_order.source_type` 决定。
- 复用 `ICommissionQueryService` 的正式入账来源：`listFormalSales`、`listFormalAgentCommissions`、`hasPendingPosting`；金额只取 `sales_order_completion` 冻结的 `salesperson_amount` / `agent_amount`，明细中保留 `agent_commission_share`（A1）与 `agent_profit_share`（A2）。
- 保留团队已有基本工资维护规则（null/省略保留、显式 0 有效、`clearBaseSalary` 清空、`team-manager:salesperson:salary-query` / `update-salary` 权限）及其变更历史；工资不进入订单快照，不写入代理本人比例查询。
- 发放单 `SalesPayroll` / `AgentPayout` 补齐 `Integer version` 与 MyBatis-Plus `@Version`；变更表 `beforeData` / `afterData` 使用明确的 `PersonnelPayoutSnapshot` / `PersonnelPayoutItemSnapshot` 与 `JsonbTypeHandler`、`autoResultMap`，`requestId` 使用 UUID 类型与 `VaultUuidTypeHandler`。写入和回读已由集成测试覆盖。

## 2. 月份、时区与生成规则

- 所有发放月按 `Asia/Taipei` 解释。请求参数、列表/统计筛选及响应字段 `payoutMonth`、`completionMonth` 对外统一为 `YYYY-MM`；落库 `payout_month` 仍为 DATE 类型并保存发放月首日。归属完结月为发放月减一个月（跨年用 `YearMonth.minusMonths(1)`）。计划发放日为发放月 15 日，响应字段 `plannedPaymentDate` 对外为 `YYYY-MM-DD` 字符串。实际付款时间、实际入账时间、操作时间等时间字段继续保留原有时间精度，不做全局日期格式修改。
- 生成资格统一按 Asia/Taipei 当前月份校验：发放月晚于当前月份直接拒绝，返回 `finance.payout.future-month`；归属完结月必须已经结束（`finance.payout.completion-month-not-ended`）；生成前调用 `hasPendingPosting(completionMonth)`，整月仍有 `auto_post_at IS NOT NULL AND fund_transaction_id IS NULL` 的待入账或入账失败记录时报 `finance.payout.pending-posting` 并阻断，不把尚未计提数据当作零。历史 `LEGACY` 完结记录不阻断、不补录。
- 销售工资正常由月度自动任务生成。手动补缺生成另要求该发放月存在系统自动任务失败记录：`personnel_payout_change` 中 `payout_type=PAYROLL`、`payout_month=发放月首日`、`action=GENERATE_FAILED`、`failure_reason IS NOT NULL`、`operator_role_code=SYSTEM`。无该记录时手动新建返回 `finance.payout.manual-generate-not-allowed`；财务手动失败留痕（`operator_role_code` 为财务角色）不算任务失败记录，不能解锁手动补缺。自动任务整月待入账阻断或逐人失败均写入固定 SYSTEM 失败记录（`create_user` 为空、`operator_role_code=SYSTEM`），部分成功时已有成功单据保留，手动只补缺失人员。若任务在写入失败记录前发生进程级异常，不开放手动新建，等待每日自动任务重试后按实际失败记录补缺；该保守策略避免绕过任务失败前置条件。
- 代理佣金保留独立月结及人工生成流程：校验非未来发放月、完结月已结束及无待入账记录即可生成，不要求工资自动任务失败记录，不新增代理自动任务。
- 销售工资：应发 = 生成时读取的 `salesperson.base_salary` 快照 + 归属完结月全部正式已入账且冻结 `salesperson_id` 等于该销售员的 `salespersonAmount` 逐单两位求和。`baseSalary=null` 仅阻断该销售员并记录失败；显式 0 合法；无订单但已配置基本工资仍生成；零应发也保留发放单记录，但派生 `paymentState=NO_PAYMENT`，不维护收款资料、不提交复核、不生成付款单、不写零金额流水。
- 代理佣金：按归属完结月正式已入账且冻结 `agent_id` 非空的 `agentAmount` 逐单汇总，不含基本工资；必须存在正式佣金来源才可生成；代理停用/离职不丢历史应付；无代理订单不造代理明细；同一人兼任销售与代理分别按两类身份独立生成与支付。
- 生成不读当前比例、不重算订单利润、不修改订单成本或已计提。
- 逐单来源按 `completion_id` 首次归集唯一：正常生成在锁定个人与月份后按 `completion_id` 升序加来源锁，跳过已被首次归集的来源；数据库 `uk_sales_payroll_item_completion` / `uk_agent_payout_item_completion`（`original_item_id IS NULL`）兜底并发。
- 基本工资修改只影响尚未生成的发放单；已存在正常发放单时生成请求（含重复、并发、自动与手动竞争）在月份资格校验前直接返回原单，不覆盖金额、来源或关联关系，也不因提前生成后新增入账提成/佣金而重算既有单据。

### 2.1 单人事务、失败隔离与请求粒度

- 每人独立事务由 `SalesPayrollTransactionService` / `AgentPayoutTransactionService` 承担（调用方为对应发放 Service）。锁顺序：幂等请求键（advisory，人工请求时）→ 个人-月份 advisory 锁 → 发放单/档案行锁 → 完结来源来源锁；主单、逐单明细和成功历史日志同事务提交，任一步失败完全回滚。
- 失败记录通过 `IPersonnelPayoutChangeService.appendFailure` 的 `REQUIRES_NEW` 独立事务追加，失败不留半份发放单，不影响其他人员。
- 人工生成/补缺接口**一次请求只处理一个人员**（`payeeId` 必填），因此同一 `(create_user, request_id)` 不会写入多人的日志；批量补缺由 Web 针对 `/month` 返回的 `missing` 或 `/preview` 返回的代理逐人调用生成接口，每人各自生成 UUID `requestId`。自动任务没有人工请求键，以 `SYSTEM` 角色运行。
- 幂等键 `requestId` 为 UUID，按操作人 + 请求键唯一；规范化 SHA-256 摘要（`PersonnelSubmissionHash`）包含操作、目标、版本、金额及实际影响字段（账户快照、补发明细等）。鉴权后同键同内容返回既有结果（即使原单版本已递增），同键异参返回 `finance.payout.request-conflict`。新键仍执行业务防重。
- 自动任务：`SalesPayrollJobs` 只调度，配置前缀 `sales.payroll.generation`：
  - `enabled` 默认 `true`；
  - `cron` 默认 `0 0 2 * * *`（`Asia/Taipei` 每日 02:00）。业务服务按当前台北发放月只生成缺失人员；失败人员写入 SYSTEM 失败记录，可次日自动重试或在任务失败/部分成功后由财务手动补缺。
  - 错过触发或重启后每日扫描自动补缺；整月待入账阻断时写入整月 SYSTEM 失败记录，入账恢复后可再次触发或手动补缺。代理没有自动任务，必须经预览后由财务独立生成。

## 3. 状态、权限与操作矩阵

### 3.1 权限码

| 权限码 | 用途 | 当前角色与范围 |
| --- | --- | --- |
| `finance-manager:sales-payroll:query` | 工资列表、统计、详情、月度结果/缺失、历史 | 财务/管理员/超管全部；销售角色仅本人（档案启用且绑定当前账号）；代理及其他角色拒绝 |
| `finance-manager:sales-payroll:generate` | 单人补缺生成工资 | 仅当前财务/管理员/超管 |
| `finance-manager:sales-payroll:update-account` | 维护工资单收款资料快照 | 仅当前财务/管理员/超管 |
| `finance-manager:sales-payroll:submit` | 提交复核 | 仅当前财务/管理员/超管 |
| `finance-manager:sales-payroll:review` | 复核通过/退回 | 仅当前财务/管理员/超管，可同人复核及后续付款 |
| `finance-manager:sales-payroll:supplement` | 正向补发 | 仅当前财务/管理员/超管 |
| `finance-manager:agent-payout:query` | 代理佣金发放列表、统计、详情、预览、历史 | 财务/管理员/超管全部；代理角色仅本人（档案启用且绑定当前账号）；销售及其他角色拒绝 |
| `finance-manager:agent-payout:generate` | 单人代理佣金生成 | 仅当前财务/管理员/超管 |
| `finance-manager:agent-payout:update-account` | 维护佣金单收款资料快照 | 仅当前财务/管理员/超管 |
| `finance-manager:agent-payout:submit` | 提交复核 | 仅当前财务/管理员/超管 |
| `finance-manager:agent-payout:review` | 复核通过/退回 | 仅当前财务/管理员/超管 |
| `finance-manager:agent-payout:supplement` | 代理佣金正向补发 | 仅当前财务/管理员/超管 |
| 既有 `finance-manager:payment-order:query` | 统一付款列表、统计、详情、`/changes` | 新增 `PAYROLL` / `COMMISSION` 来源仅对**当前财务/管理员 + 该权限**开放；仅有 `reimbursement-order:query` 不扩展到新来源 |
| 既有 `finance-manager:payment-order:execute` | 执行支付、登记待核对、确认成功/失败 | 仅当前财务/管理员/超管；用于人员来源时同时校验付款单与来源发放单版本 |
| 既有 `finance-manager:company-account:balance-query`、`finance-manager:fund-transaction:query`、`finance-manager:sales-commission:query`、`finance-manager:agent-commission:query` | 余额字段、流水回查、提成/佣金只读关联 | 沿用现有授权；额外查询授权不放开他人工资、他人订单或财务执行权 |

权限码由管理员在既有系统菜单/角色权限管理里配置；本仓库不初始化菜单和角色授权。角色切换后所有接口按当前 `roleCode` 与当前权限重新校验，不合并账号其他角色。销售/代理只能查看本人发放单、来源、进度、回执、历史及授权附件，不能执行生成、复核或付款。

### 3.2 状态

- 核对/复核状态（持久化 `status`）：`DRAFT` 待核对 → `PENDING` 待复核 → `APPROVED` 已通过 或 `REJECTED` 已退回（必须带 `rejectReason`）。退回后允许维护收款资料并重新提交，重新提交清除退回与旧复核字段并重新进入 `PENDING`。不提供撤销、删除、释放来源或重建入口。
- 派生实付进度（不新增持久化状态，`paymentState`/`paymentStateFilter`）：`NO_PAYMENT` 零应发无需发放；`PENDING` 待全额/整单发放（未生成付款单或已生成未付）；`UNKNOWN` 存在银行结果待核对交易；`PAID` 已成功实付。`PAID` 以唯一 `PAID` 历史为准，发生真实退款/更正后仍为 `PAID`，不重新开放付款。
- 发放单与付款单的实付金额：`paidAmount` 为关联付款单资金链（含退款、冲正、更正重记）中仅 `POSTED` 的实际净额；`remainingAmount = max(amount - paidAmount, 0)`。`unknown` 单独标记，`FAILED` 不计实付净额。

| 状态/条件 | 可执行操作 | 阻断原因示例 |
| --- | --- | --- |
| `DRAFT`，金额>0，收款资料不完整 | 维护收款资料 | 请先维护完整收款资料 |
| `DRAFT`，金额>0，收款资料完整 | 维护收款资料、提交复核 | 待核对后提交复核 |
| `DRAFT` 且金额=0 | 仅查看（`NO_PAYMENT`） | 零应发无需发放 |
| `PENDING` | 复核通过、复核退回（或财务核对后） | 待复核 |
| `REJECTED` | 维护收款资料、重新提交复核 | 已退回，请补正后重新提交复核 |
| `APPROVED`，无有效付款单 | 回查/阻断 | 缺少有效付款单 |
| `APPROVED`，存在有效付款单且可支付 | 进入统一付款执行整单支付 | — |
| `UNKNOWN` | 先核实原交易：确认成功（补记一次）或确认未扣款（后允许新执行） | 存在银行结果待核对记录，请先核实原交易结果 |
| `PAID` | 回查回执 | 已发放 / 已全额发放，不能重复或分笔支付 |

## 4. 销售工资接口（`/salesPayroll`，均为新增路由，替换原空 Controller）

所有接口返回 `JsonResult<T>`，需要登录。分页统一 `pageNum`（默认1）、`pageSize`（默认15，1～100），返回 `IPage<T>`，读取 `records` / `total`，稳定排序为发放月倒序、ID 倒序。ID 为雪花整型，前端按字符串精度处理。

| 方法与路径 | 权限 | 请求 | 响应 `data` |
| --- | --- | --- | --- |
| `GET /salesPayroll/list` | `sales-payroll:query` | 查询参数（`SalesPayrollQueryVO`）：`payoutMonth`(YYYY-MM 可选，不传查询全部授权范围)、`salespersonId`、`salespersonName`、`payrollNumber`、`orderNumber`、`status`、`paymentState`/`paymentStateFilter`、分页 | `IPage<SalesPayrollVO>`（列表不返回 `items`/`paymentTransactions`） |
| `GET /salesPayroll/stat` | 同上 | 与列表相同筛选，无分页 | `PersonnelPayoutStatVO` |
| `GET /salesPayroll/detail?id=` | 同上 | 发放单 ID | `SalesPayrollVO`（含 `items`、`paymentTransactions`） |
| `GET /salesPayroll/month?payoutMonth=YYYY-MM` | 同上（业务服务要求财务/管理员） | 发放月 | `SalesPayrollMonthVO`（含 `blockCode`/`blockMessage`） |
| `POST /salesPayroll/generate` | `sales-payroll:generate` | `PersonnelPayoutGenerateVO`：`payoutMonth`、`payeeId`(销售员档案ID)、`requestId`(UUID) | `SalesPayrollVO`（已存在返回原单） |
| `POST /salesPayroll/receiver/update` | `sales-payroll:update-account` | `SalesPayrollVO` 仅用 `id`、`version`、`requestId`、`accountName`、`bankName`、`accountNo` | `SalesPayrollVO` |
| `POST /salesPayroll/submit` | `sales-payroll:submit` | `PersonnelPayoutActionVO`：`id`、`version`、`requestId`（`reason` 忽略） | `SalesPayrollVO` |
| `POST /salesPayroll/reject` | `sales-payroll:review` | `PersonnelPayoutActionVO` + 必填 `reason`(≤1024) | `SalesPayrollVO` |
| `POST /salesPayroll/approve` | `sales-payroll:review` | `PersonnelPayoutActionVO`：`id`、`version`、`requestId` | `SalesPayrollVO`（含新生成的唯一 `paymentOrderId`/`paymentNumber`） |
| `POST /salesPayroll/supplement` | `sales-payroll:supplement` | `PersonnelPayoutSupplementVO`：`originalId`(原正常工资单)、`reason`、`requestId`、`items[]`({`completionId`, `originalItemId`(可空), `amount`}) | `SalesPayrollVO`（新补发单，`baseSalary=0`、`originalPayrollId` 指向原单） |
| `GET /salesPayroll/changes?id=&pageNum=&pageSize=` | `sales-payroll:query` | 发放单 ID + 分页 | `IPage<PersonnelPayoutChangeVO>`（操作、复核、失败历史，含前后快照） |

### 4.1 销售工资 VO 字段

`SalesPayrollVO` 继承实体全部字段：`id`、`payrollNumber`、`payoutMonth`(响应为 `YYYY-MM` 字符串，数据库 DATE 仍保存当月首日)、`salespersonId`、`salespersonName`、`originalPayrollId`(正常单 null)、`supplementReason`、`salespersonVersion`(生成时读取档案的版本快照，非乐观锁)、`baseSalary`、`commissionAmount`、`amount`、`status`、`accountName`/`bankName`/`accountNo`(可空，提交复核前必须完整)、`submittedAt`、`reviewedBy`、`reviewRoleCode`、`reviewedAt`、`rejectReason`、`version`、审计字段。补充字段：

| 字段 | 类型/可空 | 说明 |
| --- | --- | --- |
| `completionMonth` | String / 否 | 发放月上一月 `YYYY-MM` |
| `plannedPaymentDate` | String / 否 | 发放月 15 日，格式 `YYYY-MM-DD` |
| `paymentState` | String / 否 | `NO_PAYMENT`/`PENDING`/`UNKNOWN`/`PAID` |
| `paymentOrderId`、`paymentNumber` | Long/String，可空 | 唯一有效统一付款单 |
| `paidAmount`、`remainingAmount` | BigDecimal | 已实付净额与剩余；零应发均为 0 |
| `hasUnknownTransaction` | Boolean | 是否有 `UNKNOWN` 资金记录 |
| `paidBaseSalary` | BigDecimal / 否 | 已发放时的基本工资回执部分；非 `PAID` 为 0 |
| `reviewerName`、`submitterName` | String，可空 | 复核人及最近提交复核人显示名称 |
| `items` | `SalesPayrollItemVO[]`，仅详情 | 逐单来源与回执 |
| `paymentTransactions` | `FundTransactionVO[]`，仅详情 | 关联资金执行、退回、冲正/重记及授权附件；无余额权限时裁剪 `balanceBefore`/`balanceAfter` |
| `canUpdateAccount`、`canSubmit`、`canReview`、`canPay` | Boolean | 当前角色、权限和状态下的操作依据；前端仍需结合状态展示 |
| `blockReason` | String，可空 | 不可执行原因说明 |
| `orderNumber`、`paymentStateFilter` | String，仅筛选 | 关联订单号子串、派生实付进度筛选 |

`SalesPayrollItemVO`：继承 `SalesPayrollItem`（`id`、`payrollId`、`completionId`、`originalItemId` 首次归集为空/正向差额指向原明细、`amount`），补充 `orderId`、`orderNumber`、`customerName`、`completionTime`、`postedAt`、`completionMonth`、`entitledAmount`（完结冻结销售净提成）、`paidAmount`（所属发放单已成功发放时为该明细金额，否则 0）。工资回执分解满足：`paidBaseSalary + Σ items[].paidAmount = 整单发放金额`（同一发放单成功全额发放时，含补发明细）。

`PersonnelPayoutStatVO`：`totalCount`、`pendingReviewCount`、`approvedCount`、`rejectedCount`、`paidCount`、`unknownCount`、`noPaymentCount`、`totalAmount`、`paidAmount`、`remainingAmount`。按与列表相同的全部筛选结果统计，不按当前页。

`SalesPayrollMonthVO`：`payoutMonth`（YYYY-MM）、`completionMonth`（YYYY-MM）、`plannedPaymentDate`（YYYY-MM-DD）、`pendingPosting`、`pendingPostingMessage`、`generated`（正常工资单摘要）、`missing`（尚未生成的销售员：`payeeId`、`payeeName`、`profileStatus`、`baseSalary`、`reasonCode`、`reasonMessage`、`lastFailureAt`、`lastFailureReason`、`lastOperatorName`、`lastOperatorRoleCode`）、`failures`（失败记录）、`canGenerate`、`blockCode`、`blockMessage`。`canGenerate` 与实际生成接口一致：需要当前角色有生成权限、非未来月份、完结月已结束、无待入账、存在 SYSTEM 自动任务失败记录，且至少一名缺失销售员已配置基本工资。`blockCode`/`blockMessage` 给出月度阻断原因：`FUTURE_MONTH`、`COMPLETION_MONTH_NOT_ENDED`、`PENDING_POSTING`、`MANUAL_GENERATE_NOT_ALLOWED`、`BASE_SALARY_MISSING`；`missing[].reasonCode` 在月度阻断时返回对应阻断编码，否则区分 `BASE_SALARY_MISSING` 与 `NOT_GENERATED`。

`PersonnelPayoutChangeVO`：继承 `PersonnelPayoutChange` 的 `id`、`payoutType`、`payoutMonth`（YYYY-MM）、`payeeId`、`payoutId`、`payoutVersion`、`failureReason`、`action`、`operatorRoleCode`、`beforeData`、`afterData`（明确 `PersonnelPayoutSnapshot`，其中 `payoutMonth` 同样输出 YYYY-MM，反序列化兼容历史 `YYYY-MM-DD` 月首日）、`requestId`、`createUser`、`gmtCreate` 等，补充 `operatorName`（自动任务为 `SYSTEM`）。快照不包含附件地址，不写原始日志。

请求示例：

```json
{
  "payoutMonth": "2026-11",
  "payeeId": "2193456789012345678",
  "requestId": "0f8a6c64-6f0b-4e0d-9f55-1d2a6c9b7e11"
}
```

复核/提交/退回示例（退回带 `reason`）：

```json
{
  "id": "2193456789012345701",
  "version": 2,
  "requestId": "6f8e9e63-3f8e-4a90-b584-2f6e1b2d9c42",
  "reason": "收款账号与回单不一致，请补正"
}
```

补发示例：

```json
{
  "originalId": "2193456789012345701",
  "reason": "原单少归集订单 80.00，按冻结应得补发",
  "requestId": "a7e3c1d2-0b4f-4b7a-9d3e-1e2f3a4b5c6d",
  "items": [
    {
      "completionId": "2193456789012345809",
      "originalItemId": "2193456789012345810",
      "amount": 20.00
    }
  ]
}
```

## 5. 代理佣金接口（`/agentPayout`，均为新增路由）

| 方法与路径 | 权限 | 请求 | 响应 `data` |
| --- | --- | --- | --- |
| `GET /agentPayout/list` | `agent-payout:query` | `payoutMonth`(YYYY-MM 可选)、`agentId`、`agentName`、`payoutNumber`、`orderNumber`、`status`、`paymentState`/`paymentStateFilter`、分页（`AgentPayoutQueryVO`） | `IPage<AgentPayoutVO>` |
| `GET /agentPayout/stat` | 同上 | 同列表筛选 | `PersonnelPayoutStatVO` |
| `GET /agentPayout/detail?id=` | 同上 | 佣金发放单 ID | `AgentPayoutVO`（含 `items`、`paymentTransactions`） |
| `GET /agentPayout/preview?payoutMonth=YYYY-MM` | 同上（业务服务要求财务/管理员） | 发放月 | `AgentPayoutPreviewVO`：`payoutMonth`、`completionMonth`、`plannedPaymentDate`、`pendingPosting`、`pendingPostingMessage`、`agents[]`（`agentId`、`agentName`、`orderCount`、`amount`、`existingPayoutAmount`、`payoutId`、`payoutNumber`、`payoutStatus`、`paymentState`、`canGenerate`、`items` 逐单含 `agentCommissionShare`/`agentProfitShare`/`amount`）、`failures`、`canGenerate`、`blockCode`（`FUTURE_MONTH`/`COMPLETION_MONTH_NOT_ENDED`/`PENDING_POSTING`）、`blockMessage`。`agents[].canGenerate` 为不存在正常单且月度未被阻断；顶层 `canGenerate` 还要求当前角色有生成权限且至少一个代理可生成 |
| `POST /agentPayout/generate` | `agent-payout:generate` | `PersonnelPayoutGenerateVO`（`payeeId` 为代理档案 ID） | `AgentPayoutVO` |
| `POST /agentPayout/receiver/update` | `agent-payout:update-account` | `AgentPayoutVO`：`id`、`version`、`requestId`、`accountName`、`bankName`、`accountNo` | `AgentPayoutVO` |
| `POST /agentPayout/submit` | `agent-payout:submit` | `PersonnelPayoutActionVO` | `AgentPayoutVO` |
| `POST /agentPayout/reject` | `agent-payout:review` | `PersonnelPayoutActionVO` + `reason` | `AgentPayoutVO` |
| `POST /agentPayout/approve` | `agent-payout:review` | `PersonnelPayoutActionVO` | `AgentPayoutVO`（含唯一付款单 ID/单号） |
| `POST /agentPayout/supplement` | `agent-payout:supplement` | `PersonnelPayoutSupplementVO`（`originalId` 为原正常佣金单） | `AgentPayoutVO` |
| `GET /agentPayout/changes?id=&pageNum=&pageSize=` | `agent-payout:query` | 发放单 ID + 分页 | `IPage<PersonnelPayoutChangeVO>` |

`AgentPayoutVO` 继承 `AgentPayout` 的全部字段（`id`、`payoutNumber`、`payoutMonth`（YYYY-MM）、`agentId`、`agentName`、`originalPayoutId`、`supplementReason`、`amount`、`status`、`accountName`、`bankName`、`accountNo`、`submittedAt`、`reviewedBy`、`reviewRoleCode`、`reviewedAt`、`rejectReason`、`version` 等），并补充与 `SalesPayrollVO` 同名同语义的 `completionMonth`、`plannedPaymentDate`（YYYY-MM-DD）、`paymentState`、`paymentOrderId`、`paymentNumber`、`paidAmount`、`remainingAmount`、`hasUnknownTransaction`、`reviewerName`、`submitterName`、`paymentTransactions`、`canUpdateAccount`、`canSubmit`、`canReview`、`canPay`、`blockReason`、`orderNumber`、`paymentStateFilter`；`items` 为 `AgentPayoutItemVO[]`，补充 `orderId`、`orderNumber`、`customerName`、`salespersonName`、`completionTime`、`postedAt`、`completionMonth`、`agentCommissionShare`（A1，六位）、`agentProfitShare`（A2，六位）、`entitledAmount`（冻结 `agentAmount`）、`paidAmount`（已发放时为明细金额）。

### 5.1 代理预览 `existingPayoutAmount` 契约

`GET /agentPayout/preview` 返回的 `agents[]`（`AgentPayoutPreviewItemVO`）直接携带已生成正常佣金单的金额快照，前端无需再通过 `GET /agentPayout/list?payoutMonth=...&pageSize=100` 额外分页反查已生成金额，彻底消除同月超过 100 条发放单时的截断风险：

| 字段 | 类型/可空 | 说明 |
| --- | --- | --- |
| `amount` | BigDecimal / 否 | 归属完结月当前全部正式已入账订单汇总得到的最新代理佣金预览金额（两位小数） |
| `existingPayoutAmount` | BigDecimal / 可空 | 该代理在对应发放月已生成的**正常佣金单**（`original_payout_id IS NULL`）实际保存金额快照（两位小数）。未生成时为空（按项目 Fastjson2 默认空字段序列化规范省略，等价 `null`）；已生成且金额为 `0` 时返回 `0.00`（非空，可与未生成明确区分）；不包含补发单金额，不因新增入账订单自动重算或覆盖原单 |

金额差异场景：`amount` 与 `existingPayoutAmount` 分别如实返回（例如原单 `existingPayoutAmount=70.00`、新增已入账订单后最新预览 `amount=140.00`），仅供前端核对展示，不自动修改原单、不释放来源、不重建、不自动补发。

`agents[]` 单项响应示意（雪花 ID 按项目序列化配置输出）：

```json
[
  {
    "agentId": "2001",
    "agentName": "代理甲",
    "orderCount": 2,
    "amount": 140.00,
    "canGenerate": true
  },
  {
    "agentId": "2002",
    "agentName": "代理乙",
    "orderCount": 2,
    "amount": 140.00,
    "existingPayoutAmount": 140.00,
    "payoutId": "123456789",
    "payoutNumber": "AP-123456789",
    "payoutStatus": "DRAFT",
    "paymentState": "PENDING",
    "canGenerate": false
  },
  {
    "agentId": "2003",
    "agentName": "代理丙",
    "orderCount": 2,
    "amount": 140.00,
    "existingPayoutAmount": 70.00,
    "payoutId": "123456790",
    "payoutNumber": "AP-123456790",
    "payoutStatus": "DRAFT",
    "paymentState": "PENDING",
    "canGenerate": false
  },
  {
    "agentId": "2004",
    "agentName": "零佣金代理",
    "orderCount": 1,
    "amount": 0.00,
    "existingPayoutAmount": 0.00,
    "payoutId": "123456791",
    "payoutNumber": "AP-123456791",
    "payoutStatus": "DRAFT",
    "paymentState": "NO_PAYMENT",
    "canGenerate": false
  }
]
```

## 6. 统一付款接入（复用既有 `/paymentOrder` 接口，无新增路由）

- 统一付款单 `payment_order`：复核通过时同事务建立唯一有效付款单：
  - `source_type = PAYROLL` 时 `source_id = sales_payroll.id`，`payee_id = salespayroll.salesperson_id`；
  - `source_type = COMMISSION` 时 `source_id = agent_payout.id`，`payee_id = agent_payout.agent_id`；
  - `amount` 为发放单整单应发，`payee_name`/`account_name`/`bank_name`/`account_no` 取发放单快照；`purchase_order_id`、`revision_id`、`payment_stage` 为空；`status=ACTIVE`。
  - 唯一索引 `uk_payment_order_single_source` 兜底，不生成采购单、批准版本、采购阶段或 `purchase_change` 记录。
- 付款执行/登记待核对/确认成功/确认失败复用既有：
  - `GET /paymentOrder/list`、`/stat`、`/detail`：新增 `tab=PAYROLL`（员工薪资）与 `tab=COMMISSION`（代理佣金），与 `ALL` 共用同一批付款单；每张付款单只计一次（唯一有效来源），不按明细行数计数。`PaymentOrderVO` 新增 `sourceVersion`（人员来源发放单当前版本）；`PaymentOrderStatVO` 新增 `payrollExecutableCount`、`commissionExecutableCount`。列表/详情/统计/执行能力与阻断原因来自同一付款来源判定。
  - `POST /paymentOrder/execute`、`/unknown/record`、`/unknown/confirm-success`、`/unknown/confirm-failed`：`PaymentOrderExecuteVO` 新增必填（人员来源）`sourceVersion`；确认成功/失败仍校验 `transactionId`、`transactionVersion` 与归属。人员来源必须整单全额一次支付，传部分/超额返回 `finance.payout.full-payment-required`；已存在成功实付（含不同请求键/不同执行 ID）返回 `finance.payout.already-paid`；快照不一致返回 `finance.payout.snapshot-mismatch`；来源版本变化返回 `finance.payout.source-version-conflict`。采购直付与员工报销继续保留原有分笔、阶段、审批与核销规则。
  - 人员来源成功后写唯一 `PAID` 历史（`personnel_payout_change.payout_type/payout_id/action='PAID' AND failure_reason IS NULL`，受 `uk_personnel_payout_change_paid` 保护），同时递增付款单与发放单版本；发放单版本也记录在 `personnel_payout_change`（`payout_version`），每个成功操作版本唯一。`UNKNOWN` 登记不扣款并禁止重付；`confirm-success` 沿用原交易与有效回单补记一次并回写 `PAID`；`confirm-failed` 注明原因后转 `FAILED` 才允许新执行 ID 重试。
  - 资金记录：`fund_transaction.transaction_type` 分别为 `PAYROLL` / `COMMISSION`；`source_id` 为服务端生成的执行 ID，`source_detail_id` 为付款单 ID，`source_number` 为付款单号，`order_id` 为空；复用 `IFundPostingService.postPayroll` / `postCommission`、同一事务内锁发放单 → 锁付款单 → F1 账户升序锁，写流水、余额、凭证、付款版本、发放版本与历史；任一步失败整体回滚。
  - `GET /paymentOrder/changes?paymentId=`：原采购来源继续返回采购历史并补 `recordType=PURCHASE`；`PAYROLL` / `COMMISSION` 来源返回 `personnel_payout_change` 的真实历史（含生成、核对、复核、补发、付款执行/待核对/确认/PAID），`recordType` 与 `targetType` 明确为 `PAYROLL` 或 `COMMISSION`，`beforeData`/`afterData` 为对应快照映射。
- 数据范围：`PAYROLL`/`COMMISSION` 来源的付款列表、统计、详情、历史仅当前财务/管理员且持有 `finance-manager:payment-order:query` 可读；仅有 `reimbursement-order:query` 不会扩大读取新来源。销售/代理本人通过第 4/5 节发放单详情、统计、历史及回执查看，不开放财务付款执行能力。付款详情中资金流水附件沿用资金凭证授权地址返回，余额字段按 `company-account:balance-query` 裁剪。
- 付款管理中 `PAYROLL`/`COMMISSION` 来源展示的发放月与计划发放日期来自关联发放单详情（第 4/5 节），现在统一返回 `payoutMonth=YYYY-MM`、`plannedPaymentDate=YYYY-MM-DD`；前端不得再传入 `YYYY-MM-01` 或 `YYYY-MM-01 00:00:00` 作为月份查询/回查参数。
- 真实退款、冲正及更正沿用 F1 能力，保留原付款与已发事实；不会解锁发放单、不会产生新的可支付额度。

## 7. 提成/佣金只读关联扩展（复用既有 `/salesCommission`、`/agentCommission`）

- 列表、统计、详情原权限、筛选、分页及 `commissionStatus=CONFIRMED` 保持兼容；`SalesCommissionVO` 新增 `payoutStatus`（`PENDING` 待纳入发放 / `INCLUDED` 已纳入待发放 / `PAID` 已发放）、`payrollId`、`payrollNumber`、`paidAmount`（仅已发放提成部分，不包含基本工资，按该完结记录所有已付原单/补发明细累加，不超过冻结应得）；`AgentCommissionVO` 额外/对应返回 `payoutId`、`payoutNumber`、`paidAmount`。
- 关联通过 `sales_payroll_item` / `agent_payout_item` 按 `completion_id` 聚合查询，不把补发多行直接联结成多行明细，原计提合计 `count`、`salespersonAmount`、`agentAmount` 不因补发扩大；高亮/回查发放入口使用返回的工资单/佣金单 ID 与单号。

## 8. 错误 key（均有英文、简体、繁体资源）

业务错误通过 `BusinessException` 返回国际化 key 与中文兜底，常见新增 key：

- 通用/权限：`finance.payout.login-required`、`finance.payout.permission-denied`、`finance.payout.not-found`、`finance.payout.form-required`、`finance.payout.id-invalid`、`finance.payout.person-invalid`、`finance.payout.text-too-long`、`finance.payout.version-required`、`finance.payout.version-conflict`、`finance.payout.request-required`、`finance.payout.request-conflict`、`finance.payout.month-required`、`finance.payout.month-invalid`、`finance.payout.status-invalid`、`finance.payout.status-filter-invalid`、`finance.payout.payment-state-invalid`。
- 生成/补发：`finance.payout.future-month`、`finance.payout.completion-month-not-ended`、`finance.payout.manual-generate-not-allowed`、`finance.payout.pending-posting`、`finance.payout.payee-not-found`、`finance.payout.base-salary-missing`、`finance.payout.commission-missing`、`finance.payout.agent-no-commission`、`finance.payout.zero-no-payment`、`finance.payout.save-failed`、`finance.payout.amount-mismatch`、`finance.payout.generate-failed`、`finance.payout.history-save-failed`、`finance.payout.supplement-reason-required`、`finance.payout.supplement-items-required`、`finance.payout.supplement-amount-invalid`、`finance.payout.supplement-source-duplicate`、`finance.payout.supplement-source-invalid`、`finance.payout.supplement-no-entitlement`、`finance.payout.supplement-already-collected`、`finance.payout.supplement-amount-not-provable`、`finance.payout.supplement-original-invalid`、`finance.payout.supplement-original-item-invalid`、`finance.payout.supplement-exceeds`。
- 核对/复核/付款：`finance.payout.account-name-required`、`finance.payout.bank-name-required`、`finance.payout.account-no-required`、`finance.payout.account-required`、`finance.payout.reject-reason-required`、`finance.payout.not-approved`、`finance.payout.payment-exists`、`finance.payout.payment-save-failed`、`finance.payout.already-paid`、`finance.payout.source-version-required`、`finance.payout.source-version-conflict`、`finance.payout.snapshot-mismatch`、`finance.payout.full-payment-required`、`finance.payout.transaction-mismatch`、`finance.payout.unknown-required`。
- 复用既有：`purchase.payment.version-conflict`（保持 key 兼容，三语文案已统一为通用付款单语义：`付款单已更新，请重新读取后确认。` / `付款單已更新，請重新讀取後確認。` / `The payment order has been updated. Please reload it before confirming.`）、`purchase.payment.unknown-pending`、`purchase.payment.not-found`（通用付款单不存在语义）、`purchase.payment.not-active`、`purchase.payment.transaction-mismatch`、`finance.fund.balance-insufficient`、`finance.fund.occurred-at-before-opening`、`finance.fund.account-disabled`、`finance.fund.attachments-required`、`finance.fund.attachment-invalid`、`finance.fund.attachment-denied`、`finance.fund.version-conflict`、`finance.fund.status-not-unknown`、`finance.fund.request-conflict` 等。

## 9. 幂等、冲突与回查示例

- 生成超时：先查 `GET /salesPayroll/month?payoutMonth=2026-11` 或 `GET /agentPayout/preview?payoutMonth=2026-11`；已生成会展示原单及状态。重发同一请求保持相同 `requestId` 与相同内容；返回原单，不会覆盖金额或重复基本工资/提成。
- 同一请求键改参数（人员、账户、版本、补发金额等）：返回 `finance.payout.request-conflict`，不要自动更换后重试；确认结果后生成新的 `requestId`。
- 复核提交/通过/退回/收款资料维护：提交当前 `version`；版本过期返回 `finance.payout.version-conflict`，重新读取详情后由用户确认再生成新 `requestId`。同键同内容重放返回原结果，即使原单版本已增加。
- 付款执行/待核对确认：提交 `paymentId`、付款单 `version`、`sourceVersion`、`requestId`；结果不明先回查 `GET /paymentOrder/detail`。确认成功/失败还需 `transactionId` 与 `transactionVersion`；版本过期或并发核实失败时刷新详情，切勿换键重复出账。人员来源只允许整单全额一次。
- 部分成功补缺：`/salesPayroll/month` 的 `missing` 只列未生成人员，只有在存在 SYSTEM 自动任务失败记录且月度未被阻断时逐个调用 `/salesPayroll/generate`（各带新 `requestId`），已生成人员保持原金额与版本；代理通过 `/agentPayout/preview` 的 `canGenerate=true` 项逐人调用 `/agentPayout/generate`，不要求任务失败记录。
- 补发必须可核验：漏计首次补发金额必须等于冻结应得；正向差额必须提交 `originalItemId` 且受原明细已归集金额与所有已存在（含在途）补发合计约束，禁止负数或任意加钱。补发单同样需要核对、收款资料、复核、整单支付。
- 零应发回查：`paymentState=NO_PAYMENT`，不生成付款单，不写零流水；如需调整必须按真实业务依据另行走补发/更正流程，不能对零额单提交复核或伪造已付。

## 10. 配置、数据库与菜单交接

- 数据库：`docs/sql/schema.sql` / `docs/sql/v1.5.0.sql` 已包含五张人员发放表与全部索引、约束，本阶段只补 Java 映射与查询/写入，不新增迁移；已在临时 PostgreSQL（embedded-postgres）加载完整 `schema.sql` 验证。
- 配置：新增 `sales.payroll.generation.enabled`（默认 `true`）与 `sales.payroll.generation.cron`（默认 `0 0 2 * * *`，时区固定 `Asia/Taipei`）；`src/test/resources/application-test.yaml` 中关闭自动任务避免测试期间定时触发。未启用新的配置菜单。
- 菜单/权限：沿用现有系统角色权限管理，新增第 3.1 节 12 个发放权限码，并确保付款权限沿用 `finance-manager:payment-order:query/execute`；不写脚本初始化角色授权。现有菜单：
  - 财务管理 › 销售薪资（列表/统计/详情/月度结果与缺失/生成/收款资料/提交/复核/补发/历史/回查付款）；
  - 财务管理 › 代理发放（列表/统计/详情/预览/生成/收款资料/提交/复核/补发/历史/回查付款）；
  - 财务管理 › 销售提成、代理佣金（复用现有列表/统计/详情，展示新增发放状态、工资单/佣金单号与已发提成金额）；
  - 财务管理 › 付款管理（新增 `PAYROLL`「员工薪资」与 `COMMISSION`「代理佣金」页签，复用 `/paymentOrder` 全部接口与 `ALL` 汇总）。
- 前端接入注意：所有写操作提交页面当前 `version`、人员来源付款提交 `sourceVersion`、单次 UUID `requestId`；金额只读整单，界面不自行拆分工资/佣金；零应发显示「无需发放」；收款资料维护仅财务/管理员；销售/代理本人仅只读；切换角色后重新读取权限与列表。月份请求/回查统一传 `YYYY-MM`，展示使用后端返回的 `payoutMonth`（YYYY-MM）与 `plannedPaymentDate`（YYYY-MM-DD），不再拼接 `-01` 或时间后缀。销售薪资手动生成按钮应以后端 `canGenerate` 和 `blockCode`/`blockMessage` 为准，并展示缺失原因 `FUTURE_MONTH`/`COMPLETION_MONTH_NOT_ENDED`/`PENDING_POSTING`/`MANUAL_GENERATE_NOT_ALLOWED`/`BASE_SALARY_MISSING`/`NOT_GENERATED`；代理预览同步展示 `blockCode`/`blockMessage` 与 `agents[].canGenerate`，直接读取 `agents[].existingPayoutAmount` 对比 `agents[].amount`（未生成为 null/省略，已生成为 0 时为 `0.00`），**不再调用 `GET /agentPayout/list?payoutMonth=...&pageSize=100` 反查已生成金额**。附件上传仍用 `POST /attachment/upload?model=FUND_TRANSACTION_VOUCHER`，付款回执使用资金凭证模型。

## 11. 尚待确认与未联验项

尚待业务/财务确认：
1. 停用销售员是否参加新月份基本工资生成：当前实现为保证历史应付不丢，生成候选包含全部未删除销售员档案，停用且已保存基本工资者仍会生成新月份工资；若业务确认停用后不再生成新月底薪，需要调整筛选口径并保留历史已生成单，不追溯修改。
2. 长期收款档案维护位置与授权尚未定案：当前只支持在发放单上由财务/管理员维护当期收款资料快照，不建立资料中心，不把登录账号当银行账号；未配置真实资料不能付款。
3. 基本工资与提成之外的补发/抵扣（问题单例外扣成等）未在本阶段实现，问题损失不自动调整原工资/佣金；本阶段只支持有冻结应得依据的漏计/正向差额补发，禁止负单或任意加钱。
4. 实际银行付款仍由财务登记回单/凭证并核实结果，系统不连接银行、不发起真实转账。
5. 已存在的历史异常提前生成单据：不自动删除、撤销、释放来源或重建；生成接口再次调用返回原单，保持原始基本工资、提成/佣金来源与关联快照。提前生成后新增、已正式入账且未归集的提成/佣金来源，可按原正常单走正向补发（漏计首次补发金额等于冻结应得，或按原明细剩余应补差额补发，需独立核对、复核及付款）；基本工资快照差额当前补发模型不支持（补发单基本工资固定为 0 且明细必须关联订单来源），需财务人工核对后另行确认处理，不得直接修改历史财务数据。若需恢复错误基本工资或修改已生成单据，应另行确认财务处理规则。

尚未联验/未覆盖：
- 未启动真实浏览器与 Web 页面，仅在后端服务和真实 PostgreSQL 上验证；HTTP `@PreAuthorize`、菜单授权与前端字段/交互需 Web 联验。
- 未连接真实 OSS/Redis（测试以对象存储替身验证附件授权读取路径），真实预签名回执地址需部署环境联验。
- 定时任务仅验证服务方法（含自动/手动并发与失败隔离），未等待真实 cron 墙钟触发；部署后需按配置时点观察。
- 代理补发逻辑已实现并通过编译，未单独编写代理补发自动化断言；正向补发并发/超额以销售工资自动化覆盖，代理沿用同一约束与索引结构。
- 并发核实 `UNKNOWN` 的极端多入口竞争以单进程多请求/重复核实断言覆盖，分布式多实例仍需部署环境压测确认。
