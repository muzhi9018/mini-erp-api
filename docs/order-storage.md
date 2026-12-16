# 订单存储约定

业务规则以设计仓库的[订单功能需求与交互规划](../../../Design/mini-erp-design/docs/requirements/sales-management/order-management-plan.md)和[订单创建到完结](../../../Design/mini-erp-design/docs/workflows/order-to-completion.md)为准。本文定义 PostgreSQL 表结构、后端实现约束及本轮未落地的范围。

## 安装

- 空库可直接执行 [schema.sql](sql/schema.sql)，也可依次执行 [v1.0.0.sql](sql/v1.0.0.sql)（基础 28 张表）、[v1.1.0.sql](sql/v1.1.0.sql)（F0 新增 27 张 ERP 表）、[v1.2.0.sql](sql/v1.2.0.sql)（F1 新增 6 张公司资金表）和 [v1.3.0.sql](sql/v1.3.0.sql)（F2 新增 13 张采购表）。两种建库方式任选其一。
- 已有基础 28 张表且 27 张 ERP 表均不存在时，只执行 [v1.1.0.sql](sql/v1.1.0.sql)。该版本已包含 F0 调整和整数版本字段，无需再运行下方迁移脚本。
- 已具备 F0 表结构的库，升级到 F1 时仅执行 [v1.2.0.sql](sql/v1.2.0.sql)。[公司资金存储约定](company-funds-storage.md)说明公司账户期初启账与资金流水事务边界。
- 已具备 F1 表结构的库，按[采购存储约定](purchase-storage.md#安装与升级)检查重复采购成本后，仅执行 [v1.3.0.sql](sql/v1.3.0.sql)。

### 已安装旧版 ERP 业务表的库
- 已有库在商品、报价、团队和[首版订单](sql/20261203_order.sql)表齐备后，执行一次 [20261215_f0_order_upgrade.sql](sql/20261215_f0_order_upgrade.sql)。脚本在单个事务内升级，订单流水从 smallint 扩为 integer 涉及表重写，部署时预留锁表时间。
- 存量库完成 F0 后，执行一次 [20261215_version_integer.sql](sql/20261215_version_integer.sql)。已装 F0 的库只执行此版本迁移。脚本将商品、报价、团队、订单与财务的版本及对应快照字段转为 `integer`，保留原值。转换涉及表重写，需预留维护窗口。超过 2,147,483,647 时整个迁移回滚。
- 存量订单、收款版本从 0 开始。旧记录没有的角色、来源版本、请求标识和完结依据保留为空，不根据最新档案推算，不补造历史事件。

本文按[交付计划 F0](../../../Design/mini-erp-design/docs/decisions/delivery-plan.md)说明目标存储及事务约定。Java 已接入订单和收款的乐观锁，其他 F0 能力以[现有接口](order-api.md)为准。

## 表及关联

| 表 | 存储内容 | 关键约束 |
| --- | --- | --- |
| `payment_account` | 财务收款账户配置：标题、账号、户名、银行、分行、状态、版本 | 标题、账号、户名、银行必填；账号及银行代码按文本保存前导零 |
| `cost_item` | 人工成本项配置及系统采购成本项 | 启用范围内名称唯一；系统采购成本项全表唯一 |
| `sales_order` | 订单归属、下单时代理与比例快照、客户收货、付款方式、币种、总售价、开票与税金、状态 | 订单号及编号日流水唯一；一张报价最多一张订单；总售价与开票方式共同约束税金 |
| `sales_order_item` | 商品行：系统 SKU 快照行或手动录入行，成交数量、单价、行优惠及金额 | 每行只能二选一来源；手动行必须有名称，系统行必须有快照；金额不超出行原价 |
| `order_payment` | 逐笔收款：分类、金额、收款时间、账户快照、录入来源、审核结果、补正来源 | 金额大于 0；待审核只能来自销售；审核字段与状态成对出现；被补正的记录唯一 |
| `order_payment_attachment` | 当前凭证附件关联 | 同一收款同一有效附件唯一，至少一份由应用校验 |
| `sales_order_change` | 订单取消、订单及行备注、收款变更的操作角色和前后快照 | 同一对象每个版本只记录一次，按订单和时间倒序回查 |
| `order_cost` | 已确认成本：人工成本或采购验收通过后归集的采购成本 | 金额大于 0，采购成本必须带采购单，F2 起同一采购全表只记一次 |
| `order_completion` | 完结结果：售价、不含税 CNY 结算金额、参考汇率来源、采购/其他/总成本、利润 | 每单唯一；成本合计及利润必须与分项一致 |

订单侧只保存逻辑 ID，不建物理外键：
`salesperson_id`、`agent_id` 关联团队档案，`quotation_id`、`quotation_item_id` 关联报价，`snapshot_id` 关联 `product_snapshot`，`payment_account_id`、`cost_item_id` 关联配置，`purchase_order_id` 关联 F2 采购单 `purchase_order`，`attachment_id` 关联 `attachment`。

## 订单归属与快照

- `salesperson_id` 是订单访问范围的依据，`create_user` 只记录实际创建账号，两者不能互相替代。
- 新建时锁定销售员和所关联代理，冻结销售员姓名、比例及 `salesperson_version`。只有启用代理才写入 `agent_id`、姓名、两项分配比例和 `agent_version`，否则这五项均为空，保留原档案关系。工资仅在[团队档案](salesperson-agent-storage.md)维护。
- 报价转单保存锁定前的 `quotation_version`。整单优惠方式和折扣值从已锁定的来源报价读取，行优惠和最终售价由订单独立保存。
- 客户、联系人和收货字段均可留空，按本单独立保存。
- 商品行优先保存商品快照：系统行只存 `snapshot_id`，名称、规格、单位、图片从快照读取；手动行没有商品或 SKU 关联，名称必填，规格和单位可选。报价转入行另存 `quotation_item_id` 追溯原明细。

## 编号、金额与状态

- `SO-<年><MM><DD>-<流水>` 按 `Asia/Taipei` 业务日取号，CNY 用公历年、TWD 用民国年。两币种共用当日正整数流水，至少三位，999 后为 1000。Java 流水类型使用 Integer，按编号日取得事务级咨询锁后取最大流水加一，包含已取消订单。报价 QT 仍为每日 1～999。
- 整单 `currency` 仅为 `CNY` 或 `TWD`，商品行不重复存币种。单价 `numeric(20,6)`，数量 `numeric(20,6)`，行原价、行成交额、总售价、税金及各类成本均为 `numeric(20,2)`，由应用按十进制四舍五入后写入。
- 订单应收不落库，由应用按 `total_amount + tax_amount` 计算：`invoice_type = NONE` 时税金为 0；`TAX_RATE` 时 `tax_rate` 为百分数，数据库校验 `tax_amount = round(total_amount * tax_rate / 100, 2)`；`TAX_AMOUNT` 时直接保存税额且 `tax_rate` 为空。
- 订单从 `RECEIVING` 随生效收款达到应收进入 `PENDING_COMPLETION`，零应收创建即待完结。完结后为 `COMPLETED`，未完结取消后为 `CANCELLED`。已收订金从收款明细判断。
- 订单成交条件创建后只读，不提供普通编辑或删除；状态变化不覆盖成交金额、编号和快照。

## 重复提交与变更记录

- 建单、收款录入及补正由客户端为每次独立提交生成 UUID，重试沿用原值。Controller 校验 `request_id` 必填，Service 对规范化业务参数计算 SHA-256 摘要并写入 `request_hash`。摘要包含目标单据、提交的来源版本和凭证顺序等，排除每次重试都会变化的服务器时间。两个主表分别按 `(create_user, request_id)` 唯一，空值仅兼容旧数据。
- 先核对当前权限和数据范围，再回查原结果。同键同内容返回原单据，同键不同内容拒绝。并发撞唯一索引时先回滚再回查。转单命中原请求可回查已锁订单，其他请求仍受报价唯一索引限制。
- 状态或备注变更锁定订单并递增 `sales_order.version`。创建订单、登记成本和完结时另存 `create_role_code`。

### 统一变更记录

`sales_order_change` 只追加。每次写入记录所属订单、实际操作账号、时间和当前角色，按 `(target_type, target_id, target_version)` 唯一。Service 在同一事务内核对商品行或收款归属，写入业务数据和变更记录。

| 对象 | 目标 ID | 变更后版本 | 允许操作 |
| --- | --- | --- | --- |
| `ORDER` | 订单 ID，必须等于 `order_id` | 订单版本 | `UPDATE_REMARK`、`CANCEL` |
| `ORDER_ITEM` | 商品行 ID | 订单版本 | `UPDATE_REMARK` |
| `PAYMENT` | 收款 ID | 收款版本 | `CREATE`、`UPDATE`、`APPROVE`、`REJECT`、`VOID` |

- 同次保存的订单备注和多条商品行备注共用新订单版本，每个实际变化的对象各写一条。前后快照仅含 `remark` 字段，值为最多 1024 字符的文本或 JSON `null`。清空写入 `{"remark":null}`。
- 取消订单时追加一条 `CANCEL`，前后快照保留状态和取消信息，另为每笔作废收款追加一条 `VOID`。订单主表继续保存取消事实。
- 按 `order_id` 查询历史时，先按当前角色过滤可读对象，再按 `gmt_create DESC, id DESC` 分页。收款记录和凭证须独立授权。快照按操作映射到明确类型的模型，禁止直接返回存储 JSON。

## 收款与审核

- 销售录入为 `PENDING`，审核通过改为 `EFFECTIVE`。财务或管理员直接登记沿用 `FINANCE` 来源并写 `EFFECTIVE`，`reviewed_by` 为空，`reviewed_at` 为生效时间。
- 待审修改、审核和作废均先锁订单，再核对收款状态及 `order_payment.version`。待审修改只更新金额、账户快照、时间、凭证和备注。审核按 ID、待审状态和期望版本条件更新，零行时重新核对。每次变更递增版本，和凭证关联及历史在同一事务提交。
- `PAYMENT` 首次录入版本为 0，前快照为 SQL `NULL`。收款快照含版本、分类、金额、时间、账户及银行快照、按顺序排列的附件 ID、备注、来源、状态、作废前状态和审核字段。替换凭证时保留旧附件及历史访问依据。旧收款首次修改从原值生成前快照。
- 每笔收款固定使用订单币种，不另存币种；至少一份成功上传的凭证由应用在提交事务内校验。账户标题、账号、户名、银行及分行同时复制到收款记录，账户配置之后改名或停用不改写历史。
- 驳回保留原记录并写 `reject_reason`。补正重新提交创建新记录，用 `previous_payment_id` 指向被驳回记录；同一被驳回记录只能补正一次，历史链保留原金额、账户和凭证。
- 只有 `EFFECTIVE` 记录参与收齐判断和超收展示；已生效记录不提供普通覆盖或删除。更正流程尚未定义，不能以修改历史记录替代。

## 取消与作废

锁定订单后复核当前角色、归属和未完结状态。写入 `CANCELLED`、取消前状态、原因、账号、角色及时间，同一事务把本单所有收款改为 `VOIDED`，以 `status_before_void` 保存原状态，逐笔追加作废历史。审核字段按原状态校验，不清除原凭证和驳回原因。重复取消回查原结果，不解锁报价或写入退款。取消后只允许维护备注。

## 成本与完结

- 人工成本只能选择启用的人工成本项，金额固定 CNY；`cost_item_name` 保存录入时名称。F2 在关联有效的采购验收通过时归集一条 `PURCHASE` 成本，`purchase_order_id` 非空且全表唯一。归集及完结检查见[采购存储约定](purchase-storage.md#验收核票与订单检查)。
- 完结时写入唯一 `order_completion`：`order_amount` 为当时总售价，`settlement_amount` 为不含税 CNY 结算金额，`reference_rate_source` 区分手填、推导和不适用。`purchase_cost_amount`、`other_cost_amount`、`total_cost_amount`、`profit_amount` 为确认时快照，数据库校验合计与 `利润 = 结算金额 - 总成本`。
- 完结成功后订单改为 `COMPLETED`，各入口禁止新增采购关联、成本及收款，也禁止采购回写或待审核款通过。完结失败保留原状态和输入。
- 完结预览和提交都要在订单锁内确认收齐且没有待审收款。沿用 `selectFinanceVersion`，摘要需纳入收款版本及成本变化，提交时重算并比较，通过后写入 `order_completion.preview_version`。采购前置条件随 F2、F3 接入。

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
