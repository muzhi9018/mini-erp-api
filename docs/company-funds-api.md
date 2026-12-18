# 公司 CNY 资金账户与资金流水接口联调

业务规则以设计仓库的[公司账户与启账](../../../Design/mini-erp-design/docs/requirements/finance-management/company-accounts.md)、[资金流水、更正与退款](../../../Design/mini-erp-design/docs/requirements/finance-management/funds-ledger.md)和[跨模块角色与数据范围](../../../Design/mini-erp-design/docs/requirements/system-management/access-control.md)为准；数据库和事务约定见[公司资金存储约定](company-funds-storage.md)。本文定义 F1 后端 HTTP 契约、权限隔离、幂等与内部记账接入点。

本阶段沿用 `docs/sql/v1.2.0.sql` 的 6 张公司资金表，未调整表结构，无需新增迁移脚本。2026-12-16 确认本期无历史资金迁移需求，公司账户采用按核定期初余额及截止时点直接启账的方案，不再提供历史资金登记、历史核对及历史补记接口。F0 的订单、收款、成本、团队和权限实现保持不变；客户收款登记、审核、订单取消、人工成本登记及订单完结均不会自动写入公司资金账户或改变公司余额。

## 1. 通用约定

- 所有接口使用 ERP 登录态，响应统一为 `JsonResult<T>`。先检查 `success`，失败提示读取 `message`，同一业务错误按请求语言返回国际化提示。
- 列表统一使用 `pageNum`、`pageSize`，默认 `1`、`15`，分页数据读取 `data.records`。
- 业务 ID 在 JavaScript 中保持字符串。金额为 JSON 数值，使用 `BigDecimal` 语义，币种固定为 `CNY`，最多两位小数；写入金额绝对值上限为 `100000000000000`（不含）。
- 时间字段为带时区的 ISO-8601，例如 `2026-12-15T10:00:00+08:00`。实际发生日期、系统入账日期等筛选参数为 `YYYY-MM-DD`，按 `Asia/Taipei` 自然日解释，包含起止当天。
- 内部公司账户与服务商收款账户 `payment_account` 完全独立。账户资料通过 `companyAccount` 接口维护，不得用服务商账户承载内部余额或流水。
- 公司账户过期判断使用账户 `version` 乐观锁。写入时提交打开编辑页看到的 `version`；成功后版本递增。版本冲突时重新读取并核对，禁止自动替换版本重试。
- 人工资金提交使用 `requestId`（UUID）和请求摘要：同一账号、同一 `requestId` 重试且业务内容一致时返回原结果；内容不一致时拒绝。每次独立提交生成新 UUID，超时重试沿用原值。
- 正式资金流水仅包含 `POSTED` 记录；付款结果待核对的 `UNKNOWN`、`FAILED` 以及存量库可能保留的历史兼容记录（`PENDING`、`INCLUDED`）均不参与余额计算，也不出现在正式流水列表和统计中。
- 不提供删除公司账户、资金流水、凭证关联或历史记录的接口；已入账流水不可直接修改。

## 2. 权限

权限码沿用现有 `finance-manager:<资源>:<动作>` 风格。写入操作同时要求当前激活角色为财务、管理员或超级管理员；销售或代理即使获得全部查询授权，也不能执行账户维护、启账、核对、更正和退款写入。权限和角色变化后按当前角色重新判断，不沿用旧角色结果。

| 权限码 | 含义 |
| --- | --- |
| `finance-manager:company-account:query` | 公司账户资料、选项、启账信息及资料变更历史查询 |
| `finance-manager:company-account:create` | 新增公司账户 |
| `finance-manager:company-account:update` | 修改公司账户资料 |
| `finance-manager:company-account:change-status` | 启用、停用公司账户 |
| `finance-manager:company-account:opening` | 确认期初及启账截止时点、期初余额留痕调整 |
| `finance-manager:company-account:balance-query` | 查询当前账面余额、账户余额汇总及账户详情中的当前账面余额 |
| `finance-manager:company-account:reconciliation` | 指定时点余额核对预览、保存及历史核对记录查询 |
| `finance-manager:fund-transaction:query` | 正式资金流水列表、统计、详情、来源回查、凭证查询及真实退款进度查询 |
| `finance-manager:fund-transaction:correct` | 记账冲正、更正重记及正式流水凭证追加 |
| `finance-manager:fund-transaction:refund` | 真实 CNY 退款、退回、正式流水凭证追加及退款进度查询 |

已移除历史资金核对权限 `finance-manager:fund-transaction:history-check`，不再授予任何接口访问能力，也不会自动转换为流水查询、余额查询或资金写入权限。若已有环境曾在菜单或角色中配置该权限，按权限管理正常清理即可。

余额查询与流水查询独立授权，服务端按权限裁剪字段：

- 只有 `finance-manager:fund-transaction:query` 时，流水列表、统计、详情和退款进度中的 `balanceBefore`、`balanceAfter` 返回 `null`；账户资料、当前账面余额和核对记录不可读取。正式流水凭证可在流水查询权限下读取；非 `POSTED` 记录（包括 `UNKNOWN`、`FAILED` 及存量兼容记录）不可通过正式流水、来源回查、凭证或退款进度接口读取。
- 只有 `finance-manager:company-account:balance-query` 时，可读取公司账户列表、详情、启账信息、当前余额及余额汇总（返回 `bookBalance`）；不可读取资金流水列表、统计、详情、凭证、来源回查、退款进度及余额核对记录。
- 来源单据回查仍按当前角色和原销售订单数据范围校验：销售只能回查本人订单来源，代理按订单冻结归属校验，越权时返回 `order.not-found`；取得资金查询权限不会扩大订单范围。
- 正式流水凭证查询需要 `finance-manager:fund-transaction:query`；追加凭证需要 `finance-manager:fund-transaction:correct` 或 `finance-manager:fund-transaction:refund` 及当前财务/管理员角色，仅支持已入账流水，且只能关联当前账号上传成功的公司资金凭证。
- 账户选项按权限裁剪：具有公司账户查询权限时返回账户资料字段，但仍不返回期初余额和当前余额；仅具有其他查询权限时只返回账户 `id`、`title` 和 `opened` 等最小识别信息，不返回账号、户名、银行、期初余额、当前余额及截止时点。`/companyAccount/list`、`/companyAccount/detail`、`/companyAccountOpening/detail` 中的 `openingBalance` 同样仅在具有余额查询权限时返回。

## 3. 公司账户接口

| 方法与路径 | 入参 | 返回的 `data` | 权限 |
| --- | --- | --- | --- |
| `GET /companyAccount/list` | `title`、`accountNo`、`accountName`、`bankName`、`purpose`、`status`、`opened`、分页 | `IPage<CompanyAccountVO>` | 账户查询或余额查询 |
| `GET /companyAccount/detail?id=…` | 公司账户 ID | `CompanyAccountVO` | 账户查询或余额查询 |
| `POST /companyAccount/create` | 账户资料 | 新账户，版本 0 | 账户新增 |
| `POST /companyAccount/update` | 账户资料、`id`、`version` | 更新后账户，版本递增 | 账户编辑 |
| `POST /companyAccount/change/status` | `id`、`version`、`status` | 更新后账户，版本递增 | 账户启停 |
| `GET /companyAccount/options?purpose=…` | `purpose` 必填：`RECEIPT` 或 `PAYMENT` | `List<CompanyAccountVO>`（按权限裁剪） | 账户查询、余额查询、余额核对或流水查询 |
| `GET /companyAccount/balance?accountId=…` | 公司账户 ID | `CompanyAccountBalanceVO` | 余额查询 |
| `GET /companyAccount/balance/summary` | 无 | `CompanyAccountBalanceSummaryVO` | 余额查询 |
| `GET /companyAccountChange/list?accountId=…` | 公司账户 ID、分页 | `IPage<CompanyAccountChangeVO>` | 账户查询 |

字段与必填条件：

- 新增/修改必填：`title` 128、`accountNo` 64、`accountName` 128、`bankName` 128、`purpose`；选填：`bankCode` 32、`branchName` 128、`remark` 1024。账号和银行代码按文本保存并保留前导零。
- `currency` 固定为 `CNY`，省略或传其他币种时服务端按固定 CNY 处理，传入非 CNY 值会被拒绝。
- `purpose`：`RECEIPT` 仅收款、`PAYMENT` 仅付款、`BOTH` 收支两用。
- `status`：`ENABLED`、`DISABLED`。新增固定为 `ENABLED`；编辑接口不能改状态；启停接口要求目标状态与当前不同。
- 修改接口可写字段为 `title`、`accountNo`、`accountName`、`bankCode`、`bankName`、`branchName`、`purpose`、`remark`；不通过普通修改覆盖 `currency`、`status`、启账记录和余额。
- `CompanyAccountVO` 在账户表字段外补充：`opened`（是否已启账）、`cutoffAt`（启账截止时点，未启账为空）、`openingBalance`（核定或调整后的原始期初，仅余额查询权限且已启账时返回）、`bookBalance`（当前账面余额，仅余额查询权限且已启账时返回）。
- 未启账时 `opened=false`、`openingBalance=null`、`bookBalance=null`；已启账且期初为零时 `opened=true`、`openingBalance=0.00`、`bookBalance` 为当前实际余额。两者不能混为一谈。
- `CompanyAccountChangeVO` 按 `accountVersion` 倒序返回完整资料快照 `afterData`，并补充上一版本快照 `beforeData`（版本 0 为空）。快照字段包含 `id`、`version`、`title`、`accountNo`、`accountName`、`bankCode`、`bankName`、`branchName`、`currency`、`purpose`、`status`、`remark`，JSON 键为 snake_case。
- 账户资料新增、编辑、启停均在成功事务内追加一条完整快照，不覆盖历史。
- `options` 仅返回启用、已启账、未删除且用途兼容的账户（`RECEIPT` 返回仅收或收支两用，`PAYMENT` 返回仅付或收支两用），按名称和 ID 排序；停用或未启账账户不可用于新的正常收付款。账户查询权限可取得账户资料字段但 `openingBalance`、`bookBalance` 恒为空；其他查询权限只返回 `id`、`title`、`opened` 最小识别信息。
- `CompanyAccountBalanceVO`：`accountId`、`title`、`accountNo`、`accountName`、`purpose`、`status`、`opened`、`cutoffAt`、`openingBalance`、`bookBalance`、`accountSequence`（当前最大已入账序号，无流水为 0）。未启账时 `opened=false`、两个余额为空、`accountSequence=0`。
- `CompanyAccountBalanceSummaryVO`：`totalBalance`（仅已启账账户当前余额合计）、`accountCount`、`openedCount`、`accounts`（全部账户余额视图）。
- 当前账面余额按账户内最后一笔 `POSTED` 流水的 `balanceAfter` 获取；无流水时取确认期初。`company_account` 不缓存余额，也不把服务商收款账户、客户收款或完结预览计入余额。

## 4. 启账与资料历史接口

| 方法与路径 | 入参 | 返回的 `data` | 权限 |
| --- | --- | --- | --- |
| `GET /companyAccountOpening/detail?accountId=…` | 公司账户 ID | `CompanyAccountOpeningVO` | 账户查询或余额查询 |
| `POST /companyAccountOpening/confirm` | `accountId`、`cutoffAt`、`openingBalance`、可选 `remark` | 已确认的启账记录 | 启账及期初调整 |
| `POST /companyAccountOpening/adjust` | `accountId`、有符号 `amount`、`reason`、`requestId`、可选 `remark`、`attachmentIds` | 新 `POSTED` 流水（`OPENING_ADJUSTMENT`） | 启账及期初调整 |

- 启账信息 `CompanyAccountOpeningVO`：`opened` 加启账表字段 `accountId`、`accountVersion`、`cutoffAt`、`openingBalance`、`operatorRoleCode`、`remark`、审计字段。未启账时 `opened=false` 且无期初记录字段；`openingBalance` 仅在余额查询权限下返回。
- 确认启账：按公司账户核定实际 CNY 余额与截止时点直接启账，无需历史订单、采购或费用单据。`openingBalance` 必填、允许 0、不能为负、最多两位小数；`cutoffAt` 必填且不能晚于当前时间；账户必须存在且未删除。每个账户只能正式确认一次，重复确认以 `finance.opening.already-opened` 拒绝。确认期初不产生经营收入、支出或普通资金流水；确认时不改变账户资料版本，记录确认时的 `accountVersion`、操作角色和依据。
- 期初确认后不能通过普通账户编辑直接覆盖。需要更正时调用 `/companyAccountOpening/adjust`：`amount` 为有符号非零金额（正数增加、负数减少），`reason` 必填，`requestId` 必填；发生时间固定取原启账截止时点，来源单号为 `OPENING-<启账记录 ID>`，生成一条 `OPENING_ADJUSTMENT` 流水并按调整差额影响账面余额一次，同时保留原始期初及调整依据供回查。调整不能使账户账面余额为负；未启账账户不能调整。期初调整属于期初账务更正，不按收付款用途方向限制，仅收款账户可调减期初、仅付款账户可调增期初；正常收付款仍严格执行账户用途限制。`OPENING_ADJUSTMENT` 不计经营收入或实际付款，不可作为真实退款来源，也不支持记账冲正或重记。
- 期初调整不计经营收入，不允许通过普通账户编辑或新启账覆盖原期初。

## 5. 余额核对接口

| 方法与路径 | 入参 | 返回的 `data` | 权限 |
| --- | --- | --- | --- |
| `GET /companyAccountReconciliation/preview` | `accountId`、`checkedAt`、可选 `bankBalance` | `CompanyAccountReconciliationVO`，不保存 | 余额核对 |
| `POST /companyAccountReconciliation/save` | `accountId`、`checkedAt`、`bankBalance`、`remark` | 保存后的核对记录 | 余额核对 |
| `GET /companyAccountReconciliation/list?accountId=…` | 公司账户 ID、分页 | `IPage<CompanyAccountReconciliationVO>` | 余额核对 |

- `preview`：账户必须已启账，核对时点不得早于启账截止时点。返回 `accountId`、`accountVersion`、`checkedAt`、`accountSequence`（当前最大已入账序号，无流水为 0）、`bookBalance`（原始期初加该账户已入账且实际发生时间不晚于核对时点、序号不超过该最大序号的金额合计）、`bankBalance`（省略时为空）和 `differenceAmount`（提供银行余额时为银行减账面，否则为空）。
- `save`：锁定账户后重新读取期初、当前最大已入账序号和同期账面余额，写入时点、账户版本、已见最大流水序号、账面余额、银行余额、差异处理说明和操作角色。`bankBalance` 非负、最多两位小数，`remark` 必填（最多 1024）。差额按 `bankBalance - bookBalance` 计算。
- 核对记录只追加，不修改账面余额，也不能通过核对直接覆盖或调平余额；差异需回到期初调整、实际来源或记账更正处理。历史核对记录保存当时的账面余额和最大序号，后续补记不覆盖已保存记录，但后续 `preview` 会按当前已入账流水重新计算同期账面余额。
- `CompanyAccountReconciliationVO` 保留核对表字段并补充 `differenceAmount`。

## 6. 资金流水查询与统计

| 方法与路径 | 入参 | 返回的 `data` | 权限 |
| --- | --- | --- | --- |
| `GET /fundTransaction/list` | 流水筛选字段、分页 | `IPage<FundTransactionVO>` | 流水查询 |
| `GET /fundTransaction/stat` | 与列表完全相同的筛选字段（无分页） | `FundTransactionStatVO` | 流水查询 |
| `GET /fundTransaction/detail?id=…` | 资金记录 ID | `FundTransactionVO`（含凭证） | 流水查询 |
| `GET /fundTransaction/source?id=…` | 资金记录 ID | `FundTransactionSourceVO` | 流水查询 |
| `GET /fundTransaction/refund/state?id=…` | 原资金记录 ID | `FundTransactionRefundStateVO` | 流水查询或退款 |
| `GET /fundTransactionAttachment/list?id=…` | 资金记录 ID | `List<AttachmentVO>` | 流水查询 |

查询筛选字段（`FundTransactionVO` 作为查询对象）：

- `ledgerNumber`：流水编号文本子串，最多 64。
- `sourceNumber`：来源业务单号文本子串，最多 64。
- `orderNumber`：关联销售订单号文本子串，最多 64（关联订单已逻辑删除时不匹配）。
- `accountId`：公司账户 ID；指定账户查询复用列表接口的该条件。
- `transactionType`：`ORDER_SETTLEMENT`、`PAYMENT`、`PAYROLL`、`COMMISSION`、`REFUND`、`OPENING_ADJUSTMENT`、`REVERSAL`、`REPLACEMENT`。
- `counterparty`：往来对象文本子串，最多 128。
- `occurredFrom`、`occurredTo`：实际发生日期范围，可单边，包含起止当天。
- `postedFrom`、`postedTo`：系统入账日期范围，可单边，包含起止当天。
- `pageNum`、`pageSize`。

列表与统计使用相同筛选条件，列表仅 `POSTED`，按 `postedAt DESC, id DESC` 排序。`FundTransactionStatVO` 字段：

| 字段 | 含义 |
| --- | --- |
| `income` | 筛选范围内正金额合计 |
| `expense` | 筛选范围内负金额绝对值合计 |
| `net` | 有符号净额，等于收入减支出 |
| `count` | 流水笔数 |

流水返回字段：`FundTransaction` 实体字段（`id`、`transactionType`、`sourceId`、`sourceNumber`、`sourceDetailId`、`orderId`、`counterparty`、`originalTransactionId`、`status`、`accountId`、`accountVersion`、`amount`、`occurredAt`、`postedAt`、`ledgerNumber`、`accountSequence`、`balanceBefore`、`balanceAfter`、`createRoleCode`、`confirmedBy`、`confirmRoleCode`、`confirmedAt`、`reason`、`remark`、`requestId`、`version` 及审计字段），并补充：

- `accountTitle`：按 `accountId + accountVersion` 读取账户资料快照的账户名称，缺失时回退当前账户名称。
- `orderNumber`：关联销售订单号。
- `creatorName`、`confirmerName`：登记人、确认人显示名称。
- `attachments`：仅详情或凭证列表接口返回，包含 `AttachmentVO` 和临时 `previewUrl`。
- 余额字段 `balanceBefore`、`balanceAfter` 仅在当前身份具有余额查询权限时返回，否则为 `null`。
- 金额正负规则：`ORDER_SETTLEMENT` 为 0 或正数；`PAYMENT`、`PAYROLL`、`COMMISSION` 为负数；`REFUND`、`OPENING_ADJUSTMENT` 为非零有符号数；`REVERSAL`、`REPLACEMENT` 为有符号数。
- `detail`、`source`、`attachments` 及 `refund/state` 仅针对 `POSTED` 正式流水；非 `POSTED` 记录返回 `finance.fund.transaction-not-found`。
- `FundTransactionSourceVO`：`transactionId`、`transactionType`、`sourceId`、`sourceNumber`、`sourceDetailId`、`orderId`、`originalTransactionId`、`counterparty`，以及可读订单的 `orderNumber`、`customerName`、`orderStatus`、`orderCurrency`。关联订单回查必须通过当前角色和订单冻结归属的数据范围校验；越权时返回 `order.not-found`。
- 全部金额、汇总、来源回查均基于公司 CNY 流水，不包含客户 TWD 收款金额，不设内部转账类型。资金流水页面直接展示单列表，不提供历史资金待办、手工历史登记或通用人工收支入口。

## 7. 记账冲正、更正与真实退款

| 方法与路径 | 入参 | 返回的 `data` | 权限 |
| --- | --- | --- | --- |
| `POST /fundTransaction/reverse` | `originalTransactionId`、`reason`、可选 `remark`、`requestId` | `FundTransactionCorrectionVO`（仅 `reversal`） | 记账更正 |
| `POST /fundTransaction/correct` | `originalTransactionId`、`accountId`、正数 `amount`、`occurredAt`、`reason`、可选 `remark`、`requestId` | `FundTransactionCorrectionVO`（`reversal`、`replacement`） | 记账更正 |
| `POST /fundTransaction/refund` | `originalTransactionId`、可选 `accountId`、正数 `amount`、`occurredAt`、`reason`、可选 `remark`、`requestId`、非空 `attachmentIds` | 新 `REFUND` 流水 | 退款及退回 |
| `POST /fundTransactionAttachment/link` | `id`（正式流水 ID）、非空 `attachmentIds` | 追加后的 `List<AttachmentVO>` | 记账更正或退款 |

- 真实退款来源采用白名单：仅 `ORDER_SETTLEMENT`、`PAYMENT`、`PAYROLL`、`COMMISSION` 及其有效 `REPLACEMENT`（追溯原始来源仍属于四类真实收付）可办理退款；`OPENING_ADJUSTMENT`、`REVERSAL`、`REFUND` 不可作为退款来源。`refundState` 与实际退款提交共用同一资格判断：非法来源 `refundable=false`、`remainingAmount=0`，提交时不会改变余额、生成流水或关联凭证。
- 记账更正只允许针对 `POSTED` 且当前有效的真实收付记录或其 `REPLACEMENT`；`OPENING_ADJUSTMENT`、`REFUND`、`REVERSAL` 不能作为冲正或重记对象。已存在真实退款的记录不能直接更正，必须先核对退款链。原记录已被冲正或重记时，应针对最后一条 `REPLACEMENT` 再次更正（`originalTransactionId` 指向当前有效重记记录）。
- `reverse`：追加等额反向 `REVERSAL`，账户沿用原记录，实际发生时间沿用原记录；`sourceId` 为本次更正事件 ID，`originalTransactionId` 指向被冲正记录，只保存冲正请求的 `requestId`/摘要。冲正不能使原账户余额为负，账户必须启用、已启账且用途兼容原收付方向。
- `correct`：同一事务追加 `REVERSAL` 和 `REPLACEMENT`，两者使用同一更正事件 ID 作为 `sourceId`、各自 `originalTransactionId` 指向原记录；重记金额方向沿用原记录（请求中的 `amount` 为正数金额幅值），发生时间使用核实后的 `occurredAt`，凭证不生成虚假银行收据。原账户和重记目标账户按 ID 升序加锁，重记目标账户必须启用、已启账、用途兼容。写入前按账户计算本次冲正加重记的净影响并校验最终余额非负；同一账户更正时，原记录为流入则先写入重记再写入冲正，原记录为流出则先写入冲正再写入重记，避免合法最终余额被中间负数阻断；跨账户更正分别保证原账户与目标账户余额合法，任一账户不足时整笔更正不写入。同一原记录只允许一次冲正和一次重记，再次提交同一 `requestId` 且内容一致返回原结果。
- `FundTransactionCorrectionVO` 字段：`reversal`（冲正后的 `FundTransactionVO`）、`replacement`（重记后的 `FundTransactionVO`，仅冲正时为空）。
- 真实退款：原记录必须为 `POSTED`、真实收付来源白名单内、当前有效（未被更正覆盖）且金额非零；`amount` 为正数，入账方向与原记录相反，账户默认沿用原记录，也可指定启用的公司账户，但必须已启账、用途兼容退款方向。`occurredAt` 不早于原记录发生时间、不晚于当前时间；账户余额不足以退款时拒绝。退款不修改原流水、不解除已入账订单，按独立退款事件 ID 生成新的 `REFUND` 流水，保留原来源单号、订单、往来对象及原因，真实凭证至少一份且只能关联当前账号上传的公司资金凭证。
- 同一原有效记录允许分次退款，累计真实退款金额不得超过原有效收付金额。锁定原有效记录后核对累计退款，超过剩余可退金额时以 `finance.fund.refund-exceeds` 拒绝并保留输入供修改。
- 退款进度 `FundTransactionRefundStateVO`：`transactionId`、`effectiveTransactionId`（沿重记链解析的当前有效记录）、`originalAmount`、`refundedAmount`、`remainingAmount`、`refundable`、`refunds`（真实退款流水列表）。对 `OPENING_ADJUSTMENT`、`REFUND`、`REVERSAL` 或已冲正无重记的记录，`refundable=false` 且剩余可退为 0；非 `POSTED` 记录返回 `finance.fund.transaction-not-found`。
- 凭证关联：先通过 `POST /attachment/upload` 上传，`model` 传 `FUND_TRANSACTION_VOUCHER`，返回的附件 ID 用于各接口的 `attachmentIds` 或 `/fundTransactionAttachment/link`。Service 校验附件存在、文件大小、对象前缀和上传账号归属；重复关联同一附件不重复写入，已有凭证及顺序保留。不提供删除凭证接口。

## 8. 统一资金记账能力与后续接入点

统一记账在 `IFundPostingService` 中实现，供后续 F2～F5 直接调用；未对外暴露可任意指定来源、任意增减余额的通用 HTTP 接口。各业务使用明确类型的方法和参数模型：

| 方法 | 参数模型 | 业务用途 | `sourceId` 约定 |
| --- | --- | --- | --- |
| `postOrderSettlement` | `OrderSettlementPosting` | 订单实际 CNY 结算收入（仅由 F3 独立入账事务调用） | `sales_order_completion.id`，并校验 `order_id`、F3 待入账状态、来源摘要、账户版本、金额及发生时间一致 |
| `postPayment` / `postPayroll` / `postCommission` | `PaymentPosting` | 付款执行、工资发放及代理佣金发放支出，业务类型由方法固定 | 实际执行记录 ID |
| `postOpeningAdjustment` | `OpeningAdjustmentPosting` | 期初余额留痕调整 | 本次调整事件 ID，来源单号为 `OPENING-<启账ID>` |
| `postRefund` | `RefundPosting` | 真实 CNY 退款或退回 | 本次退款事件 ID，`originalTransactionId` 指向原有效记录 |
| `reverse` / `correct` | `CorrectionPosting` | 冲正与更正重记 | 同一更正事件 ID（重记通过 `originalTransactionId` 回查） |
| `recordUnknown` / `confirmUnknownSuccess` / `confirmUnknownFailed` | `UnknownPaymentPosting` 及记录版本 | 正常支出付款结果待核对、确认成功按原记录补记一次或确认未扣款 | 实际执行记录 ID |

统一约束：

1. 先锁定业务来源或请求键，再按账户 ID 升序锁定涉及的 `company_account`，取得锁后用独立查询重新读取期初及最后一笔已入账流水；不允许按客户端提交的余额、流水序号、操作人、角色、账户版本快照或来源归属写账。
2. 入账前余额取上一笔 `balanceAfter` 或原始期初；流入为正、流出为负，余额不足拒绝且不做资金预占。`account_sequence` 按账户从 1 严格递增，`ledger_number` 为 `FT-<资金记录主键>`，余额、流水、账户序号及凭证关联在同一事务提交或回滚。
3. 业务来源唯一键为 `(transaction_type, source_id)`；重复来源内容一致时返回原记录，内容不一致时拒绝。来源内容按业务快照逐项比较：来源 ID、来源单号、来源明细 ID、往来对象、关联订单、账户、金额（数值等价）和发生时间（微秒精度且同一时刻不同时区等价），不比较原因、说明、凭证等提交附加信息；来源单号或往来对象等关键快照变化一律以 `finance.fund.source-conflict` 拒绝，不覆盖原记录。`ORDER_SETTLEMENT` 另按 `order_id` 唯一，零金额结算仍保留唯一记录。
4. 人工或内部调用携带 `requestId` 时按 `(create_user, request_id)` 和请求摘要防重：同键同内容返回原结果，同键不同内容拒绝；系统自动任务不携带人工请求键，角色记为 `SYSTEM`，内部记账允许无登录用户的系统任务调用，仍须通过来源去重和余额规则。F3 订单结算入账使用完结来源及完结版本幂等，不接收客户端金额、账户覆盖、提成分或任意附件 ID；`postOrderSettlement` 会拒绝非 F3 历史完结记录及 `attachmentIds` 请求字段，并从锁定的 `sales_order_completion_attachment` 复制已核验结算凭证。
5. 正常付款结果不明处理：支付结果不明通过 `recordUnknown` 保存 `UNKNOWN` 时不产生支出，来源单据此阻止盲目重复付款；核实实际支付成功后通过 `confirmUnknownSuccess` 按原账户、原金额、原发生时间补记为 `POSTED`，只补记一次，已入账后不再重复执行；核实未扣款后通过 `confirmUnknownFailed` 记为 `FAILED`，不产生实际支出，后续新执行使用新执行 ID。故障回滚后由来源模块记录失败原因和重试结果。
6. F2 已接入 `postPayment` 及 `recordUnknown`/`confirmUnknownSuccess`/`confirmUnknownFailed`，F3 订单入账已接入 `postOrderSettlement`，F4 工资与代理发放已通过 `postPayroll`/`postCommission` 接入，F5 订单赔付已通过 `postPayment`、`recordUnknown`/`confirmUnknownSuccess`/`confirmUnknownFailed`、`postRefund`/`reverse`/`correct` 及 `PurchaseFundGuard` 完整接入（`/fundTransaction/source` 同步返回 `problemId`/`problemNumber`）；各阶段不得另建绕过公司账户余额、来源唯一和凭证校验的写账入口。相关契约见 [F3 完结、入账与提成查询契约](f3-completion-posting-api.md)、[F4 人员月度发放契约](f4-personnel-payout-api.md) 与 [F5 问题订单与赔付契约](f5-problem-compensation-api.md)。
7. 统一记账对业务发生时间按 PostgreSQL `timestamptz` 的微秒精度四舍五入，用于落库、请求摘要和来源内容比较；同一时刻不同时区偏移视为等价时间，时间不同即使只差一个微秒仍按来源冲突拒绝。期初调整不执行账户用途方向限制，真实收付和退款仍按账户用途校验。
8. 共用参数模型保持业务边界：`postPayroll`、`postCommission` 由 Service 方法固定 `PAYROLL`/`COMMISSION` 类型且拒绝传入 `orderId`，`postPayment` 允许可选订单关联；`UnknownPaymentPosting` 仅支持 `PAYMENT`/`PAYROLL`/`COMMISSION` 支出类型且后两者同样拒绝 `orderId`，不携带人工请求键；`reverse` 只接受冲正字段，拒绝更正重记的账户、金额和发生时间，冲正与重记摘要仍分别按各自业务字段计算。工资与佣金的请求摘要继续按业务类型区分，既有有效请求重试保持兼容。

## 9. 业务异常与联调注意

常见错误码（均以 `JsonResult.message` 返回当前语言文案）：

- 账户与启账：`finance.company-account.form-required`、`finance.company-account.not-found`、`finance.company-account.version-conflict`、`finance.company-account.not-opened`、`finance.company-account.purpose-invalid`、`finance.company-account.purpose-mismatch`、`finance.company-account.status-unchanged`、`finance.opening.already-opened`、`finance.opening.balance-invalid`、`finance.opening.cutoff-future`、`finance.reconciliation.checked-at-before-opening`、`finance.reconciliation.remark-required`。
- 资金流水：`finance.fund.transaction-not-found`、`finance.fund.account-required`、`finance.fund.account-disabled`、`finance.fund.balance-insufficient`、`finance.fund.amount-positive-invalid`、`finance.fund.amount-nonnegative-invalid`、`finance.fund.amount-nonzero-invalid`、`finance.fund.occurred-at-before-opening`、`finance.fund.source-conflict`、`finance.fund.request-required`、`finance.fund.request-conflict`、`finance.fund.field-not-allowed`、`finance.fund.version-conflict`、`finance.fund.correction-not-allowed`、`finance.fund.refund-not-allowed`、`finance.fund.refund-exceeds`、`finance.fund.status-not-unknown`、`finance.fund.attachments-required`、`finance.fund.attachment-denied`。
- 权限不足返回 HTTP 403 对应的统一国际化错误；业务上越权或角色不符不泄露具体业务数据。

前端联调注意：

- 余额查询与流水查询分开申请权限，按当前身份展示对应入口；不要根据流水列表自行推算当前余额，余额字段以服务端返回或 `/companyAccount/balance` 为准。
- 注意区分 `opened=false` 与 `openingBalance=0.00`、`bookBalance=0.00`；未启账账户不能参与正常收付，停用账户保留历史查询但不可新选。
- 提交乐观锁版本 `version` 失败时保留当前输入并提示重新读取；不要自动覆盖版本后重试。人工提交超时重试保持同一 `requestId` 和相同业务内容；内容修改后必须使用新的 `requestId`。
- 实际发生日期和系统入账日期是两个独立筛选条件，不要合并为一个时间条件；统计和列表使用完全相同的筛选条件。
- 资金业务时间统一按 PostgreSQL 微秒精度处理；同一时刻不同时区偏移的重试视为相同内容，真实不同的发生时间仍按来源冲突拒绝。
- 冲正、更正和真实退款均不删除原流水；界面需同时展示原记录、冲正/重记链及真实退款记录。冲正/重记不产生虚假银行凭证，真实退款必须上传真实凭证。
- 凭证地址为临时授权地址，权限变化或过期后需要重新请求详情/凭证列表；越权访问来源订单会按权限返回错误。
- 本阶段不提供普通删除、修改已入账余额、直接编辑流水金额、撤销已入账、历史资金迁移或绕过业务来源的通用收支接口；新增业务接入请使用服务层统一记账能力并遵循来源唯一、账户锁和事务边界。
