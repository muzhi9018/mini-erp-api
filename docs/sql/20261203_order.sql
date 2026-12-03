-- 订单第一版建表脚本，业务规则由 mini-erp-design 维护，后端存储约定见 docs/order-storage.md。
-- 已有库在商品、报价、团队相关表建好后执行；脚本在一个事务内完成，要求目标表尚不存在。
-- 新库由 schema.sql 建表，两种方式二选一，不要重复执行。
-- 编号取号、状态流转、金额计算、审核与完结锁定由 Service 在同一事务内校验，建表只约束数据结构。
BEGIN;

CREATE TABLE payment_account (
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
    status       varchar(16) DEFAULT 'ENABLED' NOT NULL,
    version      bigint DEFAULT 0 NOT NULL
);

CREATE INDEX idx_payment_account_modified
    ON payment_account (gmt_modified DESC, id DESC)
    WHERE is_deleted = false;

ALTER TABLE payment_account
    ADD CONSTRAINT ck_payment_account_title CHECK (
        char_length(btrim(title)) > 0
    );

ALTER TABLE payment_account
    ADD CONSTRAINT ck_payment_account_no CHECK (
        char_length(btrim(account_no)) > 0
    );

ALTER TABLE payment_account
    ADD CONSTRAINT ck_payment_account_name CHECK (
        char_length(btrim(account_name)) > 0
    );

ALTER TABLE payment_account
    ADD CONSTRAINT ck_payment_account_bank_name CHECK (
        char_length(btrim(bank_name)) > 0
    );

ALTER TABLE payment_account
    ADD CONSTRAINT ck_payment_account_status CHECK (
        status IN ('ENABLED', 'DISABLED')
    );

ALTER TABLE payment_account
    ADD CONSTRAINT ck_payment_account_version CHECK (
        version >= 0
    );

COMMENT ON TABLE payment_account IS '财务维护的收款账户配置，停用后不能用于新收款，历史收款保留当时的账户快照';

COMMENT ON COLUMN payment_account.id IS '主键';
COMMENT ON COLUMN payment_account.gmt_create IS '创建时间';
COMMENT ON COLUMN payment_account.gmt_modified IS '更新时间';
COMMENT ON COLUMN payment_account.create_user IS '创建者';
COMMENT ON COLUMN payment_account.update_user IS '更新者';
COMMENT ON COLUMN payment_account.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN payment_account.title IS '账户标题，用于选择时辨识';
COMMENT ON COLUMN payment_account.account_no IS '收款账号，按文本保存前导零，不作数值计算';
COMMENT ON COLUMN payment_account.account_name IS '收款账户户名';
COMMENT ON COLUMN payment_account.bank_code IS '银行代码，按文本保存前导零，可为空';
COMMENT ON COLUMN payment_account.bank_name IS '银行名称';
COMMENT ON COLUMN payment_account.branch_name IS '分行名称，可为空';
COMMENT ON COLUMN payment_account.status IS '账户状态：ENABLED=启用，DISABLED=停用；停用仅禁止新增收款';
COMMENT ON COLUMN payment_account.version IS '配置版本，新增为 0，编辑及启停时由应用校验并递增';

CREATE TABLE cost_item (
    id           bigint NOT NULL PRIMARY KEY,
    gmt_create   timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user  bigint,
    update_user  bigint,
    is_deleted   boolean DEFAULT false NOT NULL,
    name         varchar(128) NOT NULL,
    description  varchar(512),
    source       varchar(16) DEFAULT 'MANUAL' NOT NULL,
    status       varchar(16) DEFAULT 'ENABLED' NOT NULL,
    version      bigint DEFAULT 0 NOT NULL
);

CREATE UNIQUE INDEX uk_cost_item_enabled_name
    ON cost_item (name)
    WHERE status = 'ENABLED' AND is_deleted = false;

CREATE UNIQUE INDEX uk_cost_item_purchase_source
    ON cost_item (source)
    WHERE source = 'PURCHASE';

CREATE INDEX idx_cost_item_modified
    ON cost_item (gmt_modified DESC, id DESC)
    WHERE is_deleted = false;

ALTER TABLE cost_item
    ADD CONSTRAINT ck_cost_item_name CHECK (
        char_length(btrim(name)) BETWEEN 1 AND 128 AND name = btrim(name)
    );

ALTER TABLE cost_item
    ADD CONSTRAINT ck_cost_item_source CHECK (
        source IN ('MANUAL', 'PURCHASE')
    );

ALTER TABLE cost_item
    ADD CONSTRAINT ck_cost_item_status CHECK (
        status IN ('ENABLED', 'DISABLED')
    );

ALTER TABLE cost_item
    ADD CONSTRAINT ck_cost_item_version CHECK (
        version >= 0
    );

COMMENT ON TABLE cost_item IS '订单可选用的人工成本项目配置，另保留唯一的系统采购成本项';

COMMENT ON COLUMN cost_item.id IS '主键';
COMMENT ON COLUMN cost_item.gmt_create IS '创建时间';
COMMENT ON COLUMN cost_item.gmt_modified IS '更新时间';
COMMENT ON COLUMN cost_item.create_user IS '创建者';
COMMENT ON COLUMN cost_item.update_user IS '更新者';
COMMENT ON COLUMN cost_item.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN cost_item.name IS '成本项名称，启用范围内不重名，去除首尾空白后保存';
COMMENT ON COLUMN cost_item.description IS '成本项说明，纯文本';
COMMENT ON COLUMN cost_item.source IS '成本项来源：MANUAL=人工配置，PURCHASE=系统采购成本，系统项全表唯一且不可按普通配置改写';
COMMENT ON COLUMN cost_item.status IS '成本项状态：ENABLED=启用，DISABLED=停用；停用仅禁止新增选择';
COMMENT ON COLUMN cost_item.version IS '配置版本，新增为 0，编辑及启停时由应用校验并递增';

CREATE TABLE sales_order (
    id                          bigint NOT NULL PRIMARY KEY,
    gmt_create                  timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified                timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user                 bigint,
    update_user                 bigint,
    is_deleted                  boolean DEFAULT false NOT NULL,
    order_number                varchar(16) NOT NULL,
    number_date                 date NOT NULL,
    daily_sequence              smallint NOT NULL,
    salesperson_id              bigint NOT NULL,
    salesperson_name            varchar(128) NOT NULL,
    agent_id                    bigint,
    agent_name                  varchar(128),
    salesperson_commission_rate numeric(5,2) NOT NULL,
    agent_commission_share_rate numeric(5,2),
    agent_profit_share_rate     numeric(5,2),
    source                      varchar(16) NOT NULL,
    quotation_id                bigint,
    status                      varchar(32) DEFAULT 'RECEIVING' NOT NULL,
    customer_name               varchar(256) NOT NULL,
    contact_name                varchar(64),
    contact_phone               varchar(64),
    shipping_recipient          varchar(64),
    shipping_phone              varchar(64),
    shipping_address            varchar(512),
    remark                      varchar(1024),
    payment_method              varchar(16) NOT NULL,
    currency                    varchar(4) NOT NULL,
    total_amount                numeric(20,2) NOT NULL,
    invoice_type                varchar(16) DEFAULT 'NONE' NOT NULL,
    tax_rate                    numeric(5,2),
    tax_amount                  numeric(20,2) DEFAULT 0 NOT NULL
);

CREATE UNIQUE INDEX uk_sales_order_order_number
    ON sales_order (order_number);

CREATE UNIQUE INDEX uk_sales_order_number_date_sequence
    ON sales_order (number_date, daily_sequence);

CREATE UNIQUE INDEX uk_sales_order_quotation
    ON sales_order (quotation_id)
    WHERE quotation_id IS NOT NULL;

CREATE INDEX idx_sales_order_created
    ON sales_order (gmt_create DESC, id DESC)
    WHERE is_deleted = false;

CREATE INDEX idx_sales_order_salesperson_created
    ON sales_order (salesperson_id, gmt_create DESC, id DESC)
    WHERE is_deleted = false;

CREATE INDEX idx_sales_order_status_created
    ON sales_order (status, gmt_create DESC, id DESC)
    WHERE is_deleted = false;

ALTER TABLE sales_order
    ADD CONSTRAINT ck_sales_order_daily_sequence CHECK (
        daily_sequence BETWEEN 1 AND 999
    );

ALTER TABLE sales_order
    ADD CONSTRAINT ck_sales_order_currency CHECK (
        currency IN ('CNY', 'TWD')
    );

ALTER TABLE sales_order
    ADD CONSTRAINT ck_sales_order_total_amount CHECK (
        total_amount >= 0 AND total_amount <> 'NaN'
    );

ALTER TABLE sales_order
    ADD CONSTRAINT ck_sales_order_invoice CHECK (
        (invoice_type = 'NONE' AND tax_rate IS NULL AND tax_amount = 0)
        OR (invoice_type = 'TAX_RATE' AND tax_rate BETWEEN 0 AND 100
            AND tax_amount = round(total_amount * tax_rate / 100, 2))
        OR (invoice_type = 'TAX_AMOUNT' AND tax_rate IS NULL
            AND tax_amount >= 0 AND tax_amount <> 'NaN')
    );

ALTER TABLE sales_order
    ADD CONSTRAINT ck_sales_order_source CHECK (
        (source = 'QUOTATION' AND quotation_id IS NOT NULL)
        OR (source = 'DIRECT' AND quotation_id IS NULL)
    );

ALTER TABLE sales_order
    ADD CONSTRAINT ck_sales_order_status CHECK (
        status IN ('RECEIVING', 'PENDING_COMPLETION', 'COMPLETED')
    );

ALTER TABLE sales_order
    ADD CONSTRAINT ck_sales_order_payment_method CHECK (
        payment_method IN ('DEPOSIT_BALANCE', 'FULL', 'CASH_ON_DELIVERY')
    );

ALTER TABLE sales_order
    ADD CONSTRAINT ck_sales_order_agent CHECK (
        (agent_id IS NULL AND agent_name IS NULL
            AND agent_commission_share_rate IS NULL AND agent_profit_share_rate IS NULL)
        OR (agent_id IS NOT NULL AND agent_name IS NOT NULL
            AND agent_commission_share_rate IS NOT NULL AND agent_profit_share_rate IS NOT NULL)
    );

ALTER TABLE sales_order
    ADD CONSTRAINT ck_sales_order_salesperson_commission_rate CHECK (
        salesperson_commission_rate BETWEEN 0 AND 100
    );

ALTER TABLE sales_order
    ADD CONSTRAINT ck_sales_order_agent_commission_share_rate CHECK (
        agent_commission_share_rate BETWEEN 0 AND 100
    );

ALTER TABLE sales_order
    ADD CONSTRAINT ck_sales_order_agent_profit_share_rate CHECK (
        agent_profit_share_rate BETWEEN 0 AND 100
    );

COMMENT ON TABLE sales_order IS '正式销售订单，保存归属、下单时代理及比例快照、客户收货、成交与开票结果';

COMMENT ON COLUMN sales_order.id IS '主键';
COMMENT ON COLUMN sales_order.gmt_create IS '创建时间，也是订单实际创建时间';
COMMENT ON COLUMN sales_order.gmt_modified IS '更新时间，状态流转时由应用维护';
COMMENT ON COLUMN sales_order.create_user IS '创建账号，订单创建后不改写';
COMMENT ON COLUMN sales_order.update_user IS '更新者';
COMMENT ON COLUMN sales_order.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN sales_order.order_number IS '正式订单号，全表唯一，逻辑删除后不复用';
COMMENT ON COLUMN sales_order.number_date IS '正式保存时按台北时区取得的编号日期';
COMMENT ON COLUMN sales_order.daily_sequence IS '同一编号日的流水号，两种币种共用 1～999';
COMMENT ON COLUMN sales_order.salesperson_id IS '所属销售员档案 ID（逻辑关联），订单访问范围依据，不使用创建账号代替';
COMMENT ON COLUMN sales_order.salesperson_name IS '下单时的销售员姓名快照，后续改名不覆盖';
COMMENT ON COLUMN sales_order.agent_id IS '下单时的所属代理档案 ID（逻辑关联），无代理为空';
COMMENT ON COLUMN sales_order.agent_name IS '下单时的代理名称快照，无代理为空';
COMMENT ON COLUMN sales_order.salesperson_commission_rate IS '下单时冻结的销售员利润提成比例，10 表示 10%';
COMMENT ON COLUMN sales_order.agent_commission_share_rate IS '下单时冻结的代理提成分配比例，10 表示 10%，无代理为空';
COMMENT ON COLUMN sales_order.agent_profit_share_rate IS '下单时冻结的代理利润分配比例，10 表示 10%，无代理为空';
COMMENT ON COLUMN sales_order.source IS '订单来源：QUOTATION=报价转入，DIRECT=直接创建';
COMMENT ON COLUMN sales_order.quotation_id IS '报价转入的来源报价 ID（逻辑关联），直接创建为空，一张报价最多生成一张订单';
COMMENT ON COLUMN sales_order.status IS '订单状态：RECEIVING=收款中，PENDING_COMPLETION=待完结，COMPLETED=已完结；由收款生效及财务完结在同一事务内维护';
COMMENT ON COLUMN sales_order.customer_name IS '本单客户名称';
COMMENT ON COLUMN sales_order.contact_name IS '本单客户联系人';
COMMENT ON COLUMN sales_order.contact_phone IS '本单客户联系电话';
COMMENT ON COLUMN sales_order.shipping_recipient IS '本单收货人，与客户联系人分别保存';
COMMENT ON COLUMN sales_order.shipping_phone IS '本单收货电话，与客户联系电话分别保存';
COMMENT ON COLUMN sales_order.shipping_address IS '本单收货地址';
COMMENT ON COLUMN sales_order.remark IS '订单备注，纯文本，保留换行';
COMMENT ON COLUMN sales_order.payment_method IS '付款方式：DEPOSIT_BALANCE=订金加尾款，FULL=全款，CASH_ON_DELIVERY=货到付款';
COMMENT ON COLUMN sales_order.currency IS '整单售价及收款币种：CNY=人民币，TWD=新台币，禁止混币';
COMMENT ON COLUMN sales_order.total_amount IS '订单总售价；直接建单为各行成交额合计，报价转入为原最终报价金额';
COMMENT ON COLUMN sales_order.invoice_type IS '开票选择：NONE=不开票，TAX_RATE=按税金点，TAX_AMOUNT=直接税额';
COMMENT ON COLUMN sales_order.tax_rate IS '按税金点开票时的百分数，5 表示 5%，其他方式为空';
COMMENT ON COLUMN sales_order.tax_amount IS '订单税金，使用订单币种，不开票时为 0；订单应收由总售价加税金在应用内计算';

CREATE TABLE sales_order_item (
    id                bigint NOT NULL PRIMARY KEY,
    gmt_create        timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified      timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user       bigint,
    update_user       bigint,
    is_deleted        boolean DEFAULT false NOT NULL,
    order_id          bigint NOT NULL,
    item_source       varchar(8) NOT NULL,
    snapshot_id       bigint,
    quotation_item_id bigint,
    product_name      varchar(256),
    specification     varchar(512),
    unit_name         varchar(32),
    quantity          numeric(20,6) NOT NULL,
    unit_price        numeric(20,6) NOT NULL,
    original_amount   numeric(20,2) NOT NULL,
    discount_rate     numeric(5,2),
    discounted_amount numeric(20,2),
    line_amount       numeric(20,2) NOT NULL,
    remark            varchar(1024),
    sort_order        integer NOT NULL
);

CREATE INDEX idx_sales_order_item_order_sort
    ON sales_order_item (order_id, sort_order, id)
    WHERE is_deleted = false;

CREATE INDEX idx_sales_order_item_snapshot
    ON sales_order_item (snapshot_id);

ALTER TABLE sales_order_item
    ADD CONSTRAINT ck_sales_order_item_source CHECK (
        (item_source = 'SKU' AND snapshot_id IS NOT NULL
            AND product_name IS NULL AND specification IS NULL AND unit_name IS NULL)
        OR (item_source = 'MANUAL' AND snapshot_id IS NULL
            AND quotation_item_id IS NULL AND product_name IS NOT NULL)
    );

ALTER TABLE sales_order_item
    ADD CONSTRAINT ck_sales_order_item_quotation_item CHECK (
        quotation_item_id IS NULL OR item_source = 'SKU'
    );

ALTER TABLE sales_order_item
    ADD CONSTRAINT ck_sales_order_item_quantity CHECK (
        quantity > 0 AND quantity <> 'NaN'
    );

ALTER TABLE sales_order_item
    ADD CONSTRAINT ck_sales_order_item_unit_price CHECK (
        unit_price >= 0 AND unit_price <> 'NaN'
    );

ALTER TABLE sales_order_item
    ADD CONSTRAINT ck_sales_order_item_amounts CHECK (
        original_amount >= 0 AND original_amount <> 'NaN'
        AND line_amount BETWEEN 0 AND original_amount
    );

ALTER TABLE sales_order_item
    ADD CONSTRAINT ck_sales_order_item_discount CHECK (
        (discount_rate IS NULL OR discounted_amount IS NULL)
        AND (discount_rate IS NULL OR discount_rate BETWEEN 0 AND 100)
        AND (discounted_amount IS NULL OR discounted_amount BETWEEN 0 AND original_amount)
    );

ALTER TABLE sales_order_item
    ADD CONSTRAINT ck_sales_order_item_sort_order CHECK (
        sort_order >= 0
    );

COMMENT ON TABLE sales_order_item IS '订单商品明细，系统 SKU 行使用商品快照，手动录入行只保存本单内容';

COMMENT ON COLUMN sales_order_item.id IS '主键';
COMMENT ON COLUMN sales_order_item.gmt_create IS '创建时间';
COMMENT ON COLUMN sales_order_item.gmt_modified IS '更新时间';
COMMENT ON COLUMN sales_order_item.create_user IS '创建者';
COMMENT ON COLUMN sales_order_item.update_user IS '更新者';
COMMENT ON COLUMN sales_order_item.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN sales_order_item.order_id IS '所属订单 ID（逻辑关联）';
COMMENT ON COLUMN sales_order_item.item_source IS '行来源：SKU=系统商品，MANUAL=手动录入；不创建虚拟商品或快照';
COMMENT ON COLUMN sales_order_item.snapshot_id IS '系统商品行的商品快照 ID（逻辑关联），手动录入行为空';
COMMENT ON COLUMN sales_order_item.quotation_item_id IS '报价转入时对应的原报价明细 ID（逻辑关联），直接建单及手动录入行为空';
COMMENT ON COLUMN sales_order_item.product_name IS '手动录入的商品名称，系统商品行由快照展示，此列为空';
COMMENT ON COLUMN sales_order_item.specification IS '手动录入的规格说明，可为空';
COMMENT ON COLUMN sales_order_item.unit_name IS '手动录入的计量单位名称，可为空';
COMMENT ON COLUMN sales_order_item.quantity IS '成交数量，大于 0，最多六位小数，系统行按快照数量精度校验';
COMMENT ON COLUMN sales_order_item.unit_price IS '成交单价，使用订单币种，允许 0，最多六位小数';
COMMENT ON COLUMN sales_order_item.original_amount IS '单价乘以数量后四舍五入至两位的行原价';
COMMENT ON COLUMN sales_order_item.discount_rate IS '报价转入保留的行应付比例，90 表示 9 折，与行优惠后金额互斥';
COMMENT ON COLUMN sales_order_item.discounted_amount IS '报价转入保留的整行优惠后金额，与行折扣互斥';
COMMENT ON COLUMN sales_order_item.line_amount IS '应用行优惠后的整行成交额，直接建单与原价相同';
COMMENT ON COLUMN sales_order_item.remark IS '商品行备注，纯文本';
COMMENT ON COLUMN sales_order_item.sort_order IS '商品行展示顺序，同值时按主键排序';

CREATE TABLE order_payment (
    id                  bigint NOT NULL PRIMARY KEY,
    gmt_create          timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified        timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user         bigint,
    update_user         bigint,
    is_deleted          boolean DEFAULT false NOT NULL,
    order_id            bigint NOT NULL,
    category            varchar(16) NOT NULL,
    amount              numeric(20,2) NOT NULL,
    paid_at             timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    payment_account_id  bigint NOT NULL,
    account_title       varchar(128) NOT NULL,
    account_no          varchar(64) NOT NULL,
    account_name        varchar(128) NOT NULL,
    bank_code           varchar(32),
    bank_name           varchar(128) NOT NULL,
    branch_name         varchar(128),
    source              varchar(16) NOT NULL,
    status              varchar(16) DEFAULT 'PENDING' NOT NULL,
    remark              varchar(1024),
    reviewed_by         bigint,
    reviewed_at         timestamp with time zone,
    reject_reason       varchar(512),
    previous_payment_id bigint
);

CREATE INDEX idx_order_payment_order_status
    ON order_payment (order_id, status)
    WHERE is_deleted = false;

CREATE INDEX idx_order_payment_status_created
    ON order_payment (status, gmt_create DESC, id DESC)
    WHERE is_deleted = false;

CREATE UNIQUE INDEX uk_order_payment_previous
    ON order_payment (previous_payment_id)
    WHERE previous_payment_id IS NOT NULL;

ALTER TABLE order_payment
    ADD CONSTRAINT ck_order_payment_category CHECK (
        category IN ('DEPOSIT', 'BALANCE', 'FULL', 'CASH_ON_DELIVERY')
    );

ALTER TABLE order_payment
    ADD CONSTRAINT ck_order_payment_amount CHECK (
        amount > 0 AND amount <> 'NaN'
    );

ALTER TABLE order_payment
    ADD CONSTRAINT ck_order_payment_source CHECK (
        source IN ('SALESPERSON', 'FINANCE')
    );

ALTER TABLE order_payment
    ADD CONSTRAINT ck_order_payment_status CHECK (
        status IN ('PENDING', 'EFFECTIVE', 'REJECTED')
    );

ALTER TABLE order_payment
    ADD CONSTRAINT ck_order_payment_review CHECK (
        (status = 'PENDING' AND source = 'SALESPERSON'
            AND reviewed_by IS NULL AND reviewed_at IS NULL AND reject_reason IS NULL)
        OR (status = 'EFFECTIVE' AND reviewed_at IS NOT NULL AND reject_reason IS NULL
            AND ((source = 'FINANCE' AND reviewed_by IS NULL)
                OR (source = 'SALESPERSON' AND reviewed_by IS NOT NULL)))
        OR (status = 'REJECTED' AND source = 'SALESPERSON'
            AND reviewed_by IS NOT NULL AND reviewed_at IS NOT NULL AND reject_reason IS NOT NULL)
    );

ALTER TABLE order_payment
    ADD CONSTRAINT ck_order_payment_previous CHECK (
        previous_payment_id IS NULL OR previous_payment_id <> id
    );

COMMENT ON TABLE order_payment IS '订单逐笔收款，保存录入来源、审核结果及当时的收款账户快照，只有已生效记录计入收齐判断';

COMMENT ON COLUMN order_payment.id IS '主键';
COMMENT ON COLUMN order_payment.gmt_create IS '创建时间，也是收款录入时间';
COMMENT ON COLUMN order_payment.gmt_modified IS '更新时间，审核及补正时由应用维护';
COMMENT ON COLUMN order_payment.create_user IS '录入人系统用户 ID';
COMMENT ON COLUMN order_payment.update_user IS '更新者';
COMMENT ON COLUMN order_payment.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN order_payment.order_id IS '所属订单 ID（逻辑关联）';
COMMENT ON COLUMN order_payment.category IS '收款分类：DEPOSIT=订金，BALANCE=尾款，FULL=全款，CASH_ON_DELIVERY=货到付款';
COMMENT ON COLUMN order_payment.amount IS '收款金额，使用订单币种，大于 0，最多两位小数';
COMMENT ON COLUMN order_payment.paid_at IS '收款业务时间，与录入时间分别记录';
COMMENT ON COLUMN order_payment.payment_account_id IS '录入时选择的收款账户 ID（逻辑关联），账户改名或停用不改写本快照';
COMMENT ON COLUMN order_payment.account_title IS '收款账户标题快照';
COMMENT ON COLUMN order_payment.account_no IS '收款账号快照，保留前导零';
COMMENT ON COLUMN order_payment.account_name IS '收款账户户名快照';
COMMENT ON COLUMN order_payment.bank_code IS '收款银行代码快照，可为空';
COMMENT ON COLUMN order_payment.bank_name IS '收款银行名称快照';
COMMENT ON COLUMN order_payment.branch_name IS '收款分行名称快照，可为空';
COMMENT ON COLUMN order_payment.source IS '录入来源：SALESPERSON=销售录入，FINANCE=财务直接录入并生效';
COMMENT ON COLUMN order_payment.status IS '收款状态：PENDING=待审核，EFFECTIVE=已生效，REJECTED=已驳回；待审核及驳回款项不计入收齐判断';
COMMENT ON COLUMN order_payment.remark IS '收款备注，纯文本';
COMMENT ON COLUMN order_payment.reviewed_by IS '审核人系统用户 ID，财务直接录入时为空，不伪造人工审核';
COMMENT ON COLUMN order_payment.reviewed_at IS '审核通过或驳回时间，财务直接录入时为生效时间';
COMMENT ON COLUMN order_payment.reject_reason IS '驳回原因，仅驳回记录填写';
COMMENT ON COLUMN order_payment.previous_payment_id IS '被补正的已驳回收款 ID（逻辑关联），补正重新提交为新记录并保留原记录';

CREATE TABLE order_payment_attachment (
    id            bigint NOT NULL PRIMARY KEY,
    gmt_create    timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified  timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user   bigint,
    update_user   bigint,
    is_deleted    boolean DEFAULT false NOT NULL,
    payment_id    bigint NOT NULL,
    attachment_id bigint NOT NULL,
    sort_order    integer NOT NULL
);

CREATE UNIQUE INDEX uk_order_payment_attachment_payment_attachment
    ON order_payment_attachment (payment_id, attachment_id)
    WHERE is_deleted = false;

CREATE INDEX idx_order_payment_attachment_payment_sort
    ON order_payment_attachment (payment_id, sort_order, id)
    WHERE is_deleted = false;

CREATE INDEX idx_order_payment_attachment_attachment
    ON order_payment_attachment (attachment_id);

ALTER TABLE order_payment_attachment
    ADD CONSTRAINT ck_order_payment_attachment_sort_order CHECK (
        sort_order >= 0
    );

COMMENT ON TABLE order_payment_attachment IS '收款凭证附件关联，每笔收款至少一份成功上传的附件由应用在提交时校验';

COMMENT ON COLUMN order_payment_attachment.id IS '主键';
COMMENT ON COLUMN order_payment_attachment.gmt_create IS '创建时间';
COMMENT ON COLUMN order_payment_attachment.gmt_modified IS '更新时间';
COMMENT ON COLUMN order_payment_attachment.create_user IS '创建者';
COMMENT ON COLUMN order_payment_attachment.update_user IS '更新者';
COMMENT ON COLUMN order_payment_attachment.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN order_payment_attachment.payment_id IS '所属收款 ID（逻辑关联）';
COMMENT ON COLUMN order_payment_attachment.attachment_id IS '凭证附件 ID（逻辑关联 attachment.id）';
COMMENT ON COLUMN order_payment_attachment.sort_order IS '凭证展示顺序，同值时按主键排序';

CREATE TABLE order_cost (
    id                bigint NOT NULL PRIMARY KEY,
    gmt_create        timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified      timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user       bigint,
    update_user       bigint,
    is_deleted        boolean DEFAULT false NOT NULL,
    order_id          bigint NOT NULL,
    cost_item_id      bigint NOT NULL,
    cost_item_name    varchar(128) NOT NULL,
    source            varchar(16) NOT NULL,
    purchase_order_id bigint,
    amount            numeric(20,2) NOT NULL,
    occurred_at       timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    remark            varchar(1024)
);

CREATE INDEX idx_order_cost_order
    ON order_cost (order_id)
    WHERE is_deleted = false;

CREATE UNIQUE INDEX uk_order_cost_purchase_order
    ON order_cost (order_id, purchase_order_id)
    WHERE purchase_order_id IS NOT NULL;

ALTER TABLE order_cost
    ADD CONSTRAINT ck_order_cost_source CHECK (
        (source = 'MANUAL' AND purchase_order_id IS NULL)
        OR (source = 'PURCHASE' AND purchase_order_id IS NOT NULL)
    );

ALTER TABLE order_cost
    ADD CONSTRAINT ck_order_cost_amount CHECK (
        amount > 0 AND amount <> 'NaN'
    );

COMMENT ON TABLE order_cost IS '订单已确认成本，人工成本与采购完成后自动归集的采购成本分开记录，均使用 CNY';

COMMENT ON COLUMN order_cost.id IS '主键';
COMMENT ON COLUMN order_cost.gmt_create IS '创建时间，也是成本录入时间';
COMMENT ON COLUMN order_cost.gmt_modified IS '更新时间';
COMMENT ON COLUMN order_cost.create_user IS '录入人系统用户 ID';
COMMENT ON COLUMN order_cost.update_user IS '更新者';
COMMENT ON COLUMN order_cost.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN order_cost.order_id IS '所属订单 ID（逻辑关联）';
COMMENT ON COLUMN order_cost.cost_item_id IS '成本项 ID（逻辑关联），采购成本使用系统采购成本项';
COMMENT ON COLUMN order_cost.cost_item_name IS '录入时的成本项名称快照，后续改名不覆盖';
COMMENT ON COLUMN order_cost.source IS '成本来源：MANUAL=人工录入，PURCHASE=采购完成自动归集；同一采购不重复计入';
COMMENT ON COLUMN order_cost.purchase_order_id IS '采购成本来源采购单 ID（逻辑关联），人工录入为空；采购表随采购模块建立';
COMMENT ON COLUMN order_cost.amount IS '成本金额，固定 CNY，大于 0，最多两位小数';
COMMENT ON COLUMN order_cost.occurred_at IS '成本发生时间';
COMMENT ON COLUMN order_cost.remark IS '成本备注，纯文本';

CREATE TABLE order_completion (
    id                    bigint NOT NULL PRIMARY KEY,
    gmt_create            timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified          timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user           bigint,
    update_user           bigint,
    is_deleted            boolean DEFAULT false NOT NULL,
    order_id              bigint NOT NULL,
    order_amount          numeric(20,2) NOT NULL,
    settlement_amount     numeric(20,2) NOT NULL,
    reference_rate        numeric(20,6),
    reference_rate_source varchar(16) NOT NULL,
    purchase_cost_amount  numeric(20,2) NOT NULL,
    other_cost_amount     numeric(20,2) NOT NULL,
    total_cost_amount     numeric(20,2) NOT NULL,
    profit_amount         numeric(20,2) NOT NULL
);

CREATE UNIQUE INDEX uk_order_completion_order
    ON order_completion (order_id);

ALTER TABLE order_completion
    ADD CONSTRAINT ck_order_completion_amounts CHECK (
        order_amount >= 0 AND order_amount <> 'NaN'
        AND settlement_amount >= 0 AND settlement_amount <> 'NaN'
        AND purchase_cost_amount >= 0 AND purchase_cost_amount <> 'NaN'
        AND other_cost_amount >= 0 AND other_cost_amount <> 'NaN'
        AND total_cost_amount = purchase_cost_amount + other_cost_amount
        AND profit_amount = settlement_amount - total_cost_amount
    );

ALTER TABLE order_completion
    ADD CONSTRAINT ck_order_completion_reference_rate CHECK (
        (reference_rate_source = 'NOT_APPLICABLE' AND reference_rate IS NULL)
        OR (reference_rate_source IN ('MANUAL', 'DERIVED')
            AND reference_rate > 0 AND reference_rate <> 'NaN')
    );

COMMENT ON TABLE order_completion IS '订单财务完结记录，保存结算、参考汇率来源及确认时的成本与利润结果，每单唯一且不可覆盖';

COMMENT ON COLUMN order_completion.id IS '主键';
COMMENT ON COLUMN order_completion.gmt_create IS '创建时间，也是财务完结时间';
COMMENT ON COLUMN order_completion.gmt_modified IS '更新时间';
COMMENT ON COLUMN order_completion.create_user IS '完结人系统用户 ID';
COMMENT ON COLUMN order_completion.update_user IS '更新者';
COMMENT ON COLUMN order_completion.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN order_completion.order_id IS '所属订单 ID（逻辑关联），全表唯一，表示一张订单只能完结一次';
COMMENT ON COLUMN order_completion.order_amount IS '完结时的订单总售价快照，不含本次另加的税金';
COMMENT ON COLUMN order_completion.settlement_amount IS '财务填写的不含税 CNY 结算金额，允许 0，不由此反算或覆盖收款';
COMMENT ON COLUMN order_completion.reference_rate IS '结算参考汇率，方向为 1 单位订单售价币种折合多少 CNY，最多六位小数';
COMMENT ON COLUMN order_completion.reference_rate_source IS '参考汇率来源：MANUAL=财务填写，DERIVED=按结算金额除以总售价推导，NOT_APPLICABLE=总售价为 0 或无法推导';
COMMENT ON COLUMN order_completion.purchase_cost_amount IS '完结确认时的采购成本合计，来自各关联采购自动归集的成本';
COMMENT ON COLUMN order_completion.other_cost_amount IS '完结确认时的非采购来源成本合计';
COMMENT ON COLUMN order_completion.total_cost_amount IS '完结确认时的全部订单成本，等于采购成本与其他成本之和';
COMMENT ON COLUMN order_completion.profit_amount IS '订单利润，等于不含税 CNY 结算金额减去全部订单成本，允许为负';

COMMIT;
