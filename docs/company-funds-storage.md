# F1 公司资金存储约定

对应[交付计划 B1、B2](../../../Design/mini-erp-design/docs/decisions/delivery-plan.md)、[公司账户与启账](../../../Design/mini-erp-design/docs/requirements/finance-management/company-accounts.md)和[资金流水](../../../Design/mini-erp-design/docs/requirements/finance-management/funds-ledger.md)。本文约定 PostgreSQL 存储和后续 Service 的事务边界。

已有 F0 库执行一次 [v1.2.0.sql](sql/v1.2.0.sql)。空库使用 [schema.sql](sql/schema.sql) 或按[版本顺序](order-storage.md#安装)安装。脚本只建表，不迁移账户、不推算期初、不改订单和权限。F2 付款执行、F3 独立入账及计提、F4 发放和 F5 赔付由各阶段接入。

## 账户和余额

| 表 | 写入约定 |
| --- | --- |
| `company_account` | 仅 CNY。用途为仅收、仅付或收支两用。启停与是否已启账独立判断 |
| `company_account_change` | 创建版本 0，修改资料或启停后递增版本，同事务追加完整资料快照。按账户 ID 和版本回查，前一版提供变更前值 |
| `company_account_opening` | 确认时锁账户并写入唯一一行，记录核定截止点、期初、账户版本、确认人及依据。无记录表示未启账，期初 0 表示已启账 |
| `fund_transaction` | 一笔实际来源一条处理记录。只有 `POSTED` 分配流水号、账户序号和前后余额。终态只读 |
| `fund_transaction_attachment` | 按资金记录关联已有 `attachment`。Service 校验上传结果、凭证归属及读取权限，保留原凭证 |
| `company_account_reconciliation` | 每次核对追加时点、账户版本、已见最大流水序号、账面与银行余额、差异处理说明。差额按银行减账面计算 |

沿用 F0 逻辑关联。Service 只从公司账户表选取账户，校验启用、未删除、用途和已启账。被引用的账户保留历史。服务商 `payment_account` 与客户 `order_payment` 不参与公司余额计算。收款登记、审核、取消、人工成本和完结预览均不写公司流水。

账户表不缓存余额。按以下查询读取当前账面余额，未启账时不返回行。金额使用 CNY 两位小数，写入前校验精度。最新一笔按账户序号取，补记不改变原流水的入账顺序。

```sql
SELECT COALESCE((
    SELECT t.balance_after
    FROM fund_transaction t
    WHERE t.account_id = o.account_id AND t.status = 'POSTED'
    ORDER BY t.account_sequence DESC
    LIMIT 1
), o.opening_balance) AS balance
FROM company_account_opening o
WHERE o.account_id = #{accountId};
```

核对时点不得早于启账截止点。锁定账户后保存当前最大序号（无流水为 0）。同期账面余额等于原始期初加该账户已入账、实际发生时间不晚于核对时点、序号不大于保存序号的有符号金额合计。按系统入账日查账则筛选 `posted_at`。对账记录本身不调整余额，历史核对结果不被后来的补记覆盖。

## 来源、启账与幂等

- 全表按 `(transaction_type, source_id)` 唯一，范围跨账户、状态、操作人和提交入口。`ORDER_SETTLEMENT` 使用 `order_completion.id` 并按 `order_id` 再限一次。手动、自动、重试和历史核对共用来源，修订版本不参与去重。零结算保留金额 0 的流水。
- `PAYMENT` 使用每次实付的执行 ID，付款单号及明细另存。采购、报销和赔付同一执行跨入口复用，分次实付各有执行 ID。`PAYROLL` 和 `COMMISSION` 分别使用工资及代理发放执行 ID。同一实付固定一种类型。
- 历史逐笔核对真实 CNY 金额、账户、发生时间及依据。资料不足写 `PENDING`，未知金额留空。已计入截止时点余额的写 `INCLUDED`，只关联来源。截止后实际发生的收支核实后才可写 `POSTED`。截止前漏计需先核对期初差异。历史采购要分别核实公司直付和员工报销，员工自行垫付不算公司出账。
- 银行结果不明用 `UNKNOWN`，保留原执行信息，由来源单阻止再次付款。确认成功按原记录补记，确认未扣款记 `FAILED`，后续新执行用新 ID。待核对记录按原状态和 `version` 条件更新，保留登记人与核实人。数据库事务失败回滚，由来源模块另记失败原因及重试结果。
- 人工提交沿用 F0 的 UUID 与请求摘要。超时先鉴权再查原结果，同键异参拒绝。冲正和重记同次提交时仅冲正行保存请求键，重记行通过原资金记录回查。任务依靠业务来源去重。

## 记账事务

1. 在同一事务内先锁定来源，复核当前权限、状态、版本、凭证和剩余额度。重复来源核对内容后返回原结果。资金流水查询、余额查询、来源回查与资金操作分别授权。
2. 按 ID 升序对涉及的 `company_account` 执行 `SELECT ... FOR UPDATE`。在 PostgreSQL 默认读已提交隔离级别下，取得锁后用**下一条查询**读取期初及最后一笔已入账流水，复核账户资料和截止点。所有资金写入遵循相同锁顺序。
3. 账户序号从 1 递增，入账前余额取上笔余额或期初。流入为正，流出为负。余额不足拒绝，不预占。数据库校验单行金额等式、非负余额和唯一序号，跨行余额衔接由 Service 在锁内保证。
4. 写入流水、凭证及来源核销或计提结果，任一失败整体回滚。并发唯一冲突回滚后再查原结果。不得按当前时间或客户端显示余额直接扣款。

## 更正与真实退款

- 核定期初不覆盖。通过 `OPENING_ADJUSTMENT` 记录有依据的有符号差额，发生时间取原截止点。期初及其调整不计经营收入。
- 误录保留原行，按原记录追加等额反向 `REVERSAL`，必要时同事务追加 `REPLACEMENT`。两行各自关联被更正的记录，使用同一更正事件 ID。再次更正关联上次重记行。冲正沿用原发生时间，重记使用核实后的实际时间。更正同步核销关系，不生成虚假银行凭证。
- 真实 CNY 退款或退回按独立退款事件 ID 写 `REFUND`，保留原记录、原因、时间和真实凭证。锁定原来源后核对方向和累计净退款，允许多笔，合计不得超过有效原收付。服务商侧原币退款不生成公司流水。更正和退款均不解锁已入账订单。
