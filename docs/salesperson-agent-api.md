# 销售员与代理后端接口

业务规则以设计仓库的[实施方案](../../../Design/mini-erp-design/docs/requirements/team-management/salesperson-agent-implementation-plan.md)为准。本文只维护已实现的接口契约与联调约定，存储约束见 [salesperson-agent-storage.md](salesperson-agent-storage.md)。

## 安装与授权

1. 新库执行 [schema.sql](sql/schema.sql)。只有基础 28 张表且全部 ERP 业务表均未创建的库可执行 [v1.1.0.sql](sql/v1.1.0.sql)。
2. 在现有角色和菜单中分配下列权限。建表脚本不初始化权限。
3. 已登录账号需按现有认证流程重新获取当前角色的权限。创建业务档案、绑定账号不会授予角色或权限。

接口均需要登录，操作及请求中敏感字段的权限统一由现有 Spring Security `@PreAuthorize` 校验；查询字段裁剪使用当前认证账号的授权信息。返回 `JsonResult<T>`。分页数据使用项目现有 `IPage<T>`，参数统一为 `pageNum`（默认 1）与 `pageSize`（默认 15，范围 1～100）。大整数 ID 按字符串处理，不在前端转成浮点数。

## 路由和操作权限

下表中的 `{profile}` 分别替换为 `agent` 或 `salesperson`；它们是独立路由和明确类型的请求，不能通过请求中的类型字段选择业务对象。

| 方法和路由 | 请求 | 返回 `data` | 权限 |
| --- | --- | --- | --- |
| `GET /{profile}/findByPage` | 查询参数 | `IPage<AgentVO>` / `IPage<SalespersonVO>` | `team-manager:{profile}:query` |
| `GET /{profile}/detail` | `id` | `AgentVO` / `SalespersonVO` | 同上 |
| `POST /{profile}/create` | 对应档案 VO | `AgentVO` / `SalespersonVO`（仅 ID、版本和状态） | `team-manager:{profile}:create` |
| `POST /{profile}/update` | 对应档案 VO | 同上 | `team-manager:{profile}:update` |
| `POST /{profile}/change/status` | 对应档案 VO 的 `id`、`version`、`status` | 同上 | `team-manager:{profile}:change-status` |
| `POST /{profile}/account/bind` | 对应档案 VO 的 `id`、`version`、`accountBinding` | 同上 | `team-manager:{profile}:bind-user` |
| `GET /{profile}/changes` | `id`、分页参数 | `IPage<TeamProfileChange>` | `team-manager:{profile}:query` |
| `POST /salesperson/update/commission` | `SalespersonVO` 的 `id`、`version`、`commissionRate` | `SalespersonVO` | `team-manager:salesperson:update-commission` |
| `GET /agent/salespeople` | 代理档案 `id`、筛选及分页参数 | `IPage<SalespersonVO>` | 同时具备代理与销售员查询权限 |
| `GET /agent/my-salespeople` | `keyword`、`status`、分页参数 | `IPage<SalespersonVO>` | `team-manager:agent:my-salespeople` |

没有删除档案或修改、删除变化记录的接口。写入响应只包含 `id`、保存后的 `version`、`status`，写权限不隐含敏感资料的读取权。资料详情另行查询。团队模块只保留 `AgentVO`、`SalespersonVO`、`TeamProfileQueryVO` 和 `TeamAccountBindingVO`；本人名单与写入结果复用业务 VO，变化记录与前后快照复用已有实体和模型。

## 管理筛选与字段

`findByPage` 支持 `keyword`（姓名 / 名称、电话或完整档案 ID）、`status`（`ENABLED` / `DISABLED`）、`accountBound`（布尔值）。销售员列表另支持 `agentId`。按更新时间、档案 ID 倒序。`GET /agent/salespeople` 强制按路由参数 `id` 所指的代理查询；名单和人数包含停用销售员，过滤逻辑删除记录。

管理列表与本人名单复用 `TeamProfileQueryVO`；本人名单只使用 `keyword`、`status`，忽略管理专用的账号和代理筛选，代理身份始终来自当前认证账号。

代理候选复用 `GET /agent/findByPage?status=ENABLED`，需要代理管理查询权限；账号选择复用现有的 `GET /system/user/findByPage`，只选择可用账号。保存时会再次检查候选可用性和同类账号绑定唯一性，不以候选列表结果代替写入检查。

两类档案共用的业务字段为 `id`、`name`、`phone`、`remark`、`status`、`version`；只读审计字段为 `gmtCreate`、`gmtModified`、`createUser`、`updateUser`。代理增加 `salespersonCount`，只表示当前关联数量，不包含历史关系。

姓名去除首尾 Unicode 空白后为 1～128 字符，电话最多 64 字符，备注最多 1000 字符。姓名、电话不唯一，文本作为普通文本展示。新增状态固定为 `ENABLED`，版本固定为 0；客户端提交的主键、状态、版本、审计字段不用于创建。普通编辑只保存姓名、电话、备注及下述显式提交的配置，不修改状态。普通文本字段按完整表单提交，省略或置空电话 / 备注会清空对应字段。

## 基本工资

销售员新增、编辑支持 `baseSalary`，单位 CNY，非负，最多 14 位整数、2 位小数。省略或传 null 保留，新增未填表示未配置。0 表示明确配置为零。清空时提交 `clearBaseSalary: true` 且不传金额。写入或清空须另有 `team-manager:salesperson:update-salary`，列表、详情和历史回读须另有 `team-manager:salesperson:salary-query`。历史按操作时的 `operatorRoleCode` 追溯。工资不写入订单或代理本人名单。

## 比例和关系一次保存

销售员直接复用实体中的 `commissionRate`、`agentId`、`agentCommissionShareRate`、`agentProfitShareRate`，与基本资料处于同一层级，不再使用 `configuration` 嵌套对象：

```json
{
  "name": "销售甲",
  "phone": "+86 138 0000 0000",
  "remark": "档案备注",
  "commissionRate": 10.25,
  "agentId": "2195002000000000001",
  "agentCommissionShareRate": 60,
  "agentProfitShareRate": 60,
  "accountBinding": {"userId": "2195002000000000002"}
}
```

`10.25` 表示 `10.25%`。比例均用 `BigDecimal` 保存百分数，范围 0～100，最多两位有效小数，不舍入非法输入。两个代理比例独立校验，不限制它们之和。四个配置字段中的任意一个为非空值，就表示提交整组配置，`commissionRate` 必填；有 `agentId` 时两个代理比例也必填，零值必须显式提交。

- 新增必须具有提成配置维护权限并显式提交 `commissionRate`。允许 0，未填写时拒绝。
- 更新时四个配置字段均省略或为 `null`，完整保留原配置；提交任意非空配置字段需要 `team-manager:salesperson:update-commission`，与档案资料维护权限共同控制所属代理及分配配置。
- 更换代理时显式提交自身提成、新 `agentId` 和重新确认的两项比例，不能仅提交 ID 让后端沿用原比例。新代理必须启用；保留已停用代理的原关系仍可编辑资料和配置。
- 解除代理时提交必填的 `commissionRate`，同时令 `agentId`、`agentCommissionShareRate`、`agentProfitShareRate` 全部为 `null`；不会留下脱离代理的比例。
- 仅有提成配置维护权限时，使用 `/salesperson/update/commission`，只提交自身 `commissionRate`，不提交代理 ID 或代理比例；该接口不会改变姓名、账号绑定、代理关系和两项分配。

管理列表、详情及历史中的三个比例都需要额外的 `team-manager:salesperson:commission-query`。没有该权限时比例字段为空或不输出，仍可读取所属代理 ID 及其展示信息，不能把缺失字段显示为 0%。当前代理的名称与状态是只读字段 `agentName`、`agentStatus`；历史只保留操作时的关系 ID，不补入当前名称冒充历史值。

## 账号绑定

`accountBinding` 使用同一模型处理新增、修改和解除：

| 请求值 | 新增 | 编辑 |
| --- | --- | --- |
| 省略或 `null` | 不关联账号 | 保留原账号绑定 |
| `{"userId":"..."}` | 绑定账号 | 绑定或替换账号 |
| `{"userId":null}` 或 `{}` | 不关联账号 | 明确解除账号 |

显式提交绑定对象需要 `team-manager:{profile}:bind-user`。只维护绑定时可用独立 `/account/bind` 路由，必须提交 `id`、期望 `version` 和绑定对象，不需要资料编辑权限。该路由只修改账号关联。

具有账号关联维护权限的管理查询会返回绑定对象的 `userId`、只读 `username`、账号 `status`、`available`；无绑定时该对象为空，无关联维护权限时隐藏整个绑定对象。账号被删除或停用后仍保留原 `userId`，`available=false`，不删除档案、不解除代理关系、不清空比例。保留原绑定不要求账号仍可用，新增或替换账号则必须存在且启用。

同一账号最多绑定一份销售员和一份代理，包括停用或逻辑删除的档案；允许同时各绑定一份。同类转移必须先显式解除原绑定。绑定操作不创建账号，不修改账号状态、密码或角色。

## 版本、事务与历史

编辑、启停、提成和账号绑定操作都提交当前 `version`。写入使用 ID、期望版本及未删除条件，成功后版本加一。过期或竞争失败返回 `team.version-conflict`，不覆盖已保存数据。前端应保留草稿，重新查询有权查看的详情，再由用户确认。

档案保存及一条完整历史快照在同一事务提交。候选代理和账号的可用性检查持有共享行锁，与停用 / 删除写入互斥；账号唯一索引兜底并发绑定冲突。任何一步失败都回滚，不留下单独的关系、比例或历史。

启停接口提交明确的目标状态，不执行无目标切换；相同目标状态返回 `team.status-unchanged`。代理停用不影响销售员、账号或现有关系。新增没有请求幂等键，超时后先查列表 / 详情确认结果，不能直接自动重试；同名档案允许独立存在。

变化记录复用 `TeamProfileChange`，按版本倒序返回记录 ID、档案类型和 ID、版本、`action`、`gmtCreate`、`createUser`、`beforeData`、`afterData`。动作是 `CREATE`、`UPDATE`、`ENABLE`、`DISABLE`；新增前值为空。内部更新时间、更新人和逻辑删除字段不输出。

前后值复用 `TeamProfileSnapshot`，其字段平铺并沿用快照的下划线命名，例如 `user_id`、`commission_rate`、`agent_id`、`agent_commission_share_rate`、`agent_profit_share_rate`、`base_salary`。Service 在序列化之前，按查询者权限裁剪账号 ID、工资和比例字段；返回的是明确类型且经过权限裁剪的快照，不直接透传原始 JSONB，也不修改持久化的历史记录。

## 代理本人名单

`GET /agent/my-salespeople` 只接收姓名 / 完整销售员档案 ID 关键字、状态与分页参数；通过 `SecurityUtils.getCurrentAgent()` 读取当前登录代理身份，以其 ID 限定销售员查询范围，不再查询账号或代理档案。额外传入 `agentId`、`userId` 等参数不能改变范围。未登录返回业务码 `401`，缺少代理身份返回业务码 `403`，不回退到全量名单；账号或代理档案的状态和绑定变化不在本接口重新校验。

本人每行只返回以下字段，无需全量销售员或提成查询权限：

```json
{
  "id": "2195002000000000003",
  "name": "销售甲",
  "status": "ENABLED",
  "agentCommissionShareRate": 20.00,
  "agentProfitShareRate": 5.00
}
```

默认包含本人当前绑定的启用和停用销售员，姓名搜索、状态筛选、分页和计数均先限定本人代理。管理员更换 / 解除关系或修改比例后，下一次查询读取最新配置。该权限不能访问管理详情、历史、电话、账号、备注、自身提成比例或管理操作。

## 前端联调与验证

前端需接入三个列表及对应详情 / 表单；菜单组件名在权限脚本中预留为 `salesperson`、`agent`、`my-salespeople`。按实际前端路由配置适配，不因此修改后端字段语义。

表单一次提交基本资料以及有权且确实需要修改的可选结构；无配置维护权限时不要回传 `agentId` 或三个比例字段。启停、单项提成和单项绑定走各自操作路由。所有修改保存当前版本，成功后重新读取详情。本人名单的未登录、缺少代理身份、真实空名单、筛选无结果及查询失败应分别处理。无比例读取权限时不要显示默认 0%。

联调需将原 `configuration.*` 字段改为销售员顶层字段，变化记录改为读取前后快照的平铺下划线字段。本人名单与写入结果的 JSON 字段不变。

运行 `mvn -Dtest=F0OrderTest test`，通过临时 PostgreSQL 核对基本工资、档案变更及历史字段权限、建单时代理归属和改绑后的订单范围。测试直接调用服务和控制器，菜单及登录权限需在部署环境联调。
