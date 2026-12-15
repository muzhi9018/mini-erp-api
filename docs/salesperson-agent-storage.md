# 销售员与代理存储约定

业务规则以设计仓库的[销售员与代理档案实施方案](../../../Design/mini-erp-design/docs/requirements/team-management/salesperson-agent-implementation-plan.md)为准。本文定义 PostgreSQL 存储与后端实现约束；已实现接口及联调约定见 [salesperson-agent-api.md](salesperson-agent-api.md)。

## 安装

- 新库使用 [schema.sql](sql/schema.sql)。
- 尚未安装团队表的已有库先执行 [20261202_salesperson_agent.sql](sql/20261202_salesperson_agent.sql)。团队、报价及首版订单表齐备后，按[订单升级说明](order-storage.md#安装)依次执行 [F0 增量脚本](sql/20261215_f0_order_upgrade.sql)和[业务版本迁移](sql/20261215_version_integer.sql)。
- 使用当前全量建表脚本后不要重复执行增量脚本。工资与角色快照已接入档案接口。
- 更早版本若仍有 `team_profile_change.request_id` 及其唯一索引，先核对与首版团队脚本的差异。F0 升级不删除这些历史字段或索引。

## 表及关联

| 表 | 存储内容 | 关键约束 |
| --- | --- | --- |
| `agent` | 代理基本资料、状态、可选账号、版本 | `user_id` 全表唯一，允许多份档案不绑定账号 |
| `salesperson` | 销售员资料、基本工资、自身提成、当前代理与两项分配、可选账号、版本 | 关联代理与两项比例同时有值或同时为空，账号全表唯一 |
| `team_profile_change` | 两类档案每次成功操作的前后快照、操作人、时间及版本 | `(profile_type, profile_id, profile_version)` 全表唯一 |

`salesperson.agent_id` 逻辑关联 `agent.id`，两表的 `user_id` 逻辑关联 `sys_user.id`。不建物理外键，不做级联删除；账号删除后保留原账号 ID，展示不可用身份。停用不解除任何绑定，同一账号可分别绑定一份销售员和一份代理档案。首版无档案删除入口；唯一账号绑定不因逻辑删除标记释放，转移账号须先显式解除。

姓名和电话不唯一。不增加通用人员表、关系中间表、代理统一比例、名单副本或人数列。固定按利润计提，不额外存储提成基数字段。当前名单和数量从销售员表得出，包括停用销售员，过滤逻辑删除记录。

列表使用更新时间、ID 倒序；按代理查询复用 `idx_salesperson_agent_modified`。状态、账号关联情况、姓名及电话筛选先使用普通条件；本期不引入全文搜索扩展。

## 比例与文本

三个比例均保存百分数，`10` 表示 `10%`，使用 Java `BigDecimal`，不使用浮点数。`commission_rate` 是销售员自身的利润提成比例；`agent_commission_share_rate` 是代理从该销售员提成中分配的比例；`agent_profit_share_rate` 是代理从公司利润中分配的比例。

比例统一采用 `numeric(5,2)`，通过 `CHECK` 限定存储值为 `0～100`，拒绝 `NaN` 与无穷值。Controller 必须在写库前校验原始入参的必填、范围、有限值及最多两位小数，拒绝 `1.001`、负数、超范围等非法输入，不先舍入再校验。PostgreSQL 会先将输入舍入至两位小数，再执行范围约束，因此数据库约束不能替代原始入参校验。两个代理比例独立校验，允许同时为 `60`，不限制其和。

新增销售员必须显式填写 `commission_rate`，允许 0，数据库不提供默认值。无比例配置权限时不能依靠应用补零建档。未关联代理时，`agent_id` 和两项分配比例必须全部为 SQL `NULL`。关联代理时两项比例必填，允许显式填 0。解除关联必须同时清空三个字段。

`base_salary` 为 CNY 基本工资，使用 `numeric(20,2)`，未配置保存 SQL `NULL`，显式 0 有效。应用写入前校验非负、有限及最多两位小数。普通资料更新未提交工资或比例时保留原值，仅具备工资维护权限并明确清空时可置空。修改工资递增档案版本，不写入订单。

Controller 先按统一空白规则规范化并校验姓名，电话最多 64 字符，备注最多 1000 字符。姓名列长度 128，备注列长度 1024，额外 `CHECK` 保留 1000 字符的业务上限；数据库的 `btrim` 仅兜底普通首尾空格，不替代请求边界的完整空白校验。

## 事务与并发

1. 新增档案版本为 `0`；编辑、启停、账号绑定、代理关系或比例变化统一校验期望版本。使用 `WHERE id = ? AND version = ? AND is_deleted = false` 更新，并将版本加一、更新时间及操作人共同写入；影响行数不是一行则回滚并报告冲突。
2. 档案写入和变更记录插入必须同一事务完成。一次操作只产生一个新版本、一条完整变更记录；未变化的关联与比例也保留在快照中。保存失败不得单独留下关系、比例或历史记录。
3. 新关联或更换代理时，在事务内锁定并检查目标代理存在、未删除且启用；新增或替换账号绑定时同样检查账号可用。与既有代理启停、账号启停或删除更新取得互斥行锁，避免检查后被并发停用。保留原绑定时允许其已停用；更换代理须显式提交重新确认的两项比例，不能由后端自动沿用。
4. 账号唯一性由唯一索引兜底并发竞争，不依赖先查询后插入。捕获唯一冲突，返回对应档案已占用账号的业务错误，不修改另一种档案的绑定、账号角色或状态。

主键由 `IdWorker` / `ASSIGN_ID` 生成。`gmt_modified` 的默认值只用于插入，更新由应用维护。

## 变更快照与读取边界

`profile_type` 为 `SALESPERSON` 或 `AGENT`，`profile_id` 为对应业务档案 ID；操作分为 `CREATE`、`UPDATE`、`ENABLE`、`DISABLE`。普通资料、账号绑定、比例及代理关系变更统一记为 `UPDATE`，具体差异从前后值得出。新增前值为 SQL `NULL`，后值为 JSON 对象；其余操作前后值均为 JSON 对象。历史以档案版本倒序读取，复用版本唯一索引，不增加重复历史索引。

F0 接入时需扩展 `model.team.TeamProfileSnapshot` 和写入白名单。代理快照中的销售员专属字段为空，历史快照缺少工资字段时按未配置读取。

| 档案类型 | 快照字段（按数据库命名列示） |
| --- | --- |
| `AGENT` | `id`、`name`、`phone`、`status`、`user_id`、`remark`、`version` |
| `SALESPERSON` | 代理快照的同名字段，以及 `base_salary`、`commission_rate`、`agent_id`、`agent_commission_share_rate`、`agent_profit_share_rate` |

`TeamProfileChange.beforeData`、`afterData` 直接声明为 `TeamProfileSnapshot`，通过字段级的 `JsonbTypeHandler` 读写 JSONB，实体开启 `autoResultMap`。JSON 保持下划线字段名，可选字段显式保留 JSON `null`，比例使用 `BigDecimal` 按十进制数保存。已有快照缺失的可选字段读取为空，新增记录的 `before_data` 仍为 SQL `NULL`。代码生成器无法从 JSONB 列推断业务模型，重新生成实体时须保留这两个字段的具体类型、Handler 和 `autoResultMap` 配置。

共用的 `handler.JsonbTypeHandler` 继承 MyBatis-Plus `Fastjson2TypeHandler`，沿用其对象解析和结果读取，通过 `PGobject` 显式指定 PostgreSQL 的 `jsonb` 类型，序列化时保留空值。构造器同时接收 `Class<?>` 和 `Field`，由 MyBatis-Plus 传入字段实际类型，支持 `List<TeamProfileSnapshot>` 等参数化字段；实体属性仍须声明明确的具体类型。实现参考[官方类型处理器文档](https://baomidou.com/guides/type-handler/)及[官方 JSONB 示例](https://github.com/baomidou/mybatis-plus-samples/blob/master/mybatis-plus-sample-jsonb/src/main/java/com/baomidou/mybatisplus/samples/jsonb/entity/JsonbTypeHandler.java)。

操作人、时间和操作时的角色从 `create_user`、`gmt_create`、`operator_role_code` 读取。旧记录不补填当前角色。工资及其前后值独立授权，比例查询权限不包含工资。禁止记录认证信息、直接返回存储 JSON 或修改、删除历史。

数据库仅校验快照为对象，不验证快照白名单、前后值是否匹配实际档案、版本是否连续以及操作是否对应状态变化；这些检查与历史只追加规则由 Service 的写入白名单、事务和访问边界保证，不能将建表通过视为审计能力已实现。

管理查询须同时执行资料和比例字段授权；历史记录中的比例、关系及账号信息同样按权限过滤。代理本人查询从认证账号反查其有效代理档案，检查账号与代理均启用后，以该代理 ID 限定所有名单、搜索、分页及计数；只返回销售员姓名、ID、状态及两项代理分配比例。禁止接受客户端代理 ID 决定本人范围，禁止原样返回主表实体或历史快照。
