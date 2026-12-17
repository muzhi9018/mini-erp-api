-- v1.4.0 新增结算凭证关联和入账失败记录，完结及资金表的最新定义分别在 v1.1.0 和 v1.2.0。
-- 已用最新 schema.sql 建库时无需执行。
BEGIN;

SET LOCAL search_path TO public;

-- F3 完结至入账（2 张）
CREATE TABLE sales_order_completion_attachment (
    id            bigint NOT NULL PRIMARY KEY,
    gmt_create    timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified  timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user   bigint,
    update_user   bigint,
    is_deleted    boolean DEFAULT false NOT NULL,
    completion_id bigint NOT NULL,
    attachment_id bigint NOT NULL,
    sort_order    integer DEFAULT 0 NOT NULL
);

CREATE UNIQUE INDEX uk_sales_order_completion_attachment_file
    ON sales_order_completion_attachment (completion_id, attachment_id)
    WHERE is_deleted = false;

CREATE INDEX idx_sales_order_completion_attachment_file
    ON sales_order_completion_attachment (attachment_id);

COMMENT ON TABLE sales_order_completion_attachment IS '完结结算凭证关联，入账前替换保留原附件和修订快照';

COMMENT ON COLUMN sales_order_completion_attachment.id IS '主键';
COMMENT ON COLUMN sales_order_completion_attachment.gmt_create IS '创建时间';
COMMENT ON COLUMN sales_order_completion_attachment.gmt_modified IS '更新时间';
COMMENT ON COLUMN sales_order_completion_attachment.create_user IS '创建者';
COMMENT ON COLUMN sales_order_completion_attachment.update_user IS '更新者';
COMMENT ON COLUMN sales_order_completion_attachment.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN sales_order_completion_attachment.completion_id IS '完结记录 ID，关联 sales_order_completion';
COMMENT ON COLUMN sales_order_completion_attachment.attachment_id IS '结算凭证 ID，关联 attachment';
COMMENT ON COLUMN sales_order_completion_attachment.sort_order IS '展示顺序，同值按主键排序';

CREATE TABLE sales_order_posting_failure (
    id                 bigint NOT NULL PRIMARY KEY,
    gmt_create         timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified       timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user        bigint,
    update_user        bigint,
    is_deleted         boolean DEFAULT false NOT NULL,
    completion_id      bigint NOT NULL,
    completion_version integer NOT NULL,
    create_role_code   varchar(32) NOT NULL,
    failure_reason     varchar(1024) NOT NULL
);

CREATE INDEX idx_sales_order_posting_failure_completion
    ON sales_order_posting_failure (completion_id, gmt_create DESC, id DESC);

ALTER TABLE sales_order_posting_failure
    ADD CONSTRAINT ck_sales_order_posting_failure_audit CHECK (
        is_deleted = false AND (create_user IS NOT NULL OR create_role_code = 'SYSTEM')
    );

COMMENT ON TABLE sales_order_posting_failure IS '手动或自动入账失败后独立追加，不产生资金流水，成功结果见原收入流水';

COMMENT ON COLUMN sales_order_posting_failure.id IS '主键';
COMMENT ON COLUMN sales_order_posting_failure.gmt_create IS '创建时间';
COMMENT ON COLUMN sales_order_posting_failure.gmt_modified IS '更新时间';
COMMENT ON COLUMN sales_order_posting_failure.create_user IS '创建者';
COMMENT ON COLUMN sales_order_posting_failure.update_user IS '更新者';
COMMENT ON COLUMN sales_order_posting_failure.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN sales_order_posting_failure.completion_id IS '完结记录 ID，关联 sales_order_completion';
COMMENT ON COLUMN sales_order_posting_failure.completion_version IS '本次尝试使用的完结版本';
COMMENT ON COLUMN sales_order_posting_failure.create_role_code IS '手动入账时的当前角色编码，自动任务为 SYSTEM';
COMMENT ON COLUMN sales_order_posting_failure.failure_reason IS '供核对和重试的失败原因';

COMMIT;
