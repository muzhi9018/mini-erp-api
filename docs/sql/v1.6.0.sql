-- v1.6.0 F5 销售订单问题、损失确认与赔付追溯，共 5 张表。已用最新 schema.sql 建库时无需执行。
-- 赔付沿用 payment_order 的 COMPENSATION 来源。只有有效确认版本参与计损，实付不再次扣减利润。
BEGIN;

SET LOCAL search_path TO public;

CREATE TABLE sales_order_problem (
    id                   bigint NOT NULL PRIMARY KEY,
    gmt_create           timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified         timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user          bigint,
    update_user          bigint,
    is_deleted           boolean DEFAULT false NOT NULL,
    problem_number       varchar(64) NOT NULL,
    order_id             bigint NOT NULL,
    title                varchar(256) NOT NULL,
    problem_type         varchar(32),
    discovered_date      date NOT NULL,
    description          text NOT NULL,
    cause                text NOT NULL,
    resolution           text,
    original_loss_amount numeric(20,6),
    status               varchar(16) DEFAULT 'DRAFT' NOT NULL,
    void_reason          varchar(1024),
    version              integer DEFAULT 0 NOT NULL
);

CREATE UNIQUE INDEX uk_sales_order_problem_number
    ON sales_order_problem (problem_number);

CREATE INDEX idx_sales_order_problem_order
    ON sales_order_problem (order_id, id);

CREATE INDEX idx_sales_order_problem_discovered
    ON sales_order_problem (discovered_date DESC, id DESC);

ALTER TABLE sales_order_problem
    ADD CONSTRAINT ck_sales_order_problem_loss CHECK (
        original_loss_amount >= 0 AND original_loss_amount <> 'NaN'
    );

ALTER TABLE sales_order_problem
    ADD CONSTRAINT ck_sales_order_problem_status CHECK (
        status IN ('DRAFT', 'PROCESSING', 'CLOSED', 'VOIDED') AND is_deleted = false
        AND (status <> 'VOIDED' OR void_reason IS NOT NULL)
        AND (status <> 'CLOSED' OR resolution IS NOT NULL)
    );

COMMENT ON TABLE sales_order_problem IS '销售订单问题单，一张原订单可关联多张问题单，处理进度与财务确认、实付分别读取';

COMMENT ON COLUMN sales_order_problem.id IS '主键';
COMMENT ON COLUMN sales_order_problem.gmt_create IS '创建时间';
COMMENT ON COLUMN sales_order_problem.gmt_modified IS '更新时间';
COMMENT ON COLUMN sales_order_problem.create_user IS '创建者';
COMMENT ON COLUMN sales_order_problem.update_user IS '更新者';
COMMENT ON COLUMN sales_order_problem.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN sales_order_problem.problem_number IS '问题单号';
COMMENT ON COLUMN sales_order_problem.order_id IS '原销售订单 ID，关联 sales_order，首次财务确认后锁定';
COMMENT ON COLUMN sales_order_problem.title IS '问题标题';
COMMENT ON COLUMN sales_order_problem.problem_type IS '问题类型编码';
COMMENT ON COLUMN sales_order_problem.discovered_date IS '发现日期';
COMMENT ON COLUMN sales_order_problem.description IS '问题描述';
COMMENT ON COLUMN sales_order_problem.cause IS '产生原因，尚未查明时可填写待核实';
COMMENT ON COLUMN sales_order_problem.resolution IS '处理说明';
COMMENT ON COLUMN sales_order_problem.original_loss_amount IS '原订单币种损失，空表示未记录，仅作溯源，不换算或计入人民币损失';
COMMENT ON COLUMN sales_order_problem.status IS '处理状态，DRAFT=草稿，PROCESSING=处理中，CLOSED=已关闭，VOIDED=已作废';
COMMENT ON COLUMN sales_order_problem.void_reason IS '作废原因';
COMMENT ON COLUMN sales_order_problem.version IS '乐观锁版本';

CREATE TABLE sales_order_problem_revision (
    id                       bigint NOT NULL PRIMARY KEY,
    gmt_create               timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified             timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user              bigint,
    update_user              bigint,
    is_deleted               boolean DEFAULT false NOT NULL,
    problem_id               bigint NOT NULL,
    previous_revision_id     bigint,
    change_reason            varchar(1024),
    status                   varchar(16) DEFAULT 'DRAFT' NOT NULL,
    loss_amount              numeric(20,6),
    new_loss_amount          numeric(20,6),
    loss_remark              varchar(1024),
    compensation_amount      numeric(20,6) DEFAULT 0 NOT NULL,
    compensation_remark      varchar(1024),
    deduction_amount         numeric(20,6) DEFAULT 0 NOT NULL,
    deduction_salesperson_id bigint,
    deduction_reason         varchar(1024),
    deduction_basis          varchar(1024),
    confirmed_by             bigint,
    confirm_role_code        varchar(32),
    confirmed_at             timestamp with time zone,
    version                  integer DEFAULT 0 NOT NULL
);

CREATE UNIQUE INDEX uk_sales_order_problem_revision_confirmed
    ON sales_order_problem_revision (problem_id)
    WHERE status = 'CONFIRMED';

CREATE UNIQUE INDEX uk_sales_order_problem_revision_draft
    ON sales_order_problem_revision (problem_id)
    WHERE status = 'DRAFT';

CREATE INDEX idx_sales_order_problem_revision_history
    ON sales_order_problem_revision (problem_id, gmt_create DESC, id DESC);

ALTER TABLE sales_order_problem_revision
    ADD CONSTRAINT ck_sales_order_problem_revision_source CHECK (
        is_deleted = false AND (previous_revision_id IS NULL
            OR (previous_revision_id <> id AND change_reason IS NOT NULL))
    );

ALTER TABLE sales_order_problem_revision
    ADD CONSTRAINT ck_sales_order_problem_revision_confirmation CHECK (
        status IN ('DRAFT', 'CONFIRMED', 'SUPERSEDED', 'VOIDED')
        AND ((status IN ('DRAFT', 'VOIDED')
                AND confirmed_by IS NULL AND confirm_role_code IS NULL AND confirmed_at IS NULL)
            OR (status <> 'DRAFT' AND confirmed_by IS NOT NULL AND confirm_role_code IS NOT NULL
                AND confirmed_at IS NOT NULL AND loss_amount IS NOT NULL AND new_loss_amount IS NOT NULL))
    );

ALTER TABLE sales_order_problem_revision
    ADD CONSTRAINT ck_sales_order_problem_revision_amount CHECK (
        (loss_amount IS NOT NULL AND loss_amount >= 0 AND loss_amount <> 'NaN'
            AND (new_loss_amount IS NULL OR new_loss_amount BETWEEN 0 AND loss_amount)
            AND compensation_amount BETWEEN 0 AND loss_amount
            AND deduction_amount BETWEEN 0 AND loss_amount)
        OR (loss_amount IS NULL AND new_loss_amount IS NULL
            AND compensation_amount = 0 AND deduction_amount = 0)
    );

ALTER TABLE sales_order_problem_revision
    ADD CONSTRAINT ck_sales_order_problem_revision_deduction CHECK (
        (deduction_amount = 0 AND deduction_salesperson_id IS NULL
            AND deduction_reason IS NULL AND deduction_basis IS NULL)
        OR (deduction_amount > 0 AND deduction_salesperson_id IS NOT NULL
            AND deduction_reason IS NOT NULL AND deduction_basis IS NOT NULL)
    );

COMMENT ON TABLE sales_order_problem_revision IS '问题单财务版本，待确认变更保留原生效版本，重新确认后仅新版本生效';

COMMENT ON COLUMN sales_order_problem_revision.id IS '主键';
COMMENT ON COLUMN sales_order_problem_revision.gmt_create IS '创建时间';
COMMENT ON COLUMN sales_order_problem_revision.gmt_modified IS '更新时间';
COMMENT ON COLUMN sales_order_problem_revision.create_user IS '创建者';
COMMENT ON COLUMN sales_order_problem_revision.update_user IS '更新者';
COMMENT ON COLUMN sales_order_problem_revision.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN sales_order_problem_revision.problem_id IS '问题单 ID，关联 sales_order_problem';
COMMENT ON COLUMN sales_order_problem_revision.previous_revision_id IS '本次变更所依据的已确认版本 ID，首次确认前为空';
COMMENT ON COLUMN sales_order_problem_revision.change_reason IS '修改已确认损失、赔付额度或扣成决定的原因';
COMMENT ON COLUMN sales_order_problem_revision.status IS 'DRAFT=待确认，CONFIRMED=当前生效，SUPERSEDED=已被替代，VOIDED=已作废';
COMMENT ON COLUMN sales_order_problem_revision.loss_amount IS '确认损失总额 CNY，待确认时可为空，确认时须显式填写，允许为零';
COMMENT ON COLUMN sales_order_problem_revision.new_loss_amount IS '本版本新增计入经营结果的 CNY 损失，排除已计损来源';
COMMENT ON COLUMN sales_order_problem_revision.loss_remark IS '损失组成及核对说明';
COMMENT ON COLUMN sales_order_problem_revision.compensation_amount IS '确认赔付总额 CNY，0 表示无需赔付，属于确认损失的一部分';
COMMENT ON COLUMN sales_order_problem_revision.compensation_remark IS '赔付说明';
COMMENT ON COLUMN sales_order_problem_revision.deduction_amount IS '例外拟扣销售提成 CNY，0 表示不扣，正数仅表示待处理，不抵减新增损失';
COMMENT ON COLUMN sales_order_problem_revision.deduction_salesperson_id IS '例外责任销售员 ID，须为原订单冻结销售员';
COMMENT ON COLUMN sales_order_problem_revision.deduction_reason IS '例外拟扣原因';
COMMENT ON COLUMN sales_order_problem_revision.deduction_basis IS '例外拟扣依据';
COMMENT ON COLUMN sales_order_problem_revision.confirmed_by IS '财务确认人系统用户 ID';
COMMENT ON COLUMN sales_order_problem_revision.confirm_role_code IS '财务确认时的当前角色编码';
COMMENT ON COLUMN sales_order_problem_revision.confirmed_at IS '财务确认时间，版本替代后保留';
COMMENT ON COLUMN sales_order_problem_revision.version IS '乐观锁版本';

CREATE TABLE sales_order_problem_loss_item (
    id           bigint NOT NULL PRIMARY KEY,
    gmt_create   timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user  bigint,
    update_user  bigint,
    is_deleted   boolean DEFAULT false NOT NULL,
    revision_id  bigint NOT NULL,
    description  varchar(1024) NOT NULL,
    amount       numeric(20,6) NOT NULL,
    source_type  varchar(32),
    source_id    bigint,
    sort_order   integer DEFAULT 0 NOT NULL
);

CREATE UNIQUE INDEX uk_sales_order_problem_loss_item_source
    ON sales_order_problem_loss_item (revision_id, source_type, source_id)
    WHERE source_id IS NOT NULL AND is_deleted = false;

CREATE INDEX idx_sales_order_problem_loss_item_revision
    ON sales_order_problem_loss_item (revision_id, sort_order, id)
    WHERE is_deleted = false;

ALTER TABLE sales_order_problem_loss_item
    ADD CONSTRAINT ck_sales_order_problem_loss_item_amount CHECK (
        amount > 0 AND amount <> 'NaN'
    );

ALTER TABLE sales_order_problem_loss_item
    ADD CONSTRAINT ck_sales_order_problem_loss_item_source CHECK (
        (source_type IS NULL) = (source_id IS NULL)
    );

COMMENT ON TABLE sales_order_problem_loss_item IS '问题单财务版本的损失组成，有已计损来源的明细只作引用，不再扣减经营结果';

COMMENT ON COLUMN sales_order_problem_loss_item.id IS '主键';
COMMENT ON COLUMN sales_order_problem_loss_item.gmt_create IS '创建时间';
COMMENT ON COLUMN sales_order_problem_loss_item.gmt_modified IS '更新时间';
COMMENT ON COLUMN sales_order_problem_loss_item.create_user IS '创建者';
COMMENT ON COLUMN sales_order_problem_loss_item.update_user IS '更新者';
COMMENT ON COLUMN sales_order_problem_loss_item.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN sales_order_problem_loss_item.revision_id IS '所属财务版本 ID，关联 sales_order_problem_revision';
COMMENT ON COLUMN sales_order_problem_loss_item.description IS '费用或损失项目及来源说明';
COMMENT ON COLUMN sales_order_problem_loss_item.amount IS '本项损失金额 CNY，计入确认总额，零损失无需明细';
COMMENT ON COLUMN sales_order_problem_loss_item.source_type IS '已计损来源类型，如原结算、订单成本、采购或其他问题损失明细，新增损失为空';
COMMENT ON COLUMN sales_order_problem_loss_item.source_id IS '已计损来源主键，与来源类型成对保存，新增损失为空';
COMMENT ON COLUMN sales_order_problem_loss_item.sort_order IS '展示顺序，同值按主键排序';

CREATE TABLE sales_order_problem_attachment (
    id            bigint NOT NULL PRIMARY KEY,
    gmt_create    timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified  timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user   bigint,
    update_user   bigint,
    is_deleted    boolean DEFAULT false NOT NULL,
    problem_id    bigint NOT NULL,
    attachment_id bigint NOT NULL,
    sort_order    integer DEFAULT 0 NOT NULL
);

CREATE UNIQUE INDEX uk_sales_order_problem_attachment_file
    ON sales_order_problem_attachment (problem_id, attachment_id)
    WHERE is_deleted = false;

CREATE INDEX idx_sales_order_problem_attachment_file
    ON sales_order_problem_attachment (attachment_id);

COMMENT ON TABLE sales_order_problem_attachment IS '问题说明、处理及核对依据附件，实际赔付回单由资金流水关联';

COMMENT ON COLUMN sales_order_problem_attachment.id IS '主键';
COMMENT ON COLUMN sales_order_problem_attachment.gmt_create IS '创建时间';
COMMENT ON COLUMN sales_order_problem_attachment.gmt_modified IS '更新时间';
COMMENT ON COLUMN sales_order_problem_attachment.create_user IS '创建者';
COMMENT ON COLUMN sales_order_problem_attachment.update_user IS '更新者';
COMMENT ON COLUMN sales_order_problem_attachment.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN sales_order_problem_attachment.problem_id IS '问题单 ID，关联 sales_order_problem';
COMMENT ON COLUMN sales_order_problem_attachment.attachment_id IS '已上传的附件 ID，关联 attachment';
COMMENT ON COLUMN sales_order_problem_attachment.sort_order IS '展示顺序，同值按主键排序';

CREATE TABLE sales_order_problem_change (
    id                 bigint NOT NULL PRIMARY KEY,
    gmt_create         timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified       timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user        bigint,
    update_user        bigint,
    is_deleted         boolean DEFAULT false NOT NULL,
    problem_id         bigint NOT NULL,
    problem_version    integer NOT NULL,
    revision_id        bigint,
    action             varchar(32) NOT NULL,
    operator_role_code varchar(32) NOT NULL,
    before_data        jsonb,
    after_data         jsonb NOT NULL,
    request_id         uuid,
    request_hash       varchar(64)
);

CREATE UNIQUE INDEX uk_sales_order_problem_change_version
    ON sales_order_problem_change (problem_id, problem_version);

CREATE UNIQUE INDEX uk_sales_order_problem_change_request
    ON sales_order_problem_change (create_user, request_id)
    WHERE request_id IS NOT NULL;

ALTER TABLE sales_order_problem_change
    ADD CONSTRAINT ck_sales_order_problem_change_operator CHECK (
        create_user IS NOT NULL AND is_deleted = false
    );

ALTER TABLE sales_order_problem_change
    ADD CONSTRAINT ck_sales_order_problem_change_snapshot CHECK (
        jsonb_typeof(after_data) = 'object'
        AND (before_data IS NULL OR jsonb_typeof(before_data) = 'object')
    );

ALTER TABLE sales_order_problem_change
    ADD CONSTRAINT ck_sales_order_problem_change_request CHECK (
        (request_id IS NULL AND request_hash IS NULL)
        OR (request_id IS NOT NULL AND request_hash IS NOT NULL AND create_user IS NOT NULL)
    );

COMMENT ON TABLE sales_order_problem_change IS '问题单操作历史，登记、财务确认、赔付安排、关闭及作废均按问题单版本追加';

COMMENT ON COLUMN sales_order_problem_change.id IS '主键';
COMMENT ON COLUMN sales_order_problem_change.gmt_create IS '创建时间';
COMMENT ON COLUMN sales_order_problem_change.gmt_modified IS '更新时间';
COMMENT ON COLUMN sales_order_problem_change.create_user IS '创建者';
COMMENT ON COLUMN sales_order_problem_change.update_user IS '更新者';
COMMENT ON COLUMN sales_order_problem_change.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN sales_order_problem_change.problem_id IS '问题单 ID，关联 sales_order_problem';
COMMENT ON COLUMN sales_order_problem_change.problem_version IS '操作后的问题单版本';
COMMENT ON COLUMN sales_order_problem_change.revision_id IS '本次操作涉及的财务版本 ID，安排赔付时记录其额度依据';
COMMENT ON COLUMN sales_order_problem_change.action IS '业务操作编码';
COMMENT ON COLUMN sales_order_problem_change.operator_role_code IS '操作时的当前角色编码';
COMMENT ON COLUMN sales_order_problem_change.before_data IS '操作前快照';
COMMENT ON COLUMN sales_order_problem_change.after_data IS '操作后快照，包含操作结果及关联单据依据';
COMMENT ON COLUMN sales_order_problem_change.request_id IS '人工提交的幂等键，仅主操作记录保存';
COMMENT ON COLUMN sales_order_problem_change.request_hash IS '规范化请求内容的 SHA-256 摘要，与请求键成对保存';

COMMIT;
