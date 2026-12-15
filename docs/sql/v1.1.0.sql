-- v1.1.0 在 v1.0.0 基础上新增 27 张 ERP 业务表，包含 F0 调整及 integer 版本字段。
-- 仅在 public 中这 27 张表均不存在时整份执行。遇到重名等错误时整个事务回滚。
-- 不含删除、历史数据、菜单或权限初始化。执行后无需再运行 F0 或版本迁移脚本。
BEGIN;

SET LOCAL search_path TO public;

-- 商品管理（11 张）
CREATE TABLE product_category (
    id           bigint NOT NULL PRIMARY KEY,
    gmt_create   timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user  bigint,
    update_user  bigint,
    is_deleted   boolean DEFAULT false NOT NULL,
    parent_id    bigint DEFAULT 0 NOT NULL,
    code         varchar(64) NOT NULL,
    name         varchar(128) NOT NULL,
    sort_order   integer DEFAULT 0 NOT NULL,
    remark       varchar(1000)
);

CREATE UNIQUE INDEX uk_product_category_code
    ON product_category (code);

CREATE UNIQUE INDEX uk_product_category_parent_name
    ON product_category (parent_id, name)
    WHERE is_deleted = false;

CREATE INDEX idx_product_category_parent_sort
    ON product_category (parent_id, sort_order, id)
    WHERE is_deleted = false;

ALTER TABLE product_category
    ADD CONSTRAINT ck_product_category_parent CHECK (
        parent_id >= 0 AND parent_id <> id
    );

COMMENT ON TABLE product_category IS '内部商品类目';

COMMENT ON COLUMN product_category.id IS '主键';
COMMENT ON COLUMN product_category.gmt_create IS '创建时间';
COMMENT ON COLUMN product_category.gmt_modified IS '更新时间';
COMMENT ON COLUMN product_category.create_user IS '创建者';
COMMENT ON COLUMN product_category.update_user IS '更新者';
COMMENT ON COLUMN product_category.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN product_category.parent_id IS '父类目 ID，顶级类目为 0（逻辑关联）';
COMMENT ON COLUMN product_category.code IS '类目编码，全表唯一，逻辑删除后不复用';
COMMENT ON COLUMN product_category.name IS '类目名称，未删除记录中同父级唯一';
COMMENT ON COLUMN product_category.sort_order IS '展示顺序，同值时按主键排序';
COMMENT ON COLUMN product_category.remark IS '类目备注';

CREATE TABLE product_unit (
    id             bigint NOT NULL PRIMARY KEY,
    gmt_create     timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified   timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user    bigint,
    update_user    bigint,
    is_deleted     boolean DEFAULT false NOT NULL,
    code           varchar(32) NOT NULL,
    name           varchar(32) NOT NULL,
    sort_order     integer DEFAULT 0 NOT NULL
);

CREATE UNIQUE INDEX uk_product_unit_code
    ON product_unit (code);

CREATE UNIQUE INDEX uk_product_unit_name
    ON product_unit (name)
    WHERE is_deleted = false;

CREATE INDEX idx_product_unit_sort
    ON product_unit (sort_order, id)
    WHERE is_deleted = false;

COMMENT ON TABLE product_unit IS '商品计量单位，供 SKU 数量和数值规格使用，不提供单位换算';

COMMENT ON COLUMN product_unit.id IS '主键';
COMMENT ON COLUMN product_unit.gmt_create IS '创建时间';
COMMENT ON COLUMN product_unit.gmt_modified IS '更新时间';
COMMENT ON COLUMN product_unit.create_user IS '创建者';
COMMENT ON COLUMN product_unit.update_user IS '更新者';
COMMENT ON COLUMN product_unit.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN product_unit.code IS '单位编码，全表唯一，逻辑删除后不复用';
COMMENT ON COLUMN product_unit.name IS '单位名称，例如件、张、米、mm，未删除记录中唯一';
COMMENT ON COLUMN product_unit.sort_order IS '展示顺序，同值时按主键排序';

CREATE TABLE product (
    id                        bigint NOT NULL PRIMARY KEY,
    gmt_create                timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified              timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user               bigint,
    update_user               bigint,
    is_deleted                boolean DEFAULT false NOT NULL,
    category_id               bigint NOT NULL,
    code                      varchar(64) NOT NULL,
    name                      varchar(256) NOT NULL,
    brand                     varchar(128),
    description               varchar(2048),
    status                    varchar(16) NOT NULL,
    sort_order                integer DEFAULT 0 NOT NULL,
    version                   integer DEFAULT 0 NOT NULL
);

CREATE UNIQUE INDEX uk_product_code
    ON product (code);

CREATE INDEX idx_product_category_sort
    ON product (category_id, sort_order, id)
    WHERE is_deleted = false;

CREATE INDEX idx_product_sort
    ON product (sort_order, id)
    WHERE is_deleted = false;

ALTER TABLE product
    ADD CONSTRAINT ck_product_status CHECK (
        status IN ('ENABLED', 'DISABLED')
    );

ALTER TABLE product
    ADD CONSTRAINT ck_product_version CHECK (
        version >= 0
    );

COMMENT ON TABLE product IS '内部商品档案，与官网商品独立维护';

COMMENT ON COLUMN product.id IS '主键';
COMMENT ON COLUMN product.gmt_create IS '创建时间';
COMMENT ON COLUMN product.gmt_modified IS '更新时间';
COMMENT ON COLUMN product.create_user IS '创建者';
COMMENT ON COLUMN product.update_user IS '更新者';
COMMENT ON COLUMN product.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN product.category_id IS '所属商品类目 ID（逻辑关联），允许任意层级的有效类目';
COMMENT ON COLUMN product.code IS '商品编码，全表唯一，逻辑删除后不复用';
COMMENT ON COLUMN product.name IS '商品名称';
COMMENT ON COLUMN product.brand IS '品牌名称';
COMMENT ON COLUMN product.description IS '商品简要说明，纯文本';
COMMENT ON COLUMN product.status IS '商品状态：ENABLED=启用，DISABLED=停用';
COMMENT ON COLUMN product.sort_order IS '展示顺序，同值时按主键排序';
COMMENT ON COLUMN product.version IS '商品统一版本，商品、图片、规格、SKU 及影响展示的共享资料更新时由应用在同一事务中递增，一次操作每款商品只加 1';

CREATE TABLE product_image (
    id            bigint NOT NULL PRIMARY KEY,
    gmt_create    timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified  timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user   bigint,
    update_user   bigint,
    is_deleted    boolean DEFAULT false NOT NULL,
    image_type    varchar(16) NOT NULL,
    owner_id      bigint NOT NULL,
    attachment_id bigint NOT NULL,
    is_cover      boolean DEFAULT false NOT NULL,
    sort_order    integer DEFAULT 0 NOT NULL
);

CREATE UNIQUE INDEX uk_product_image_owner_attachment
    ON product_image (image_type, owner_id, attachment_id)
    WHERE is_deleted = false;

CREATE UNIQUE INDEX uk_product_image_owner_cover
    ON product_image (image_type, owner_id)
    WHERE is_deleted = false AND is_cover = true;

CREATE INDEX idx_product_image_owner_sort
    ON product_image (image_type, owner_id, sort_order, id)
    WHERE is_deleted = false;

CREATE INDEX idx_product_image_attachment
    ON product_image (attachment_id)
    WHERE is_deleted = false;

ALTER TABLE product_image
    ADD CONSTRAINT ck_product_image_type CHECK (
        image_type IN ('PRODUCT', 'SKU')
    );

COMMENT ON TABLE product_image IS '商品与 SKU 共用的图片关联表，按归属分别维护图片和主图';

COMMENT ON COLUMN product_image.id IS '主键';
COMMENT ON COLUMN product_image.gmt_create IS '创建时间';
COMMENT ON COLUMN product_image.gmt_modified IS '更新时间';
COMMENT ON COLUMN product_image.create_user IS '创建者';
COMMENT ON COLUMN product_image.update_user IS '更新者';
COMMENT ON COLUMN product_image.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN product_image.image_type IS '图片类型：PRODUCT=商品图片，SKU=该 SKU 自身图片';
COMMENT ON COLUMN product_image.owner_id IS '图片归属 ID（逻辑关联），PRODUCT 存商品 ID，SKU 存 SKU ID';
COMMENT ON COLUMN product_image.attachment_id IS '图片附件 ID（逻辑关联），同一归属内未删除记录唯一，移除关联时保留附件对象';
COMMENT ON COLUMN product_image.is_cover IS '是否该商品或 SKU 的主图，每个归属最多一张有效主图，切换时先解除旧主图标记';
COMMENT ON COLUMN product_image.sort_order IS '图片展示顺序，按目标列表顺序保存，同值时按主键排序';

CREATE TABLE product_spec (
    id           bigint NOT NULL PRIMARY KEY,
    gmt_create   timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user  bigint,
    update_user  bigint,
    is_deleted   boolean DEFAULT false NOT NULL,
    product_id   bigint NOT NULL,
    name         varchar(64) NOT NULL,
    value_type   varchar(16) NOT NULL,
    unit_id      bigint,
    sort_order   integer DEFAULT 0 NOT NULL
);

CREATE UNIQUE INDEX uk_product_spec_product_name
    ON product_spec (product_id, name)
    WHERE is_deleted = false;

CREATE INDEX idx_product_spec_product_sort
    ON product_spec (product_id, sort_order, id)
    WHERE is_deleted = false;

CREATE INDEX idx_product_spec_unit
    ON product_spec (unit_id)
    WHERE is_deleted = false AND unit_id IS NOT NULL;

ALTER TABLE product_spec
    ADD CONSTRAINT ck_product_spec_value_type CHECK (
        value_type IN ('TEXT', 'NUMBER')
    );

ALTER TABLE product_spec
    ADD CONSTRAINT ck_product_spec_unit CHECK (
        value_type = 'NUMBER' OR unit_id IS NULL
    );

COMMENT ON TABLE product_spec IS '商品规格维度，按商品定义';

COMMENT ON COLUMN product_spec.id IS '主键';
COMMENT ON COLUMN product_spec.gmt_create IS '创建时间';
COMMENT ON COLUMN product_spec.gmt_modified IS '更新时间';
COMMENT ON COLUMN product_spec.create_user IS '创建者';
COMMENT ON COLUMN product_spec.update_user IS '更新者';
COMMENT ON COLUMN product_spec.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN product_spec.product_id IS '所属商品 ID（逻辑关联）';
COMMENT ON COLUMN product_spec.name IS '规格维度名称，未删除记录中同一商品内唯一';
COMMENT ON COLUMN product_spec.value_type IS '规格值类型：TEXT=文本，NUMBER=数值';
COMMENT ON COLUMN product_spec.unit_id IS '数值规格计量单位 ID（逻辑关联），可为空，文本规格必须为空';
COMMENT ON COLUMN product_spec.sort_order IS '规格显示顺序，不参与 SKU 组合标识计算';

CREATE TABLE product_spec_value (
    id               bigint NOT NULL PRIMARY KEY,
    gmt_create       timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified     timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user      bigint,
    update_user      bigint,
    is_deleted       boolean DEFAULT false NOT NULL,
    spec_id          bigint NOT NULL,
    text_value       varchar(128),
    number_value     numeric(20,6),
    normalized_value varchar(128) NOT NULL,
    sort_order       integer DEFAULT 0 NOT NULL
);

CREATE UNIQUE INDEX uk_product_spec_value_spec_normalized
    ON product_spec_value (spec_id, normalized_value)
    WHERE is_deleted = false;

CREATE INDEX idx_product_spec_value_spec_sort
    ON product_spec_value (spec_id, sort_order, id)
    WHERE is_deleted = false;

CREATE INDEX idx_product_spec_value_spec_number
    ON product_spec_value (spec_id, number_value, id)
    WHERE is_deleted = false AND number_value IS NOT NULL;

ALTER TABLE product_spec_value
    ADD CONSTRAINT ck_product_spec_value_value CHECK (
        (text_value IS NOT NULL AND number_value IS NULL)
        OR (text_value IS NULL AND number_value IS NOT NULL)
    );

COMMENT ON TABLE product_spec_value IS '商品规格候选值，文本或数值与所属维度类型的一致性由应用校验';

COMMENT ON COLUMN product_spec_value.id IS '主键';
COMMENT ON COLUMN product_spec_value.gmt_create IS '创建时间';
COMMENT ON COLUMN product_spec_value.gmt_modified IS '更新时间';
COMMENT ON COLUMN product_spec_value.create_user IS '创建者';
COMMENT ON COLUMN product_spec_value.update_user IS '更新者';
COMMENT ON COLUMN product_spec_value.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN product_spec_value.spec_id IS '所属规格维度 ID（逻辑关联）';
COMMENT ON COLUMN product_spec_value.text_value IS '文本候选值，去除首尾空白，与数值候选值必须且只能填写一个';
COMMENT ON COLUMN product_spec_value.number_value IS '数值候选值，使用所属维度的单位，与文本候选值必须且只能填写一个';
COMMENT ON COLUMN product_spec_value.normalized_value IS '服务端生成的去重值，文本去除首尾空白，数值按等价规则去除无效尾零';
COMMENT ON COLUMN product_spec_value.sort_order IS '候选值展示顺序，同值时按主键排序';

CREATE TABLE product_sku (
    id                       bigint NOT NULL PRIMARY KEY,
    gmt_create               timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified             timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user              bigint,
    update_user              bigint,
    is_deleted               boolean DEFAULT false NOT NULL,
    product_id               bigint NOT NULL,
    code                     varchar(64) NOT NULL,
    model                    varchar(128),
    unit_id                  bigint NOT NULL,
    quantity_scale           integer DEFAULT 0 NOT NULL,
    reference_purchase_price numeric(20,6),
    reference_purchase_currency varchar(3),
    reference_sale_price     numeric(20,6),
    reference_sale_currency   varchar(3),
    stock_quantity           numeric(20,6) DEFAULT 0 NOT NULL,
    specification_key        varchar(64) NOT NULL,
    status                   varchar(16) NOT NULL,
    sort_order               integer DEFAULT 0 NOT NULL,
    version                  integer DEFAULT 0 NOT NULL
);

CREATE UNIQUE INDEX uk_product_sku_code
    ON product_sku (code);

CREATE UNIQUE INDEX uk_product_sku_product_specification
    ON product_sku (product_id, specification_key)
    WHERE is_deleted = false;

CREATE INDEX idx_product_sku_product_sort
    ON product_sku (product_id, sort_order, id)
    WHERE is_deleted = false;

CREATE INDEX idx_product_sku_sort
    ON product_sku (sort_order, id)
    WHERE is_deleted = false;

CREATE INDEX idx_product_sku_unit
    ON product_sku (unit_id)
    WHERE is_deleted = false;

ALTER TABLE product_sku
    ADD CONSTRAINT ck_product_sku_quantity_scale CHECK (
        quantity_scale BETWEEN 0 AND 6
    );

ALTER TABLE product_sku
    ADD CONSTRAINT ck_product_sku_reference_purchase_price CHECK (
        reference_purchase_price >= 0
    );

ALTER TABLE product_sku
    ADD CONSTRAINT ck_product_sku_reference_sale_price CHECK (
        reference_sale_price >= 0
    );

ALTER TABLE product_sku
    ADD CONSTRAINT ck_product_sku_reference_purchase_currency CHECK (
        (reference_purchase_price IS NULL AND reference_purchase_currency IS NULL)
        OR (reference_purchase_price IS NOT NULL AND reference_purchase_currency IS NOT NULL
            AND reference_purchase_currency IN ('CNY', 'TWD'))
    );

ALTER TABLE product_sku
    ADD CONSTRAINT ck_product_sku_reference_sale_currency CHECK (
        (reference_sale_price IS NULL AND reference_sale_currency IS NULL)
        OR (reference_sale_price IS NOT NULL AND reference_sale_currency IS NOT NULL
            AND reference_sale_currency IN ('CNY', 'TWD'))
    );

ALTER TABLE product_sku
    ADD CONSTRAINT ck_product_sku_stock_quantity CHECK (
        stock_quantity >= 0
    );

ALTER TABLE product_sku
    ADD CONSTRAINT ck_product_sku_specification_key CHECK (
        specification_key ~ '^[0-9a-f]{64}$'
    );

ALTER TABLE product_sku
    ADD CONSTRAINT ck_product_sku_status CHECK (
        status IN ('ENABLED', 'DISABLED')
    );

ALTER TABLE product_sku
    ADD CONSTRAINT ck_product_sku_version CHECK (
        version >= 0
    );

COMMENT ON TABLE product_sku IS '内部商品 SKU，库存为人工维护的当前数量，不自动增减或预占';

COMMENT ON COLUMN product_sku.id IS '主键';
COMMENT ON COLUMN product_sku.gmt_create IS '创建时间';
COMMENT ON COLUMN product_sku.gmt_modified IS '更新时间';
COMMENT ON COLUMN product_sku.create_user IS '创建者';
COMMENT ON COLUMN product_sku.update_user IS '更新者';
COMMENT ON COLUMN product_sku.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN product_sku.product_id IS '所属商品 ID（逻辑关联），创建后不直接修改';
COMMENT ON COLUMN product_sku.code IS 'SKU 货号，全表唯一，逻辑删除后不复用';
COMMENT ON COLUMN product_sku.model IS '厂家型号等型号信息';
COMMENT ON COLUMN product_sku.unit_id IS '基本计量单位 ID（逻辑关联），库存及后续单据数量使用此单位';
COMMENT ON COLUMN product_sku.quantity_scale IS '该 SKU 允许的数量小数位数，范围 0～6，0 表示只允许整数';
COMMENT ON COLUMN product_sku.reference_purchase_price IS '参考采购价，非负，与采购币种成对填写或成对为空，0 表示零价';
COMMENT ON COLUMN product_sku.reference_purchase_currency IS '参考采购价币种，仅 CNY=人民币、TWD=新台币，无默认值，可与售价币种不同';
COMMENT ON COLUMN product_sku.reference_sale_price IS '参考售价，非负，与售价币种成对填写或成对为空，0 表示零价';
COMMENT ON COLUMN product_sku.reference_sale_currency IS '参考售价币种，仅 CNY=人民币、TWD=新台币，无默认值，可与采购币种不同';
COMMENT ON COLUMN product_sku.stock_quantity IS '当前人工库存数量，非负，由应用按 SKU 的 quantity_scale 校验，通过独立操作设置绝对值';
COMMENT ON COLUMN product_sku.specification_key IS '服务端对按规格 ID 排序的规格 ID 与候选值 ID 列表规范化后计算的 SHA-256 小写十六进制摘要，无规格使用空列表';
COMMENT ON COLUMN product_sku.status IS 'SKU 状态：ENABLED=启用，DISABLED=停用，停用仍占用规格组合';
COMMENT ON COLUMN product_sku.sort_order IS '展示顺序，同值时按主键排序';
COMMENT ON COLUMN product_sku.version IS 'SKU 资料、状态及库存操作共用的行版本，由应用校验并递增，同时递增所属商品统一版本，不作为快照唯一键';

CREATE TABLE product_sku_spec_value (
    id            bigint NOT NULL PRIMARY KEY,
    gmt_create    timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified  timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user   bigint,
    update_user   bigint,
    is_deleted    boolean DEFAULT false NOT NULL,
    sku_id        bigint NOT NULL,
    spec_id       bigint NOT NULL,
    spec_value_id bigint NOT NULL
);

CREATE UNIQUE INDEX uk_product_sku_spec_value_sku_spec
    ON product_sku_spec_value (sku_id, spec_id)
    WHERE is_deleted = false;

CREATE INDEX idx_product_sku_spec_value_value_sku
    ON product_sku_spec_value (spec_value_id, sku_id)
    WHERE is_deleted = false;

CREATE INDEX idx_product_sku_spec_value_spec
    ON product_sku_spec_value (spec_id)
    WHERE is_deleted = false;

COMMENT ON TABLE product_sku_spec_value IS 'SKU 规格选择关系，商品归属和维度选择完整性由应用事务保证';

COMMENT ON COLUMN product_sku_spec_value.id IS '主键';
COMMENT ON COLUMN product_sku_spec_value.gmt_create IS '创建时间';
COMMENT ON COLUMN product_sku_spec_value.gmt_modified IS '更新时间';
COMMENT ON COLUMN product_sku_spec_value.create_user IS '创建者';
COMMENT ON COLUMN product_sku_spec_value.update_user IS '更新者';
COMMENT ON COLUMN product_sku_spec_value.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN product_sku_spec_value.sku_id IS 'SKU ID（逻辑关联）';
COMMENT ON COLUMN product_sku_spec_value.spec_id IS '规格维度 ID（逻辑关联），未删除记录中同一 SKU 的每个维度只选一个值';
COMMENT ON COLUMN product_sku_spec_value.spec_value_id IS '规格候选值 ID（逻辑关联），必须属于所选维度且与 SKU 属于同一商品';

CREATE TABLE product_snapshot (
    id                        bigint NOT NULL PRIMARY KEY,
    gmt_create                timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified              timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user               bigint,
    update_user               bigint,
    is_deleted                boolean DEFAULT false NOT NULL,
    source_product_id         bigint NOT NULL,
    source_sku_id             bigint NOT NULL,
    version                   integer NOT NULL,
    source_sku_version        integer NOT NULL,
    product_code              varchar(64) NOT NULL,
    sku_code                  varchar(64) NOT NULL,
    product_name              varchar(256) NOT NULL,
    brand                     varchar(128),
    model                     varchar(128),
    description               varchar(2048),
    category_code             varchar(64) NOT NULL,
    category_name             varchar(128) NOT NULL,
    category_path             text NOT NULL,
    unit_code                 varchar(32) NOT NULL,
    unit_name                 varchar(32) NOT NULL,
    quantity_scale            integer NOT NULL,
    specification_text        text NOT NULL
);

CREATE UNIQUE INDEX uk_product_snapshot_sku_version
    ON product_snapshot (source_sku_id, version);

CREATE INDEX idx_product_snapshot_product_version
    ON product_snapshot (source_product_id, version, id);

ALTER TABLE product_snapshot
    ADD CONSTRAINT ck_product_snapshot_version CHECK (
        version >= 0
    );

ALTER TABLE product_snapshot
    ADD CONSTRAINT ck_product_snapshot_source_sku_version CHECK (
        source_sku_version >= 0
    );

ALTER TABLE product_snapshot
    ADD CONSTRAINT ck_product_snapshot_quantity_scale CHECK (
        quantity_scale BETWEEN 0 AND 6
    );

ALTER TABLE product_snapshot
    ADD CONSTRAINT ck_product_snapshot_not_deleted CHECK (
        is_deleted = false
    );

COMMENT ON TABLE product_snapshot IS 'SKU 商品版本快照，同一 SKU 与商品版本全表唯一，仅新增和查询，不随来源主档删除';

COMMENT ON COLUMN product_snapshot.id IS '主键';
COMMENT ON COLUMN product_snapshot.gmt_create IS '创建时间';
COMMENT ON COLUMN product_snapshot.gmt_modified IS '更新时间';
COMMENT ON COLUMN product_snapshot.create_user IS '创建者';
COMMENT ON COLUMN product_snapshot.update_user IS '更新者';
COMMENT ON COLUMN product_snapshot.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN product_snapshot.source_product_id IS '来源商品 ID，仅用于追溯，不依赖来源记录存在';
COMMENT ON COLUMN product_snapshot.source_sku_id IS '来源 SKU ID，仅用于追溯，与商品版本组成快照唯一键';
COMMENT ON COLUMN product_snapshot.version IS '生成时的商品统一版本，由服务端显式写入，创建后不变，不作为快照行版本递增';
COMMENT ON COLUMN product_snapshot.source_sku_version IS '生成时的来源 SKU 行版本，仅辅助追溯，不参与快照唯一键';
COMMENT ON COLUMN product_snapshot.product_code IS '快照生成时的商品编码';
COMMENT ON COLUMN product_snapshot.sku_code IS '快照生成时的 SKU 编码';
COMMENT ON COLUMN product_snapshot.product_name IS '快照生成时的商品名称';
COMMENT ON COLUMN product_snapshot.brand IS '快照生成时的品牌名称';
COMMENT ON COLUMN product_snapshot.model IS '快照生成时的 SKU 型号';
COMMENT ON COLUMN product_snapshot.description IS '快照生成时的商品简要说明，纯文本';
COMMENT ON COLUMN product_snapshot.category_code IS '快照生成时的类目编码';
COMMENT ON COLUMN product_snapshot.category_name IS '快照生成时的类目名称';
COMMENT ON COLUMN product_snapshot.category_path IS '快照生成时的完整类目名称路径';
COMMENT ON COLUMN product_snapshot.unit_code IS '快照生成时的 SKU 基本计量单位编码';
COMMENT ON COLUMN product_snapshot.unit_name IS '快照生成时的 SKU 基本计量单位名称';
COMMENT ON COLUMN product_snapshot.quantity_scale IS '快照生成时从来源 SKU 复制的数量小数位数，范围 0～6';
COMMENT ON COLUMN product_snapshot.specification_text IS '快照生成时按显示顺序生成的规格摘要，无规格时为空字符串';

CREATE TABLE product_snapshot_spec (
    id                   bigint NOT NULL PRIMARY KEY,
    gmt_create           timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified         timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user          bigint,
    update_user          bigint,
    is_deleted           boolean DEFAULT false NOT NULL,
    snapshot_id          bigint NOT NULL,
    source_spec_id       bigint NOT NULL,
    source_spec_value_id bigint NOT NULL,
    spec_name            varchar(64) NOT NULL,
    value_type           varchar(16) NOT NULL,
    text_value           varchar(128),
    number_value         numeric(20,6),
    unit_code            varchar(32),
    unit_name            varchar(32),
    sort_order           integer NOT NULL
);

CREATE UNIQUE INDEX uk_product_snapshot_spec_snapshot_spec
    ON product_snapshot_spec (snapshot_id, source_spec_id);

CREATE INDEX idx_product_snapshot_spec_snapshot_sort
    ON product_snapshot_spec (snapshot_id, sort_order, id);

ALTER TABLE product_snapshot_spec
    ADD CONSTRAINT ck_product_snapshot_spec_value CHECK (
        (value_type = 'TEXT' AND text_value IS NOT NULL AND number_value IS NULL)
        OR (value_type = 'NUMBER' AND text_value IS NULL AND number_value IS NOT NULL)
    );

ALTER TABLE product_snapshot_spec
    ADD CONSTRAINT ck_product_snapshot_spec_text_unit CHECK (
        value_type = 'NUMBER' OR unit_code IS NULL
    );

ALTER TABLE product_snapshot_spec
    ADD CONSTRAINT ck_product_snapshot_spec_unit_pair CHECK (
        (unit_code IS NULL AND unit_name IS NULL)
        OR (unit_code IS NOT NULL AND unit_name IS NOT NULL)
    );

ALTER TABLE product_snapshot_spec
    ADD CONSTRAINT ck_product_snapshot_spec_not_deleted CHECK (
        is_deleted = false
    );

COMMENT ON TABLE product_snapshot_spec IS '商品快照规格明细，完整复制当时的名称、选中值和单位，仅新增和查询，不动态读取来源主档';

COMMENT ON COLUMN product_snapshot_spec.id IS '主键';
COMMENT ON COLUMN product_snapshot_spec.gmt_create IS '创建时间';
COMMENT ON COLUMN product_snapshot_spec.gmt_modified IS '更新时间';
COMMENT ON COLUMN product_snapshot_spec.create_user IS '创建者';
COMMENT ON COLUMN product_snapshot_spec.update_user IS '更新者';
COMMENT ON COLUMN product_snapshot_spec.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN product_snapshot_spec.snapshot_id IS '所属商品快照 ID（逻辑关联），与快照主记录在同一事务中完整新增';
COMMENT ON COLUMN product_snapshot_spec.source_spec_id IS '来源规格维度 ID，仅用于追溯，同一快照内唯一';
COMMENT ON COLUMN product_snapshot_spec.source_spec_value_id IS '来源规格候选值 ID，仅用于追溯，不依赖来源记录存在';
COMMENT ON COLUMN product_snapshot_spec.spec_name IS '快照生成时的规格维度名称';
COMMENT ON COLUMN product_snapshot_spec.value_type IS '快照规格值类型：TEXT=文本，NUMBER=数值';
COMMENT ON COLUMN product_snapshot_spec.text_value IS '快照文本值，仅文本类型填写，与数值必须且只能填写一个';
COMMENT ON COLUMN product_snapshot_spec.number_value IS '快照数值，仅数值类型填写，使用快照保存的规格单位';
COMMENT ON COLUMN product_snapshot_spec.unit_code IS '快照数值规格的单位编码，文本类型必须为空，与单位名称成对填写';
COMMENT ON COLUMN product_snapshot_spec.unit_name IS '快照数值规格的单位名称，文本类型必须为空，与单位编码成对填写';
COMMENT ON COLUMN product_snapshot_spec.sort_order IS '快照生成时的显示顺序，同值时按主键排序';

CREATE TABLE product_snapshot_image (
    id              bigint NOT NULL PRIMARY KEY,
    gmt_create      timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified    timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user     bigint,
    update_user     bigint,
    is_deleted      boolean DEFAULT false NOT NULL,
    snapshot_id     bigint NOT NULL,
    image_source    varchar(16) NOT NULL,
    source_image_id bigint NOT NULL,
    attachment_id   bigint NOT NULL,
    is_cover        boolean NOT NULL,
    sort_order      integer NOT NULL
);

CREATE UNIQUE INDEX uk_product_snapshot_image_snapshot_attachment
    ON product_snapshot_image (snapshot_id, image_source, attachment_id);

CREATE UNIQUE INDEX uk_product_snapshot_image_snapshot_cover
    ON product_snapshot_image (snapshot_id, image_source)
    WHERE is_cover = true;

CREATE INDEX idx_product_snapshot_image_snapshot_sort
    ON product_snapshot_image (snapshot_id, image_source, sort_order, id);

CREATE INDEX idx_product_snapshot_image_attachment
    ON product_snapshot_image (attachment_id);

ALTER TABLE product_snapshot_image
    ADD CONSTRAINT ck_product_snapshot_image_source CHECK (
        image_source IN ('PRODUCT', 'SKU')
    );

ALTER TABLE product_snapshot_image
    ADD CONSTRAINT ck_product_snapshot_image_not_deleted CHECK (
        is_deleted = false
    );

COMMENT ON TABLE product_snapshot_image IS '商品快照图片明细，按 PRODUCT / SKU 分别保留当时图片、主图和顺序，仅新增和查询，不随来源图片删除';

COMMENT ON COLUMN product_snapshot_image.id IS '主键';
COMMENT ON COLUMN product_snapshot_image.gmt_create IS '创建时间';
COMMENT ON COLUMN product_snapshot_image.gmt_modified IS '更新时间';
COMMENT ON COLUMN product_snapshot_image.create_user IS '创建者';
COMMENT ON COLUMN product_snapshot_image.update_user IS '更新者';
COMMENT ON COLUMN product_snapshot_image.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN product_snapshot_image.snapshot_id IS '所属商品快照 ID（逻辑关联），与快照主表和规格明细在同一事务中完整新增';
COMMENT ON COLUMN product_snapshot_image.image_source IS '图片来源：PRODUCT=商品图片，SKU=该 SKU 自身图片，禁止将商品图回填为 SKU 图';
COMMENT ON COLUMN product_snapshot_image.source_image_id IS '统一图片表 product_image 的关联 ID，仅用于追溯，不依赖来源记录存在';
COMMENT ON COLUMN product_snapshot_image.attachment_id IS '快照生成时的图片附件 ID，同一快照及来源内唯一，附件记录及实际对象必须保留';
COMMENT ON COLUMN product_snapshot_image.is_cover IS '快照生成时是否主图，同一快照每个来源最多一张主图，非空组恰好一张由应用保证';
COMMENT ON COLUMN product_snapshot_image.sort_order IS '快照生成时按每个来源组的图片顺序连续赋值的展示顺序，同值时按主键排序';

-- 报价管理（4 张）
CREATE TABLE quotation (
    id                        bigint NOT NULL PRIMARY KEY,
    gmt_create                timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified              timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user               bigint,
    update_user               bigint,
    is_deleted                boolean DEFAULT false NOT NULL,
    quote_number              varchar(16) NOT NULL,
    number_date               date NOT NULL,
    daily_sequence            smallint NOT NULL,
    owner_user_id             bigint NOT NULL,
    title                     varchar(256) DEFAULT '报价单' NOT NULL,
    quoted_at                 timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    currency                  varchar(4) NOT NULL,
    order_generated           boolean DEFAULT false NOT NULL,
    version                   integer DEFAULT 0 NOT NULL,
    customer_name             varchar(256),
    contact_name              varchar(64),
    contact_phone             varchar(32),
    contact_email             varchar(256),
    shipping_address          varchar(512),
    remark                    varchar(1024),
    issuer_name               varchar(256) NOT NULL,
    issuer_contact            varchar(512),
    original_amount           numeric(20,6) NOT NULL,
    subtotal_amount           numeric(20,6) NOT NULL,
    discount_rate             numeric(5,2),
    discounted_amount         numeric(20,6),
    total_amount              numeric(20,6) NOT NULL
);

CREATE UNIQUE INDEX uk_quotation_quote_number
    ON quotation (quote_number);

CREATE UNIQUE INDEX uk_quotation_number_date_sequence
    ON quotation (number_date, daily_sequence);

CREATE INDEX idx_quotation_owner_quoted_at
    ON quotation (owner_user_id, quoted_at DESC, id DESC)
    WHERE is_deleted = false;

ALTER TABLE quotation
    ADD CONSTRAINT ck_quotation_daily_sequence CHECK (
        daily_sequence BETWEEN 1 AND 999
    );

ALTER TABLE quotation
    ADD CONSTRAINT ck_quotation_currency CHECK (
        currency IN ('CNY', 'TWD')
    );

ALTER TABLE quotation
    ADD CONSTRAINT ck_quotation_version CHECK (
        version >= 0
    );

ALTER TABLE quotation
    ADD CONSTRAINT ck_quotation_amounts CHECK (
        original_amount >= 0 AND original_amount <> 'NaN'
        AND subtotal_amount BETWEEN 0 AND original_amount
        AND total_amount BETWEEN 0 AND subtotal_amount
    );

ALTER TABLE quotation
    ADD CONSTRAINT ck_quotation_discount CHECK (
        (discount_rate IS NULL OR discounted_amount IS NULL)
        AND (discount_rate IS NULL OR discount_rate BETWEEN 0 AND 100)
        AND (discounted_amount IS NULL OR discounted_amount BETWEEN 0 AND subtotal_amount)
    );

COMMENT ON TABLE quotation IS '正式报价单，保存客户、开单方及计价结果作为历史记录';

COMMENT ON COLUMN quotation.id IS '主键';
COMMENT ON COLUMN quotation.gmt_create IS '创建时间';
COMMENT ON COLUMN quotation.gmt_modified IS '更新时间';
COMMENT ON COLUMN quotation.create_user IS '创建者';
COMMENT ON COLUMN quotation.update_user IS '更新者';
COMMENT ON COLUMN quotation.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN quotation.quote_number IS '正式报价单号，全表唯一，逻辑删除后不复用';
COMMENT ON COLUMN quotation.number_date IS '正式保存时按台北时区取得的编号日期';
COMMENT ON COLUMN quotation.daily_sequence IS '同一编号日的流水号，两种币种共用 1～999';
COMMENT ON COLUMN quotation.owner_user_id IS '报价所属系统用户 ID，由登录身份写入';
COMMENT ON COLUMN quotation.title IS '报价标题，默认报价单';
COMMENT ON COLUMN quotation.quoted_at IS '报价业务时间，可由用户指定';
COMMENT ON COLUMN quotation.currency IS '全单售价币种：CNY=人民币，TWD=新台币';
COMMENT ON COLUMN quotation.order_generated IS '是否已生成订单';
COMMENT ON COLUMN quotation.version IS '报价版本，由应用在修改、删除及转单时递增';
COMMENT ON COLUMN quotation.customer_name IS '本单客户名称';
COMMENT ON COLUMN quotation.contact_name IS '本单客户联系人';
COMMENT ON COLUMN quotation.contact_phone IS '本单客户联系电话';
COMMENT ON COLUMN quotation.contact_email IS '本单联系人电子邮件，预留字段';
COMMENT ON COLUMN quotation.shipping_address IS '本单收货地址';
COMMENT ON COLUMN quotation.remark IS '客户版可见的整单备注';
COMMENT ON COLUMN quotation.issuer_name IS '正式保存时的开单方展示名称';
COMMENT ON COLUMN quotation.issuer_contact IS '正式保存时的开单方展示联络资料';
COMMENT ON COLUMN quotation.original_amount IS '各行原价合计';
COMMENT ON COLUMN quotation.subtotal_amount IS '各行成交额合计，即整单优惠前金额';
COMMENT ON COLUMN quotation.discount_rate IS '整单应付比例，90 表示 9 折，与整单优惠后金额互斥';
COMMENT ON COLUMN quotation.discounted_amount IS '手填的整单优惠后金额，与整单折扣互斥';
COMMENT ON COLUMN quotation.total_amount IS '应用整单优惠后的最终报价金额';

CREATE TABLE quotation_item (
    id                bigint NOT NULL PRIMARY KEY,
    gmt_create        timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified      timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user       bigint,
    update_user       bigint,
    is_deleted        boolean DEFAULT false NOT NULL,
    quotation_id      bigint NOT NULL,
    snapshot_id       bigint NOT NULL,
    currency          varchar(4) NOT NULL,
    quantity          numeric(20,6) NOT NULL,
    unit_price        numeric(20,6) NOT NULL,
    original_amount   numeric(20,6) NOT NULL,
    discount_rate     numeric(5,2),
    discounted_amount numeric(20,6),
    line_amount       numeric(20,6) NOT NULL,
    remark            varchar(1024),
    sort_order        integer NOT NULL
);

CREATE INDEX idx_quotation_item_quotation_sort
    ON quotation_item (quotation_id, sort_order, id)
    WHERE is_deleted = false;

CREATE INDEX idx_quotation_item_snapshot
    ON quotation_item (snapshot_id);

ALTER TABLE quotation_item
    ADD CONSTRAINT ck_quotation_item_currency CHECK (
        currency IN ('CNY', 'TWD')
    );

ALTER TABLE quotation_item
    ADD CONSTRAINT ck_quotation_item_quantity CHECK (
        quantity > 0 AND quantity <> 'NaN'
    );

ALTER TABLE quotation_item
    ADD CONSTRAINT ck_quotation_item_unit_price CHECK (
        unit_price >= 0 AND unit_price <> 'NaN'
    );

ALTER TABLE quotation_item
    ADD CONSTRAINT ck_quotation_item_amounts CHECK (
        original_amount >= 0 AND original_amount <> 'NaN'
        AND line_amount BETWEEN 0 AND original_amount
    );

ALTER TABLE quotation_item
    ADD CONSTRAINT ck_quotation_item_discount CHECK (
        (discount_rate IS NULL OR discounted_amount IS NULL)
        AND (discount_rate IS NULL OR discount_rate BETWEEN 0 AND 100)
        AND (discounted_amount IS NULL OR discounted_amount BETWEEN 0 AND original_amount)
    );

ALTER TABLE quotation_item
    ADD CONSTRAINT ck_quotation_item_sort_order CHECK (
        sort_order >= 0
    );

COMMENT ON TABLE quotation_item IS '正式报价商品明细，使用商品快照和保存时的成交数据';

COMMENT ON COLUMN quotation_item.id IS '主键';
COMMENT ON COLUMN quotation_item.gmt_create IS '创建时间';
COMMENT ON COLUMN quotation_item.gmt_modified IS '更新时间';
COMMENT ON COLUMN quotation_item.create_user IS '创建者';
COMMENT ON COLUMN quotation_item.update_user IS '更新者';
COMMENT ON COLUMN quotation_item.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN quotation_item.quotation_id IS '所属报价单 ID（逻辑关联）';
COMMENT ON COLUMN quotation_item.snapshot_id IS '商品快照 ID（逻辑关联），来源 SKU 通过快照追溯';
COMMENT ON COLUMN quotation_item.currency IS '保存时的 SKU 售价币种，须与报价主表一致';
COMMENT ON COLUMN quotation_item.quantity IS '报价数量，大于 0，由应用按当时 SKU 的数量精度校验';
COMMENT ON COLUMN quotation_item.unit_price IS '正式保存时的 SKU 参考售价';
COMMENT ON COLUMN quotation_item.original_amount IS '单价乘以数量后四舍五入至两位小数的行原价';
COMMENT ON COLUMN quotation_item.discount_rate IS '行应付比例，90 表示 9 折，与行优惠后金额互斥';
COMMENT ON COLUMN quotation_item.discounted_amount IS '手填的整行优惠后金额，与行折扣互斥';
COMMENT ON COLUMN quotation_item.line_amount IS '应用行优惠后的整行成交额';
COMMENT ON COLUMN quotation_item.remark IS '客户版可见的商品行备注';
COMMENT ON COLUMN quotation_item.sort_order IS '商品行展示顺序，同值时按主键排序';

CREATE TABLE quotation_template (
    id            bigint NOT NULL PRIMARY KEY,
    gmt_create    timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified  timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user   bigint,
    update_user   bigint,
    is_deleted    boolean DEFAULT false NOT NULL,
    name          varchar(128) NOT NULL,
    title         varchar(256) NOT NULL,
    scope         varchar(8) NOT NULL,
    owner_user_id bigint NOT NULL,
    version       integer DEFAULT 0 NOT NULL,
    discount_rate numeric(5,2),
    remark        varchar(1024)
);

CREATE INDEX idx_quotation_template_scope_modified
    ON quotation_template (scope, gmt_modified DESC, id DESC)
    WHERE is_deleted = false;

CREATE INDEX idx_quotation_template_scope_owner_modified
    ON quotation_template (scope, owner_user_id, gmt_modified DESC, id DESC)
    WHERE is_deleted = false;

ALTER TABLE quotation_template
    ADD CONSTRAINT ck_quotation_template_scope CHECK (
        scope IN ('PERSONAL', 'PUBLIC')
    );

ALTER TABLE quotation_template
    ADD CONSTRAINT ck_quotation_template_version CHECK (
        version >= 0
    );

ALTER TABLE quotation_template
    ADD CONSTRAINT ck_quotation_template_discount_rate CHECK (
        discount_rate BETWEEN 0 AND 100
    );

COMMENT ON TABLE quotation_template IS '个人或公共报价模板，保存 SKU 组合及整单折扣';

COMMENT ON COLUMN quotation_template.id IS '主键';
COMMENT ON COLUMN quotation_template.gmt_create IS '创建时间';
COMMENT ON COLUMN quotation_template.gmt_modified IS '更新时间';
COMMENT ON COLUMN quotation_template.create_user IS '创建者';
COMMENT ON COLUMN quotation_template.update_user IS '更新者';
COMMENT ON COLUMN quotation_template.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN quotation_template.name IS '模板名称';
COMMENT ON COLUMN quotation_template.title IS '套用模板时填入报价表单的标题';
COMMENT ON COLUMN quotation_template.scope IS '模板范围：PERSONAL=个人，PUBLIC=公共';
COMMENT ON COLUMN quotation_template.owner_user_id IS '个人模板所有者或公共模板创建者的系统用户 ID';
COMMENT ON COLUMN quotation_template.version IS '模板版本，由应用在修改主表及明细时校验并递增';
COMMENT ON COLUMN quotation_template.discount_rate IS '可选的整单应付比例，90 表示 9 折';
COMMENT ON COLUMN quotation_template.remark IS '套用模板时填入报价表单的整单备注';

CREATE TABLE quotation_template_item (
    id            bigint NOT NULL PRIMARY KEY,
    gmt_create    timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified  timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user   bigint,
    update_user   bigint,
    is_deleted    boolean DEFAULT false NOT NULL,
    template_id   bigint NOT NULL,
    sku_id        bigint NOT NULL,
    sort_order    integer NOT NULL,
    discount_rate numeric(5,2),
    remark        varchar(1024)
);

CREATE UNIQUE INDEX uk_quotation_template_item_template_sort
    ON quotation_template_item (template_id, sort_order)
    WHERE is_deleted = false;

ALTER TABLE quotation_template_item
    ADD CONSTRAINT ck_quotation_template_item_sort_order CHECK (
        sort_order >= 0
    );

ALTER TABLE quotation_template_item
    ADD CONSTRAINT ck_quotation_template_item_discount_rate CHECK (
        discount_rate BETWEEN 0 AND 100
    );

COMMENT ON TABLE quotation_template_item IS '报价模板商品明细，同一 SKU 可在多个位置使用不同折扣';

COMMENT ON COLUMN quotation_template_item.id IS '主键';
COMMENT ON COLUMN quotation_template_item.gmt_create IS '创建时间';
COMMENT ON COLUMN quotation_template_item.gmt_modified IS '更新时间';
COMMENT ON COLUMN quotation_template_item.create_user IS '创建者';
COMMENT ON COLUMN quotation_template_item.update_user IS '更新者';
COMMENT ON COLUMN quotation_template_item.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN quotation_template_item.template_id IS '所属模板 ID（逻辑关联）';
COMMENT ON COLUMN quotation_template_item.sku_id IS '当前商品 SKU ID（逻辑关联），来源删除后仍保留用于定位和修复';
COMMENT ON COLUMN quotation_template_item.sort_order IS '商品行展示顺序，同一模板的有效明细位置唯一';
COMMENT ON COLUMN quotation_template_item.discount_rate IS '可选的行应付比例，90 表示 9 折';
COMMENT ON COLUMN quotation_template_item.remark IS '套用模板时填入对应商品行的备注';

-- 团队管理（3 张）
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
    version      integer DEFAULT 0 NOT NULL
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
    commission_rate             numeric(5,2) NOT NULL,
    agent_id                    bigint,
    agent_commission_share_rate numeric(5,2),
    agent_profit_share_rate     numeric(5,2),
    user_id                     bigint,
    remark                      varchar(1024),
    version                     integer DEFAULT 0 NOT NULL,
    base_salary                 numeric(20,2)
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

ALTER TABLE salesperson
    ADD CONSTRAINT ck_salesperson_base_salary CHECK (
        base_salary >= 0 AND base_salary <> 'NaN'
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
COMMENT ON COLUMN salesperson.version IS '档案统一版本，新增为 0，资料、工资、比例、代理关系、状态或账号绑定变更时递增';
COMMENT ON COLUMN salesperson.base_salary IS '基本工资（CNY），空表示未配置，显式 0 有效，不进入订单快照';

CREATE TABLE team_profile_change (
    id              bigint NOT NULL PRIMARY KEY,
    gmt_create      timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified    timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user     bigint,
    update_user     bigint,
    is_deleted      boolean DEFAULT false NOT NULL,
    profile_type    varchar(16) NOT NULL,
    profile_id      bigint NOT NULL,
    profile_version integer NOT NULL,
    action          varchar(16) NOT NULL,
    before_data     jsonb,
    after_data      jsonb NOT NULL,
    operator_role_code varchar(32)
);

CREATE UNIQUE INDEX uk_team_profile_change_profile_version
    ON team_profile_change (profile_type, profile_id, profile_version);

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
COMMENT ON COLUMN team_profile_change.before_data IS '变更前业务字段快照，新增时为空；由服务端明确类型的快照模型生成，不含认证信息';
COMMENT ON COLUMN team_profile_change.after_data IS '变更后业务快照，含关系、比例及销售员基本工资，按各自权限裁剪后返回';
COMMENT ON COLUMN team_profile_change.operator_role_code IS '操作时的当前角色编码，历史记录可能为空';


-- 订单与财务管理（9 张）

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
    version      integer DEFAULT 0 NOT NULL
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
    version      integer DEFAULT 0 NOT NULL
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
    order_number                varchar(32) NOT NULL,
    number_date                 date NOT NULL,
    daily_sequence              integer NOT NULL,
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
    customer_name               varchar(256),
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
    tax_amount                  numeric(20,2) DEFAULT 0 NOT NULL,
    version                     integer DEFAULT 0 NOT NULL,
    salesperson_version         integer,
    agent_version               integer,
    quotation_version           integer,
    create_role_code            varchar(32),
    request_id                  uuid,
    request_hash                varchar(64),
    status_before_cancel        varchar(32),
    cancel_reason               varchar(1024),
    cancelled_by                bigint,
    cancel_role_code            varchar(32),
    cancelled_at                timestamp with time zone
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

CREATE UNIQUE INDEX uk_sales_order_creator_request
    ON sales_order (create_user, request_id)
    WHERE request_id IS NOT NULL;

CREATE INDEX idx_sales_order_agent_created
    ON sales_order (agent_id, gmt_create DESC, id DESC)
    WHERE is_deleted = false AND agent_id IS NOT NULL;

ALTER TABLE sales_order
    ADD CONSTRAINT ck_sales_order_daily_sequence CHECK (
        daily_sequence > 0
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
        status IN ('RECEIVING', 'PENDING_COMPLETION', 'COMPLETED', 'CANCELLED')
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

ALTER TABLE sales_order
    ADD CONSTRAINT ck_sales_order_version CHECK (
        version >= 0
        AND (salesperson_version IS NULL OR salesperson_version >= 0)
        AND (agent_version IS NULL OR (agent_id IS NOT NULL AND agent_version >= 0))
        AND (quotation_version IS NULL OR (quotation_id IS NOT NULL AND quotation_version >= 0))
    );

ALTER TABLE sales_order
    ADD CONSTRAINT ck_sales_order_request CHECK (
        (request_id IS NULL AND request_hash IS NULL)
        OR (request_id IS NOT NULL AND create_user IS NOT NULL
            AND request_hash IS NOT NULL AND request_hash ~ '^[0-9a-f]{64}$')
    );

ALTER TABLE sales_order
    ADD CONSTRAINT ck_sales_order_cancel CHECK (
        (status = 'CANCELLED' AND status_before_cancel IS NOT NULL
            AND status_before_cancel IN ('RECEIVING', 'PENDING_COMPLETION')
            AND cancel_reason IS NOT NULL AND cancel_reason ~ '[^[:space:]]'
            AND cancelled_by IS NOT NULL AND cancelled_at IS NOT NULL
            AND cancel_role_code IS NOT NULL AND cancel_role_code ~ '[^[:space:]]')
        OR (status <> 'CANCELLED' AND status_before_cancel IS NULL AND cancel_reason IS NULL
            AND cancelled_by IS NULL AND cancelled_at IS NULL AND cancel_role_code IS NULL)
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
COMMENT ON COLUMN sales_order.daily_sequence IS '同一编号日两种币种共用的正整数流水，至少展示三位，超过 999 自然扩位';
COMMENT ON COLUMN sales_order.salesperson_id IS '所属销售员档案 ID（逻辑关联），订单访问范围依据，不使用创建账号代替';
COMMENT ON COLUMN sales_order.salesperson_name IS '下单时的销售员姓名快照，后续改名不覆盖';
COMMENT ON COLUMN sales_order.agent_id IS '下单时的所属代理档案 ID（逻辑关联），无代理为空';
COMMENT ON COLUMN sales_order.agent_name IS '下单时的代理名称快照，无代理为空';
COMMENT ON COLUMN sales_order.salesperson_commission_rate IS '下单时冻结的销售员利润提成比例，10 表示 10%';
COMMENT ON COLUMN sales_order.agent_commission_share_rate IS '下单时冻结的代理提成分配比例，10 表示 10%，无代理为空';
COMMENT ON COLUMN sales_order.agent_profit_share_rate IS '下单时冻结的代理利润分配比例，10 表示 10%，无代理为空';
COMMENT ON COLUMN sales_order.source IS '订单来源：QUOTATION=报价转入，DIRECT=直接创建';
COMMENT ON COLUMN sales_order.quotation_id IS '报价转入的来源报价 ID（逻辑关联），直接创建为空，一张报价最多生成一张订单';
COMMENT ON COLUMN sales_order.status IS '订单状态：RECEIVING=收款中，PENDING_COMPLETION=待完结，COMPLETED=已完结，CANCELLED=已取消';
COMMENT ON COLUMN sales_order.customer_name IS '本单客户名称，选填';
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
COMMENT ON COLUMN sales_order.version IS '订单版本，状态或订单及商品行备注变更时递增';
COMMENT ON COLUMN sales_order.salesperson_version IS '建单时销售员档案版本，历史未知时为空';
COMMENT ON COLUMN sales_order.agent_version IS '建单时有效代理档案版本，无有效代理或历史未知时为空';
COMMENT ON COLUMN sales_order.quotation_version IS '转单锁定前的来源报价版本，直接建单或历史未知时为空';
COMMENT ON COLUMN sales_order.create_role_code IS '创建时的当前角色编码，历史记录可能为空';
COMMENT ON COLUMN sales_order.request_id IS '原始提交的客户端幂等键，同一创建账号在本表内不得重复使用';
COMMENT ON COLUMN sales_order.request_hash IS '服务端计算的首次提交内容 SHA-256 十六进制摘要，后续修改不覆盖';
COMMENT ON COLUMN sales_order.status_before_cancel IS '取消前的订单状态，仅收款中或待完结';
COMMENT ON COLUMN sales_order.cancel_reason IS '取消原因，取消后不可修改';
COMMENT ON COLUMN sales_order.cancelled_by IS '取消操作人系统用户 ID';
COMMENT ON COLUMN sales_order.cancel_role_code IS '取消时的当前角色编码';
COMMENT ON COLUMN sales_order.cancelled_at IS '取消时间，后续备注修改不覆盖';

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
    previous_payment_id bigint,
    version             integer DEFAULT 0 NOT NULL,
    status_before_void  varchar(16),
    request_id          uuid,
    request_hash        varchar(64)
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

CREATE UNIQUE INDEX uk_order_payment_creator_request
    ON order_payment (create_user, request_id)
    WHERE request_id IS NOT NULL;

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
        (status IN ('PENDING', 'EFFECTIVE', 'REJECTED') AND status_before_void IS NULL)
        OR (status = 'VOIDED' AND status_before_void IS NOT NULL
            AND status_before_void IN ('PENDING', 'EFFECTIVE', 'REJECTED'))
    );

ALTER TABLE order_payment
    ADD CONSTRAINT ck_order_payment_review CHECK (
        (COALESCE(status_before_void, status) = 'PENDING' AND source = 'SALESPERSON'
            AND reviewed_by IS NULL AND reviewed_at IS NULL AND reject_reason IS NULL)
        OR (COALESCE(status_before_void, status) = 'EFFECTIVE' AND reviewed_at IS NOT NULL AND reject_reason IS NULL
            AND ((source = 'FINANCE' AND reviewed_by IS NULL)
                OR (source = 'SALESPERSON' AND reviewed_by IS NOT NULL)))
        OR (COALESCE(status_before_void, status) = 'REJECTED' AND source = 'SALESPERSON'
            AND reviewed_by IS NOT NULL AND reviewed_at IS NOT NULL AND reject_reason IS NOT NULL)
    );

ALTER TABLE order_payment
    ADD CONSTRAINT ck_order_payment_previous CHECK (
        previous_payment_id IS NULL OR previous_payment_id <> id
    );

ALTER TABLE order_payment
    ADD CONSTRAINT ck_order_payment_version CHECK (
        version >= 0
    );

ALTER TABLE order_payment
    ADD CONSTRAINT ck_order_payment_request CHECK (
        (request_id IS NULL AND request_hash IS NULL)
        OR (request_id IS NOT NULL AND create_user IS NOT NULL
            AND request_hash IS NOT NULL AND request_hash ~ '^[0-9a-f]{64}$')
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
COMMENT ON COLUMN order_payment.status IS '收款状态：PENDING=待审核，EFFECTIVE=已生效，REJECTED=已驳回，VOIDED=订单取消作废，仅已生效计入收齐判断';
COMMENT ON COLUMN order_payment.remark IS '收款备注，纯文本';
COMMENT ON COLUMN order_payment.reviewed_by IS '审核人系统用户 ID，财务直接录入时为空，不伪造人工审核';
COMMENT ON COLUMN order_payment.reviewed_at IS '审核通过或驳回时间，财务直接录入时为生效时间';
COMMENT ON COLUMN order_payment.reject_reason IS '驳回原因，仅驳回记录填写';
COMMENT ON COLUMN order_payment.previous_payment_id IS '被补正的已驳回收款 ID（逻辑关联），补正重新提交为新记录并保留原记录';
COMMENT ON COLUMN order_payment.version IS '收款版本，修改、审核和作废均递增，审核时核对期望版本';
COMMENT ON COLUMN order_payment.status_before_void IS '订单取消前的收款状态，作废后保留原审核字段';
COMMENT ON COLUMN order_payment.request_id IS '原始提交的客户端幂等键，同一创建账号在本表内不得重复使用';
COMMENT ON COLUMN order_payment.request_hash IS '服务端计算的首次提交内容 SHA-256 十六进制摘要，后续修改不覆盖';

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
    remark            varchar(1024),
    create_role_code  varchar(32)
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
COMMENT ON COLUMN order_cost.create_role_code IS '创建时的当前角色编码，历史记录可能为空';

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
    profit_amount         numeric(20,2) NOT NULL,
    create_role_code      varchar(32),
    preview_version       varchar(32)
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
COMMENT ON COLUMN order_completion.create_role_code IS '创建时的当前角色编码，历史记录可能为空';
COMMENT ON COLUMN order_completion.preview_version IS '完结时复核的收款和成本版本摘要，历史未知时为空';

CREATE TABLE sales_order_change (
    id                 bigint NOT NULL PRIMARY KEY,
    gmt_create         timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified       timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user        bigint,
    update_user        bigint,
    is_deleted         boolean DEFAULT false NOT NULL,
    order_id           bigint NOT NULL,
    target_type        varchar(32) NOT NULL,
    target_id          bigint NOT NULL,
    target_version     integer NOT NULL,
    action             varchar(32) NOT NULL,
    operator_role_code varchar(32) NOT NULL,
    before_data        jsonb,
    after_data         jsonb NOT NULL
);

CREATE UNIQUE INDEX uk_sales_order_change_target_version
    ON sales_order_change (target_type, target_id, target_version);

CREATE INDEX idx_sales_order_change_order_created
    ON sales_order_change (order_id, gmt_create DESC, id DESC);

ALTER TABLE sales_order_change
    ADD CONSTRAINT ck_sales_order_change_operator CHECK (
        create_user IS NOT NULL AND operator_role_code ~ '[^[:space:]]'
    );

ALTER TABLE sales_order_change
    ADD CONSTRAINT ck_sales_order_change_action CHECK (
        (target_type = 'ORDER' AND target_id = order_id AND action IN ('UPDATE_REMARK', 'CANCEL'))
        OR (target_type = 'ORDER_ITEM' AND action = 'UPDATE_REMARK')
        OR (target_type = 'PAYMENT' AND action IN ('CREATE', 'UPDATE', 'APPROVE', 'REJECT', 'VOID'))
    );

ALTER TABLE sales_order_change
    ADD CONSTRAINT ck_sales_order_change_snapshot CHECK (
        jsonb_typeof(after_data) = 'object'
        AND (
            (action = 'CREATE' AND target_version = 0 AND before_data IS NULL)
            OR (action <> 'CREATE' AND target_version > 0
                AND before_data IS NOT NULL AND jsonb_typeof(before_data) = 'object')
        )
    );

ALTER TABLE sales_order_change
    ADD CONSTRAINT ck_sales_order_change_remark CHECK (
        action <> 'UPDATE_REMARK'
        OR (before_data = jsonb_build_object('remark', before_data ->> 'remark')
            AND after_data = jsonb_build_object('remark', after_data ->> 'remark')
            AND COALESCE(char_length(before_data ->> 'remark'), 0) <= 1024
            AND COALESCE(char_length(after_data ->> 'remark'), 0) <= 1024
            AND before_data <> after_data)
    );

COMMENT ON TABLE sales_order_change IS '销售订单、商品行及客户收款变更记录，只追加';

COMMENT ON COLUMN sales_order_change.id IS '主键';
COMMENT ON COLUMN sales_order_change.gmt_create IS '创建时间';
COMMENT ON COLUMN sales_order_change.gmt_modified IS '更新时间';
COMMENT ON COLUMN sales_order_change.create_user IS '创建者';
COMMENT ON COLUMN sales_order_change.update_user IS '更新者';
COMMENT ON COLUMN sales_order_change.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN sales_order_change.order_id IS '所属订单 ID（逻辑关联 sales_order）';
COMMENT ON COLUMN sales_order_change.target_type IS '变更对象：ORDER=订单，ORDER_ITEM=商品行，PAYMENT=客户收款';
COMMENT ON COLUMN sales_order_change.target_id IS '对应订单、商品行或收款记录的主键';
COMMENT ON COLUMN sales_order_change.target_version IS '变更后版本，订单和商品行使用订单版本，收款使用收款版本';
COMMENT ON COLUMN sales_order_change.action IS '操作：UPDATE_REMARK=修改备注，CANCEL=取消订单，CREATE=登记收款或补正，UPDATE=修改收款，APPROVE=通过，REJECT=驳回，VOID=作废收款';
COMMENT ON COLUMN sales_order_change.operator_role_code IS '操作时的当前角色编码';
COMMENT ON COLUMN sales_order_change.before_data IS '操作前业务快照，新增收款时为空';
COMMENT ON COLUMN sales_order_change.after_data IS '操作后业务快照，按对象和操作类型分别授权读取';

COMMIT;
