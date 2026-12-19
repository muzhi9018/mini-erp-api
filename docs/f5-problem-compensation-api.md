# F5 问题订单、人民币损失确认、统一订单赔付及财务闭环后端接口契约

本文是 F5 阶段（G1 问题订单管理 / G2 统一订单赔付 / F1～F4 财务闭环验收）的后端正式接口与前端联调交接契约。业务规则以设计仓库的 [问题订单管理方案](../../../Design/mini-erp-design/docs/requirements/sales-management/problem-order-management-plan.md)、[问题订单赔付](../../../Design/mini-erp-design/docs/requirements/finance-management/problem-compensation.md)、[问题订单到赔付流程](../../../Design/mini-erp-design/docs/workflows/problem-order-to-compensation.md)、[付款管理](../../../Design/mini-erp-design/docs/requirements/finance-management/payments.md)、[资金流水](../../../Design/mini-erp-design/docs/requirements/finance-management/funds-ledger.md)、[角色与数据范围](../../../Design/mini-erp-design/docs/requirements/system-management/access-control.md) 及 [交付计划](../../../Design/mini-erp-design/docs/decisions/delivery-plan.md) 为准。关联阶段契约见 [订单接口](order-api.md)、[资金接口](company-funds-api.md)、[采购到付款接口](purchase-to-payment-api.md)、[F3 完结入账契约](f3-completion-posting-api.md) 与 [F4 人员月度发放契约](f4-personnel-payout-api.md)。

## 1. 交付范围与数据库说明

- 复用已有 5 张问题订单业务表：`sales_order_problem`、`sales_order_problem_revision`、`sales_order_problem_loss_item`、`sales_order_problem_attachment`、`sales_order_problem_change`（`docs/sql/v1.6.0.sql` 与 `docs/sql/schema.sql` 已完整定义表结构、部分唯一索引、CHECK 约束及注释）。
- 新增 2 张服务商侧客户原币退款核对表（F22）：`sales_order_payment_refund`、`sales_order_payment_refund_attachment`（独立增量脚本 `docs/sql/v1.6.1.sql`，已同步至 `docs/sql/schema.sql`），保留原已生效客户收款及凭证历史，绝不写入公司 CNY 资金流水或变更公司账户余额。
- 复用既有统一付款与资金表：`payment_order`（`source_type = 'COMPENSATION'`，`source_id = sales_order_problem.id`）、`fund_transaction`（`transaction_type = 'PAYMENT'` / `REFUND` / `REVERSAL` / `REPLACEMENT`）、`fund_transaction_attachment`、`company_account`。
- **数据库安装与迁移**：
  - 全新环境：直接执行 `docs/sql/schema.sql`。
  - 已安装 v1.4.0 的存量库：依次执行 `docs/sql/v1.5.0.sql`（F4）、`docs/sql/v1.6.0.sql`（F5）和 `docs/sql/v1.6.1.sql`（F5 验收修复：F22 服务商侧原币退款核对表）。
  - 已执行过 `docs/sql/v1.6.0.sql` 的存量库：直接执行增量迁移脚本 `docs/sql/v1.6.1.sql` 即可安全升级，不修改任何历史资金或收款事实。
  - 已初始化系统菜单与角色的存量库：执行可重复种子 `docs/sql/v1.6.2.sql`，为普通销售角色 `SALES` 补齐问题单创建及查询权限（仅按既有菜单权限码绑定，不扩大其他角色，不修改账号或业务数据）。
- 重要实现兼容性修复：`SalesOrderMapper.xml#selectFinanceVersion` 在计算订单完结入账的 `preview_version` 摘要时，排除来源为 `COMPENSATION` 付款单及其退款/冲正/重记的 `fund_transaction`，确保订单未入账前先发生赔付实付不会破坏后续 F3 完结入账。

## 2. 菜单、权限码与数据范围

### 2.1 权限码矩阵

权限码在既有系统菜单与角色权限管理中配置，本仓库不内置初始化菜单或角色绑定脚本。所有操作按**当前切换后的角色（`roleCode`）与当前角色权限**实时校验，不合并账号其他角色权限。

| 权限码 | 用途 | 角色与数据范围要求 |
| --- | --- | --- |
| `sales-manager:sales-order-problem:query` | 问题单列表、统计、详情、财务版本、操作历史、关联付款查询、可关联订单选择 | 拥有 `sales-manager:sales-order:query-all` 的财务/管理员/超管查看全部；销售仅可查看原订单冻结 `salesperson_id` 等于本人的记录；代理仅可只读查看原订单冻结 `agent_id` 等于本人的记录；无范围身份返回空集或拒绝 |
| `sales-manager:sales-order-problem:create` | 新建问题单、可关联订单选择 | 财务/管理员/超管（全订单范围）、销售（仅本人归属订单）；代理只读不可新建 |
| `sales-manager:sales-order-problem:update` | 编辑问题单、开始处理、补充说明与附件、可关联订单选择 | 同上范围；首次财务确认后锁定原订单；已关闭/已作废不可编辑 |
| `sales-manager:sales-order-problem:confirm` | 首次财务确认、已确认后提交财务变更、重新确认变更 | **必须当前角色为财务/管理员/超管**（`SecurityUtils.requireFinanceRole()`）；兼任销售切换为 `SALES` 角色时即使拥有权限也会被拒绝（HTTP 403） |
| `sales-manager:sales-order-problem:close` | 关闭问题单 | 在订单可读范围内且满足全部 6 项关闭前置条件 |
| `sales-manager:sales-order-problem:void` | 作废问题单 | 未财务确认前允许有权限的销售/财务作废；已确认财务损失后**必须当前角色为财务/管理员/超管**才可作废；发生过任何实付或存在待核对交易时禁止作废 |
| 既有 `finance-manager:payment-order:query` | 统一付款列表（`ALL` / `COMPENSATION`）、统计角标、付款详情、操作历史 | `COMPENSATION` 来源仅对**当前财务/管理员/超管 + 该权限**开放；销售/代理不可访问统一付款页 |
| 既有 `finance-manager:payment-order:execute` | 从问题单安排赔付、补记线下实付、执行付款、登记待核对、核实成功/未扣款 | **必须当前角色为财务/管理员/超管** |
| 既有 `finance-manager:fund-transaction:query` | 问题单详情/赔付汇总返回关联资金流水与回单附件、`/fundTransaction/source` 来源回查 | 无此权限时，`detail`/`payments` 中 `transactions` 返回空数组，银行收款敏感字段裁剪 |
| 既有 `finance-manager:company-account:balance-query` | 资金流水中 `balanceBefore` / `balanceAfter` 展示 | 无此权限时流水余额字段返回 `null` |

### 2.2 敏感字段后端裁剪

- 销售、代理在 `GET /salesOrderProblem/detail` 与 `GET /salesOrderProblem/payments` 中可以看到赔付进度与付款单金额状态，但后端直接裁剪：
  - `payments[].accountName`、`payments[].bankName`、`payments[].accountNo`、`payments[].voucherAttachments` 置空（无 `finance-manager:payment-order:query` 且非财务/管理员角色时）；
  - `transactions` 置空（无 `finance-manager:fund-transaction:query` 时）。
- 财务/管理员无 `finance-manager:company-account:balance-query` 时，`transactions[].balanceBefore` 与 `transactions[].balanceAfter` 裁剪为 `null`。

## 3. 四维状态枚举与流转规则

系统持久化 2 组核心状态，派生 3 组实时业务进度，避免重复存储导致状态不一致。

### 3.1 持久化状态

1. **问题处理状态（`ProblemEnum.Status` -> `sales_order_problem.status`）**：
   - `DRAFT`：草稿（未确认前可编辑、可更换关联订单、可开始处理、可直接财务确认、可作废）
   - `PROCESSING`：处理中（开始处理或首次财务确认后进入）
   - `CLOSED`：已关闭（终态，满足全部关闭条件后人工关闭；付款结清不自动关闭）
   - `VOIDED`：已作废（终态，退出有效计损并作废全部未执行付款单）

2. **财务版本状态（`ProblemEnum.RevisionStatus` -> `sales_order_problem_revision.status`）**：
   - `DRAFT`：待确认版本（每张问题单最多 1 份，由部分唯一索引 `uk_sales_order_problem_revision_draft` 保证）
   - `CONFIRMED`：当前生效确认版本（每张问题单最多 1 份，由 `uk_sales_order_problem_revision_confirmed` 保证）
   - `SUPERSEDED`：被新版本替代的历史确认版本（重新确认时与新版本同事务切换，永久留存）
   - `VOIDED`：随问题单作废而退出生效的历史版本

### 3.2 实时派生进度

3. **财务确认进度（`ProblemEnum.FinanceConfirmStatus` -> `financeConfirmStatus`）**：
   - `UNCONFIRMED`：无有效 `CONFIRMED` 版本
   - `CONFIRMED`：存在 `CONFIRMED` 版本且无 `DRAFT` 变更版本
   - `CHANGE_PENDING`：同时存在 `CONFIRMED` 版本和待确认 `DRAFT` 版本（此期间原生效版本继续作为经营结果依据，待确认内容不提前生效，且**冻结新增安排、线下补记、付款执行与待核对登记**，防止绕过变更）

4. **赔付执行进度（`ProblemEnum.CompensationProgress` -> `compensationProgress`）**：
   - `UNCONFIRMED`：尚未财务确认（未确定是否赔付）
   - `NO_COMPENSATION`：已确认 `confirmedCompensationAmount = 0`（无需赔付）
   - `UNKNOWN`：存在任一状态为 `UNKNOWN` 的赔付资金记录（优先级高于余额判断，期间禁止重付、修改、作废、关闭及退款/冲正）
   - `PENDING`：已确认赔付金额 > 0 且有效已付净额 = 0
   - `PARTIAL`：0 < 有效已付净额 < 确认赔付总额
   - `PAID`：有效已付净额 >= 确认赔付总额（且无 `UNKNOWN` 记录）

5. **例外扣成进度（`ProblemEnum.DeductionStatus` -> `deductionStatus`）**：
   - `NONE`：未确认或 `confirmedDeductionAmount = 0`（公司全部承担，默认）
   - `PENDING`：已确认 `confirmedDeductionAmount > 0`（本期仅保留待处理决定，阻断关闭，不自动扣工资、不改原提成、不生成负提成或资金流水）

### 3.3 其他业务枚举

- **问题类型（`ProblemEnum.ProblemType`，可选）**：`QUALITY`（质量异常）、`DAMAGE_SHORTAGE`（破损短少）、`DELAY`（交期延误）、`RESHIPMENT`（售后补发）、`DISCOUNT`（客诉折让）、`OTHER`（其他）。
- **已计损来源类型（`ProblemEnum.LossSourceType`）**：`ORDER_SETTLEMENT`（原订单结算，关联 `sales_order_completion.id`）、`ORDER_COST`（订单成本，关联 `sales_order_cost.id`）、`PURCHASE_ORDER`（关联采购单，关联 `purchase_order.id`）、`PROBLEM_LOSS_ITEM`（其他问题损失明细，关联同订单其他未作废问题单当前生效版本的新增损失明细 `sales_order_problem_loss_item.id`）。`sourceType` 与 `sourceId` 成对填写；均为空表示本次**新增人民币损失**。
- **操作历史动作（`ProblemEnum.ChangeAction`）**：`CREATE_DRAFT`、`CREATE`、`UPDATE`、`START_PROCESSING`、`SUPPLEMENT_RESOLUTION`、`CONFIRM`、`SUBMIT_CHANGE`、`RECONFIRM`、`CLOSE`、`VOID`、`ARRANGE_PAYMENT`、`OFFLINE_PAYMENT`、`EXECUTE_PAYMENT`、`RECORD_UNKNOWN`、`CONFIRM_SUCCESS`、`CONFIRM_FAILED`、`FUND_REFUND`、`FUND_REVERSE`、`FUND_CORRECT`。

## 4. 金额计算、精度、财务版本与关闭/作废规则

### 4.1 金额与精度

- 所有外部金额入参由 Controller 严格校验原始小数位（最多 2 位小数，`BigDecimal` 精确处理，不使用 `double` 或依赖数据库隐式舍入）。
- **原币与人民币完全隔离**：
  - `originalLossAmount`（原订单销售币种损失）选填；`null` 表示未记录，`0` 表示明确记录为零，二者严格区分。
  - `lossAmount`（人民币确认损失）独立录入，允许 `0`，不要求 `originalLossAmount` 存在，**禁止自动折算、反算汇率或跨币种汇总**。
- **损失组成明细核对（`sales_order_problem_loss_item`）**：
  - `lossAmount = 0` 时不得传明细（空数组或 null），且 `newLossAmount = 0`、`compensationAmount = 0`、`deductionAmount = 0`。
  - `lossAmount > 0` 时必须至少包含 1 条正金额明细，且：
    - $\sum \text{lossItems[].amount} = \text{lossAmount}$
    - $\sum_{\text{sourceType IS NULL}} \text{lossItems[].amount} = \text{newLossAmount}$（若请求省略 `newLossAmount` 则按此自动计算；若显式传入则必须一致）
    - $0 \le \text{newLossAmount} \le \text{lossAmount}$
    - 带 `sourceType` 的已计损明细必须通过真实性、归属本订单、有效性及累计可引用金额上限校验：
      - `ORDER_SETTLEMENT`：`sourceId = sales_order_completion.id`（未删除且属于本订单），累计引用额 $\le$ 该结算 `settlement_amount`；**仅作计损追溯，可赔付贡献为 0**；
      - `ORDER_COST`：`sourceId = sales_order_cost.id`（未删除且属于本订单），本单所有有效问题单引用同一成本的累计额 $\le$ 该成本 `amount`；若关联采购单（`purchase_order_id IS NOT NULL`），与 `PURCHASE_ORDER` 合并按同一采购单核算引用上限与可赔付上限；人工成本（无采购单）未产生公司资金付款单，可赔付贡献取引用额；
      - `PURCHASE_ORDER`：`sourceId = purchase_order.id`（未删除、未取消、属于本订单且存在 `APPROVED` 版本），合并其关联 `ORDER_COST` 累计引用额 $\le$ 批准 `total_amount`；可赔付贡献扣除该采购单已有采购/报销付款单占用（已安排、有效已付净额、待核对交易，退款后按有效净额更新）及其他已确认问题单借用的赔付额度；
      - `PROBLEM_LOSS_ITEM`：`sourceId = 同订单其他未作废问题单当前 CONFIRMED 版本的新增损失明细 sales_order_problem_loss_item.id`（不得引用自身或二级链式引用），累计引用额 $\le$ 目标明细 `amount`；可赔付贡献受目标源问题单剩余未占用新增损失池（`src.newLossAmount - max(src.confirmedComp, src.paymentOccupied) - otherBorrowed`）约束。
- **同源防重复赔付核算（全链路复核）**：
  - 确认赔付总额及当前占用总额不得超过本版本精确核算的 `maxCompensableAmount`（超过报 `order.problem.compensation-exceeds-compensable`），同时反向保护被其他有效问题单借用赔付额度的源问题单；
  - 首次确认、提交变更、重新确认、安排赔付、线下补记、付款执行、结果待核对登记/核实成功及资金更正调增均在 `sales_order` 行锁内实时复核该上限，并发下亦不重复占用或超付。

### 4.2 经营结果与例外扣成

- **处理后经营结果**：
  $$\text{orderAdjustedOperatingResult} = \text{原订单已入账 final\_profit\_amount} - \sum \text{本订单未作废问题单当前有效 CONFIRMED 版本 new\_loss\_amount}$$
  - 原订单未完成 F3 正式入账（无 `sales_order_completion` 或 `fund_transaction_id IS NULL`）时，`orderPosted = false`，`orderOriginalFinalProfit` 与 `orderAdjustedOperatingResult` 返回 `null`（前端展示“待入账后计算”），不伪造原利润；后续原订单入账后自动可回查正确经营结果。
  - 原订单原始结算收入、成本、最终利润、销售提成、代理佣金、已生成/已发工资与代理佣金单**保持完全不变**。
  - 确认损失与确认赔付额度均**不更新公司余额、不生成资金流水**；实际赔付**不再扣减经营结果**。
- **例外扣成（`deductionAmount > 0`）**：
  - 自动绑定原订单冻结销售员 `sales_order.salesperson_id`。
  - 必填 `deductionReason` 与 `deductionBasis`。
  - 前置条件：原订单已完成 F3 正式入账且冻结 `salesperson_amount > 0`（无有效依据时报 `order.problem.deduction-no-basis`）。
  - 额度上限：$\text{deductionAmount} \le \text{lossAmount}$，且 $\text{deductionAmount} \le \text{salesperson\_amount} - \text{同订单其他未作废问题单已确认占用额}$（重新确认自身版本时不重复计入自身原占用）。
  - 计划公司承担：$\text{plannedCompanyBearAmount} = \text{lossAmount} - \text{deductionAmount}$；拟扣金额未收回前不抵减经营损失、不入资金流水。

### 4.3 财务版本变更与重新确认

- 首次确认前可在 `/create`、`/update` 中保存草稿财务字段，写入唯一 `DRAFT` 财务版本；首次 `/confirm` 后原订单永久锁定不可换单（`orderLocked = true`），若状态为 `DRAFT` 自动推进为 `PROCESSING`。
- 已确认后调用 `/revision/change` 必须填 `changeReason`，创建或更新待确认 `DRAFT` 版本，原 `CONFIRMED` 版本保持不变。
- 若新确认赔付总额小于当前有效已付净额，直接拒绝（`order.problem.compensation-below-paid`）。
- **已引用来源明细保护（提交变更与重新确认双端锁内校验）**：
  - 若当前生效 `CONFIRMED` 版本的损失明细正被同订单其他未作废问题单的有效版本引用，新版本不得删除、替换（改名或改为已计损来源）或将其金额降低至当前已引用总额以下，否则拒绝并返回 `order.problem.change-referenced-loss-protected`（附带关联问题单号、明细说明及已引用金额）；
  - 普通方案修改（被引用明细保持不低于已引用金额）允许变更，重新确认同事务自动将同订单其他有效/待确认问题单对旧明细的引用重绑定至新生效版本对应明细，避免悬空指向 `SUPERSEDED`，同时完整保留原 `SUPERSEDED` 版本及历史快照。
- **部分实付后降额联动调整付款单（提交变更预检 + 重新确认同事务执行）**：
  - 降额后若有效安排与已付合计超过新确认赔付总额：
    1. 优先作废从未产生实付且无待核对的 `ACTIVE` 付款单（记录 `voidedPaymentIds`）；
    2. 若仍超出：当新确认赔付总额恰好等于有效已付净额（全部未执行余额归零）或仅存在唯一一张有剩余未执行额度的部分已付 `ACTIVE` 付款单时，同事务精确缩减对应 `payment_order.amount` 并递增付款单 `version`（历史实付流水与收款快照完全保留，变更前后付款金额写入 `ProblemChangeSnapshot.adjustedPayments`）；
    3. 若存在多张部分已付且各有剩余未执行额度的 `ACTIVE` 付款单且新确认赔付总额高于有效已付净额，系统无法无歧义自动分配扣减，在提交变更与重新确认前明确阻断（`order.problem.compensation-reduction-ambiguous`）。
- 调用 `/revision/reconfirm` 在同一事务中：
  1. 复核新确认赔付总额 $\ge$ 当前有效已付净额、无 `UNKNOWN` 交易、同源可赔付额度与反向赔付池、已引用明细完整性及降额付款单调整计划；
  2. 校验同订单销售提成可扣额度（并发锁定 `sales_order`）；
  3. 执行付款单释放作废或金额缩减；
  4. 将旧 `CONFIRMED` 版本置为 `SUPERSEDED`，新 `DRAFT` 版本置为 `CONFIRMED`，重绑定同订单其他有效问题单引用，刷新问题单版本并追加 `RECONFIRM` 变更记录（含前后完整快照、金额差额、`voidedPaymentIds` 与 `adjustedPayments`）。

### 4.4 关闭与作废保护

- **关闭（`POST /salesOrderProblem/close`）** 必须同时满足 6 项条件，否则返回对应错误并同时在 `detail.closeBlockReasons` 提供前端提示：
  1. 处理说明 `resolution` 非空；
  2. 财务已有效确认（存在 `CONFIRMED` 版本）；
  3. 无未确认财务变更（`financeConfirmStatus != CHANGE_PENDING`）；
  4. 明确无需赔付或赔付已全部结清（`compensationProgress IN ('NO_COMPENSATION', 'PAID')`）；
  5. 无结果待核对交易（`hasUnknownTransaction = false`）；
  6. 无待处理的例外扣成（`confirmedDeductionAmount = 0`）。
- **作废（`POST /salesOrderProblem/void`）**：
  - 必填作废原因 `reason`；
  - 存在任何历史实付（即使全额退回或冲正）或任何 `UNKNOWN` 交易时**永久禁止作废**（`order.problem.void-has-payment` / `order.problem.payment-unknown-exists`）；
  - 已确认过财务损失的作废必须由当前财务/管理员角色操作；
  - 同事务内将问题单置为 `VOIDED`，将全部未终态财务版本（`DRAFT`/`CONFIRMED`）置为 `VOIDED`，并将关联未执行的 `ACTIVE` 赔付付款单置为 `VOIDED`（释放占用，退出有效计损）。

## 5. 问题订单接口（`/salesOrderProblem`）

全部接口返回 `JsonResult<T>`，需登录。分页统一 `pageNum`（默认 1）、`pageSize`（默认 15，范围 1～100），返回 `IPage<T>`（含 `records`、`total`）。雪花 ID 前端按字符串处理。

| 方法与路径 | 权限 | 请求模型 | 响应 `data` |
| --- | --- | --- | --- |
| `GET /salesOrderProblem/list` | `sales-order-problem:query` | `SalesOrderProblemQueryVO` + `pageNum` + `pageSize` | `IPage<SalesOrderProblemVO>`（列表不含明细数组与流水） |
| `GET /salesOrderProblem/stat` | `sales-order-problem:query` | `SalesOrderProblemQueryVO`（与列表同筛选、同权限） | `SalesOrderProblemStatVO` |
| `GET /salesOrderProblem/detail?id=` | `sales-order-problem:query` | `id` | `SalesOrderProblemVO`（含版本、附件、付款单、流水及操作可用性） |
| `GET /salesOrderProblem/order/options` | `query` / `create` / `update` 任一 | `ProblemOrderOptionVO` 筛选字段 + `pageNum` + `pageSize` | `IPage<ProblemOrderOptionVO>`（覆盖全部订单状态） |
| `POST /salesOrderProblem/create` | `sales-order-problem:create` | `SalesOrderProblemVO` | `SalesOrderProblemVO` |
| `POST /salesOrderProblem/update` | `sales-order-problem:update` | `SalesOrderProblemVO`（含 `id`、`version`、`requestId`） | `SalesOrderProblemVO` |
| `POST /salesOrderProblem/start` | `sales-order-problem:update` | `SalesOrderProblemActionVO`（`id`、`version`、`requestId`） | `SalesOrderProblemVO` |
| `POST /salesOrderProblem/supplement` | `sales-order-problem:update` | `SalesOrderProblemVO`（`id`、`version`、`requestId`、`resolution`、`attachmentIds`） | `SalesOrderProblemVO` |
| `POST /salesOrderProblem/confirm` | `sales-order-problem:confirm` + 财务/管理角色 | `SalesOrderProblemConfirmVO` | `SalesOrderProblemVO` |
| `POST /salesOrderProblem/revision/change` | `sales-order-problem:confirm` + 财务/管理角色 | `SalesOrderProblemConfirmVO`（`changeReason` 必填） | `SalesOrderProblemVO` |
| `POST /salesOrderProblem/revision/reconfirm` | `sales-order-problem:confirm` + 财务/管理角色 | `SalesOrderProblemActionVO` | `SalesOrderProblemVO` |
| `POST /salesOrderProblem/close` | `sales-order-problem:close` | `SalesOrderProblemActionVO` | `SalesOrderProblemVO` |
| `POST /salesOrderProblem/void` | `sales-order-problem:void`（已确认需财务/管理角色） | `SalesOrderProblemActionVO`（`reason` 必填） | `SalesOrderProblemVO` |
| `GET /salesOrderProblem/revisions?problemId=` | `sales-order-problem:query` | `problemId` | `List<SalesOrderProblemRevisionVO>`（按创建时间/ID 倒序） |
| `GET /salesOrderProblem/changes?problemId=` | `sales-order-problem:query` | `problemId` + `pageNum` + `pageSize` | `IPage<SalesOrderProblemChangeVO>`（含前后快照、差额、操作人与角色） |
| `GET /salesOrderProblem/payments?problemId=` | `sales-order-problem:query` | `problemId` | `SalesOrderProblemPaymentsVO`（赔付汇总 + 付款单 + 资金流水） |
| `POST /salesOrderProblem/payment/arrange` | `payment-order:execute` + 财务/管理角色 | `ProblemCompensationPaymentVO` | `PaymentOrderVO` |
| `POST /salesOrderProblem/payment/offline` | `payment-order:execute` + 财务/管理角色 | `ProblemCompensationPaymentVO`（含 `accountId`、`occurredAt`、`attachmentIds`） | `PaymentOrderVO` |

### 5.1 关键请求与响应字段说明

- **列表/统计筛选 `SalesOrderProblemQueryVO`**：
  `problemNumber`、`orderId`、`orderNumber`、`customerName`、`salespersonId`、`salespersonName`、`problemType`、`status`、`financeConfirmStatus`、`compensationProgress`、`deductionStatus`、`discoveredFrom`（`YYYY-MM-DD`）、`discoveredTo`（`YYYY-MM-DD`，须 $\ge$ `discoveredFrom`）。
- **统计响应 `SalesOrderProblemStatVO`**：
  `totalCount`、`draftCount`、`processingCount`、`closedCount`、`voidedCount`、`confirmedLossAmount`（CNY 有效确认损失）、`newLossAmount`（CNY 有效新增计损）、`confirmedCompensationAmount`（CNY 有效确认赔付）、`paidCompensationAmount`（CNY 有效已付净额）、`remainingCompensationAmount`（CNY 剩余待付）、`originalLossByCurrency`（`CurrencyAmountVO[]`：`currency`、`amount`、`count`，按原销售币种分别汇总，**绝不跨币种相加**）。
- **可关联订单选择 `ProblemOrderOptionVO`**：
  - 查询参数：`keyword`（模糊匹配订单号、客户名、联系人或订单商品名称）、`salespersonId`、`currency`（`CNY`/`TWD`）、`status`（不传返回全部状态，包含 `RECEIVING`/`PENDING_COMPLETION`/`COMPLETED`/`CANCELLED` 等）。
  - 返回字段：`id`、`orderNumber`、`customerName`、`contactName`、`salespersonId`、`salespersonName`、`agentId`、`agentName`、`currency`、`status`、`totalAmount`、`taxAmount`、`receivableAmount`、`problemCount`（已关联未作废问题单数）、`postingStatus`、`finalProfitAmount`、`effectiveNewLossAmount`、`adjustedOperatingResult`、`salesCommissionTotal`、`salesCommissionUsed`、`salesCommissionAvailable`、`salesCommissionDeductible`、`gmtCreate`。
- **新建/编辑 `SalesOrderProblemVO`**：
  - 必填：`requestId`（UUID）、`orderId`、`title`（≤256）、`discoveredDate`（`YYYY-MM-DD`）、`description`（≤4000）、`cause`（≤2000）；编辑额外必填 `id`、`version`。
  - 选填：`problemType`、`originalLossAmount`（非负，≤2 位小数，允许显式 `0`，留空为 `null`）、`resolution`（≤4000）、`submit`（仅新建有效：`true` 进入 `PROCESSING`，否则 `DRAFT`）、`attachmentIds`（`ORDER_PROBLEM_ATTACHMENT` 附件 ID 列表）；未确认前还可附带草稿财务字段 `lossAmount`、`newLossAmount`、`lossRemark`、`lossItems`、`compensationAmount`、`compensationRemark`、`deductionAmount`、`deductionReason`、`deductionBasis`。
- **问题单详情 `SalesOrderProblemVO` 关键派生字段**：
  - 四维状态：`status`、`financeConfirmStatus`、`compensationProgress`、`deductionStatus`、`orderLocked`、`hasUnknownTransaction`；
  - 有效财务金额：`confirmedLossAmount`、`confirmedNewLossAmount`、`confirmedCompensationAmount`、`confirmedDeductionAmount`、`plannedCompanyBearAmount`；
  - 赔付六维金额：
    - `confirmedCompensationAmount`：已确认赔付总额
    - `scheduledCompensationAmount`：当前有效付款单安排总额
    - `unexecutedScheduledAmount`：已安排未执行占用额（$\sum \max(\text{order.amount} - \text{order.netPaid}, 0)$）
    - `paidCompensationAmount`：有效已付净额（全部关联赔付付款单 `POSTED` 资金链净支出）
    - `remainingCompensationAmount`：剩余待付金额（$\text{confirmedCompensationAmount} - \text{paidCompensationAmount}$）
    - `schedulableCompensationAmount`：尚可新安排额度（$\max(\text{remainingCompensationAmount} - \text{unexecutedScheduledAmount}, 0)$）
  - 经营结果与可扣提成：`orderPosted`、`orderOriginalFinalProfit`、`orderTotalEffectiveNewLoss`、`orderAdjustedOperatingResult`、`salesCommissionTotal`、`salesCommissionUsedByOthers`、`salesCommissionAvailable`、`salesCommissionDeductible`；
  - 版本与关联：`confirmedRevision`、`draftRevision`、`attachments`、`payments`、`transactions`；
  - 操作可用性：`canEdit`、`canStartProcessing`、`canSupplement`、`canConfirm`、`canSubmitChange`、`canReconfirm`、`canArrangePayment`、`canClose`、`closeBlockReasons`、`canVoid`、`voidBlockReason`。

## 6. 统一订单赔付与付款管理扩展（`/paymentOrder`）

### 6.1 赔付安排与线下补记

- **安排待执行赔付单（`POST /salesOrderProblem/payment/arrange`）**：
  - 必填：`problemId`、`problemVersion`、`requestId`、`payeeName`（≤128）、`accountName`（≤128）、`bankName`（≤128）、`accountNo`（≤64，字符串原样保存并**保留前导零**）、`amount`（CNY > 0，≤2 位小数）。
  - 校验问题单处于已确认且非 `CHANGE_PENDING`、非 `CLOSED`/`VOIDED`、无 `UNKNOWN` 交易、确认赔付总额 > 0，且 `amount <= schedulableCompensationAmount`。
  - 生成 `payment_order`（`source_type = 'COMPENSATION'`，`source_id = problemId`，`payee_id = NULL`，`purchase_order_id/revision_id/payment_stage = NULL`，`status = 'ACTIVE'`），**不扣减公司余额**，每张付款单冻结创建时的收款资料快照，后续新增其他付款单不覆盖历史快照。
- **补记线下已付赔付（`POST /salesOrderProblem/payment/offline`）**：
  - 在上述必填字段基础上额外必填：`accountId`（已启账、启用、允许付款的 CNY 公司账户）、`occurredAt`（实际付款时间，不得早于账户启账截止时点）、`attachmentIds`（至少 1 份合法的 `FUND_TRANSACTION_VOUCHER` 回单附件）。
  - 校验 `amount <= schedulableCompensationAmount` 与公司账户余额充足后，**在同一事务内**：生成该笔 `payment_order`（已全额实付，不生成重复待付款单）+ 调用 `IFundPostingService.postPayment` 写入唯一 `POSTED` 支出流水并扣减余额 + 递增问题单版本与追加 `RECORD_OFFLINE_PAYMENT` 变更留痕。若凭证绑定或任意步骤失败整笔回滚。

### 6.2 统一付款管理接口扩展

沿用既有 `/paymentOrder/*` 接口，现正式支持 `COMPENSATION` 业务来源（与 F2 采购/报销、F4 工资/代理佣金共存，各自保持既有规则）：

| 接口 | F5 扩展行为 |
| --- | --- |
| `GET /paymentOrder/list` | `tab` 新增 `COMPENSATION`（订单赔付）；`ALL` 包含 `COMPENSATION`；`keyword` 额外匹配 `problem_number` 与关联原订单 `order_number`；返回 `PaymentOrderVO` 新增 `problemNumber`（及复用 `orderId`、`orderNumber`）。订单赔付页签展示全部已生成付款单（待支付、部分已付、已付清、结果待核对、变更待确认、已作废）；仅确认赔付额度尚未安排付款单的不进入列表 |
| `GET /paymentOrder/stat` | `PaymentOrderStatVO` 新增 `compensationExecutableCount`（统计 `source_type = 'COMPENSATION'`、`status = 'ACTIVE'`、所属问题单未关闭未作废且非 `CHANGE_PENDING`、无 `UNKNOWN` 交易、且付款单剩余与问题单剩余均 > 0 的可立即执行笔数），并计入汇总角标 |
| `GET /paymentOrder/detail?id=` | 返回 `COMPENSATION` 付款单详情、关联 `problemNumber`、`orderNumber`、有效已付净额、剩余可执行额、`executable` 及 `blockReason` |
| `POST /paymentOrder/execute` | 支持 `COMPENSATION` **分笔执行**（F4 工资/代理仍仅整单执行，F2 采购保持不变）；同时校验当前付款单剩余额与问题单整体剩余待付额、问题单非 `CHANGE_PENDING`/非终态、账户与启账时间、余额与回单附件；支持从问题单入口与付款管理入口交替执行同一付款单；成功后递增付款单与问题单版本并追加 `PAYMENT_EXECUTE` 留痕 |
| `POST /paymentOrder/unknown/record` | 登记 `COMPENSATION` 银行结果待核对（保留原账户、金额、时间与收款快照，不扣余额）；登记后锁定该问题单全部赔付付款单，禁止重付、修改、作废、关闭及退款/更正 |
| `POST /paymentOrder/unknown/confirm-success` | 核实原交易扣款成功：按原账户、金额与时间仅补记一次 `POSTED` 流水、扣减余额、更新进度并追加 `PAYMENT_UNKNOWN_SUCCESS` 留痕 |
| `POST /paymentOrder/unknown/confirm-failed` | 核实原交易未扣款：将 `UNKNOWN` 标记为 `FAILED`（不计实付净额），解锁后允许继续原付款单或安排新执行，并追加 `PAYMENT_UNKNOWN_FAILED` 留痕 |
| `GET /paymentOrder/changes?paymentId=` | 查询 `COMPENSATION` 付款单关联操作历史（来源于 `sales_order_problem_change` 中涉及该付款单或资金调整的记录） |

### 6.3 资金异常处理与来源回查（`PurchaseFundGuard` & `/fundTransaction`）

- `PurchaseFundGuard` 已完整接入 `COMPENSATION` 来源（`beforeRefund`、`beforeReverse`、`beforeCorrect`、`afterAdjustment`）：
  - 若所属问题单已作废（`VOIDED`）、处于 `CHANGE_PENDING` 或存在 `UNKNOWN` 交易（冲正/更正），禁止对关联赔付流水执行对应资金调整；
  - 更正重记（`POST /fundTransaction/correct`）调增金额时，校验新有效净额不超过当前付款单剩余额度、问题单剩余待付额度及同源可赔付额度（超额报 `order.problem.payment-exceeds-order` / `order.problem.payment-exceeds-confirmed` / `order.problem.compensation-exceeds-compensable`）；
  - 真实公司 CNY 退款（`POST /fundTransaction/refund`）、单独冲正（`POST /fundTransaction/reverse`）与更正重记成功后，在同一事务内自动递增付款单与问题单版本，并向 `sales_order_problem_change` 追加 `FUND_REFUND` / `FUND_REVERSE` / `FUND_CORRECT` 留痕；付款单与问题单实付净额、剩余待付及可执行状态自动按 `POSTED` 资金链净额重新计算；
  - **已关闭问题单发生退款/冲正/调减更正的恢复机制**：真实资金事实正常登记并更新账户余额；若调整后该问题单有效已付净额低于当前确认赔付总额（即不再满足关闭条件），在同一事务内自动将问题单状态由 `CLOSED` 恢复为 `PROCESSING`，完整保留原 `CLOSE` 历史记录，并在本次 `FUND_REFUND` / `FUND_REVERSE` / `FUND_CORRECT` 留痕中记录 `reopenedFromClosed = true`、`reopenReason`、操作人、角色及时间；**不自动修改确认损失或赔付决定，不自动重复支付**。恢复后可继续补付剩余金额，或通过有依据的财务变更调整赔付决定，重新结清后允许再次关闭；若等额更正未使有效已付净额低于确认赔付总额，问题单保持 `CLOSED`。
  - **已发生过实付事实的问题单，即使全额退款或冲正，仍禁止作废**（保留真实实付历史）。
- `GET /fundTransaction/source?id=` 返回的 `FundTransactionSourceVO` 新增 `problemId` 与 `problemNumber` 字段，供资金流水页直接跳回来源问题单及关联原订单。

### 6.4A 服务商侧客户原币真实退款核对接口（F22，`/orderPayment`）

为解决已生效客户原币收款在服务商侧发生真实退款时的独立核对追溯，扩展既有 `/orderPayment` 控制器，**绝不以订单取消、审批驳回或修改已生效收款代替真实退款，绝不生成公司 CNY 资金流水，绝不自动按汇率推算**：

| 方法与路径 | 权限 | 请求模型 | 响应 `data` |
| --- | --- | --- | --- |
| `POST /orderPayment/provider-refund` | `finance-manager:sales-order-payment:review` + 财务/管理角色 | `SalesOrderPaymentRefundVO`（必填 `paymentId`、`amount`、`refundedAt`、`reason`、`attachmentIds`、`requestId`；可选 `currency`、`remark`） | `SalesOrderPaymentRefundVO` |
| `GET /orderPayment/provider-refund/list` | 订单查询或收款审核查询（代理角色拒绝） | `orderId` 或 `paymentId`（至少传其一） | `List<SalesOrderPaymentRefundVO>` |

- 校验规则：
  - 目标 `sales_order_payment` 必须为 `EFFECTIVE`（已生效）；若传入 `currency` 必须与原订单币种一致（`CNY`/`TWD`）；
  - `refundedAt` 不能早于原收款 `paidAt`、不能晚于当前时间；
  - 同一笔已生效客户收款允许分次登记，累计服务商侧退款额 $\le$ 原收款 `amount`；
  - 至少上传 1 份当前账号的 `ORDER_PAYMENT_VOUCHER` 凭证；按 `(create_user, request_id)` + `request_hash` 保证幂等；
  - 原 `sales_order_payment` 记录（金额、币种、状态、审批信息与原凭证）、原订单状态与已入账结果、公司 CNY 账户余额及 `fund_transaction` 均**保持完全不变**；后续公司实际退 CNY 时继续沿用 `POST /fundTransaction/refund` 按实际金额与公司资金回单独立登记。
- `SalesOrderPaymentVO`（`/orderPayment/list`、`/orderPayment/review/page`、`/orderPayment/detail`）新增只读核对字段：
  - `providerRefundedAmount`：该笔收款已登记的服务商侧原币退款合计；
  - `providerRemainingRefundableAmount`：该笔已生效收款剩余可登记的服务商侧原币退款额；
  - `providerRefunds`（仅 `detail` 返回）：服务商侧原币退款核对记录明细列表（含原账户快照与授权凭证 URL）。

### 6.4 原销售订单接口扩展（`/salesOrder`）

- `GET /salesOrder/list` 与 `GET /salesOrder/detail` 返回的 `SalesOrderVO` 新增只读问题汇总字段：
  - `problemCount`（`Integer`）：该订单关联的未作废问题单数量
  - `effectiveProblemNewLossAmount`（`BigDecimal`）：该订单所有未作废问题单当前有效版本新增人民币损失合计
  - `adjustedOperatingResult`（`BigDecimal`，未入账为 `null`）：问题处理后经营结果（`completion.finalProfitAmount - effectiveProblemNewLossAmount`）
  - `problems`（`List<SalesOrderProblemSummaryVO>`，仅 `detail` 返回）：该订单关联问题单只读摘要列表

## 7. 并发锁顺序、幂等键与错误码

### 7.1 死锁避免与事务锁顺序

所有写事务严格遵循全局统一锁顺序（与 F1～F4 资金锁顺序完全兼容）：

1. 人工请求幂等锁（PostgreSQL transaction advisory lock：`problem_req:<userId>` / `payment_req:<userId>`）
2. 原销售订单行锁（`sales_order FOR UPDATE`，按 ID 升序）
3. 问题单行锁（`sales_order_problem FOR UPDATE`）
4. 问题单财务版本行锁（`sales_order_problem_revision FOR UPDATE`，按 ID 升序）
5. 关联赔付付款单行锁（`payment_order FOR UPDATE`，按 ID 升序）
6. 资金流水 / 账户行锁（`fund_transaction` -> `company_account FOR UPDATE`，按 ID 升序）

### 7.2 幂等与乐观锁

- 所有人工写接口均要求传入 UUID 格式的 `requestId`；按 `(create_user, request_id)` 配合数据库部分唯一索引 `uk_sales_order_problem_change_request` 与规范化请求内容 SHA-256 摘要实现幂等：
  - 同一操作人以同一 `requestId` 重试**相同业务内容** -> 直接返回原成功结果（即使目标版本已推进）；
  - 同一操作人以同一 `requestId` 提交**不同业务内容** -> 拒绝并返回 `order.problem.request-conflict`；
  - 乐观锁版本不匹配 -> 返回 `order.problem.version-conflict` / `order.problem.revision-version-conflict`。

### 7.3 常见错误码（已完整维护中简、中繁、英三语言国际化提示）

| i18n Key | 触发场景 |
| --- | --- |
| `order.problem.not-found` | 问题单不存在或超出当前角色数据范围 |
| `order.problem.request-conflict` | 同一 `requestId` 提交了不同业务内容 |
| `order.problem.version-conflict` | 问题单已被他人修改，请刷新后重试 |
| `order.problem.order-locked` | 首次财务确认后禁止更换关联原订单 |
| `order.problem.loss-items-sum-mismatch` | 损失组成明细合计不等于确认人民币损失 |
| `order.problem.new-loss-mismatch` | 新增人民币损失不等于无已计损来源明细合计 |
| `order.problem.loss-source-exceeds` | 已计损来源引用金额超过来源剩余可引用额度 |
| `order.problem.compensation-exceeds-loss` | 确认赔付总额超过确认人民币损失 |
| `order.problem.compensation-exceeds-compensable` | 确认赔付或占用总额超过同源剩余可赔付额度（防同源重复赔付及保护下游赔付池） |
| `order.problem.compensation-below-paid` | 新确认赔付总额低于当前有效已付净额 |
| `order.problem.compensation-reduction-ambiguous` | 存在多张部分已付且仍有剩余额度的付款单，无法无歧义自动分配本次降额 |
| `order.problem.change-referenced-loss-protected` | 财务变更试图删除、替换或过度降低已被其他有效问题单引用的损失明细（附关联问题单号） |
| `order.problem.deduction-unavailable` | 原订单未入账或无正数销售提成，无有效可扣依据 |
| `order.problem.deduction-exceeds` | 例外拟扣金额超过原订单当前剩余可扣销售提成 |
| `order.problem.change-pending` | 存在待确认财务变更，当前操作已冻结 |
| `order.problem.unknown-payment-pending` | 存在结果待核对赔付交易，请先核实原交易结果 |
| `order.problem.compensation-exceeds-schedulable` | 本次安排或补记金额超过问题单尚可安排额度 |
| `order.problem.payment-exceeds-order` | 本次执行或更正金额超过当前付款单剩余额度 |
| `order.problem.payment-exceeds-confirmed` | 本次执行或更正金额超过问题单整体剩余待付额度 |
| `order.problem.resolution-required` | 缺少完整处理说明，无法关闭 |
| `order.problem.not-confirmed` | 尚未完成财务确认，无法关闭 |
| `order.problem.compensation-unsettled` | 赔付尚未全部结清，无法关闭 |
| `order.problem.deduction-pending` | 存在待处理例外扣成决定，无法关闭 |
| `order.problem.void-has-payment` | 已发生真实赔付记录，禁止作废问题单 |
| `order.problem.void-referenced-by-other` | 其他有效问题单引用了本问题单的损失明细，请先处理关联引用后再作废（附关联问题单号） |
| `order.payment.refund-not-effective` | 仅已生效客户收款可登记服务商侧原币退款核对记录 |
| `order.payment.refund-currency-mismatch` | 服务商侧原币退款币种必须与原订单销售币种一致 |
| `order.payment.refund-time-before-payment` | 服务商侧退款时间早于原客户收款时间 |
| `order.payment.refund-exceeds` | 本次服务商侧原币退款金额超过该笔收款剩余可核对退款金额 |

## 8. 附件上传模型与权限

- **问题单证明附件**：先调用 `POST /attachment/upload?model=ORDER_PROBLEM_ATTACHMENT` 上传，再将 `attachmentIds` 随 `/create`、`/update`、`/supplement` 提交绑定。服务端校验：附件存在且未删除、对象路径前缀为 `order/problem-attachment/`、由当前用户上传（或已绑定本问题单）、且未被其他问题单占用。预览/下载 URL 仅在通过问题单权限校验的 `/detail` 中签发。
- **赔付银行回单附件**：调用 `POST /attachment/upload?model=FUND_TRANSACTION_VOUCHER` 上传，随 `/salesOrderProblem/payment/offline` 或 `/paymentOrder/execute` 提交。仅在具备 `finance-manager:fund-transaction:query` / `finance-manager:payment-order:query` 授权的查询中返回临时授权下载 URL。

## 9. 典型请求与响应示例

### 9.1 首次财务确认（含已计损引用 + 新增计损 + 赔付决定）

请求 `POST /salesOrderProblem/confirm`：

```json
{
  "id": 88001,
  "version": 1,
  "requestId": "6f9619ff-8b86-d011-b42d-00cf4fc964ff",
  "lossAmount": 320.00,
  "newLossAmount": 220.00,
  "lossRemark": "含已计入订单成本运费 100 元及新增破损赔付 220 元",
  "lossItems": [
    {
      "itemName": "原订单已计运费",
      "amount": 100.00,
      "sourceType": "ORDER_COST",
      "sourceId": 51001,
      "remark": "仅引用不重复扣减"
    },
    {
      "itemName": "客户现金赔付",
      "amount": 220.00,
      "remark": "本次新增计损"
    }
  ],
  "compensationAmount": 220.00,
  "compensationRemark": "按协商分两笔赔付",
  "deductionAmount": 0.00
}
```

响应片段（原订单已入账最终利润 1000.00，确认后经营结果 780.00，公司余额不变）：

```json
{
  "code": 200,
  "success": true,
  "message": "success",
  "data": {
    "id": 88001,
    "problemNumber": "PR-20261115-0001",
    "status": "PROCESSING",
    "financeConfirmStatus": "CONFIRMED",
    "compensationProgress": "PENDING",
    "deductionStatus": "NONE",
    "orderLocked": true,
    "confirmedLossAmount": 320.00,
    "confirmedNewLossAmount": 220.00,
    "confirmedCompensationAmount": 220.00,
    "confirmedDeductionAmount": 0.00,
    "plannedCompanyBearAmount": 320.00,
    "paidCompensationAmount": 0.00,
    "remainingCompensationAmount": 220.00,
    "schedulableCompensationAmount": 220.00,
    "orderPosted": true,
    "orderOriginalFinalProfit": 1000.00,
    "orderTotalEffectiveNewLoss": 220.00,
    "orderAdjustedOperatingResult": 780.00,
    "version": 2
  }
}
```

### 9.2 安排赔付付款单（保留账号前导零）

请求 `POST /salesOrderProblem/payment/arrange`：

```json
{
  "problemId": 88001,
  "problemVersion": 2,
  "requestId": "7a9619ff-8b86-d011-b42d-00cf4fc964aa",
  "payeeName": "张三客户",
  "accountName": "张三",
  "bankName": "招商银行",
  "accountNo": "0001234567890",
  "amount": 220.00,
  "remark": "协商一致赔付款"
}
```

## 10. 前端需要新增与调整的页面清单

1. **新增「销售管理 -> 问题订单」页面**：
   - 接入 `/salesOrderProblem/list`、`/stat`（统计区需分 CNY 汇总与按原币种分组的 `originalLossByCurrency`）、`/detail`、`/order/options`（全状态原订单选择器）、`/create`、`/update`、`/start`、`/supplement`、`/confirm`、`/revision/change`、`/revision/reconfirm`、`/close`、`/void`、`/revisions`、`/changes`、`/payments`、`/payment/arrange`、`/payment/offline`。
   - 展示四维状态标签、经营结果卡片（`orderPosted=false` 展示“待入账后计算”）、赔付六维额度与付款单快捷执行入口，并根据后端返回的 `can*`、`closeBlockReasons`、`voidBlockReason` 控制按钮态与提示。
   - 附件上传分别使用 `ORDER_PROBLEM_ATTACHMENT`（问题证明）与 `FUND_TRANSACTION_VOUCHER`（线下补记/实付回单）；银行账号输入框必须以字符串提交，禁止转数值丢失前导零。
2. **调整「销售订单列表/详情」页面**：
   - 只读展示新增字段：`problemCount`、`effectiveProblemNewLossAmount`、`adjustedOperatingResult`、`problems[]`（点击跳至对应问题单详情），并提供“登记问题单”快捷入口。
   - 确认不保留/不恢复任何旧版“订单损失调整”“自动重算提成”“佣金退回”入口。
3. **调整「财务管理 -> 付款管理」页面**：
   - 新增 `COMPENSATION`（订单赔付）页签及角标（读取 `PaymentOrderStatVO.compensationExecutableCount`），在 `ALL` 与 `COMPENSATION` 展示 `problemNumber` 与关联 `orderNumber` 跳转链接；
   - `COMPENSATION` 执行支付弹窗允许输入小于等于剩余额度的分笔金额（保留 F4 `PAYROLL`/`COMMISSION` 整单只读锁定）；支持登记待核对、核实成功、核实未扣款及操作历史抽屉。
4. **调整「财务管理 -> 资金流水」页面**：
   - 来源回查弹窗读取 `FundTransactionSourceVO.problemId` / `problemNumber`，支持从赔付流水跳转至问题订单与原销售订单。

5. **调整「客户收款详情/审核」页面（F22 服务商侧原币退款核对）**：
   - 在已生效客户收款上展示只读字段 `providerRefundedAmount`、`providerRemainingRefundableAmount` 与 `providerRefunds`；
   - 向具备 `finance-manager:sales-order-payment:review` 权限的财务/管理员提供“登记服务商原币退款核对”入口（调用 `POST /orderPayment/provider-refund`，凭证沿用 `ORDER_PAYMENT_VOUCHER`，不展示汇率或换算按钮，明确标注不影响公司 CNY 账户余额），并提供查询接口 `GET /orderPayment/provider-refund/list`。

## 11. 未决事项与待产品确认事项

1. **已关闭问题单资金退回后的恢复策略细节（P1-04）**：
   - 本期已落实：已关闭问题单关联赔付流水发生真实退款、冲正或调减更正且导致有效已付净额低于确认赔付总额时，同事务自动恢复为 `PROCESSING`、保留原关闭记录与操作留痕、不自动改确认损失或赔付决定、不自动重复支付、结清或有依据变更后允许再次关闭；等额更正不重开。
   - 待产品确认：除资金变动自动恢复外，后续是否还需要提供独立的人工“重新打开已关闭问题单”按钮及对应审批/权限要求。
2. **服务商侧原币真实退款后的下游订单业务联动规则（P1-05 / F22）**：
   - 本期已落实：独立记录服务商侧原币真实退款核对表与凭证（`sales_order_payment_refund`），原收款与审批凭证完全保留，不产生公司 CNY 流水，不自动按汇率推算；公司后续实际退 CNY 走既有 `POST /fundTransaction/refund` 独立记账。
   - 待产品确认：
     - 未完结订单（`RECEIVING` / `PENDING_COMPLETION`）发生服务商侧原币退款后，是否需要扣减有效收齐金额并将 `PENDING_COMPLETION` 回退为 `RECEIVING`；
     - 已完结未入账 / 已入账订单发生服务商侧原币退款后，是否需要联动阻断入账、重开订单业务或与问题订单挂钩（当前严格保持原订单收齐与入账结果不变，不擅自创造新规则）。
3. **例外扣成实际收回/执行流程**：
   - 按现行需求，F5 仅保存待处理扣成决定并阻断关闭，不自动扣工资、不改提成、不生成责任款流水；后续如需落地扣款收回或结案放行流程，需另行确认产品规则。
4. **环境与联调未覆盖范围**：
   - 自动化测试基于 EmbeddedPostgres（加载完整 `docs/sql/schema.sql` 及核对 `v1.0.0`～`v1.6.1` 增量升级一致性）与测试 stub OSS（`F4TestConfig`）验证了全部 SQL 约束、事务、并发、权限与 MockMvc HTTP 契约；真实 RustFS/MinIO 上传下载、真实 Redis 令牌会话与浏览器端到端页面联调需在部署联调环境完成。
