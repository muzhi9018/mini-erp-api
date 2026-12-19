-- v1.6.1 F5 验收修复：已生效客户原币收款的服务商侧真实退款核对记录（F22），共 2 张表。
-- 仅用于服务商侧客户原币收款核对，保留原收款与凭证历史，绝不生成公司 CNY 资金流水或改变公司账户余额。
BEGIN;

SET LOCAL search_path TO public;

CREATE TABLE sales_order_payment_refund (
    id                 bigint NOT NULL PRIMARY KEY,
    gmt_create         timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified       timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user        bigint,
    update_user        bigint,
    is_deleted         boolean DEFAULT false NOT NULL,
    order_id           bigint NOT NULL,
    payment_id         bigint NOT NULL,
    currency           varchar(8) NOT NULL,
    amount             numeric(20,6) NOT NULL,
    refunded_at        timestamp with time zone NOT NULL,
    payment_account_id bigint NOT NULL,
    account_title      varchar(128) NOT NULL,
    account_no         varchar(64) NOT NULL,
    account_name       varchar(128) NOT NULL,
    bank_code          varchar(32),
    bank_name          varchar(128) NOT NULL,
    branch_name        varchar(128),
    reason             varchar(1024) NOT NULL,
    remark             varchar(1024),
    operator_role_code varchar(32) NOT NULL,
    request_id         uuid,
    request_hash       varchar(64)
);

CREATE INDEX idx_sales_order_payment_refund_payment
    ON sales_order_payment_refund (payment_id, refunded_at DESC, id DESC)
    WHERE is_deleted = false;

CREATE INDEX idx_sales_order_payment_refund_order
    ON sales_order_payment_refund (order_id, refunded_at DESC, id DESC)
    WHERE is_deleted = false;

CREATE UNIQUE INDEX uk_sales_order_payment_refund_request
    ON sales_order_payment_refund (create_user, request_id)
    WHERE request_id IS NOT NULL;

ALTER TABLE sales_order_payment_refund
    ADD CONSTRAINT ck_sales_order_payment_refund_currency CHECK (
        currency IN ('CNY', 'TWD')
    );

ALTER TABLE sales_order_payment_refund
    ADD CONSTRAINT ck_sales_order_payment_refund_amount CHECK (
        amount > 0 AND amount <> 'NaN'
    );

ALTER TABLE sales_order_payment_refund
    ADD CONSTRAINT ck_sales_order_payment_refund_state CHECK (
        is_deleted = false AND create_user IS NOT NULL
    );

ALTER TABLE sales_order_payment_refund
    ADD CONSTRAINT ck_sales_order_payment_refund_request CHECK (
        (request_id IS NULL AND request_hash IS NULL)
        OR (request_id IS NOT NULL AND create_user IS NOT NULL AND request_hash IS NOT NULL)
    );

COMMENT ON TABLE sales_order_payment_refund IS '已生效客户原币收款的服务商侧真实退款核对记录，保留原收款历史且不产生公司 CNY 资金流水';

COMMENT ON COLUMN sales_order_payment_refund.id IS '主键';
COMMENT ON COLUMN sales_order_payment_refund.gmt_create IS '创建时间';
COMMENT ON COLUMN sales_order_payment_refund.gmt_modified IS '更新时间';
COMMENT ON COLUMN sales_order_payment_refund.create_user IS '登记人系统用户 ID';
COMMENT ON COLUMN sales_order_payment_refund.update_user IS '更新者';
COMMENT ON COLUMN sales_order_payment_refund.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN sales_order_payment_refund.order_id IS '所属销售订单 ID（逻辑关联 sales_order）';
COMMENT ON COLUMN sales_order_payment_refund.payment_id IS '关联的已生效客户收款 ID（逻辑关联 sales_order_payment）';
COMMENT ON COLUMN sales_order_payment_refund.currency IS '原订单销售币种快照（CNY/TWD），不自动换算';
COMMENT ON COLUMN sales_order_payment_refund.amount IS '服务商侧原币真实退款金额，大于 0，最多两位小数';
COMMENT ON COLUMN sales_order_payment_refund.refunded_at IS '服务商侧实际退款时间';
COMMENT ON COLUMN sales_order_payment_refund.payment_account_id IS '原服务商收款账户 ID 快照';
COMMENT ON COLUMN sales_order_payment_refund.account_title IS '原服务商收款账户标题快照';
COMMENT ON COLUMN sales_order_payment_refund.account_no IS '原服务商收款账号快照，保留前导零';
COMMENT ON COLUMN sales_order_payment_refund.account_name IS '原服务商收款户名快照';
COMMENT ON COLUMN sales_order_payment_refund.bank_code IS '原服务商银行代码快照，可为空';
COMMENT ON COLUMN sales_order_payment_refund.bank_name IS '原服务商银行名称快照';
COMMENT ON COLUMN sales_order_payment_refund.branch_name IS '原服务商分行名称快照，可为空';
COMMENT ON COLUMN sales_order_payment_refund.reason IS '服务商侧真实退款原因及核对依据';
COMMENT ON COLUMN sales_order_payment_refund.remark IS '核对备注，纯文本';
COMMENT ON COLUMN sales_order_payment_refund.operator_role_code IS '登记时的当前角色编码';
COMMENT ON COLUMN sales_order_payment_refund.request_id IS '人工提交的客户端幂等键';
COMMENT ON COLUMN sales_order_payment_refund.request_hash IS '规范化请求内容的 SHA-256 摘要，与请求键成对保存';

CREATE TABLE sales_order_payment_refund_attachment (
    id            bigint NOT NULL PRIMARY KEY,
    gmt_create    timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified  timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user   bigint,
    update_user   bigint,
    is_deleted    boolean DEFAULT false NOT NULL,
    refund_id     bigint NOT NULL,
    attachment_id bigint NOT NULL,
    sort_order    integer DEFAULT 0 NOT NULL
);

CREATE UNIQUE INDEX uk_sales_order_payment_refund_attachment_file
    ON sales_order_payment_refund_attachment (refund_id, attachment_id)
    WHERE is_deleted = false;

CREATE INDEX idx_sales_order_payment_refund_attachment_refund
    ON sales_order_payment_refund_attachment (refund_id, sort_order, id)
    WHERE is_deleted = false;

CREATE INDEX idx_sales_order_payment_refund_attachment_file
    ON sales_order_payment_refund_attachment (attachment_id);

COMMENT ON TABLE sales_order_payment_refund_attachment IS '服务商侧原币退款核对凭证附件关联';

COMMENT ON COLUMN sales_order_payment_refund_attachment.id IS '主键';
COMMENT ON COLUMN sales_order_payment_refund_attachment.gmt_create IS '创建时间';
COMMENT ON COLUMN sales_order_payment_refund_attachment.gmt_modified IS '更新时间';
COMMENT ON COLUMN sales_order_payment_refund_attachment.create_user IS '创建者';
COMMENT ON COLUMN sales_order_payment_refund_attachment.update_user IS '更新者';
COMMENT ON COLUMN sales_order_payment_refund_attachment.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN sales_order_payment_refund_attachment.refund_id IS '所属服务商退款核对记录 ID（逻辑关联 sales_order_payment_refund）';
COMMENT ON COLUMN sales_order_payment_refund_attachment.attachment_id IS '已上传的凭证附件 ID（逻辑关联 attachment）';
COMMENT ON COLUMN sales_order_payment_refund_attachment.sort_order IS '凭证展示顺序，同值按主键排序';

COMMIT;
