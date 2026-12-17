-- v1.5.0 F4 销售工资与代理佣金发放，共 5 张表。已用最新 schema.sql 建库时无需执行。
-- 按业务身份独立月结，复用已入账的 sales_order_completion、统一付款单和资金流水。
BEGIN;

SET LOCAL search_path TO public;

CREATE TABLE sales_payroll (
    id                  bigint NOT NULL PRIMARY KEY,
    gmt_create          timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified        timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user         bigint,
    update_user         bigint,
    is_deleted          boolean DEFAULT false NOT NULL,
    payroll_number      varchar(64) NOT NULL,
    payout_month        date NOT NULL,
    salesperson_id      bigint NOT NULL,
    salesperson_name    varchar(128) NOT NULL,
    original_payroll_id bigint,
    supplement_reason   varchar(1024),
    salesperson_version integer NOT NULL,
    base_salary         numeric(20,6) NOT NULL,
    commission_amount   numeric(20,6) NOT NULL,
    amount              numeric(20,6) NOT NULL,
    status              varchar(16) DEFAULT 'DRAFT' NOT NULL,
    account_name        varchar(128),
    bank_name           varchar(128),
    account_no          varchar(64),
    submitted_at        timestamp with time zone,
    reviewed_by         bigint,
    review_role_code    varchar(32),
    reviewed_at         timestamp with time zone,
    reject_reason       varchar(1024),
    version             integer DEFAULT 0 NOT NULL
);

CREATE UNIQUE INDEX uk_sales_payroll_number
    ON sales_payroll (payroll_number);

CREATE UNIQUE INDEX uk_sales_payroll_monthly
    ON sales_payroll (salesperson_id, payout_month)
    WHERE original_payroll_id IS NULL;

CREATE INDEX idx_sales_payroll_month
    ON sales_payroll (payout_month, status, id);

ALTER TABLE sales_payroll
    ADD CONSTRAINT ck_sales_payroll_month CHECK (
        isfinite(payout_month) AND EXTRACT(DAY FROM payout_month) = 1 AND is_deleted = false
    );

ALTER TABLE sales_payroll
    ADD CONSTRAINT ck_sales_payroll_amount CHECK (
        amount >= 0 AND amount <> 'NaN'
        AND base_salary BETWEEN 0 AND amount
        AND commission_amount BETWEEN 0 AND amount
        AND amount = base_salary + commission_amount
        AND (original_payroll_id IS NULL OR base_salary = 0)
        AND ((original_payroll_id IS NULL AND supplement_reason IS NULL)
            OR (original_payroll_id IS NOT NULL AND original_payroll_id <> id
                AND amount > 0 AND supplement_reason IS NOT NULL))
    );

ALTER TABLE sales_payroll
    ADD CONSTRAINT ck_sales_payroll_review CHECK (
        status IN ('DRAFT', 'PENDING', 'REJECTED', 'APPROVED')
        AND (status = 'DRAFT' OR (submitted_at IS NOT NULL AND account_name IS NOT NULL
            AND bank_name IS NOT NULL AND account_no IS NOT NULL))
        AND (status NOT IN ('APPROVED', 'REJECTED') OR (reviewed_by IS NOT NULL
            AND review_role_code IS NOT NULL AND reviewed_at IS NOT NULL))
        AND (status <> 'REJECTED' OR reject_reason IS NOT NULL)
    );

COMMENT ON TABLE sales_payroll IS '销售员工资发放单，复核通过后按 PAYROLL 关联统一付款单，零应发无需付款';

COMMENT ON COLUMN sales_payroll.id IS '主键';
COMMENT ON COLUMN sales_payroll.gmt_create IS '创建时间';
COMMENT ON COLUMN sales_payroll.gmt_modified IS '更新时间';
COMMENT ON COLUMN sales_payroll.create_user IS '创建者';
COMMENT ON COLUMN sales_payroll.update_user IS '更新者';
COMMENT ON COLUMN sales_payroll.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN sales_payroll.payroll_number IS '工资发放单号';
COMMENT ON COLUMN sales_payroll.payout_month IS '计划发放月份，固定保存当月首日，正常发放归集上月完结订单';
COMMENT ON COLUMN sales_payroll.salesperson_id IS '销售员业务档案 ID，关联 salesperson';
COMMENT ON COLUMN sales_payroll.salesperson_name IS '销售员名称快照';
COMMENT ON COLUMN sales_payroll.original_payroll_id IS '正向补发所依据的原工资单 ID，正常月结为空';
COMMENT ON COLUMN sales_payroll.supplement_reason IS '补发原因及依据';
COMMENT ON COLUMN sales_payroll.salesperson_version IS '生成时读取基本工资的销售员档案版本';
COMMENT ON COLUMN sales_payroll.base_salary IS '生成时的基本工资快照，显式 0 有效，补发为 0';
COMMENT ON COLUMN sales_payroll.commission_amount IS '本单销售净提成合计，按逐单最终金额求和';
COMMENT ON COLUMN sales_payroll.amount IS '应发工资，基本工资加销售净提成，固定 CNY';
COMMENT ON COLUMN sales_payroll.status IS '核对及复核状态，DRAFT=待核对，PENDING=待复核，REJECTED=退回，APPROVED=已通过，实付进度回查付款及流水';
COMMENT ON COLUMN sales_payroll.account_name IS '收款户名快照';
COMMENT ON COLUMN sales_payroll.bank_name IS '开户银行快照';
COMMENT ON COLUMN sales_payroll.account_no IS '收款账号快照，按文本保留前导零';
COMMENT ON COLUMN sales_payroll.submitted_at IS '本次提交复核时间';
COMMENT ON COLUMN sales_payroll.reviewed_by IS '复核人系统用户 ID';
COMMENT ON COLUMN sales_payroll.review_role_code IS '复核时的当前角色编码';
COMMENT ON COLUMN sales_payroll.reviewed_at IS '复核时间';
COMMENT ON COLUMN sales_payroll.reject_reason IS '退回原因';
COMMENT ON COLUMN sales_payroll.version IS '乐观锁版本';

CREATE TABLE sales_payroll_item (
    id               bigint NOT NULL PRIMARY KEY,
    gmt_create       timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified     timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user      bigint,
    update_user      bigint,
    is_deleted       boolean DEFAULT false NOT NULL,
    payroll_id       bigint NOT NULL,
    completion_id    bigint NOT NULL,
    original_item_id bigint,
    amount           numeric(20,6) NOT NULL
);

CREATE UNIQUE INDEX uk_sales_payroll_item_completion
    ON sales_payroll_item (completion_id)
    WHERE original_item_id IS NULL;

CREATE UNIQUE INDEX uk_sales_payroll_item_source
    ON sales_payroll_item (payroll_id, completion_id);

ALTER TABLE sales_payroll_item
    ADD CONSTRAINT ck_sales_payroll_item_amount CHECK (
        is_deleted = false AND amount >= 0 AND amount <> 'NaN'
        AND (original_item_id IS NULL OR (original_item_id <> id AND amount > 0))
    );

COMMENT ON TABLE sales_payroll_item IS '销售员工资逐单来源，按已入账的完结记录归集，正向差额另行留痕';

COMMENT ON COLUMN sales_payroll_item.id IS '主键';
COMMENT ON COLUMN sales_payroll_item.gmt_create IS '创建时间';
COMMENT ON COLUMN sales_payroll_item.gmt_modified IS '更新时间';
COMMENT ON COLUMN sales_payroll_item.create_user IS '创建者';
COMMENT ON COLUMN sales_payroll_item.update_user IS '更新者';
COMMENT ON COLUMN sales_payroll_item.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN sales_payroll_item.payroll_id IS '所属工资发放单 ID，关联 sales_payroll';
COMMENT ON COLUMN sales_payroll_item.completion_id IS '已入账的销售订单完结记录 ID，关联 sales_order_completion';
COMMENT ON COLUMN sales_payroll_item.original_item_id IS '已归集来源的正向差额关联原明细 ID，首次归集时为空（含漏计补发）';
COMMENT ON COLUMN sales_payroll_item.amount IS '本次归集的销售净提成，正向差额只记增量';

CREATE TABLE agent_payout (
    id                 bigint NOT NULL PRIMARY KEY,
    gmt_create         timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified       timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user        bigint,
    update_user        bigint,
    is_deleted         boolean DEFAULT false NOT NULL,
    payout_number      varchar(64) NOT NULL,
    payout_month       date NOT NULL,
    agent_id           bigint NOT NULL,
    agent_name         varchar(128) NOT NULL,
    original_payout_id bigint,
    supplement_reason  varchar(1024),
    amount             numeric(20,6) NOT NULL,
    status             varchar(16) DEFAULT 'DRAFT' NOT NULL,
    account_name       varchar(128),
    bank_name          varchar(128),
    account_no         varchar(64),
    submitted_at       timestamp with time zone,
    reviewed_by        bigint,
    review_role_code   varchar(32),
    reviewed_at        timestamp with time zone,
    reject_reason      varchar(1024),
    version            integer DEFAULT 0 NOT NULL
);

CREATE UNIQUE INDEX uk_agent_payout_number
    ON agent_payout (payout_number);

CREATE UNIQUE INDEX uk_agent_payout_monthly
    ON agent_payout (agent_id, payout_month)
    WHERE original_payout_id IS NULL;

CREATE INDEX idx_agent_payout_month
    ON agent_payout (payout_month, status, id);

ALTER TABLE agent_payout
    ADD CONSTRAINT ck_agent_payout_month CHECK (
        isfinite(payout_month) AND EXTRACT(DAY FROM payout_month) = 1 AND is_deleted = false
    );

ALTER TABLE agent_payout
    ADD CONSTRAINT ck_agent_payout_amount CHECK (
        amount >= 0 AND amount <> 'NaN'
        AND ((original_payout_id IS NULL AND supplement_reason IS NULL)
            OR (original_payout_id IS NOT NULL AND original_payout_id <> id
                AND amount > 0 AND supplement_reason IS NOT NULL))
    );

ALTER TABLE agent_payout
    ADD CONSTRAINT ck_agent_payout_review CHECK (
        status IN ('DRAFT', 'PENDING', 'REJECTED', 'APPROVED')
        AND (status = 'DRAFT' OR (submitted_at IS NOT NULL AND account_name IS NOT NULL
            AND bank_name IS NOT NULL AND account_no IS NOT NULL))
        AND (status NOT IN ('APPROVED', 'REJECTED') OR (reviewed_by IS NOT NULL
            AND review_role_code IS NOT NULL AND reviewed_at IS NOT NULL))
        AND (status <> 'REJECTED' OR reject_reason IS NOT NULL)
    );

COMMENT ON TABLE agent_payout IS '代理佣金发放单，复核通过后按 COMMISSION 关联统一付款单，零应发无需付款';

COMMENT ON COLUMN agent_payout.id IS '主键';
COMMENT ON COLUMN agent_payout.gmt_create IS '创建时间';
COMMENT ON COLUMN agent_payout.gmt_modified IS '更新时间';
COMMENT ON COLUMN agent_payout.create_user IS '创建者';
COMMENT ON COLUMN agent_payout.update_user IS '更新者';
COMMENT ON COLUMN agent_payout.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN agent_payout.payout_number IS '佣金发放单号';
COMMENT ON COLUMN agent_payout.payout_month IS '计划发放月份，固定保存当月首日，正常发放归集上月完结订单';
COMMENT ON COLUMN agent_payout.agent_id IS '代理业务档案 ID，关联 agent';
COMMENT ON COLUMN agent_payout.agent_name IS '代理名称快照';
COMMENT ON COLUMN agent_payout.original_payout_id IS '正向补发所依据的原佣金单 ID，正常月结为空';
COMMENT ON COLUMN agent_payout.supplement_reason IS '补发原因及依据';
COMMENT ON COLUMN agent_payout.amount IS '应发佣金，逐单最终金额求和，固定 CNY';
COMMENT ON COLUMN agent_payout.status IS '核对及复核状态，DRAFT=待核对，PENDING=待复核，REJECTED=退回，APPROVED=已通过，实付进度回查付款及流水';
COMMENT ON COLUMN agent_payout.account_name IS '收款户名快照';
COMMENT ON COLUMN agent_payout.bank_name IS '开户银行快照';
COMMENT ON COLUMN agent_payout.account_no IS '收款账号快照，按文本保留前导零';
COMMENT ON COLUMN agent_payout.submitted_at IS '本次提交复核时间';
COMMENT ON COLUMN agent_payout.reviewed_by IS '复核人系统用户 ID';
COMMENT ON COLUMN agent_payout.review_role_code IS '复核时的当前角色编码';
COMMENT ON COLUMN agent_payout.reviewed_at IS '复核时间';
COMMENT ON COLUMN agent_payout.reject_reason IS '退回原因';
COMMENT ON COLUMN agent_payout.version IS '乐观锁版本';

CREATE TABLE agent_payout_item (
    id               bigint NOT NULL PRIMARY KEY,
    gmt_create       timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified     timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user      bigint,
    update_user      bigint,
    is_deleted       boolean DEFAULT false NOT NULL,
    payout_id        bigint NOT NULL,
    completion_id    bigint NOT NULL,
    original_item_id bigint,
    amount           numeric(20,6) NOT NULL
);

CREATE UNIQUE INDEX uk_agent_payout_item_completion
    ON agent_payout_item (completion_id)
    WHERE original_item_id IS NULL;

CREATE UNIQUE INDEX uk_agent_payout_item_source
    ON agent_payout_item (payout_id, completion_id);

ALTER TABLE agent_payout_item
    ADD CONSTRAINT ck_agent_payout_item_amount CHECK (
        is_deleted = false AND amount >= 0 AND amount <> 'NaN'
        AND (original_item_id IS NULL OR (original_item_id <> id AND amount > 0))
    );

COMMENT ON TABLE agent_payout_item IS '代理佣金逐单来源，按已入账的完结记录归集，正向差额另行留痕';

COMMENT ON COLUMN agent_payout_item.id IS '主键';
COMMENT ON COLUMN agent_payout_item.gmt_create IS '创建时间';
COMMENT ON COLUMN agent_payout_item.gmt_modified IS '更新时间';
COMMENT ON COLUMN agent_payout_item.create_user IS '创建者';
COMMENT ON COLUMN agent_payout_item.update_user IS '更新者';
COMMENT ON COLUMN agent_payout_item.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN agent_payout_item.payout_id IS '所属佣金发放单 ID，关联 agent_payout';
COMMENT ON COLUMN agent_payout_item.completion_id IS '已入账的销售订单完结记录 ID，关联 sales_order_completion';
COMMENT ON COLUMN agent_payout_item.original_item_id IS '已归集来源的正向差额关联原明细 ID，首次归集时为空（含漏计补发）';
COMMENT ON COLUMN agent_payout_item.amount IS '本次归集的代理佣金，A1、A2 取完结记录冻结的六位中间值，正向差额只记增量';

CREATE TABLE personnel_payout_change (
    id                 bigint NOT NULL PRIMARY KEY,
    gmt_create         timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified       timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user        bigint,
    update_user        bigint,
    is_deleted         boolean DEFAULT false NOT NULL,
    payout_type        varchar(16) NOT NULL,
    payout_month       date NOT NULL,
    payee_id           bigint,
    payout_id          bigint,
    payout_version     integer,
    failure_reason     varchar(1024),
    action             varchar(32) NOT NULL,
    operator_role_code varchar(32) NOT NULL,
    before_data        jsonb,
    after_data         jsonb NOT NULL,
    request_id         uuid,
    request_hash       varchar(64)
);

CREATE UNIQUE INDEX uk_personnel_payout_change_version
    ON personnel_payout_change (payout_type, payout_id, payout_version)
    WHERE failure_reason IS NULL;

-- 整单实付成功与流水同事务写入，不同执行 ID 也不能重复发放。
CREATE UNIQUE INDEX uk_personnel_payout_change_paid
    ON personnel_payout_change (payout_type, payout_id)
    WHERE action = 'PAID' AND failure_reason IS NULL;

CREATE UNIQUE INDEX uk_personnel_payout_change_request
    ON personnel_payout_change (create_user, request_id)
    WHERE request_id IS NOT NULL;

CREATE INDEX idx_personnel_payout_change_failure
    ON personnel_payout_change (payout_type, payout_month, gmt_create DESC, id DESC)
    WHERE failure_reason IS NOT NULL;

ALTER TABLE personnel_payout_change
    ADD CONSTRAINT ck_personnel_payout_change_source CHECK (
        is_deleted = false AND (create_user IS NOT NULL OR operator_role_code = 'SYSTEM')
        AND payout_type IN ('PAYROLL', 'COMMISSION')
        AND isfinite(payout_month) AND EXTRACT(DAY FROM payout_month) = 1
        AND ((payout_id IS NOT NULL AND payout_version IS NOT NULL AND payee_id IS NOT NULL)
            OR (payout_id IS NULL AND payout_version IS NULL AND failure_reason IS NOT NULL))
    );

ALTER TABLE personnel_payout_change
    ADD CONSTRAINT ck_personnel_payout_change_snapshot CHECK (
        jsonb_typeof(after_data) = 'object'
        AND (before_data IS NULL OR jsonb_typeof(before_data) = 'object')
    );

ALTER TABLE personnel_payout_change
    ADD CONSTRAINT ck_personnel_payout_change_request CHECK (
        (request_id IS NULL AND request_hash IS NULL)
        OR (request_id IS NOT NULL AND request_hash IS NOT NULL AND create_user IS NOT NULL)
    );

COMMENT ON TABLE personnel_payout_change IS '人员发放操作历史及生成失败记录，只追加，失败不生成半份发放单';

COMMENT ON COLUMN personnel_payout_change.id IS '主键';
COMMENT ON COLUMN personnel_payout_change.gmt_create IS '创建时间';
COMMENT ON COLUMN personnel_payout_change.gmt_modified IS '更新时间';
COMMENT ON COLUMN personnel_payout_change.create_user IS '创建者';
COMMENT ON COLUMN personnel_payout_change.update_user IS '更新者';
COMMENT ON COLUMN personnel_payout_change.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN personnel_payout_change.payout_type IS 'PAYROLL=销售工资，COMMISSION=代理佣金';
COMMENT ON COLUMN personnel_payout_change.payout_month IS '发放月首日，生成失败时仍保留';
COMMENT ON COLUMN personnel_payout_change.payee_id IS '销售员或代理业务档案 ID，整月任务失败时可为空';
COMMENT ON COLUMN personnel_payout_change.payout_id IS '对应 sales_payroll 或 agent_payout 的主键，生成失败时为空';
COMMENT ON COLUMN personnel_payout_change.payout_version IS '操作后的发放单版本，生成失败时为空';
COMMENT ON COLUMN personnel_payout_change.failure_reason IS '失败原因，成功为空';
COMMENT ON COLUMN personnel_payout_change.action IS '业务操作编码，PAID 表示整单实付成功';
COMMENT ON COLUMN personnel_payout_change.operator_role_code IS '当前角色编码，自动任务为 SYSTEM';
COMMENT ON COLUMN personnel_payout_change.before_data IS '操作前快照';
COMMENT ON COLUMN personnel_payout_change.after_data IS '操作后快照，包含操作结果及关联单据依据';
COMMENT ON COLUMN personnel_payout_change.request_id IS '人工提交的幂等键，仅主操作记录保存';
COMMENT ON COLUMN personnel_payout_change.request_hash IS '规范化请求内容的 SHA-256 摘要，与请求键成对保存';

COMMIT;
