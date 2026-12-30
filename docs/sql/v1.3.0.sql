-- v1.3.0 在 F1 基础上新增 12 张采购、报销及付款表。
-- 已用最新 schema.sql 建库时无需执行。不改写历史数据，不初始化权限。
BEGIN;

SET LOCAL search_path TO public;

-- F2 采购至付款（12 张）
CREATE TABLE supplier (
    id            bigint NOT NULL PRIMARY KEY,
    gmt_create    timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified  timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user   bigint,
    update_user   bigint,
    is_deleted    boolean DEFAULT false NOT NULL,
    name          varchar(128) NOT NULL,
    contact_name  varchar(64),
    contact_phone varchar(64),
    account_name  varchar(128) NOT NULL,
    bank_name     varchar(128) NOT NULL,
    account_no    varchar(64) NOT NULL,
    status        varchar(16) DEFAULT 'ENABLED' NOT NULL,
    version       integer DEFAULT 0 NOT NULL
);

CREATE INDEX idx_supplier_status_modified
    ON supplier (status, gmt_modified DESC, id DESC)
    WHERE is_deleted = false;

ALTER TABLE supplier
    ADD CONSTRAINT ck_supplier_status CHECK (
        status IN ('ENABLED', 'DISABLED')
    );

COMMENT ON TABLE supplier IS '供应商档案，允许同名或相同收款账号';

COMMENT ON COLUMN supplier.id IS '主键';
COMMENT ON COLUMN supplier.gmt_create IS '创建时间';
COMMENT ON COLUMN supplier.gmt_modified IS '更新时间';
COMMENT ON COLUMN supplier.create_user IS '创建者';
COMMENT ON COLUMN supplier.update_user IS '更新者';
COMMENT ON COLUMN supplier.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN supplier.name IS '供应商名称';
COMMENT ON COLUMN supplier.contact_name IS '联系人';
COMMENT ON COLUMN supplier.contact_phone IS '联系电话';
COMMENT ON COLUMN supplier.account_name IS '收款户名';
COMMENT ON COLUMN supplier.bank_name IS '开户银行';
COMMENT ON COLUMN supplier.account_no IS '收款账号，按文本保留前导零';
COMMENT ON COLUMN supplier.status IS '状态：ENABLED=启用，DISABLED=停用，仅限制新增选择';
COMMENT ON COLUMN supplier.version IS '乐观锁版本';

CREATE TABLE purchase_order (
    id              bigint NOT NULL PRIMARY KEY,
    gmt_create      timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified    timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user     bigint,
    update_user     bigint,
    is_deleted      boolean DEFAULT false NOT NULL,
    purchase_number varchar(32),
    number_date     date,
    daily_sequence  integer,
    external_number varchar(128),
    order_id        bigint,
    purchaser_name  varchar(128) NOT NULL,
    cancelled_at    timestamp with time zone,
    cancel_reason   varchar(1024),
    version         integer DEFAULT 0 NOT NULL
);

CREATE UNIQUE INDEX uk_purchase_order_number
    ON purchase_order (purchase_number);

CREATE UNIQUE INDEX uk_purchase_order_daily
    ON purchase_order (number_date, daily_sequence);

CREATE INDEX idx_purchase_order_order
    ON purchase_order (order_id, id)
    WHERE order_id IS NOT NULL AND cancelled_at IS NULL;

CREATE INDEX idx_purchase_order_purchaser
    ON purchase_order (create_user, gmt_create DESC, id DESC);

CREATE INDEX idx_purchase_order_created
    ON purchase_order (gmt_create DESC, id DESC);

CREATE INDEX idx_purchase_order_external
    ON purchase_order (external_number)
    WHERE external_number IS NOT NULL;

ALTER TABLE purchase_order
    ADD CONSTRAINT ck_purchase_order_purchaser CHECK (
        create_user IS NOT NULL AND is_deleted = false
    );

ALTER TABLE purchase_order
    ADD CONSTRAINT ck_purchase_order_number CHECK (
        (purchase_number IS NULL AND number_date IS NULL AND daily_sequence IS NULL)
        OR (purchase_number IS NOT NULL AND number_date IS NOT NULL AND daily_sequence IS NOT NULL AND daily_sequence > 0)
    );

COMMENT ON TABLE purchase_order IS '采购单，创建者即实际采购人，供应商应付取批准版本全额，核销按关联付款实付净额汇总';

COMMENT ON COLUMN purchase_order.id IS '主键';
COMMENT ON COLUMN purchase_order.gmt_create IS '创建时间';
COMMENT ON COLUMN purchase_order.gmt_modified IS '更新时间';
COMMENT ON COLUMN purchase_order.create_user IS '创建者';
COMMENT ON COLUMN purchase_order.update_user IS '更新者';
COMMENT ON COLUMN purchase_order.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN purchase_order.purchase_number IS '首次提交生成的采购单号，草稿为空，取消后不复用';
COMMENT ON COLUMN purchase_order.number_date IS '首次提交的台北业务日期';
COMMENT ON COLUMN purchase_order.daily_sequence IS '当日提交流水，从 1 开始，至少四位';
COMMENT ON COLUMN purchase_order.external_number IS '第三方采购单号，可补充、修改或清空';
COMMENT ON COLUMN purchase_order.order_id IS '当前关联销售订单 ID，独立采购或解除关联后为空';
COMMENT ON COLUMN purchase_order.purchaser_name IS '创建时的采购人姓名快照';
COMMENT ON COLUMN purchase_order.cancelled_at IS '取消时间，非空即终止，操作身份及原状态见采购历史';
COMMENT ON COLUMN purchase_order.cancel_reason IS '取消原因';
COMMENT ON COLUMN purchase_order.version IS '乐观锁版本';

CREATE TABLE purchase_order_revision (
    id                   bigint NOT NULL PRIMARY KEY,
    gmt_create           timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified         timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user          bigint,
    update_user          bigint,
    is_deleted           boolean DEFAULT false NOT NULL,
    purchase_order_id    bigint NOT NULL,
    previous_revision_id bigint,
    change_reason        varchar(1024),
    status               varchar(16) NOT NULL,
    business_date        date NOT NULL,
    supplier_id          bigint NOT NULL,
    supplier_version     integer NOT NULL,
    supplier_name        varchar(128) NOT NULL,
    contact_name         varchar(64),
    contact_phone        varchar(64),
    account_name         varchar(128) NOT NULL,
    bank_name            varchar(128) NOT NULL,
    account_no           varchar(64) NOT NULL,
    total_amount         numeric(20,6) NOT NULL,
    advance_amount       numeric(20,6) DEFAULT 0 NOT NULL,
    employee_id          bigint,
    employee_name        varchar(128),
    advanced_at          timestamp with time zone,
    payment_term         varchar(16),
    deposit_amount       numeric(20,6) DEFAULT 0 NOT NULL,
    invoice_required     boolean DEFAULT false NOT NULL,
    remark               varchar(1024),
    submitted_at         timestamp with time zone,
    reviewed_by          bigint,
    review_role_code     varchar(32),
    reviewed_at          timestamp with time zone,
    reject_reason        varchar(1024),
    version              integer DEFAULT 0 NOT NULL,
    review_comment       varchar(1024)
);

CREATE UNIQUE INDEX uk_purchase_order_revision_approved
    ON purchase_order_revision (purchase_order_id)
    WHERE status = 'APPROVED';

CREATE UNIQUE INDEX uk_purchase_order_revision_open
    ON purchase_order_revision (purchase_order_id)
    WHERE status IN ('DRAFT', 'PENDING');

CREATE INDEX idx_purchase_order_revision_history
    ON purchase_order_revision (purchase_order_id, gmt_create DESC, id DESC);

CREATE INDEX idx_purchase_order_revision_supplier
    ON purchase_order_revision (supplier_id, purchase_order_id);

CREATE INDEX idx_purchase_order_revision_employee
    ON purchase_order_revision (employee_id, id)
    WHERE employee_id IS NOT NULL;

CREATE INDEX idx_purchase_order_revision_pending
    ON purchase_order_revision (submitted_at, id)
    WHERE status = 'PENDING';

ALTER TABLE purchase_order_revision
    ADD CONSTRAINT ck_purchase_order_revision_change CHECK (
        is_deleted = false AND (previous_revision_id IS NULL OR previous_revision_id <> id)
    );

ALTER TABLE purchase_order_revision
    ADD CONSTRAINT ck_purchase_order_revision_amount CHECK (
        total_amount > 0 AND total_amount <> 'NaN'
        AND advance_amount BETWEEN 0 AND total_amount
        AND deposit_amount BETWEEN 0 AND total_amount - advance_amount
        AND (advance_amount = 0 OR (employee_id IS NOT NULL AND advanced_at IS NOT NULL))
    );

ALTER TABLE purchase_order_revision
    ADD CONSTRAINT ck_purchase_order_revision_status CHECK (
        status IN ('DRAFT', 'PENDING', 'REJECTED', 'APPROVED', 'SUPERSEDED', 'VOIDED')
    );

COMMENT ON TABLE purchase_order_revision IS '采购审批版本，保留当前批准资料、待审方案及历史版本';

COMMENT ON COLUMN purchase_order_revision.id IS '主键';
COMMENT ON COLUMN purchase_order_revision.gmt_create IS '创建时间';
COMMENT ON COLUMN purchase_order_revision.gmt_modified IS '更新时间';
COMMENT ON COLUMN purchase_order_revision.create_user IS '创建者';
COMMENT ON COLUMN purchase_order_revision.update_user IS '更新者';
COMMENT ON COLUMN purchase_order_revision.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN purchase_order_revision.purchase_order_id IS '采购单 ID';
COMMENT ON COLUMN purchase_order_revision.previous_revision_id IS '变更所依据的已批准版本 ID，首次审批及其补正为空';
COMMENT ON COLUMN purchase_order_revision.change_reason IS '已批准采购的变更原因';
COMMENT ON COLUMN purchase_order_revision.status IS 'DRAFT=草稿，PENDING=待审，REJECTED=驳回，APPROVED=当前批准，SUPERSEDED=已被替代，VOIDED=已终止';
COMMENT ON COLUMN purchase_order_revision.business_date IS '采购业务日期';
COMMENT ON COLUMN purchase_order_revision.supplier_id IS '供应商 ID';
COMMENT ON COLUMN purchase_order_revision.supplier_version IS '取用的供应商档案版本';
COMMENT ON COLUMN purchase_order_revision.supplier_name IS '供应商名称快照';
COMMENT ON COLUMN purchase_order_revision.contact_name IS '联系人快照';
COMMENT ON COLUMN purchase_order_revision.contact_phone IS '联系电话快照';
COMMENT ON COLUMN purchase_order_revision.account_name IS '收款户名快照';
COMMENT ON COLUMN purchase_order_revision.bank_name IS '开户银行快照';
COMMENT ON COLUMN purchase_order_revision.account_no IS '收款账号，按文本保留前导零';
COMMENT ON COLUMN purchase_order_revision.total_amount IS '采购明细小计合计，固定人民币';
COMMENT ON COLUMN purchase_order_revision.advance_amount IS '员工实际垫付，零为不垫付，等于总额为全额垫付';
COMMENT ON COLUMN purchase_order_revision.employee_id IS '实际垫付员工的系统用户 ID';
COMMENT ON COLUMN purchase_order_revision.employee_name IS '垫付员工姓名快照';
COMMENT ON COLUMN purchase_order_revision.advanced_at IS '实际垫付时间';
COMMENT ON COLUMN purchase_order_revision.payment_term IS '直付约定：PREPAID=先付款，ON_ACCEPTANCE=验收后付，SPLIT=订金加尾款，全额垫付时为空';
COMMENT ON COLUMN purchase_order_revision.deposit_amount IS '直付订金，尾款为总额减垫付再减订金';
COMMENT ON COLUMN purchase_order_revision.invoice_required IS '直付全款或尾款是否须先核对票据资料，订金不受限';
COMMENT ON COLUMN purchase_order_revision.remark IS '采购备注';
COMMENT ON COLUMN purchase_order_revision.submitted_at IS '提交时间';
COMMENT ON COLUMN purchase_order_revision.reviewed_by IS '审批人系统用户 ID';
COMMENT ON COLUMN purchase_order_revision.review_role_code IS '审批时的当前角色';
COMMENT ON COLUMN purchase_order_revision.reviewed_at IS '审批时间';
COMMENT ON COLUMN purchase_order_revision.reject_reason IS '驳回原因';
COMMENT ON COLUMN purchase_order_revision.version IS '乐观锁版本';
COMMENT ON COLUMN purchase_order_revision.review_comment IS '审批通过意见';

CREATE TABLE purchase_order_item (
    id             bigint NOT NULL PRIMARY KEY,
    gmt_create     timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified   timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user    bigint,
    update_user    bigint,
    is_deleted     boolean DEFAULT false NOT NULL,
    revision_id    bigint NOT NULL,
    order_item_id  bigint,
    snapshot_id    bigint,
    product_name   varchar(256) NOT NULL,
    specification  varchar(512),
    unit_name      varchar(32),
    quantity_scale integer DEFAULT 2 NOT NULL,
    quantity       numeric(20,6) NOT NULL,
    unit_price     numeric(20,6) NOT NULL,
    line_amount    numeric(20,6) NOT NULL,
    remark         varchar(1024),
    sort_order     integer NOT NULL
);

CREATE INDEX idx_purchase_order_item_revision
    ON purchase_order_item (revision_id, sort_order, id)
    WHERE is_deleted = false;

ALTER TABLE purchase_order_item
    ADD CONSTRAINT ck_purchase_order_item_source CHECK (
        (snapshot_id IS NULL AND quantity_scale = 2)
        OR (snapshot_id IS NOT NULL AND order_item_id IS NOT NULL AND quantity_scale BETWEEN 0 AND 6)
    );

ALTER TABLE purchase_order_item
    ADD CONSTRAINT ck_purchase_order_item_quantity CHECK (
        quantity > 0 AND quantity <> 'NaN' AND quantity = trunc(quantity, quantity_scale)
    );

ALTER TABLE purchase_order_item
    ADD CONSTRAINT ck_purchase_order_item_price CHECK (
        unit_price >= 0 AND unit_price <> 'NaN' AND line_amount = round(quantity * unit_price, 2)
    );

COMMENT ON TABLE purchase_order_item IS '按采购审批版本保存的独立明细，配送及包装等费用也按行记录';

COMMENT ON COLUMN purchase_order_item.id IS '主键';
COMMENT ON COLUMN purchase_order_item.gmt_create IS '创建时间';
COMMENT ON COLUMN purchase_order_item.gmt_modified IS '更新时间';
COMMENT ON COLUMN purchase_order_item.create_user IS '创建者';
COMMENT ON COLUMN purchase_order_item.update_user IS '更新者';
COMMENT ON COLUMN purchase_order_item.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN purchase_order_item.revision_id IS '采购审批版本 ID';
COMMENT ON COLUMN purchase_order_item.order_item_id IS '带入时的销售订单行 ID，解除关联后保留';
COMMENT ON COLUMN purchase_order_item.snapshot_id IS '带入行对应的商品 SKU 快照 ID，手工行为空';
COMMENT ON COLUMN purchase_order_item.product_name IS '采购项名称';
COMMENT ON COLUMN purchase_order_item.specification IS '采购规格';
COMMENT ON COLUMN purchase_order_item.unit_name IS '单位，可为空';
COMMENT ON COLUMN purchase_order_item.quantity_scale IS '无 SKU 固定为 2，有 SKU 取来源快照允许的小数位';
COMMENT ON COLUMN purchase_order_item.quantity IS '采购数量，整数最多十四位，应用按数量精度校验原始输入';
COMMENT ON COLUMN purchase_order_item.unit_price IS '人民币采购单价，不带入销售价';
COMMENT ON COLUMN purchase_order_item.line_amount IS '数量乘单价，逐行四舍五入到分';
COMMENT ON COLUMN purchase_order_item.remark IS '明细备注';
COMMENT ON COLUMN purchase_order_item.sort_order IS '展示顺序';

CREATE TABLE reimbursement_order (
    id                   bigint NOT NULL PRIMARY KEY,
    gmt_create           timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified         timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user          bigint,
    update_user          bigint,
    is_deleted           boolean DEFAULT false NOT NULL,
    reimbursement_number varchar(64) NOT NULL,
    reimbursement_type   varchar(32) NOT NULL,
    source_type          varchar(32),
    source_id            bigint,
    source_revision_id   bigint,
    employee_id          bigint NOT NULL,
    employee_name        varchar(128) NOT NULL,
    amount               numeric(20,6) NOT NULL,
    expense_date         date NOT NULL,
    description          varchar(1024),
    status               varchar(16) DEFAULT 'PENDING' NOT NULL,
    reviewed_by          bigint,
    review_role_code     varchar(32),
    reviewed_at          timestamp with time zone,
    reject_reason        varchar(1024),
    version              integer DEFAULT 0 NOT NULL
);

CREATE UNIQUE INDEX uk_reimbursement_order_number
    ON reimbursement_order (reimbursement_number);

CREATE UNIQUE INDEX uk_reimbursement_order_purchase
    ON reimbursement_order (source_id)
    WHERE source_type = 'PURCHASE' AND status <> 'VOIDED';

CREATE INDEX idx_reimbursement_order_source
    ON reimbursement_order (source_type, source_id)
    WHERE source_id IS NOT NULL;

CREATE INDEX idx_reimbursement_order_employee
    ON reimbursement_order (employee_id, gmt_create DESC, id DESC);

CREATE INDEX idx_reimbursement_order_review
    ON reimbursement_order (status, gmt_create DESC, id DESC);

ALTER TABLE reimbursement_order
    ADD CONSTRAINT ck_reimbursement_order_source CHECK (
        (source_type IS NULL AND source_id IS NULL AND source_revision_id IS NULL)
        OR (source_type IS NOT NULL AND source_id IS NOT NULL
            AND (source_type <> 'PURCHASE' OR source_revision_id IS NOT NULL))
    );

ALTER TABLE reimbursement_order
    ADD CONSTRAINT ck_reimbursement_order_amount CHECK (
        amount > 0 AND amount <> 'NaN'
    );

ALTER TABLE reimbursement_order
    ADD CONSTRAINT ck_reimbursement_order_status CHECK (
        status IN ('PENDING', 'REJECTED', 'APPROVED', 'VOIDED') AND is_deleted = false
    );

COMMENT ON TABLE reimbursement_order IS '员工报销单，独立核对与补正，核对通过后关联统一付款单';

COMMENT ON COLUMN reimbursement_order.id IS '主键';
COMMENT ON COLUMN reimbursement_order.gmt_create IS '创建时间';
COMMENT ON COLUMN reimbursement_order.gmt_modified IS '更新时间';
COMMENT ON COLUMN reimbursement_order.create_user IS '创建者';
COMMENT ON COLUMN reimbursement_order.update_user IS '更新者';
COMMENT ON COLUMN reimbursement_order.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN reimbursement_order.reimbursement_number IS '报销单号';
COMMENT ON COLUMN reimbursement_order.reimbursement_type IS '报销费用类别，PURCHASE=采购报销';
COMMENT ON COLUMN reimbursement_order.source_type IS '来源业务类型，PURCHASE=采购单，无来源单据时为空';
COMMENT ON COLUMN reimbursement_order.source_id IS '来源业务单据 ID，采购报销取采购单 ID';
COMMENT ON COLUMN reimbursement_order.source_revision_id IS '核对依据的来源版本 ID，采购报销取批准版本 ID，原始垫付凭证按该版本回查';
COMMENT ON COLUMN reimbursement_order.employee_id IS '报销员工的系统用户 ID，采购报销取实际垫付员工';
COMMENT ON COLUMN reimbursement_order.employee_name IS '报销员工姓名快照';
COMMENT ON COLUMN reimbursement_order.amount IS '报销金额（人民币），采购报销取锁定的员工垫付金额';
COMMENT ON COLUMN reimbursement_order.expense_date IS '费用发生日期，采购报销取实际垫付日期';
COMMENT ON COLUMN reimbursement_order.description IS '报销事由';
COMMENT ON COLUMN reimbursement_order.status IS 'PENDING=待核对，REJECTED=驳回，APPROVED=通过，VOIDED=作废';
COMMENT ON COLUMN reimbursement_order.reviewed_by IS '核对人系统用户 ID';
COMMENT ON COLUMN reimbursement_order.review_role_code IS '核对时的当前角色';
COMMENT ON COLUMN reimbursement_order.reviewed_at IS '核对时间';
COMMENT ON COLUMN reimbursement_order.reject_reason IS '驳回原因，补正后从历史回查';
COMMENT ON COLUMN reimbursement_order.version IS '乐观锁版本';

CREATE TABLE payment_order (
    id                bigint NOT NULL PRIMARY KEY,
    gmt_create        timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified      timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user       bigint,
    update_user       bigint,
    is_deleted        boolean DEFAULT false NOT NULL,
    payment_number    varchar(64) NOT NULL,
    source_type       varchar(32) NOT NULL,
    source_id         bigint NOT NULL,
    purchase_order_id bigint,
    revision_id       bigint,
    payment_stage     varchar(16),
    amount            numeric(20,6) NOT NULL,
    payee_id          bigint,
    payee_name        varchar(128) NOT NULL,
    account_name      varchar(128) NOT NULL,
    bank_name         varchar(128) NOT NULL,
    account_no        varchar(64) NOT NULL,
    status            varchar(16) DEFAULT 'ACTIVE' NOT NULL,
    version           integer DEFAULT 0 NOT NULL
);

CREATE UNIQUE INDEX uk_payment_order_number
    ON payment_order (payment_number);

CREATE UNIQUE INDEX uk_payment_order_single_source
    ON payment_order (source_type, source_id)
    WHERE status = 'ACTIVE' AND source_type IN ('REIMBURSEMENT', 'PAYROLL', 'COMMISSION');

CREATE UNIQUE INDEX uk_payment_order_reimbursement_per_purchase
    ON payment_order (purchase_order_id)
    WHERE status = 'ACTIVE' AND source_type = 'REIMBURSEMENT' AND purchase_order_id IS NOT NULL;

-- 同一采购可同时安排订金和尾款，全款与这两个阶段分别互斥。
CREATE UNIQUE INDEX uk_payment_order_full_or_deposit
    ON payment_order (purchase_order_id)
    WHERE status = 'ACTIVE' AND payment_stage IN ('FULL', 'DEPOSIT');

CREATE UNIQUE INDEX uk_payment_order_full_or_balance
    ON payment_order (purchase_order_id)
    WHERE status = 'ACTIVE' AND payment_stage IN ('FULL', 'BALANCE');

CREATE INDEX idx_payment_order_source
    ON payment_order (source_type, source_id, id);

CREATE INDEX idx_payment_order_purchase
    ON payment_order (purchase_order_id, id)
    WHERE purchase_order_id IS NOT NULL;

CREATE INDEX idx_payment_order_supplier
    ON payment_order (payee_id, id)
    WHERE source_type = 'PURCHASE' AND status = 'ACTIVE';

CREATE INDEX idx_payment_order_created
    ON payment_order (gmt_create DESC, id DESC);

ALTER TABLE payment_order
    ADD CONSTRAINT ck_payment_order_source CHECK (
        source_type IN ('REIMBURSEMENT', 'PURCHASE', 'COMPENSATION', 'PAYROLL', 'COMMISSION')
        AND (source_type = 'COMPENSATION' OR payee_id IS NOT NULL)
    );

ALTER TABLE payment_order
    ADD CONSTRAINT ck_payment_order_purchase CHECK (
        (purchase_order_id IS NULL) = (revision_id IS NULL)
        AND (
            (source_type = 'PURCHASE' AND purchase_order_id IS NOT NULL AND source_id = purchase_order_id
                AND payment_stage IS NOT NULL AND payment_stage IN ('FULL', 'DEPOSIT', 'BALANCE'))
            OR (source_type = 'REIMBURSEMENT' AND payment_stage IS NULL)
            OR (source_type IN ('COMPENSATION', 'PAYROLL', 'COMMISSION')
                AND purchase_order_id IS NULL AND payment_stage IS NULL)
        )
    );

ALTER TABLE payment_order
    ADD CONSTRAINT ck_payment_order_amount CHECK (
        amount > 0 AND amount <> 'NaN'
    );

ALTER TABLE payment_order
    ADD CONSTRAINT ck_payment_order_state CHECK (
        status IN ('ACTIVE', 'VOIDED') AND is_deleted = false
    );

COMMENT ON TABLE payment_order IS '统一付款单，付款汇总和来源入口共用，实际支付及核销取公司资金流水';

COMMENT ON COLUMN payment_order.id IS '主键';
COMMENT ON COLUMN payment_order.gmt_create IS '创建时间';
COMMENT ON COLUMN payment_order.gmt_modified IS '更新时间';
COMMENT ON COLUMN payment_order.create_user IS '创建者';
COMMENT ON COLUMN payment_order.update_user IS '更新者';
COMMENT ON COLUMN payment_order.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN payment_order.payment_number IS '付款单号，对应付款执行流水的来源单号';
COMMENT ON COLUMN payment_order.source_type IS '业务来源：REIMBURSEMENT=员工报销，PURCHASE=采购直付，COMPENSATION=问题订单赔付，PAYROLL=员工工资，COMMISSION=代理佣金';
COMMENT ON COLUMN payment_order.source_id IS '来源单据 ID，依来源类型对应报销单、采购单、问题单、工资发放单或代理佣金发放单';
COMMENT ON COLUMN payment_order.purchase_order_id IS '共同核销的采购单 ID，采购直付及采购报销填写，其他付款为空';
COMMENT ON COLUMN payment_order.revision_id IS '付款额度对应的采购批准版本 ID，与采购单 ID 成对保存';
COMMENT ON COLUMN payment_order.payment_stage IS '仅采购直付填写：FULL=全款，DEPOSIT=订金，BALANCE=尾款';
COMMENT ON COLUMN payment_order.amount IS '锁定人民币付款金额，包含已执行部分';
COMMENT ON COLUMN payment_order.payee_id IS '收款对象 ID，员工报销取系统用户，采购直付取供应商，手填赔付可为空';
COMMENT ON COLUMN payment_order.payee_name IS '收款对象名称快照';
COMMENT ON COLUMN payment_order.account_name IS '锁定收款户名快照';
COMMENT ON COLUMN payment_order.bank_name IS '锁定开户银行快照';
COMMENT ON COLUMN payment_order.account_no IS '收款账号，按文本保留前导零';
COMMENT ON COLUMN payment_order.status IS 'ACTIVE=有效（含已付清），VOIDED=未执行作废并释放占用，支付进度取资金执行记录';
COMMENT ON COLUMN payment_order.version IS '乐观锁版本';

CREATE TABLE purchase_order_receipt (
    id            bigint NOT NULL PRIMARY KEY,
    gmt_create    timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified  timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user   bigint,
    update_user   bigint,
    is_deleted    boolean DEFAULT false NOT NULL,
    revision_id   bigint NOT NULL,
    received_date date NOT NULL,
    status        varchar(16) NOT NULL,
    remark        varchar(1024),
    version       integer DEFAULT 0 NOT NULL
);

CREATE UNIQUE INDEX uk_purchase_order_receipt_revision
    ON purchase_order_receipt (revision_id);

ALTER TABLE purchase_order_receipt
    ADD CONSTRAINT ck_purchase_order_receipt_state CHECK (
        status IN ('ACCEPTED', 'EXCEPTION') AND is_deleted = false
    );

COMMENT ON TABLE purchase_order_receipt IS '每版采购的收货验收，未登记表示待收货';

COMMENT ON COLUMN purchase_order_receipt.id IS '主键';
COMMENT ON COLUMN purchase_order_receipt.gmt_create IS '创建时间';
COMMENT ON COLUMN purchase_order_receipt.gmt_modified IS '更新时间';
COMMENT ON COLUMN purchase_order_receipt.create_user IS '创建者';
COMMENT ON COLUMN purchase_order_receipt.update_user IS '更新者';
COMMENT ON COLUMN purchase_order_receipt.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN purchase_order_receipt.revision_id IS '验收依据的批准版本 ID';
COMMENT ON COLUMN purchase_order_receipt.received_date IS '实际收货日期';
COMMENT ON COLUMN purchase_order_receipt.status IS 'EXCEPTION=验收异常，ACCEPTED=验收通过';
COMMENT ON COLUMN purchase_order_receipt.remark IS '异常原因或处理说明';
COMMENT ON COLUMN purchase_order_receipt.version IS '乐观锁版本';

CREATE TABLE purchase_order_receipt_item (
    id               bigint NOT NULL PRIMARY KEY,
    gmt_create       timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified     timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user      bigint,
    update_user      bigint,
    is_deleted       boolean DEFAULT false NOT NULL,
    receipt_id       bigint NOT NULL,
    purchase_item_id bigint NOT NULL,
    quantity         numeric(20,6) NOT NULL,
    quality_passed   boolean NOT NULL
);

CREATE UNIQUE INDEX uk_purchase_order_receipt_item_item
    ON purchase_order_receipt_item (receipt_id, purchase_item_id);

ALTER TABLE purchase_order_receipt_item
    ADD CONSTRAINT ck_purchase_order_receipt_item_quantity CHECK (
        quantity >= 0 AND quantity <> 'NaN' AND is_deleted = false
    );

COMMENT ON TABLE purchase_order_receipt_item IS '逐项实际收货与规格质量结果，允许短少、超收和零实收';

COMMENT ON COLUMN purchase_order_receipt_item.id IS '主键';
COMMENT ON COLUMN purchase_order_receipt_item.gmt_create IS '创建时间';
COMMENT ON COLUMN purchase_order_receipt_item.gmt_modified IS '更新时间';
COMMENT ON COLUMN purchase_order_receipt_item.create_user IS '创建者';
COMMENT ON COLUMN purchase_order_receipt_item.update_user IS '更新者';
COMMENT ON COLUMN purchase_order_receipt_item.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN purchase_order_receipt_item.receipt_id IS '收货验收 ID';
COMMENT ON COLUMN purchase_order_receipt_item.purchase_item_id IS '对应采购明细 ID';
COMMENT ON COLUMN purchase_order_receipt_item.quantity IS '实收或服务完成数量';
COMMENT ON COLUMN purchase_order_receipt_item.quality_passed IS '规格及质量是否符合';

CREATE TABLE purchase_order_invoice (
    id                bigint NOT NULL PRIMARY KEY,
    gmt_create        timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified      timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user       bigint,
    update_user       bigint,
    is_deleted        boolean DEFAULT false NOT NULL,
    revision_id       bigint NOT NULL,
    invoice_number    varchar(128) NOT NULL,
    invoice_date      date NOT NULL,
    company_name      varchar(256) NOT NULL,
    supplier_name     varchar(128) NOT NULL,
    total_amount      numeric(20,6) NOT NULL,
    status            varchar(16) NOT NULL,
    difference_reason varchar(1024),
    checked_by        bigint,
    check_role_code   varchar(32),
    checked_at        timestamp with time zone,
    version           integer DEFAULT 0 NOT NULL
);

CREATE UNIQUE INDEX uk_purchase_order_invoice_revision
    ON purchase_order_invoice (revision_id);

ALTER TABLE purchase_order_invoice
    ADD CONSTRAINT ck_purchase_order_invoice_amount CHECK (
        total_amount > 0 AND total_amount <> 'NaN' AND is_deleted = false
    );

ALTER TABLE purchase_order_invoice
    ADD CONSTRAINT ck_purchase_order_invoice_status CHECK (
        status IN ('PENDING', 'WAIT_RECEIPT', 'MISMATCH', 'MATCHED')
    );

COMMENT ON TABLE purchase_order_invoice IS '每版采购共用的票据及核对结果，未登记表示待补票';

COMMENT ON COLUMN purchase_order_invoice.id IS '主键';
COMMENT ON COLUMN purchase_order_invoice.gmt_create IS '创建时间';
COMMENT ON COLUMN purchase_order_invoice.gmt_modified IS '更新时间';
COMMENT ON COLUMN purchase_order_invoice.create_user IS '创建者';
COMMENT ON COLUMN purchase_order_invoice.update_user IS '更新者';
COMMENT ON COLUMN purchase_order_invoice.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN purchase_order_invoice.revision_id IS '核对依据的批准版本 ID';
COMMENT ON COLUMN purchase_order_invoice.invoice_number IS '票据原编号';
COMMENT ON COLUMN purchase_order_invoice.invoice_date IS '开票日期';
COMMENT ON COLUMN purchase_order_invoice.company_name IS '公司抬头';
COMMENT ON COLUMN purchase_order_invoice.supplier_name IS '票面供应商名称，允许与采购不一致';
COMMENT ON COLUMN purchase_order_invoice.total_amount IS '票面人民币全额，等于票据行小计合计';
COMMENT ON COLUMN purchase_order_invoice.status IS 'PENDING=待核对，WAIT_RECEIPT=资料一致待验收，MISMATCH=差异待处理，MATCHED=三单一致';
COMMENT ON COLUMN purchase_order_invoice.difference_reason IS '差异原因';
COMMENT ON COLUMN purchase_order_invoice.checked_by IS '核对人系统用户 ID';
COMMENT ON COLUMN purchase_order_invoice.check_role_code IS '核对时的当前角色';
COMMENT ON COLUMN purchase_order_invoice.checked_at IS '财务核对票据资料时间';
COMMENT ON COLUMN purchase_order_invoice.version IS '乐观锁版本';

CREATE TABLE purchase_order_invoice_item (
    id               bigint NOT NULL PRIMARY KEY,
    gmt_create       timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified     timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user      bigint,
    update_user      bigint,
    is_deleted       boolean DEFAULT false NOT NULL,
    invoice_id       bigint NOT NULL,
    purchase_item_id bigint NOT NULL,
    quantity         numeric(20,6) NOT NULL,
    unit_price       numeric(20,6) NOT NULL,
    line_amount      numeric(20,6) NOT NULL
);

CREATE UNIQUE INDEX uk_purchase_order_invoice_item_item
    ON purchase_order_invoice_item (invoice_id, purchase_item_id);

ALTER TABLE purchase_order_invoice_item
    ADD CONSTRAINT ck_purchase_order_invoice_item_quantity CHECK (
        quantity >= 0 AND quantity <> 'NaN' AND is_deleted = false
    );

ALTER TABLE purchase_order_invoice_item
    ADD CONSTRAINT ck_purchase_order_invoice_item_price CHECK (
        unit_price >= 0 AND unit_price <> 'NaN' AND line_amount = round(quantity * unit_price, 2)
    );

COMMENT ON TABLE purchase_order_invoice_item IS '逐行保存票面数量和单价，供采购、验收、票据比对';

COMMENT ON COLUMN purchase_order_invoice_item.id IS '主键';
COMMENT ON COLUMN purchase_order_invoice_item.gmt_create IS '创建时间';
COMMENT ON COLUMN purchase_order_invoice_item.gmt_modified IS '更新时间';
COMMENT ON COLUMN purchase_order_invoice_item.create_user IS '创建者';
COMMENT ON COLUMN purchase_order_invoice_item.update_user IS '更新者';
COMMENT ON COLUMN purchase_order_invoice_item.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN purchase_order_invoice_item.invoice_id IS '采购票据 ID';
COMMENT ON COLUMN purchase_order_invoice_item.purchase_item_id IS '对应采购明细 ID';
COMMENT ON COLUMN purchase_order_invoice_item.quantity IS '票面数量';
COMMENT ON COLUMN purchase_order_invoice_item.unit_price IS '票面人民币单价';
COMMENT ON COLUMN purchase_order_invoice_item.line_amount IS '票面行小计，四舍五入到分';

CREATE TABLE purchase_attachment (
    id            bigint NOT NULL PRIMARY KEY,
    gmt_create    timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified  timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user   bigint,
    update_user   bigint,
    is_deleted    boolean DEFAULT false NOT NULL,
    target_type   varchar(16) NOT NULL,
    target_id     bigint NOT NULL,
    attachment_id bigint NOT NULL,
    sort_order    integer NOT NULL
);

CREATE UNIQUE INDEX uk_purchase_attachment_file
    ON purchase_attachment (target_type, target_id, attachment_id)
    WHERE is_deleted = false;

CREATE INDEX idx_purchase_attachment_attachment
    ON purchase_attachment (attachment_id);

ALTER TABLE purchase_attachment
    ADD CONSTRAINT ck_purchase_attachment_target CHECK (
        target_type IN ('ADVANCE', 'REIMBURSEMENT', 'RECEIPT', 'INVOICE')
    );

COMMENT ON TABLE purchase_attachment IS '采购凭证关联，报销补正不覆盖审批原件，实付回单由公司资金模块保存';

COMMENT ON COLUMN purchase_attachment.id IS '主键';
COMMENT ON COLUMN purchase_attachment.gmt_create IS '创建时间';
COMMENT ON COLUMN purchase_attachment.gmt_modified IS '更新时间';
COMMENT ON COLUMN purchase_attachment.create_user IS '创建者';
COMMENT ON COLUMN purchase_attachment.update_user IS '更新者';
COMMENT ON COLUMN purchase_attachment.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN purchase_attachment.target_type IS 'ADVANCE=版本垫付原件，REIMBURSEMENT=报销补正，RECEIPT=验收，INVOICE=票据';
COMMENT ON COLUMN purchase_attachment.target_id IS '采购审批版本、报销单、收货验收或票据 ID';
COMMENT ON COLUMN purchase_attachment.attachment_id IS '已上传的附件 ID';
COMMENT ON COLUMN purchase_attachment.sort_order IS '展示顺序';

CREATE TABLE purchase_change (
    id                 bigint NOT NULL PRIMARY KEY,
    gmt_create         timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified       timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user        bigint,
    update_user        bigint,
    is_deleted         boolean DEFAULT false NOT NULL,
    purchase_order_id  bigint,
    order_id           bigint,
    target_type        varchar(16) NOT NULL,
    target_id          bigint NOT NULL,
    target_version     integer NOT NULL,
    action             varchar(32) NOT NULL,
    operator_role_code varchar(32) NOT NULL,
    before_data        jsonb,
    after_data         jsonb NOT NULL,
    request_id         uuid,
    request_hash       varchar(64)
);

CREATE UNIQUE INDEX uk_purchase_change_target_version
    ON purchase_change (target_type, target_id, target_version);

CREATE UNIQUE INDEX uk_purchase_change_request
    ON purchase_change (create_user, request_id)
    WHERE request_id IS NOT NULL;

CREATE INDEX idx_purchase_change_purchase
    ON purchase_change (purchase_order_id, gmt_create DESC, id DESC)
    WHERE purchase_order_id IS NOT NULL;

CREATE INDEX idx_purchase_change_order
    ON purchase_change (order_id, gmt_create DESC, id DESC)
    WHERE order_id IS NOT NULL;

ALTER TABLE purchase_change
    ADD CONSTRAINT ck_purchase_change_operator CHECK (
        create_user IS NOT NULL AND is_deleted = false
    );

ALTER TABLE purchase_change
    ADD CONSTRAINT ck_purchase_change_snapshot CHECK (
        jsonb_typeof(after_data) = 'object'
        AND (before_data IS NULL OR jsonb_typeof(before_data) = 'object')
    );

ALTER TABLE purchase_change
    ADD CONSTRAINT ck_purchase_change_request CHECK (
        (request_id IS NULL) = (request_hash IS NULL)
    );

COMMENT ON TABLE purchase_change IS '供应商及采购各环节操作历史，只追加，单次提交仅主记录保存请求键';

COMMENT ON COLUMN purchase_change.id IS '主键';
COMMENT ON COLUMN purchase_change.gmt_create IS '创建时间';
COMMENT ON COLUMN purchase_change.gmt_modified IS '更新时间';
COMMENT ON COLUMN purchase_change.create_user IS '创建者';
COMMENT ON COLUMN purchase_change.update_user IS '更新者';
COMMENT ON COLUMN purchase_change.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN purchase_change.purchase_order_id IS '所属采购单 ID，供应商档案操作为空';
COMMENT ON COLUMN purchase_change.order_id IS '操作关联的销售订单 ID，解除关联时记录原订单';
COMMENT ON COLUMN purchase_change.target_type IS '操作对象：供应商、采购单、审批版本、报销、付款、验收或票据';
COMMENT ON COLUMN purchase_change.target_id IS '操作对象 ID';
COMMENT ON COLUMN purchase_change.target_version IS '操作后的对象版本';
COMMENT ON COLUMN purchase_change.action IS '操作编码，按对象区分审批、变更、执行等动作';
COMMENT ON COLUMN purchase_change.operator_role_code IS '操作时的当前角色';
COMMENT ON COLUMN purchase_change.before_data IS '操作前快照，新增时为空';
COMMENT ON COLUMN purchase_change.after_data IS '操作后快照，含本次结果及所涉单据和凭证';
COMMENT ON COLUMN purchase_change.request_id IS '主操作的人工提交幂等键';
COMMENT ON COLUMN purchase_change.request_hash IS '请求内容的 SHA-256 摘要';

COMMIT;
