# 订单存储约定

业务规则以设计仓库的[订单功能需求与交互规划](../../../Design/mini-erp-design/docs/requirements/sales-management/order-management-plan.md)和[订单创建到完结](../../../Design/mini-erp-design/docs/workflows/order-to-completion.md)为准。本文定义 PostgreSQL 表结构、后端实现约束及本轮未落地的范围。

## 安装

- 空库可直接执行 [schema.sql](sql/schema.sql) 创建 87 张表，也可依次执行 [v1.0.0.sql](sql/v1.0.0.sql)、[v1.1.0.sql](sql/v1.1.0.sql)、[v1.2.0.sql](sql/v1.2.0.sql)、[v1.3.0.sql](sql/v1.3.0.sql)、[v1.4.0.sql](sql/v1.4.0.sql)、[v1.5.0.sql](sql/v1.5.0.sql)、[v1.6.0.sql](sql/v1.6.0.sql)、[v1.6.1.sql](sql/v1.6.1.sql) 和 [v1.6.2.sql](sql/v1.6.2.sql)。两种方式任选其一。
- 已按当前 v1.4.0 建库时，依次执行 v1.5.0（F4 人员发放 5 张表）、v1.6.0（F5 问题订单 5 张表）、v1.6.1（F5 验收修复：服务商侧原币退款核对 2 张表）和 v1.6.2（销售问题单权限种子）。
- [v1.6.2.sql](sql/v1.6.2.sql) 是可重复执行的权限数据种子，为已有菜单的库给 SALES 角色补齐 `sales-manager:sales-order-problem:create` 与 `sales-manager:sales-order-problem:query`；不修改表结构和业务数据。
- [v1.1.0.sql](sql/v1.1.0.sql) 创建 `sales_order` 时已包含 `original_amount`、`subtotal_amount`、`discount_rate`、`discounted_amount` 及金额、优惠约束。新库无需回填。旧库如缺少这些字段，需单独迁移并回填存量订单。
- 仅保留 v1.0.0 的 28 张基础表时，确认 59 张业务表均不存在后，从 v1.1.0 起按顺序执行。重建后按[采购存储约定](purchase-storage.md#安装与升级)核对系统采购成本项。
- 销售订单和采购单专属表分别使用 `sales_order_` 和 `purchase_order_` 前缀。旧库不会自动改名。[手动删表脚本](sql/manual/drop-v1.1-v1.4.sql)仅覆盖 v1.1～v1.4 的新旧表名。已有发放或问题记录的库请勿单独删除其来源表。
- 各表的最新字段、索引和约束均在首次建表的版本中定义。v1.1.0 已包含采购成本来源唯一索引、完结和修订结构，v1.2.0 已包含资金流水往来对象的长度调整。仅执行后续版本不会更新旧表。

### 已安装旧版 ERP 业务表的库
- 已有库在商品、报价、团队和[首版订单](sql/20261203_order.sql)表齐备后，执行一次 [20261215_f0_order_upgrade.sql](sql/20261215_f0_order_upgrade.sql)。脚本在单个事务内升级，订单流水从 smallint 扩为 integer 涉及表重写，部署时预留锁表时间。
- 存量库完成 F0 后，执行一次 [20261215_version_integer.sql](sql/20261215_version_integer.sql)。已装 F0 的库只执行此版本迁移。脚本将商品、报价、团队、订单与财务的版本及对应快照字段转为 `integer`，保留原值。转换涉及表重写，需预留维护窗口。超过 2,147,483,647 时整个迁移回滚。
- 存量订单、收款版本从 0 开始。旧记录没有的角色、来源版本、请求标识和完结依据保留为空，不根据最新档案推算，不补造历史事件。

本文按[交付计划](../../../Design/mini-erp-design/docs/decisions/delivery-plan.md)说明存储及事务约定。F3（独立入账与提成查询）、F4（人员月度发放）与 F5（问题订单、人民币损失确认及统一订单赔付）均已落地且复用本表结构；接口分别以[订单接口](order-api.md)、[F3 契约](f3-completion-posting-api.md)、[F4 契约](f4-personnel-payout-api.md)和[F5 契约](f5-problem-compensation-api.md)为准。

## 表及关联

| 表 | 存储内容 | 关键约束 |
| --- | --- | --- |
| `payment_account` | 财务收款账户配置：标题、账号、户名、银行、分行、状态、版本 | 标题、账号、户名、银行必填；账号及银行代码按文本保存前导零 |
| `cost_item` | 人工成本项配置及系统采购成本项 | 启用范围内名称唯一；系统采购成本项全表唯一 |
| `sales_order` | 订单归属、下单时代理与比例快照、客户收货、付款方式、币种、原价/小计/整单优惠/总售价、开票与税金、状态 | 订单号及编号日流水唯一；一张报价最多一张订单；整单折扣与手填优惠后金额互斥，0 ≤ 总售价 ≤ 小计 ≤ 原价；总售价与开票方式共同约束税金 |
| `sales_order_item` | 商品行：系统 SKU 快照行或手动录入行，成交数量、单价、行优惠及金额 | 每行只能二选一来源；手动行必须有名称，系统行必须有快照；金额不超出行原价 |
| `sales_order_payment` | 逐笔收款：分类、金额、收款时间、账户快照、录入来源、审核结果、补正来源 | 金额大于 0；待审核只能来自销售；审核字段与状态成对出现；被补正的记录唯一 |
| `sales_order_payment_attachment` | 当前凭证附件关联 | 同一收款同一有效附件唯一，至少一份由应用校验 |
| `sales_order_change` | 订单取消、订单及行备注、收款变更、入账前修订的操作角色和前后快照 | 同一对象每个版本只记录一次，按订单和时间倒序回查 |
| `sales_order_cost` | 已确认成本：人工成本或采购验收通过后归集的采购成本 | 金额大于 0，采购成本必须带采购单，F2 起同一采购全表只记一次 |
| `sales_order_completion` | 完结结算、成本、分配预览及入账后冻结结果 | 每单唯一，同一收入流水只能关联一条完结记录 |
| `sales_order_completion_attachment` | 完结时选定的结算凭证 | 同一完结记录的有效附件不重复，替换保留历史 |
| `sales_order_posting_failure` | 每次入账失败的完结版本、身份、时间和原因 | 仅追加，同一版本可失败多次 |

订单侧只保存逻辑 ID，不建物理外键：
`salesperson_id`、`agent_id` 关联团队档案，`quotation_id`、`quotation_item_id` 关联报价，`snapshot_id` 关联 `product_snapshot`，`payment_account_id`、`cost_item_id` 关联配置，`purchase_order_id` 关联 F2 采购单 `purchase_order`，`attachment_id` 关联 `attachment`。

## 订单归属与快照

- `salesperson_id` 是订单访问范围的依据，`create_user` 只记录实际创建账号，两者不能互相替代。
- 新建时锁定销售员和所关联代理，冻结销售员姓名、比例及 `salesperson_version`。只有启用代理才写入 `agent_id`、姓名、两项分配比例和 `agent_version`，否则这五项均为空，保留原档案关系。工资仅在[团队档案](salesperson-agent-storage.md)维护。
- 报价转单保存锁定前的 `quotation_version`。直接建单与报价转单均在 `sales_order` 独立保存整单原价（`original_amount`）、整单优惠前小计（`subtotal_amount`）、整单优惠（`discount_rate` / `discounted_amount`）及总售价（`total_amount`），并在 `sales_order_item` 独立保存行原价、行优惠与行成交额。
- 客户、联系人和收货字段均可留空，按本单独立保存。
- 商品行优先保存商品快照：系统行只存 `snapshot_id`，名称、规格、单位、图片从快照读取；手动行没有商品或 SKU 关联，名称必填，规格和单位可选。报价转入行另存 `quotation_item_id` 追溯原明细。

## 编号、金额与状态

- `SO-<年><MM><DD>-<流水>` 按 `Asia/Taipei` 业务日取号，CNY 用公历年、TWD 用民国年。两币种共用当日正整数流水，至少三位，999 后为 1000。Java 流水类型使用 Integer，按编号日取得事务级咨询锁后取最大流水加一，包含已取消订单。报价 QT 仍为每日 1～999。
- 整单 `currency` 仅为 `CNY` 或 `TWD`，商品行不重复存币种。数量、单价及普通金额均使用 `numeric(20,6)`，整数最多 14 位；折扣比例使用 `numeric(5,2)`（0～100，90 表示 9 折）。行原价、行成交额、整单原价、整单小计、整单优惠后金额、总售价、税金及各类成本按业务规则保留到分；数据库校验 `original_amount >= subtotal_amount >= total_amount >= 0` 以及 `discount_rate` 与 `discounted_amount` 互斥。
- 订单应收不落库，由应用按 `total_amount + tax_amount` 计算：`invoice_type = NONE` 时税金为 0；`TAX_RATE` 时 `tax_rate` 为百分数，数据库校验 `tax_amount = round(total_amount * tax_rate / 100, 2)`；`TAX_AMOUNT` 时直接保存税额且 `tax_rate` 为空。
- 订单从 `RECEIVING` 随生效收款达到应收进入 `PENDING_COMPLETION`，零应收创建即待完结。完结后为 `COMPLETED`，未完结取消后为 `CANCELLED`。已收订金从收款明细判断。
- 订单成交条件创建后只读，不提供普通编辑或删除；状态变化不覆盖成交金额、编号和快照。

## 重复提交与变更记录

- 建单、收款录入及补正由客户端为每次独立提交生成 UUID，重试沿用原值。Controller 校验 `request_id` 必填，Service 对规范化业务参数计算 SHA-256 摘要并写入 `request_hash`。摘要包含目标单据、提交的来源版本和凭证顺序等，排除每次重试都会变化的服务器时间。两个主表分别按 `(create_user, request_id)` 唯一，空值仅兼容旧数据。
- 先核对当前权限和数据范围，再回查原结果。同键同内容返回原单据，同键不同内容拒绝。并发撞唯一索引时先回滚再回查。转单命中原请求可回查已锁订单，其他请求仍受报价唯一索引限制。
- 状态或备注变更锁定订单并递增 `sales_order.version`。创建订单、登记成本和完结时另存 `create_role_code`。

### 统一变更记录

`sales_order_change` 只追加。每次写入记录所属订单、实际操作账号、时间和当前角色，按 `(target_type, target_id, target_version)` 唯一。Service 在同一事务内核对商品行、收款或完结记录的归属，写入业务数据和变更记录。

| 对象 | 目标 ID | 变更后版本 | 允许操作 |
| --- | --- | --- | --- |
| `ORDER` | 订单 ID，必须等于 `order_id` | 订单版本 | `UPDATE_REMARK`、`CANCEL` |
| `ORDER_ITEM` | 商品行 ID | 订单版本 | `UPDATE_REMARK` |
| `PAYMENT` | 收款 ID | 收款版本 | `CREATE`、`UPDATE`、`APPROVE`、`REJECT`、`VOID` |
| `COMPLETION` | 完结记录 ID | 完结版本 | `REVISE` |

- 同次保存的订单备注和多条商品行备注共用新订单版本，每个实际变化的对象各写一条。前后快照仅含 `remark` 字段，值为最多 1024 字符的文本或 JSON `null`。清空写入 `{"remark":null}`。
- 取消订单时追加一条 `CANCEL`，前后快照保留状态和取消信息，另为每笔作废收款追加一条 `VOID`。订单主表继续保存取消事实。
- 按 `order_id` 查询历史时，先按当前角色过滤可读对象，再按 `gmt_create DESC, id DESC` 分页。收款记录和凭证须独立授权。快照按操作映射到明确类型的模型，禁止直接返回存储 JSON。

## 收款与审核

- 销售录入为 `PENDING`，审核通过改为 `EFFECTIVE`。财务或管理员直接登记沿用 `FINANCE` 来源并写 `EFFECTIVE`，`reviewed_by` 为空，`reviewed_at` 为生效时间。
- 待审修改、审核和作废均先锁订单，再核对收款状态及 `sales_order_payment.version`。待审修改只更新金额、账户快照、时间、凭证和备注。审核按 ID、待审状态和期望版本条件更新，零行时重新核对。每次变更递增版本，和凭证关联及历史在同一事务提交。
- `PAYMENT` 首次录入版本为 0，前快照为 SQL `NULL`。收款快照含版本、分类、金额、时间、账户及银行快照、按顺序排列的附件 ID、备注、来源、状态、作废前状态和审核字段。替换凭证时保留旧附件及历史访问依据。旧收款首次修改从原值生成前快照。
- 每笔收款固定使用订单币种，不另存币种；至少一份成功上传的凭证由应用在提交事务内校验。账户标题、账号、户名、银行及分行同时复制到收款记录，账户配置之后改名或停用不改写历史。
- 驳回保留原记录并写 `reject_reason`。补正重新提交创建新记录，用 `previous_payment_id` 指向被驳回记录；同一被驳回记录只能补正一次，历史链保留原金额、账户和凭证。
- 只有 `EFFECTIVE` 记录参与收齐判断和超收展示；已生效记录不提供普通覆盖或删除。更正流程尚未定义，不能以修改历史记录替代。

## 取消与作废

锁定订单后复核当前角色、归属和未完结状态。写入 `CANCELLED`、取消前状态、原因、账号、角色及时间，同一事务把本单所有收款改为 `VOIDED`，以 `status_before_void` 保存原状态，逐笔追加作废历史。审核字段按原状态校验，不清除原凭证和驳回原因。重复取消回查原结果，不解锁报价或写入退款。取消后只允许维护备注。

## 成本与完结

- 人工成本只能选择启用的人工成本项，金额固定 CNY；`cost_item_name` 保存录入时名称。F2 在关联有效的采购验收通过时归集一条 `PURCHASE` 成本，`purchase_order_id` 非空且全表唯一。归集及完结检查见[采购存储约定](purchase-storage.md#验收核票与订单检查)。
- 预览和提交先锁订单，复算原币有效收款是否达到应收、是否仍有待审款，再由 `PurchaseCompletionGate` 按 ID 顺序锁定并核对全部有效关联采购。无关联或仅有已取消采购时跳过采购门槛。提交时重算 `selectFinanceVersion` 并与预览比对，收款、成本、采购或实付依据变化须重新确认。
- 同一事务保存唯一 `sales_order_completion`、结算凭证并将订单置为 `COMPLETED`。原币总售价和参考汇率只供核对。实际 CNY 结算减采购及其他已确认成本得到 `profit_amount`，不再扣采购付款或税金。F3 完结还保存公司入账账户及资料版本、实际结算时间、结算说明、`auto_post_at`、提成与利润预览；保存时校验账户启用、已启账、用途和账户版本以及结算时间不晚于当前且晚于启账截止点。完结后关闭普通收款、成本及关联采购写入入口，仅允许专门修订流程在入账前修改授权字段。

## F3 结算修订与入账

按[完结入账](../../../Design/mini-erp-design/docs/requirements/finance-management/order-posting.md)和[提成计算](../../../Design/mini-erp-design/docs/requirements/finance-management/commissions.md)约定，订单保持 `COMPLETED`。入账进度由完结记录的两个字段判断。

| `auto_post_at` | `fund_transaction_id` | 读取与处理 |
| --- | --- | --- |
| 空 | 空 | 旧完结记录，保留历史，不参与 F3 入账或月结 |
| 有值 | 空 | 待入账，仅展示预览，可修订或重试，不计入人员应付 |
| 有值 | 有值 | 已入账，冻结当前版本。通过收入流水读取入账时间、操作人及角色，`SYSTEM` 表示自动入账 |

### 完结与修订

- `gmt_create` 是原完结时间，按 `Asia/Taipei` 加 10 个自然日写入 `auto_post_at`。完结时校验公司账户启用、已启账、允许收款，实际结算时间 `settled_at` 晚于启账截止点且不晚于当前时间。保存账户 ID、资料版本、结算依据及已核验的凭证，此时不创建资金记录。
- `preview_version` 是来源摘要，`version` 是完结行的整数乐观锁。修订须在订单和完结记录锁内核对待入账状态、期望版本和来源，只允许改结算资料及人工成本。采购成本只能沿采购来源留痕更正，现有 F2 对已完结订单的更正限制仍有效。不得直接改采购成本或用人工成本抵补。
- 同事务更新成本明细、凭证、摘要和预览，递增版本并追加一条 `COMPLETION / REVISE`。前后快照保留结算、账户版本、凭证 ID 顺序、来源成本明细、计算结果及版本，后快照另存修订原因。原完结人、时间及计划不变。历史查询按对象授权，完整结算资料和凭证不能随普通备注历史返回。

### 独立入账

1. 手动和到期任务共用一条事务路径。加锁顺序为来源锁 → 订单 → 按 F2 顺序核对/锁定关联采购 → 完结记录 → 公司账户；沿用 F1 的来源锁、余额和流水机制。先鉴权并回查已成功结果，再对待入账记录核对最新版本、来源和账户。自动任务按 `auto_post_at <= 当前时间` 且 `fund_transaction_id IS NULL` 选取 F3 有效记录（排除 `auto_post_at IS NULL` 的旧记录），按 ID 游标分批扫描，在锁内重读，不能使用扫描时的旧金额。入账前摘要 `selectFinanceVersion(orderId, accountId)` 覆盖收款、成本、采购、实付/核销、订单冻结人员比例、结算账户及启账依据，排除完结后才会变化的订单状态/版本和本次待生成的收入流水。
2. 复用[公司资金记账事务](company-funds-storage.md#记账事务)，以 `ORDER_SETTLEMENT + sales_order_completion.id` 唯一入账，另按订单 ID 防重。流水往来对象扩至 256 字符以匹配订单客户名。零结算也写金额为 0 的流水。`postOrderSettlement` 不再接受任意请求附件 ID：只从锁定且核验的完结记录有效凭证关联复制到 `fund_transaction_attachment`，因此自动任务不需要原附件上传人登录身份，手动入账也不能通过请求绕过归属校验。该内部入口同时校验来源属于 F3 有效完结记录、订单已完结、金额/账户/发生时间与完结记录一致、来源摘要及账户版本有效。
3. 同事务核对原流水的来源、订单、账户、发生时间、金额和 `POSTED` 状态，回填 `fund_transaction_id`，递增并冻结完结版本。更新条件包含待入账状态及期望版本，影响行数必须为 1。流水、余额序列、凭证和计提共同提交。后续退款、更正及问题损失均不覆盖原结果。
4. 失败时整体回滚。并发冲突先回查是否已成功，实际失败才在独立事务（`REQUIRES_NEW`）追加 `sales_order_posting_failure`。以创建时间记录失败时点，保留当次版本及可展示的原因；实现区分普通校验/旧版本冲突与真实入账执行失败，不把已成功重复请求或并发成功写成失败。失败不消耗版本或重置计划，重试成功后保留失败轨迹。定时扫描对同一版本失败后设置自动重试冷却（默认 3600 秒，可配置为 0），避免失败订单持续占据扫描资源；手动重试不受冷却限制。

### 计提与月结读取

沿 `order_id` 读取 `sales_order` 冻结的人员和三个百分比，禁止回查当前团队配置替换。无代理时 A1、A2 及代理金额为 0，代理明细只取有冻结代理的订单。零或负利润时 S、A1、A2 均为 0。D4 已正式确认：B=max(P,0)，S=round6(B×销售比例)，A1=round6(S×代理销售分配比例)，A2=round6(B×代理公司利润分配比例)，销售净提成=round2(S−A1)，代理最终应得=round2(A1+A2)，公司最终利润=round2(P−销售净提成−代理最终应得)；数据库百分数按 10=10% 存储，计算时换算为 0.10 一次，不重复除以 100。正利润下允许比例组合导致公司最终利润为负，不新增比例合计上限、截断或审批，也不写入数据库 CHECK 阻断合法结果。数据库按六位中间值校验两位销售净额、代理合计和最终利润。代理两项合计及人员分别舍入后的利润差额可能多一位整数，`agent_amount` 和 `final_profit_amount` 使用 `numeric(21,6)`。DB 中两位金额列以 `numeric(20,6)`/`numeric(21,6)` 保存，读取接口按金额语义规范为两位或六位展示。

按台北时间将完结月转成月初至下月初的左闭右开区间，筛选 `auto_post_at IS NOT NULL` 和 `gmt_create`。先检查 `auto_post_at IS NOT NULL AND fund_transaction_id IS NULL` 的待入账记录，再按销售员和代理分别从 `fund_transaction_id IS NOT NULL` 的已入账记录汇总逐单两位金额，无代理订单不进入代理来源。次月发放月可反推完结月，跨年同理。F4 可分别引用完结 ID，工资、佣金发放单和支付状态留给 F4 维护；F3 不提前生成或伪造发放状态。

## F4 人员发放

- 按[月度发放](../../../Design/mini-erp-design/docs/requirements/finance-management/monthly-payouts.md)以发放月首日保存 `payout_month`，正常计划日为当月 15 日。先确认上月 F3 完结单均已入账，再按订单冻结身份归集。`sales_payroll_item` 和 `agent_payout_item` 分别引用 `sales_order_completion.id`，金额取逐单两位最终应得。代理 A1、A2 沿来源回查，无代理的订单不生成代理明细。
- 按人事务内锁定档案、复核月份和来源归属，校验明细合计后写主从表和 `personnel_payout_change`。基本工资空值阻断该员工，显式 0 有效，无提成也可生成工资。已生成单保留档案版本及金额。失败回滚后另记发放月、人员、任务或账号、原因，手动补缺仅重试缺失单。正向补发另联原单，漏计的完结来源仍受首次归集唯一索引保护，差额须锁原明细核实累计已发及本次增量。
- 发放单保存复核所用的收款快照，与登录账号分离。收款资料的长期维护位置待确认。应发为 0 时显示无需发放，不创建付款单。正金额复核通过后，`payment_order.source_id` 按 `PAYROLL`、`COMMISSION` 分别指向 `sales_payroll.id`、`agent_payout.id`。
- 实付锁发放单及付款单，复核快照、全额及待核对结果。沿用 F1 同类型资金流水，`source_id` 为执行 ID，`source_detail_id` 为付款单 ID。整单实付成功、版本递增和唯一 `PAID` 记录同事务提交。工资回执按基本工资、逐单提成拆分展示，不再调整订单利润。本人查询按业务身份过滤，代理无权读取销售工资。

## F5 问题订单与赔付

- [问题单](../../../Design/mini-erp-design/docs/requirements/sales-management/problem-order-management-plan.md)按原订单授权，允许同一订单登记多项问题。首次确认后锁定原订单。按订单、问题单、财务版本顺序加锁，核对期望版本及归属。修改已确认数据时保留当前 `CONFIRMED` 版本和一份 `DRAFT`，重新确认时在同一事务内将原版置为 `SUPERSEDED`，新版本生效。每次变更递增问题单版本，追加 `sales_order_problem_change`，记录前后值、原因、差额、附件 ID 及涉及的付款单。
- 正金额按组成写 `sales_order_problem_loss_item`。确认时校验明细合计等于 `loss_amount`，无已计损来源的明细合计等于 `new_loss_amount`。已计入结算、成本、采购或其他问题的费用按实际来源核对并只作引用。经营结果仅从原入账最终利润减去未作废问题单当前有效版本的新增损失，未入账时暂不计算。
- [赔付](../../../Design/mini-erp-design/docs/requirements/finance-management/problem-compensation.md)沿用 `payment_order`，`COMPENSATION` 直接关联问题单 ID。两入口锁同一问题单及关联付款单，安排额度时计入已占用未执行部分，实付或线下补记时同时核对问题单和付款单剩余额度。付款、回单、待核对、更正和退款复用 F1 流水及附件。待核对时禁止重付，变更不得覆盖原实付或降低到有效已付以下。
- 拟扣成须锁原订单，核对冻结销售员及其他问题单已占用额度。正金额只表示待处理，不改工资、计提或现金。关闭前检查处理说明、有效确认、赔付结清、无待核对交易、无待确认变更和无待处理扣成。作废须无实付且无待核对交易，同事务退出计损并释放未执行付款额度。
- 已生效客户原币收款的服务商侧真实退款核对记录独立存于 `sales_order_payment_refund` 及 `sales_order_payment_refund_attachment`（增量脚本 `docs/sql/v1.6.1.sql`），保留原 `sales_order_payment` 与历史凭证，绝不产生公司 CNY 资金流水或按汇率推算；同源可赔付核算、被引用明细变更重绑定、部分实付降额联动付款单及已关闭问题单资金退回自动恢复规则见 [F5 问题订单与赔付契约](f5-problem-compensation-api.md)。

## 权限、事务与读取边界

- 数据范围按当前角色限定。销售查本人订单，代理按冻结的 `sales_order.agent_id` 只读回查，复用 `idx_sales_order_agent_created`。列表、详情、统计及凭证都要校验范围，角色编码快照仅用于追溯。
- 订单、明细、快照关联、取号和报价转单状态必须同一事务完成；报价转单先校验报价归属、未转单及版本，再由 `uk_sales_order_quotation` 兜底并发重复建单。
- 取消、审核、成本写入和完结共用订单行锁并复核最新状态。数据库只校验单行字段组合及唯一性，操作授权、跨表一致性、版本递增和终态不可恢复由 Service 保证。
- 列表按创建时间和 ID 倒序，订单号与客户名分别去除首尾空白、忽略大小写，两项同时提供时共同过滤。

## F0 不包含

- 采购单主档、采购验收回写、采购预计金额和采购权限。
- 客户档案、发货物流、库存扣减、退款、撤销完结、错账冲正及提成计提。
- 附件类型、大小和数量正式策略；当前沿用项目附件服务现状。
- F1～F5 的资金账户与流水、独立入账、人员发放和问题赔付。
