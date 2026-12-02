-- 销售员与代理档案建表脚本，存储及事务约定见 docs/salesperson-agent-storage.md。
-- 一次性执行：以下三张表必须尚不存在；与 schema.sql 中的同名表二选一执行。
-- 业务设计见 mini-erp-design/docs/requirements/team-management/salesperson-agent-implementation-plan.md。
-- 沿用逻辑 ID 关联，不级联删除；主键由应用使用 IdWorker / ASSIGN_ID 生成。
-- 档案保存、版本递增和变更记录须在同一事务中完成；首版不提供删除入口。
BEGIN;

CREATE TABLE agent (
    id           bigint NOT NULL PRIMARY KEY,
    gmt_create   timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user  bigint,
    update_user  bigint,
    is_deleted   boolean DEFAULT false NOT NULL,
    name         varchar(128) NOT NULL,
    phone        varchar(64),
    status       varchar(16) DEFAULT 'ENABLED' NOT NULL,
    user_id      bigint,
    remark       varchar(1024),
    version      bigint DEFAULT 0 NOT NULL
);

CREATE UNIQUE INDEX uk_agent_user
    ON agent (user_id);

CREATE INDEX idx_agent_modified
    ON agent (gmt_modified DESC, id DESC)
    WHERE is_deleted = false;

ALTER TABLE agent
    ADD CONSTRAINT ck_agent_name CHECK (
        char_length(btrim(name)) BETWEEN 1 AND 128 AND name = btrim(name)
    );

ALTER TABLE agent
    ADD CONSTRAINT ck_agent_status CHECK (
        status IN ('ENABLED', 'DISABLED')
    );

ALTER TABLE agent
    ADD CONSTRAINT ck_agent_remark CHECK (
        char_length(remark) <= 1000
    );

ALTER TABLE agent
    ADD CONSTRAINT ck_agent_version CHECK (
        version >= 0
    );

COMMENT ON TABLE agent IS '代理独立业务档案，不维护统一分配比例，首版仅启停不删除';

COMMENT ON COLUMN agent.id IS '主键';
COMMENT ON COLUMN agent.gmt_create IS '创建时间';
COMMENT ON COLUMN agent.gmt_modified IS '更新时间';
COMMENT ON COLUMN agent.create_user IS '创建者';
COMMENT ON COLUMN agent.update_user IS '更新者';
COMMENT ON COLUMN agent.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN agent.name IS '代理名称，去除首尾空白后填写，允许重名';
COMMENT ON COLUMN agent.phone IS '联系电话，允许区号及常见分隔符，不要求唯一';
COMMENT ON COLUMN agent.status IS '档案状态：ENABLED=启用，DISABLED=停用，与系统账号及销售员状态独立';
COMMENT ON COLUMN agent.user_id IS '可选关联的系统用户 ID（逻辑关联），同类档案全表唯一，停用不释放，解除时显式置空';
COMMENT ON COLUMN agent.remark IS '档案备注，纯文本，最多 1000 字符';
COMMENT ON COLUMN agent.version IS '档案版本，新增为 0，编辑、启停及账号绑定变更时由应用校验并递增';

CREATE TABLE salesperson (
    id                          bigint NOT NULL PRIMARY KEY,
    gmt_create                  timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified                timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user                 bigint,
    update_user                 bigint,
    is_deleted                  boolean DEFAULT false NOT NULL,
    name                        varchar(128) NOT NULL,
    phone                       varchar(64),
    status                      varchar(16) DEFAULT 'ENABLED' NOT NULL,
    commission_rate             numeric(5,2) DEFAULT 0 NOT NULL,
    agent_id                    bigint,
    agent_commission_share_rate numeric(5,2),
    agent_profit_share_rate     numeric(5,2),
    user_id                     bigint,
    remark                      varchar(1024),
    version                     bigint DEFAULT 0 NOT NULL
);

CREATE UNIQUE INDEX uk_salesperson_user
    ON salesperson (user_id);

CREATE INDEX idx_salesperson_modified
    ON salesperson (gmt_modified DESC, id DESC)
    WHERE is_deleted = false;

CREATE INDEX idx_salesperson_agent_modified
    ON salesperson (agent_id, gmt_modified DESC, id DESC)
    WHERE is_deleted = false AND agent_id IS NOT NULL;

ALTER TABLE salesperson
    ADD CONSTRAINT ck_salesperson_name CHECK (
        char_length(btrim(name)) BETWEEN 1 AND 128 AND name = btrim(name)
    );

ALTER TABLE salesperson
    ADD CONSTRAINT ck_salesperson_status CHECK (
        status IN ('ENABLED', 'DISABLED')
    );

ALTER TABLE salesperson
    ADD CONSTRAINT ck_salesperson_commission_rate CHECK (
        commission_rate BETWEEN 0 AND 100
    );

ALTER TABLE salesperson
    ADD CONSTRAINT ck_salesperson_agent_allocation CHECK (
        (agent_id IS NULL AND agent_commission_share_rate IS NULL AND agent_profit_share_rate IS NULL)
        OR (agent_id IS NOT NULL AND agent_commission_share_rate IS NOT NULL AND agent_profit_share_rate IS NOT NULL)
    );

ALTER TABLE salesperson
    ADD CONSTRAINT ck_salesperson_agent_commission_share_rate CHECK (
        agent_commission_share_rate BETWEEN 0 AND 100
    );

ALTER TABLE salesperson
    ADD CONSTRAINT ck_salesperson_agent_profit_share_rate CHECK (
        agent_profit_share_rate BETWEEN 0 AND 100
    );

ALTER TABLE salesperson
    ADD CONSTRAINT ck_salesperson_remark CHECK (
        char_length(remark) <= 1000
    );

ALTER TABLE salesperson
    ADD CONSTRAINT ck_salesperson_version CHECK (
        version >= 0
    );

COMMENT ON TABLE salesperson IS '销售员独立业务档案，保存当前所属代理及逐人分配配置，首版仅启停不删除';

COMMENT ON COLUMN salesperson.id IS '主键';
COMMENT ON COLUMN salesperson.gmt_create IS '创建时间';
COMMENT ON COLUMN salesperson.gmt_modified IS '更新时间';
COMMENT ON COLUMN salesperson.create_user IS '创建者';
COMMENT ON COLUMN salesperson.update_user IS '更新者';
COMMENT ON COLUMN salesperson.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN salesperson.name IS '销售员姓名，去除首尾空白后填写，允许重名';
COMMENT ON COLUMN salesperson.phone IS '联系电话，允许区号及常见分隔符，不要求唯一';
COMMENT ON COLUMN salesperson.status IS '档案状态：ENABLED=启用，DISABLED=停用，与代理及系统账号状态独立';
COMMENT ON COLUMN salesperson.commission_rate IS '销售员自身按利润计提的百分数，10 表示 10%，范围 0～100，保留两位小数';
COMMENT ON COLUMN salesperson.agent_id IS '当前所属代理档案 ID（逻辑关联），最多一位，与两项代理分配比例同时填写或同时为空';
COMMENT ON COLUMN salesperson.agent_commission_share_rate IS '当前代理从本销售员提成中取得的百分数，10 表示 10%，范围 0～100，保留两位小数';
COMMENT ON COLUMN salesperson.agent_profit_share_rate IS '当前代理从公司利润中取得的百分数，10 表示 10%，范围 0～100，保留两位小数，不与另一分配比例合计校验';
COMMENT ON COLUMN salesperson.user_id IS '可选关联的系统用户 ID（逻辑关联），同类档案全表唯一，可与一份代理档案绑定同一账号';
COMMENT ON COLUMN salesperson.remark IS '档案备注，纯文本，最多 1000 字符';
COMMENT ON COLUMN salesperson.version IS '档案统一版本，新增为 0，资料、状态、三个比例、代理关系或账号绑定变更时由应用校验并递增';

CREATE TABLE team_profile_change (
    id              bigint NOT NULL PRIMARY KEY,
    gmt_create      timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified    timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user     bigint,
    update_user     bigint,
    is_deleted      boolean DEFAULT false NOT NULL,
    profile_type    varchar(16) NOT NULL,
    profile_id      bigint NOT NULL,
    profile_version bigint NOT NULL,
    action          varchar(16) NOT NULL,
    request_id      uuid NOT NULL,
    before_data     jsonb,
    after_data      jsonb NOT NULL
);

CREATE UNIQUE INDEX uk_team_profile_change_profile_version
    ON team_profile_change (profile_type, profile_id, profile_version);

CREATE UNIQUE INDEX uk_team_profile_change_request
    ON team_profile_change (request_id);

ALTER TABLE team_profile_change
    ADD CONSTRAINT ck_team_profile_change_type CHECK (
        profile_type IN ('SALESPERSON', 'AGENT')
    );

ALTER TABLE team_profile_change
    ADD CONSTRAINT ck_team_profile_change_action CHECK (
        action IN ('CREATE', 'UPDATE', 'ENABLE', 'DISABLE')
    );

ALTER TABLE team_profile_change
    ADD CONSTRAINT ck_team_profile_change_before CHECK (
        (action = 'CREATE' AND profile_version = 0 AND before_data IS NULL)
        OR (action IN ('UPDATE', 'ENABLE', 'DISABLE') AND profile_version > 0
            AND before_data IS NOT NULL AND jsonb_typeof(before_data) = 'object')
    );

ALTER TABLE team_profile_change
    ADD CONSTRAINT ck_team_profile_change_after CHECK (
        jsonb_typeof(after_data) = 'object'
    );

COMMENT ON TABLE team_profile_change IS '销售员与代理档案变更记录，每次成功写入一条，仅新增和查询，不随来源档案或账号删除';

COMMENT ON COLUMN team_profile_change.id IS '主键';
COMMENT ON COLUMN team_profile_change.gmt_create IS '创建时间';
COMMENT ON COLUMN team_profile_change.gmt_modified IS '更新时间';
COMMENT ON COLUMN team_profile_change.create_user IS '创建者';
COMMENT ON COLUMN team_profile_change.update_user IS '更新者';
COMMENT ON COLUMN team_profile_change.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN team_profile_change.profile_type IS '档案类型：SALESPERSON=销售员，AGENT=代理';
COMMENT ON COLUMN team_profile_change.profile_id IS '对应类型的业务档案 ID（逻辑关联），不使用系统用户 ID 代替';
COMMENT ON COLUMN team_profile_change.profile_version IS '本次写入成功后的档案版本，同一档案每个版本仅一条记录，按版本倒序查询历史';
COMMENT ON COLUMN team_profile_change.action IS '操作类型：CREATE=新增，UPDATE=编辑（含比例及关系变更），ENABLE=启用，DISABLE=停用';
COMMENT ON COLUMN team_profile_change.request_id IS '一次写操作的稳定 UUID，同次重试复用，全表唯一，应用结合操作人及内容判断是否为同一次请求';
COMMENT ON COLUMN team_profile_change.before_data IS '变更前业务字段快照，新增时为空；由服务端明确类型的快照模型生成，不含认证信息';
COMMENT ON COLUMN team_profile_change.after_data IS '变更后业务字段快照，包含完整关系及比例配置；查询时按字段权限裁剪，禁止原样返回存储 JSON';

COMMIT;
