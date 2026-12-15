-- v1.2.0 在 F0 基础上新增 6 张公司资金表。已用最新 schema.sql 建库时无需执行。
-- 保留原收款与完结数据，不推算期初、不自动登记历史结算、不初始化权限。
BEGIN;

SET LOCAL search_path TO public;

-- F1 公司资金（6 张）
CREATE TABLE company_account (
    id           bigint NOT NULL PRIMARY KEY,
    gmt_create   timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user  bigint,
    update_user  bigint,
    is_deleted   boolean DEFAULT false NOT NULL,
    title        varchar(128) NOT NULL,
    account_no   varchar(64) NOT NULL,
    account_name varchar(128) NOT NULL,
    bank_code    varchar(32),
    bank_name    varchar(128) NOT NULL,
    branch_name  varchar(128),
    currency     varchar(4) DEFAULT 'CNY' NOT NULL,
    purpose      varchar(16) NOT NULL,
    status       varchar(16) DEFAULT 'ENABLED' NOT NULL,
    remark       varchar(1024),
    version      integer DEFAULT 0 NOT NULL
);

CREATE INDEX idx_company_account_modified
    ON company_account (gmt_modified DESC, id DESC)
    WHERE is_deleted = false;

ALTER TABLE company_account
    ADD CONSTRAINT ck_company_account_details CHECK (
        btrim(title) <> '' AND btrim(account_no) <> ''
        AND btrim(account_name) <> '' AND btrim(bank_name) <> ''
    );

ALTER TABLE company_account
    ADD CONSTRAINT ck_company_account_currency CHECK (currency = 'CNY');

ALTER TABLE company_account
    ADD CONSTRAINT ck_company_account_purpose CHECK (purpose IN ('RECEIPT', 'PAYMENT', 'BOTH'));

ALTER TABLE company_account
    ADD CONSTRAINT ck_company_account_status CHECK (status IN ('ENABLED', 'DISABLED'));

ALTER TABLE company_account
    ADD CONSTRAINT ck_company_account_version CHECK (version >= 0);

COMMENT ON TABLE company_account IS '公司内部人民币资金账户，独立于服务商收款账户 payment_account';

COMMENT ON COLUMN company_account.id IS '主键';
COMMENT ON COLUMN company_account.gmt_create IS '创建时间';
COMMENT ON COLUMN company_account.gmt_modified IS '更新时间';
COMMENT ON COLUMN company_account.create_user IS '创建者';
COMMENT ON COLUMN company_account.update_user IS '更新者';
COMMENT ON COLUMN company_account.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN company_account.title IS '账户名称';
COMMENT ON COLUMN company_account.account_no IS '公司银行账号，保留前导零';
COMMENT ON COLUMN company_account.account_name IS '开户户名';
COMMENT ON COLUMN company_account.bank_code IS '银行代码，保留前导零';
COMMENT ON COLUMN company_account.bank_name IS '开户银行';
COMMENT ON COLUMN company_account.branch_name IS '开户分行';
COMMENT ON COLUMN company_account.currency IS '币种，固定 CNY';
COMMENT ON COLUMN company_account.purpose IS '用途：RECEIPT=仅收款，PAYMENT=仅付款，BOTH=收支两用';
COMMENT ON COLUMN company_account.status IS '状态：ENABLED=启用，DISABLED=停用，启账另查 company_account_opening';
COMMENT ON COLUMN company_account.remark IS '账户说明';
COMMENT ON COLUMN company_account.version IS '账户资料乐观锁版本';

CREATE TABLE company_account_change (
    id                 bigint NOT NULL PRIMARY KEY,
    gmt_create         timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified       timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user        bigint,
    update_user        bigint,
    is_deleted         boolean DEFAULT false NOT NULL,
    account_id         bigint NOT NULL,
    account_version    integer NOT NULL,
    operator_role_code varchar(32) NOT NULL,
    after_data         jsonb NOT NULL
);

CREATE UNIQUE INDEX uk_company_account_change_version
    ON company_account_change (account_id, account_version);

ALTER TABLE company_account_change
    ADD CONSTRAINT ck_company_account_change_snapshot CHECK (
        account_version >= 0 AND jsonb_typeof(after_data) = 'object' AND after_data <> '{}'
        AND create_user IS NOT NULL AND btrim(operator_role_code) <> ''
        AND is_deleted = false
    );

COMMENT ON TABLE company_account_change IS '公司账户各版完整资料快照，创建时写第零版，编辑及启停时追加';

COMMENT ON COLUMN company_account_change.id IS '主键';
COMMENT ON COLUMN company_account_change.gmt_create IS '创建时间';
COMMENT ON COLUMN company_account_change.gmt_modified IS '更新时间';
COMMENT ON COLUMN company_account_change.create_user IS '创建者';
COMMENT ON COLUMN company_account_change.update_user IS '更新者';
COMMENT ON COLUMN company_account_change.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN company_account_change.account_id IS '公司账户 ID';
COMMENT ON COLUMN company_account_change.account_version IS '变更后的账户资料版本，前一版为变更前快照';
COMMENT ON COLUMN company_account_change.operator_role_code IS '操作时的当前角色编码';
COMMENT ON COLUMN company_account_change.after_data IS '账户名称、账号、户名、银行、分行、币种、用途、启停及说明快照';

CREATE TABLE company_account_opening (
    id                 bigint NOT NULL PRIMARY KEY,
    gmt_create         timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified       timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user        bigint,
    update_user        bigint,
    is_deleted         boolean DEFAULT false NOT NULL,
    account_id         bigint NOT NULL,
    account_version    integer NOT NULL,
    cutoff_at          timestamp with time zone NOT NULL,
    opening_balance    numeric(20,2) NOT NULL,
    operator_role_code varchar(32) NOT NULL,
    remark             varchar(1024)
);

CREATE UNIQUE INDEX uk_company_account_opening_account
    ON company_account_opening (account_id);

ALTER TABLE company_account_opening
    ADD CONSTRAINT ck_company_account_opening_balance CHECK (
        opening_balance >= 0 AND opening_balance <> 'NaN'
    );

ALTER TABLE company_account_opening
    ADD CONSTRAINT ck_company_account_opening_confirmation CHECK (
        account_version >= 0 AND cutoff_at <= gmt_create
        AND create_user IS NOT NULL AND btrim(operator_role_code) <> ''
        AND is_deleted = false
    );

COMMENT ON TABLE company_account_opening IS '每个公司账户仅一次确认期初，未确认时无记录，后续差额单独记账';

COMMENT ON COLUMN company_account_opening.id IS '主键';
COMMENT ON COLUMN company_account_opening.gmt_create IS '创建时间';
COMMENT ON COLUMN company_account_opening.gmt_modified IS '更新时间';
COMMENT ON COLUMN company_account_opening.create_user IS '创建者';
COMMENT ON COLUMN company_account_opening.update_user IS '更新者';
COMMENT ON COLUMN company_account_opening.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN company_account_opening.account_id IS '公司账户 ID，全表唯一';
COMMENT ON COLUMN company_account_opening.account_version IS '确认时的账户资料版本，关联 company_account_change';
COMMENT ON COLUMN company_account_opening.cutoff_at IS '启账截止时点，含该时点已核定的实际收支';
COMMENT ON COLUMN company_account_opening.opening_balance IS '截止时点核定的 CNY 期初余额，允许为零，不计经营收入';
COMMENT ON COLUMN company_account_opening.operator_role_code IS '确认启账时的当前角色编码';
COMMENT ON COLUMN company_account_opening.remark IS '期初核定依据及说明';

CREATE TABLE fund_transaction (
    id                      bigint NOT NULL PRIMARY KEY,
    gmt_create              timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified            timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user             bigint,
    update_user             bigint,
    is_deleted              boolean DEFAULT false NOT NULL,
    transaction_type        varchar(32) NOT NULL,
    source_id               bigint NOT NULL,
    source_number           varchar(64) NOT NULL,
    source_detail_id        bigint,
    order_id                bigint,
    counterparty            varchar(128),
    original_transaction_id bigint,
    status                  varchar(16) NOT NULL,
    account_id              bigint,
    account_version         integer,
    amount                  numeric(20,2),
    occurred_at             timestamp with time zone,
    posted_at               timestamp with time zone,
    ledger_number           varchar(64),
    account_sequence        bigint,
    balance_before          numeric(20,2),
    balance_after           numeric(20,2),
    create_role_code        varchar(32) NOT NULL,
    confirmed_by            bigint,
    confirm_role_code       varchar(32),
    confirmed_at            timestamp with time zone,
    reason                  varchar(1024),
    remark                  varchar(1024),
    request_id              uuid,
    request_hash            varchar(64),
    version                 integer DEFAULT 0 NOT NULL
);

CREATE UNIQUE INDEX uk_fund_transaction_source
    ON fund_transaction (transaction_type, source_id);

CREATE UNIQUE INDEX uk_fund_transaction_settlement_order
    ON fund_transaction (order_id)
    WHERE transaction_type = 'ORDER_SETTLEMENT';

CREATE UNIQUE INDEX uk_fund_transaction_request
    ON fund_transaction (create_user, request_id)
    WHERE request_id IS NOT NULL;

CREATE UNIQUE INDEX uk_fund_transaction_ledger_number
    ON fund_transaction (ledger_number)
    WHERE status = 'POSTED';

CREATE UNIQUE INDEX uk_fund_transaction_account_sequence
    ON fund_transaction (account_id, account_sequence)
    WHERE status = 'POSTED';

CREATE UNIQUE INDEX uk_fund_transaction_correction
    ON fund_transaction (original_transaction_id, transaction_type)
    WHERE transaction_type IN ('REVERSAL', 'REPLACEMENT');

CREATE INDEX idx_fund_transaction_refund
    ON fund_transaction (original_transaction_id, id)
    WHERE transaction_type = 'REFUND';

CREATE INDEX idx_fund_transaction_account_occurred
    ON fund_transaction (account_id, occurred_at DESC, id DESC)
    WHERE status = 'POSTED';

CREATE INDEX idx_fund_transaction_posted
    ON fund_transaction (posted_at DESC, id DESC)
    WHERE status = 'POSTED';

CREATE INDEX idx_fund_transaction_source_number
    ON fund_transaction (source_number, id DESC);

CREATE INDEX idx_fund_transaction_order
    ON fund_transaction (order_id, id DESC)
    WHERE order_id IS NOT NULL;

CREATE INDEX idx_fund_transaction_pending
    ON fund_transaction (status, gmt_create, id)
    WHERE status IN ('PENDING', 'UNKNOWN');

ALTER TABLE fund_transaction
    ADD CONSTRAINT ck_fund_transaction_source CHECK (
        btrim(source_number) <> ''
        AND (transaction_type <> 'ORDER_SETTLEMENT' OR order_id IS NOT NULL)
        AND version >= 0 AND is_deleted = false
    );

ALTER TABLE fund_transaction
    ADD CONSTRAINT ck_fund_transaction_type CHECK (
        (transaction_type = 'ORDER_SETTLEMENT' AND (amount IS NULL OR amount >= 0))
        OR (transaction_type IN ('PAYMENT', 'PAYROLL', 'COMMISSION') AND (amount IS NULL OR amount < 0))
        OR (transaction_type IN ('REFUND', 'OPENING_ADJUSTMENT') AND amount <> 0)
        OR transaction_type IN ('REVERSAL', 'REPLACEMENT')
    );

ALTER TABLE fund_transaction
    ADD CONSTRAINT ck_fund_transaction_original CHECK (
        (transaction_type IN ('REFUND', 'REVERSAL', 'REPLACEMENT')
            AND original_transaction_id IS NOT NULL AND original_transaction_id <> id)
        OR (transaction_type NOT IN ('REFUND', 'REVERSAL', 'REPLACEMENT')
            AND original_transaction_id IS NULL)
    );

ALTER TABLE fund_transaction
    ADD CONSTRAINT ck_fund_transaction_status CHECK (
        status = 'POSTED'
        OR (status IN ('PENDING', 'INCLUDED')
            AND transaction_type IN ('ORDER_SETTLEMENT', 'PAYMENT', 'PAYROLL', 'COMMISSION'))
        OR (status IN ('UNKNOWN', 'FAILED')
            AND transaction_type IN ('PAYMENT', 'PAYROLL', 'COMMISSION', 'REFUND'))
    );

ALTER TABLE fund_transaction
    ADD CONSTRAINT ck_fund_transaction_details CHECK (
        (account_id IS NULL) = (account_version IS NULL)
        AND (account_version IS NULL OR account_version >= 0)
        AND (amount IS NULL OR amount <> 'NaN')
        AND (status = 'PENDING'
            OR (account_id IS NOT NULL AND amount IS NOT NULL AND occurred_at IS NOT NULL))
    );

ALTER TABLE fund_transaction
    ADD CONSTRAINT ck_fund_transaction_posting CHECK (
        (status = 'POSTED'
            AND posted_at IS NOT NULL AND posted_at >= occurred_at
            AND ledger_number IS NOT NULL AND btrim(ledger_number) <> ''
            AND account_sequence IS NOT NULL AND account_sequence > 0
            AND balance_before IS NOT NULL AND balance_before >= 0 AND balance_before <> 'NaN'
            AND balance_after IS NOT NULL AND balance_after >= 0
            AND balance_after = balance_before + amount)
        OR (status <> 'POSTED'
            AND posted_at IS NULL AND ledger_number IS NULL AND account_sequence IS NULL
            AND balance_before IS NULL AND balance_after IS NULL)
    );

ALTER TABLE fund_transaction
    ADD CONSTRAINT ck_fund_transaction_operator CHECK (
        btrim(create_role_code) <> '' AND (create_user IS NOT NULL OR create_role_code = 'SYSTEM')
        AND ((status IN ('PENDING', 'UNKNOWN')
                AND confirmed_at IS NULL AND confirmed_by IS NULL AND confirm_role_code IS NULL)
            OR (status IN ('INCLUDED', 'POSTED', 'FAILED')
                AND confirmed_at IS NOT NULL AND confirm_role_code IS NOT NULL
                AND btrim(confirm_role_code) <> ''
                AND (confirmed_by IS NOT NULL OR confirm_role_code = 'SYSTEM')))
    );

ALTER TABLE fund_transaction
    ADD CONSTRAINT ck_fund_transaction_reason CHECK (
        (status = 'POSTED' AND transaction_type IN ('ORDER_SETTLEMENT', 'PAYMENT', 'PAYROLL', 'COMMISSION'))
        OR (reason IS NOT NULL AND btrim(reason) <> '')
    );

ALTER TABLE fund_transaction
    ADD CONSTRAINT ck_fund_transaction_request CHECK (
        (request_id IS NULL AND request_hash IS NULL)
        OR (request_id IS NOT NULL AND create_user IS NOT NULL
            AND request_hash IS NOT NULL AND request_hash ~ '^[0-9a-f]{64}$')
    );

COMMENT ON TABLE fund_transaction IS '公司 CNY 资金来源及处理结果，仅 POSTED 为资金流水，已入账记录只追加更正';

COMMENT ON COLUMN fund_transaction.id IS '主键';
COMMENT ON COLUMN fund_transaction.gmt_create IS '创建时间';
COMMENT ON COLUMN fund_transaction.gmt_modified IS '更新时间';
COMMENT ON COLUMN fund_transaction.create_user IS '创建者';
COMMENT ON COLUMN fund_transaction.update_user IS '更新者';
COMMENT ON COLUMN fund_transaction.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN fund_transaction.transaction_type IS '资金类型：ORDER_SETTLEMENT=订单结算，PAYMENT=付款执行，PAYROLL=工资发放，COMMISSION=代理发放，REFUND=真实退款或退回，OPENING_ADJUSTMENT=期初调整，REVERSAL=冲正，REPLACEMENT=更正重记';
COMMENT ON COLUMN fund_transaction.source_id IS '类型内唯一的来源 ID，订单用完结 ID，支出用实际执行 ID，退款、调整及更正用各自业务事件 ID';
COMMENT ON COLUMN fund_transaction.source_number IS '原业务单号快照，期初调整使用启账记录编号';
COMMENT ON COLUMN fund_transaction.source_detail_id IS '来源单据明细 ID，可为空';
COMMENT ON COLUMN fund_transaction.order_id IS '关联销售订单 ID，独立付款等无订单来源为空';
COMMENT ON COLUMN fund_transaction.counterparty IS '往来对象名称快照';
COMMENT ON COLUMN fund_transaction.original_transaction_id IS '真实退款、冲正及更正重记关联的原资金记录 ID';
COMMENT ON COLUMN fund_transaction.status IS 'PENDING=历史待核对，INCLUDED=已含期初，UNKNOWN=银行结果待核对，FAILED=确认未发生，POSTED=已入账';
COMMENT ON COLUMN fund_transaction.account_id IS '公司账户 ID，历史待核对时可能未知';
COMMENT ON COLUMN fund_transaction.account_version IS '当时的账户资料版本，与账户 ID 共同定位 company_account_change';
COMMENT ON COLUMN fund_transaction.amount IS 'CNY 有符号金额，流入为正、流出为负，零结算保留，未知历史金额留空';
COMMENT ON COLUMN fund_transaction.occurred_at IS '实际收支发生时间，冲正沿用原发生时间，期初调整使用启账截止时点';
COMMENT ON COLUMN fund_transaction.posted_at IS '系统实际入账时间，补记时仍保留原发生时间';
COMMENT ON COLUMN fund_transaction.ledger_number IS '全局唯一的资金流水编号，仅入账成功时分配';
COMMENT ON COLUMN fund_transaction.account_sequence IS '账户内入账顺序，锁定账户后递增，第一笔为 1';
COMMENT ON COLUMN fund_transaction.balance_before IS '入账前账面余额，首笔取核定期初';
COMMENT ON COLUMN fund_transaction.balance_after IS '入账后账面余额，账户最后一笔为当前余额';
COMMENT ON COLUMN fund_transaction.create_role_code IS '登记时的当前角色编码，自动任务为 SYSTEM';
COMMENT ON COLUMN fund_transaction.confirmed_by IS '确认结果的系统用户 ID，自动任务可为空';
COMMENT ON COLUMN fund_transaction.confirm_role_code IS '确认时的当前角色编码，自动任务为 SYSTEM';
COMMENT ON COLUMN fund_transaction.confirmed_at IS '确认已含期初、已入账或未扣款的时间';
COMMENT ON COLUMN fund_transaction.reason IS '历史归属依据、待核对或失败原因、期初调整、退款或更正原因';
COMMENT ON COLUMN fund_transaction.remark IS '登记说明或银行回单信息';
COMMENT ON COLUMN fund_transaction.request_id IS '人工提交幂等键，重试沿用原值';
COMMENT ON COLUMN fund_transaction.request_hash IS '规范化请求内容的 SHA-256 十六进制摘要';
COMMENT ON COLUMN fund_transaction.version IS '处理待核对记录时的乐观锁版本';

CREATE TABLE fund_transaction_attachment (
    id             bigint NOT NULL PRIMARY KEY,
    gmt_create     timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified   timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user    bigint,
    update_user    bigint,
    is_deleted     boolean DEFAULT false NOT NULL,
    transaction_id bigint NOT NULL,
    attachment_id  bigint NOT NULL,
    sort_order     integer DEFAULT 0 NOT NULL
);

CREATE UNIQUE INDEX uk_fund_transaction_attachment_file
    ON fund_transaction_attachment (transaction_id, attachment_id)
    WHERE is_deleted = false;

CREATE INDEX idx_fund_transaction_attachment_file
    ON fund_transaction_attachment (attachment_id);

ALTER TABLE fund_transaction_attachment
    ADD CONSTRAINT ck_fund_transaction_attachment_sort_order CHECK (sort_order >= 0);

COMMENT ON TABLE fund_transaction_attachment IS '公司资金记录的结算凭证、回单及核对依据';

COMMENT ON COLUMN fund_transaction_attachment.id IS '主键';
COMMENT ON COLUMN fund_transaction_attachment.gmt_create IS '创建时间';
COMMENT ON COLUMN fund_transaction_attachment.gmt_modified IS '更新时间';
COMMENT ON COLUMN fund_transaction_attachment.create_user IS '创建者';
COMMENT ON COLUMN fund_transaction_attachment.update_user IS '更新者';
COMMENT ON COLUMN fund_transaction_attachment.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN fund_transaction_attachment.transaction_id IS '资金记录 ID，关联 fund_transaction';
COMMENT ON COLUMN fund_transaction_attachment.attachment_id IS '凭证附件 ID，关联 attachment';
COMMENT ON COLUMN fund_transaction_attachment.sort_order IS '展示顺序，同值按主键排序';

CREATE TABLE company_account_reconciliation (
    id                 bigint NOT NULL PRIMARY KEY,
    gmt_create         timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified       timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user        bigint,
    update_user        bigint,
    is_deleted         boolean DEFAULT false NOT NULL,
    account_id         bigint NOT NULL,
    account_version    integer NOT NULL,
    checked_at         timestamp with time zone NOT NULL,
    account_sequence   bigint NOT NULL,
    book_balance       numeric(20,2) NOT NULL,
    bank_balance       numeric(20,2) NOT NULL,
    operator_role_code varchar(32) NOT NULL,
    remark             varchar(1024) NOT NULL
);

CREATE INDEX idx_company_account_reconciliation_time
    ON company_account_reconciliation (account_id, checked_at DESC, id DESC);

ALTER TABLE company_account_reconciliation
    ADD CONSTRAINT ck_company_account_reconciliation_snapshot CHECK (
        account_version >= 0 AND account_sequence >= 0
        AND book_balance <> 'NaN' AND bank_balance >= 0 AND bank_balance <> 'NaN'
        AND create_user IS NOT NULL AND btrim(operator_role_code) <> ''
        AND btrim(remark) <> '' AND is_deleted = false
    );

COMMENT ON TABLE company_account_reconciliation IS '公司账户时点余额核对记录，差额为银行余额减账面余额，核对不改账';

COMMENT ON COLUMN company_account_reconciliation.id IS '主键';
COMMENT ON COLUMN company_account_reconciliation.gmt_create IS '创建时间';
COMMENT ON COLUMN company_account_reconciliation.gmt_modified IS '更新时间';
COMMENT ON COLUMN company_account_reconciliation.create_user IS '创建者';
COMMENT ON COLUMN company_account_reconciliation.update_user IS '更新者';
COMMENT ON COLUMN company_account_reconciliation.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN company_account_reconciliation.account_id IS '公司账户 ID';
COMMENT ON COLUMN company_account_reconciliation.account_version IS '核对时的账户资料版本';
COMMENT ON COLUMN company_account_reconciliation.checked_at IS '银行余额对应的核对时点，按实际发生时间计算同期账面余额';
COMMENT ON COLUMN company_account_reconciliation.account_sequence IS '核对时已入账的最大账户序号，无流水时为 0，用于排除事后补记';
COMMENT ON COLUMN company_account_reconciliation.book_balance IS '核对时点的 CNY 账面余额快照';
COMMENT ON COLUMN company_account_reconciliation.bank_balance IS '核对时点的 CNY 银行余额快照';
COMMENT ON COLUMN company_account_reconciliation.operator_role_code IS '核对时的当前角色编码';
COMMENT ON COLUMN company_account_reconciliation.remark IS '差异原因及处理说明';

COMMIT;
