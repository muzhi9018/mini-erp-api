CREATE TABLE sys_user (
    id                bigint NOT NULL PRIMARY KEY,
    gmt_create        timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified      timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user       bigint,
    update_user       bigint,
    is_deleted        boolean DEFAULT false NOT NULL,
    status            smallint DEFAULT 1 NOT NULL,
    username          varchar(32) NOT NULL,
    password          varchar(256) NOT NULL,
    user_no           varchar(32),
    current_role_code varchar(32),
    real_name         varchar(64),
    mobile            varchar(32),
    remark            varchar(128),
    sort_order        integer DEFAULT 0
);

CREATE UNIQUE INDEX uk_su_username
    ON sys_user (username)
    WHERE is_deleted = false;

ALTER TABLE sys_user
    ADD CONSTRAINT ck_sys_user_status CHECK (
        status IN (0, 1)
    );

COMMENT ON TABLE sys_user IS '系统用户信息';

COMMENT ON COLUMN sys_user.id IS '主键';
COMMENT ON COLUMN sys_user.gmt_create IS '创建时间';
COMMENT ON COLUMN sys_user.gmt_modified IS '更新时间';
COMMENT ON COLUMN sys_user.create_user IS '创建者';
COMMENT ON COLUMN sys_user.update_user IS '更新者';
COMMENT ON COLUMN sys_user.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN sys_user.status IS '状态(1:正常; 0:禁用)';
COMMENT ON COLUMN sys_user.username IS '用户名';
COMMENT ON COLUMN sys_user.password IS '密码';
COMMENT ON COLUMN sys_user.user_no IS '用户编号';
COMMENT ON COLUMN sys_user.current_role_code IS '当前使用角色';
COMMENT ON COLUMN sys_user.real_name IS '用户昵称';
COMMENT ON COLUMN sys_user.mobile IS '手机号';
COMMENT ON COLUMN sys_user.remark IS '备注';
COMMENT ON COLUMN sys_user.sort_order IS '排序';

CREATE TABLE sys_role_permission (
    id              bigint NOT NULL PRIMARY KEY,
    gmt_create      timestamp with time zone DEFAULT CURRENT_TIMESTAMP,
    gmt_modified    timestamp with time zone DEFAULT CURRENT_TIMESTAMP,
    create_user     bigint,
    update_user     bigint,
    role_id         bigint NOT NULL,
    menu_id         bigint NOT NULL,
    role_code       varchar(32) NOT NULL,
    permission_code varchar(64) NOT NULL
);

CREATE UNIQUE INDEX uk_sys_role_permission_role_menu
    ON sys_role_permission (role_id, menu_id);

CREATE INDEX idx_sys_role_permission_role_code
    ON sys_role_permission (role_code);

CREATE INDEX idx_sys_role_permission_permission_code
    ON sys_role_permission (permission_code);

COMMENT ON TABLE sys_role_permission IS '角色权限关联表';

COMMENT ON COLUMN sys_role_permission.id IS '主键id';
COMMENT ON COLUMN sys_role_permission.gmt_create IS '创建时间';
COMMENT ON COLUMN sys_role_permission.gmt_modified IS '更新时间';
COMMENT ON COLUMN sys_role_permission.create_user IS '创建者';
COMMENT ON COLUMN sys_role_permission.update_user IS '更新者';
COMMENT ON COLUMN sys_role_permission.role_id IS '角色id';
COMMENT ON COLUMN sys_role_permission.menu_id IS '菜单id';
COMMENT ON COLUMN sys_role_permission.role_code IS '角色编码';
COMMENT ON COLUMN sys_role_permission.permission_code IS '权限编码';

CREATE TABLE sys_menu (
    id              bigint NOT NULL PRIMARY KEY,
    parent_id       bigint DEFAULT 0 NOT NULL,
    hierarchy       varchar(1024),
    client_id       varchar(32),
    type            smallint NOT NULL,
    name            varchar(32) NOT NULL,
    i18n_code       varchar(128),
    path            varchar(128),
    component       varchar(128),
    icon            varchar(128),
    permission_code varchar(64),
    sort_order      integer DEFAULT 0 NOT NULL,
    gmt_create      timestamp with time zone DEFAULT CURRENT_TIMESTAMP,
    gmt_modified    timestamp with time zone DEFAULT CURRENT_TIMESTAMP,
    create_user     bigint,
    update_user     bigint,
    is_deleted      boolean DEFAULT false NOT NULL
);

CREATE INDEX idx_sys_menu_parent_id
    ON sys_menu (parent_id);

ALTER TABLE sys_menu
    ADD CONSTRAINT ck_sys_menu_type CHECK (
        type IN (1, 2, 3, 4)
    );

COMMENT ON TABLE sys_menu IS '系统菜单';

COMMENT ON COLUMN sys_menu.id IS 'id';
COMMENT ON COLUMN sys_menu.parent_id IS '父级id（顶级菜单为 0）';
COMMENT ON COLUMN sys_menu.hierarchy IS '层级（记录级联的id层级）';
COMMENT ON COLUMN sys_menu.client_id IS '所属客户端';
COMMENT ON COLUMN sys_menu.type IS '1->目录; 2->菜单; 3->按钮; 4->接口';
COMMENT ON COLUMN sys_menu.name IS '菜单名称';
COMMENT ON COLUMN sys_menu.i18n_code IS '国际化编码';
COMMENT ON COLUMN sys_menu.path IS '路径';
COMMENT ON COLUMN sys_menu.component IS '组件';
COMMENT ON COLUMN sys_menu.icon IS '图标';
COMMENT ON COLUMN sys_menu.permission_code IS '权限码';
COMMENT ON COLUMN sys_menu.sort_order IS '排序';
COMMENT ON COLUMN sys_menu.gmt_create IS '创建时间';
COMMENT ON COLUMN sys_menu.gmt_modified IS '更新时间';
COMMENT ON COLUMN sys_menu.create_user IS '创建者';
COMMENT ON COLUMN sys_menu.update_user IS '更新者';
COMMENT ON COLUMN sys_menu.is_deleted IS '是否删除';

CREATE TABLE sys_role (
    id           bigint NOT NULL PRIMARY KEY,
    gmt_create   timestamp with time zone DEFAULT CURRENT_TIMESTAMP,
    gmt_modified timestamp with time zone DEFAULT CURRENT_TIMESTAMP,
    create_user  bigint,
    update_user  bigint,
    is_deleted   boolean DEFAULT false NOT NULL,
    status       smallint DEFAULT 1 NOT NULL,
    sort_order   integer DEFAULT 0 NOT NULL,
    role_name    varchar(32) NOT NULL,
    role_code    varchar(32) NOT NULL,
    remark       varchar(128)
);

CREATE UNIQUE INDEX uk_sys_role_role_code_active
    ON sys_role (role_code)
    WHERE is_deleted = false;

ALTER TABLE sys_role
    ADD CONSTRAINT ck_sys_role_status CHECK (
        status IN (0, 1)
    );

COMMENT ON TABLE sys_role IS '系统角色信息';

COMMENT ON COLUMN sys_role.id IS 'id';
COMMENT ON COLUMN sys_role.gmt_create IS '创建时间';
COMMENT ON COLUMN sys_role.gmt_modified IS '更新时间';
COMMENT ON COLUMN sys_role.create_user IS '创建者';
COMMENT ON COLUMN sys_role.update_user IS '更新者';
COMMENT ON COLUMN sys_role.is_deleted IS '是否删除';
COMMENT ON COLUMN sys_role.status IS '状态（1:正常; 0:禁用）';
COMMENT ON COLUMN sys_role.sort_order IS '排序';
COMMENT ON COLUMN sys_role.role_name IS '角色名称';
COMMENT ON COLUMN sys_role.role_code IS '角色编码';
COMMENT ON COLUMN sys_role.remark IS '备注';

CREATE TABLE sys_user_role (
    id           bigint NOT NULL PRIMARY KEY,
    gmt_create   timestamp with time zone DEFAULT CURRENT_TIMESTAMP,
    gmt_modified timestamp with time zone DEFAULT CURRENT_TIMESTAMP,
    create_user  bigint,
    update_user  bigint,
    is_deleted   boolean DEFAULT false NOT NULL,
    status       smallint DEFAULT 1 NOT NULL,
    sort_order   integer DEFAULT 0 NOT NULL,
    user_id      bigint NOT NULL,
    role_id      bigint NOT NULL
);

CREATE UNIQUE INDEX uk_sys_user_role_active
    ON sys_user_role (user_id, role_id)
    WHERE is_deleted = false;

CREATE INDEX idx_sys_user_role_user_id
    ON sys_user_role (user_id);

CREATE INDEX idx_sys_user_role_role_id
    ON sys_user_role (role_id);

ALTER TABLE sys_user_role
    ADD CONSTRAINT ck_sys_user_role_status CHECK (
        status IN (0, 1)
    );

COMMENT ON TABLE sys_user_role IS '用户角色关联表';

COMMENT ON COLUMN sys_user_role.id IS 'id';
COMMENT ON COLUMN sys_user_role.gmt_create IS '创建时间';
COMMENT ON COLUMN sys_user_role.gmt_modified IS '更新时间';
COMMENT ON COLUMN sys_user_role.create_user IS '创建者';
COMMENT ON COLUMN sys_user_role.update_user IS '更新者';
COMMENT ON COLUMN sys_user_role.is_deleted IS '是否删除(0:否; 1:是)';
COMMENT ON COLUMN sys_user_role.status IS '状态（1:正常; 0:禁用）';
COMMENT ON COLUMN sys_user_role.sort_order IS '排序';
COMMENT ON COLUMN sys_user_role.user_id IS '用户id';
COMMENT ON COLUMN sys_user_role.role_id IS '角色id';

CREATE TABLE locale (
    id          bigint NOT NULL PRIMARY KEY,
    code        varchar(20),
    name        varchar(100) NOT NULL,
    native_name varchar(100) NOT NULL,
    enabled     boolean DEFAULT true NOT NULL,
    is_default  boolean DEFAULT false NOT NULL,
    is_deleted  boolean DEFAULT false NOT NULL,
    sort_order  integer DEFAULT 0 NOT NULL
);

CREATE UNIQUE INDEX uk_locale_code
    ON locale (code)
    WHERE is_deleted = false;

COMMENT ON TABLE locale IS '国际化语言';

COMMENT ON COLUMN locale.id IS 'id';
COMMENT ON COLUMN locale.code IS '国际化编码';
COMMENT ON COLUMN locale.name IS '语言名称';
COMMENT ON COLUMN locale.native_name IS '本地名称';
COMMENT ON COLUMN locale.enabled IS '是否启用';
COMMENT ON COLUMN locale.is_default IS '是否默认语言';
COMMENT ON COLUMN locale.is_deleted IS '是否已逻辑删除';
COMMENT ON COLUMN locale.sort_order IS '排序';

CREATE TABLE website_product_category (
    id           bigint NOT NULL PRIMARY KEY,
    gmt_create   timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user  bigint,
    update_user  bigint,
    is_deleted   boolean DEFAULT false NOT NULL,
    code         varchar(128) NOT NULL,
    sort_order   integer DEFAULT 0 NOT NULL,
    is_show      boolean DEFAULT true NOT NULL
);

CREATE UNIQUE INDEX uk_wpc_code
    ON website_product_category (code)
    WHERE is_deleted = false;

COMMENT ON TABLE website_product_category IS '官网商品分类';

COMMENT ON COLUMN website_product_category.id IS '主键';
COMMENT ON COLUMN website_product_category.gmt_create IS '创建时间';
COMMENT ON COLUMN website_product_category.gmt_modified IS '更新时间';
COMMENT ON COLUMN website_product_category.create_user IS '创建用户 id';
COMMENT ON COLUMN website_product_category.update_user IS '更新用户 id';
COMMENT ON COLUMN website_product_category.is_deleted IS '是否已逻辑删除';
COMMENT ON COLUMN website_product_category.code IS '稳定的分类编码';
COMMENT ON COLUMN website_product_category.sort_order IS '官网展示顺序，数值越小越靠前';
COMMENT ON COLUMN website_product_category.is_show IS '是否在官网展示';

CREATE TABLE website_product_category_i18n (
    id                          bigint NOT NULL PRIMARY KEY,
    gmt_create                  timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified                timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user                 bigint,
    update_user                 bigint,
    is_deleted                  boolean DEFAULT false NOT NULL,
    website_product_category_id bigint NOT NULL,
    locale                      varchar(32) NOT NULL,
    name                        varchar(256) NOT NULL,
    description                 text,
    image_attachment_id         bigint
);

CREATE UNIQUE INDEX uk_wpci_category_locale
    ON website_product_category_i18n (website_product_category_id, locale)
    WHERE is_deleted = false;

COMMENT ON TABLE website_product_category_i18n IS '官网商品分类国际化';

COMMENT ON COLUMN website_product_category_i18n.id IS '主键';
COMMENT ON COLUMN website_product_category_i18n.gmt_create IS '创建时间';
COMMENT ON COLUMN website_product_category_i18n.gmt_modified IS '更新时间';
COMMENT ON COLUMN website_product_category_i18n.create_user IS '创建用户 id';
COMMENT ON COLUMN website_product_category_i18n.update_user IS '更新用户 id';
COMMENT ON COLUMN website_product_category_i18n.is_deleted IS '是否已逻辑删除';
COMMENT ON COLUMN website_product_category_i18n.website_product_category_id IS '商品分类 id（逻辑关联）';
COMMENT ON COLUMN website_product_category_i18n.locale IS '语言标识，例如 zh-CN、en-US';
COMMENT ON COLUMN website_product_category_i18n.name IS '分类名称';
COMMENT ON COLUMN website_product_category_i18n.description IS '分类描述';
COMMENT ON COLUMN website_product_category_i18n.image_attachment_id IS '分类图片附件id';

CREATE TABLE website_product (
    id             bigint NOT NULL PRIMARY KEY,
    gmt_create     timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified   timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user    bigint,
    update_user    bigint,
    is_deleted     boolean DEFAULT false NOT NULL,
    category_id    bigint NOT NULL,
    slug           varchar(128) NOT NULL,
    sort_order     integer DEFAULT 0 NOT NULL,
    is_show        boolean DEFAULT true NOT NULL,
    is_recommended boolean DEFAULT false NOT NULL
);

CREATE UNIQUE INDEX uk_wp_slug
    ON website_product (slug)
    WHERE is_deleted = false;

CREATE INDEX idx_wp_category_display
    ON website_product (category_id, sort_order)
    WHERE ((is_deleted = false) AND (is_show = true));

COMMENT ON TABLE website_product IS '官网商品';

COMMENT ON COLUMN website_product.id IS '主键';
COMMENT ON COLUMN website_product.gmt_create IS '创建时间';
COMMENT ON COLUMN website_product.gmt_modified IS '更新时间';
COMMENT ON COLUMN website_product.create_user IS '创建用户 id';
COMMENT ON COLUMN website_product.update_user IS '更新用户 id';
COMMENT ON COLUMN website_product.is_deleted IS '是否已逻辑删除';
COMMENT ON COLUMN website_product.category_id IS '商品分类 id（逻辑关联）';
COMMENT ON COLUMN website_product.slug IS '官网详情页路由标识；创建后不应随意修改';
COMMENT ON COLUMN website_product.sort_order IS '官网展示顺序，数值越小越靠前';
COMMENT ON COLUMN website_product.is_show IS '是否在官网展示';
COMMENT ON COLUMN website_product.is_recommended IS '是否用于全局推荐展示位';

CREATE TABLE website_product_i18n (
    id                          bigint NOT NULL PRIMARY KEY,
    gmt_create                  timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified                timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user                 bigint,
    update_user                 bigint,
    is_deleted                  boolean DEFAULT false NOT NULL,
    product_id                  bigint NOT NULL,
    locale                      varchar(32) NOT NULL,
    name                        varchar(128) NOT NULL,
    subtitle                    varchar(128),
    summary                     text,
    tagline                     text,
    feature_introduction        text,
    specification_introduction  text,
    application_introduction    text,
    case_introduction           text,
    cover_image_attachment_id   bigint,
    feature_image_attachment_id bigint
);

CREATE UNIQUE INDEX uk_wpi_product_locale
    ON website_product_i18n (product_id, locale)
    WHERE is_deleted = false;

COMMENT ON TABLE website_product_i18n IS '官网商品国际化';

COMMENT ON COLUMN website_product_i18n.id IS '主键';
COMMENT ON COLUMN website_product_i18n.gmt_create IS '创建时间';
COMMENT ON COLUMN website_product_i18n.gmt_modified IS '更新时间';
COMMENT ON COLUMN website_product_i18n.create_user IS '创建用户 id';
COMMENT ON COLUMN website_product_i18n.update_user IS '更新用户 id';
COMMENT ON COLUMN website_product_i18n.is_deleted IS '是否已逻辑删除';
COMMENT ON COLUMN website_product_i18n.product_id IS '商品 id（逻辑关联）';
COMMENT ON COLUMN website_product_i18n.locale IS '语言标识，例如 zh-CN、en-US';
COMMENT ON COLUMN website_product_i18n.name IS '商品名称';
COMMENT ON COLUMN website_product_i18n.subtitle IS '商品卡片的次级名称，例如英文名称';
COMMENT ON COLUMN website_product_i18n.summary IS '商品卡片摘要';
COMMENT ON COLUMN website_product_i18n.tagline IS '商品详情页 Hero 文案';
COMMENT ON COLUMN website_product_i18n.feature_introduction IS '商品特点区域介绍文案';
COMMENT ON COLUMN website_product_i18n.specification_introduction IS '技术参数区域介绍文案';
COMMENT ON COLUMN website_product_i18n.application_introduction IS '应用场景区域介绍文案';
COMMENT ON COLUMN website_product_i18n.case_introduction IS '案例展示区域介绍文案';
COMMENT ON COLUMN website_product_i18n.cover_image_attachment_id IS ' 商品卡片封面图片附件 id';
COMMENT ON COLUMN website_product_i18n.feature_image_attachment_id IS '商品特点区域图片附件 id';

CREATE TABLE website_product_detail_item (
    id              bigint NOT NULL PRIMARY KEY,
    gmt_create      timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified    timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user     bigint,
    update_user     bigint,
    is_deleted      boolean DEFAULT false NOT NULL,
    product_i18n_id bigint NOT NULL,
    item_type       varchar(32) NOT NULL,
    title           varchar(256) NOT NULL,
    content         text NOT NULL,
    sort_order      integer DEFAULT 0 NOT NULL,
    is_show         boolean DEFAULT true NOT NULL
);

CREATE UNIQUE INDEX uk_wpdi_i18n_type_sort
    ON website_product_detail_item (product_i18n_id, item_type, sort_order)
    WHERE is_deleted = false;

CREATE INDEX idx_wpdi_display
    ON website_product_detail_item (product_i18n_id, item_type, sort_order)
    WHERE ((is_deleted = false) AND (is_show = true));

ALTER TABLE website_product_detail_item
    ADD CONSTRAINT ck_wpdi_item_type CHECK (
        item_type IN ('FEATURE', 'SPECIFICATION')
    );

COMMENT ON TABLE website_product_detail_item IS '官网商品文本明细（特点、技术参数）';

COMMENT ON COLUMN website_product_detail_item.id IS '主键';
COMMENT ON COLUMN website_product_detail_item.gmt_create IS '创建时间';
COMMENT ON COLUMN website_product_detail_item.gmt_modified IS '更新时间';
COMMENT ON COLUMN website_product_detail_item.create_user IS '创建用户 id';
COMMENT ON COLUMN website_product_detail_item.update_user IS '更新用户 id';
COMMENT ON COLUMN website_product_detail_item.is_deleted IS '是否已逻辑删除';
COMMENT ON COLUMN website_product_detail_item.product_i18n_id IS '商品国际化 id（逻辑关联）';
COMMENT ON COLUMN website_product_detail_item.item_type IS '明细类型：FEATURE=特点，SPECIFICATION=技术参数';
COMMENT ON COLUMN website_product_detail_item.title IS '特点标题或参数名称';
COMMENT ON COLUMN website_product_detail_item.content IS '特点描述或参数值';
COMMENT ON COLUMN website_product_detail_item.sort_order IS '同类型内容展示顺序，数值越小越靠前';
COMMENT ON COLUMN website_product_detail_item.is_show IS '是否在官网展示';

CREATE TABLE website_product_media_item (
    id                  bigint NOT NULL PRIMARY KEY,
    gmt_create          timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified        timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user         bigint,
    update_user         bigint,
    is_deleted          boolean DEFAULT false NOT NULL,
    product_i18n_id     bigint NOT NULL,
    item_type           varchar(32) NOT NULL,
    title               varchar(256) NOT NULL,
    description         text,
    image_attachment_id bigint NOT NULL,
    sort_order          integer DEFAULT 0 NOT NULL,
    is_show             boolean DEFAULT true NOT NULL
);

CREATE UNIQUE INDEX uk_wpmi_i18n_type_sort
    ON website_product_media_item (product_i18n_id, item_type, sort_order)
    WHERE is_deleted = false;

CREATE INDEX idx_wpmi_display
    ON website_product_media_item (product_i18n_id, item_type, sort_order)
    WHERE ((is_deleted = false) AND (is_show = true));

ALTER TABLE website_product_media_item
    ADD CONSTRAINT ck_wpmi_item_type CHECK (
        item_type IN ('APPLICATION', 'CASE', 'CAROUSEL_IMAGE', 'DETAIL_IMAGE')
    );

COMMENT ON TABLE website_product_media_item IS '官网商品媒体明细（应用场景、案例展示）';

COMMENT ON COLUMN website_product_media_item.id IS '主键';
COMMENT ON COLUMN website_product_media_item.gmt_create IS '创建时间';
COMMENT ON COLUMN website_product_media_item.gmt_modified IS '更新时间';
COMMENT ON COLUMN website_product_media_item.create_user IS '创建用户 id';
COMMENT ON COLUMN website_product_media_item.update_user IS '更新用户 id';
COMMENT ON COLUMN website_product_media_item.is_deleted IS '是否已逻辑删除';
COMMENT ON COLUMN website_product_media_item.product_i18n_id IS '商品国际化 id（逻辑关联）';
COMMENT ON COLUMN website_product_media_item.item_type IS '明细类型：APPLICATION=应用场景，CASE=案例展示, CAROUSEL_IMAGE=商品轮播图, DETAIL_IMAGE=商品详情图';
COMMENT ON COLUMN website_product_media_item.title IS '应用场景或案例标题';
COMMENT ON COLUMN website_product_media_item.description IS '应用场景或案例描述';
COMMENT ON COLUMN website_product_media_item.image_attachment_id IS '应用场景或案例图片附件 ID';
COMMENT ON COLUMN website_product_media_item.sort_order IS '同类型内容展示顺序，数值越小越靠前';
COMMENT ON COLUMN website_product_media_item.is_show IS '是否在官网展示';

CREATE TABLE website_product_recommend (
    id                   bigint NOT NULL PRIMARY KEY,
    gmt_create           timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified         timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user          bigint,
    update_user          bigint,
    is_deleted           boolean DEFAULT false NOT NULL,
    product_id           bigint NOT NULL,
    recommend_product_id bigint NOT NULL,
    sort_order           integer DEFAULT 0 NOT NULL
);

CREATE UNIQUE INDEX uk_wpr_product_recommend
    ON website_product_recommend (product_id, recommend_product_id)
    WHERE is_deleted = false;

CREATE INDEX idx_wpr_display
    ON website_product_recommend (product_id, sort_order)
    WHERE is_deleted = false;

ALTER TABLE website_product_recommend
    ADD CONSTRAINT ck_wpr_not_self_recommend CHECK (
        product_id <> recommend_product_id
    );

COMMENT ON TABLE website_product_recommend IS '官网商品详情页定向推荐关联表';

COMMENT ON COLUMN website_product_recommend.id IS '主键';
COMMENT ON COLUMN website_product_recommend.gmt_create IS '创建时间';
COMMENT ON COLUMN website_product_recommend.gmt_modified IS '更新时间';
COMMENT ON COLUMN website_product_recommend.create_user IS '创建用户 id';
COMMENT ON COLUMN website_product_recommend.update_user IS '更新用户 id';
COMMENT ON COLUMN website_product_recommend.is_deleted IS '是否已逻辑删除';
COMMENT ON COLUMN website_product_recommend.product_id IS '当前详情页商品 id';
COMMENT ON COLUMN website_product_recommend.recommend_product_id IS '被推荐商品 id';
COMMENT ON COLUMN website_product_recommend.sort_order IS '推荐商品展示顺序，数值越小越靠前';

CREATE TABLE attachment (
    id            bigint NOT NULL PRIMARY KEY,
    storage_type  varchar(32) DEFAULT 'rustfs' NOT NULL,
    bucket_name   varchar(128) NOT NULL,
    object_key    varchar(1024) NOT NULL,
    original_name varchar(255) NOT NULL,
    content_type  varchar(128),
    file_size     bigint NOT NULL,
    etag          varchar(128),
    access_type   varchar(16) DEFAULT 'private' NOT NULL,
    gmt_create    timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified  timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    update_user   bigint,
    create_user   bigint,
    is_deleted    boolean DEFAULT false NOT NULL
);

ALTER TABLE attachment
    ADD CONSTRAINT uk_attachment_object UNIQUE (storage_type, bucket_name, object_key);

CREATE INDEX idx_attachment_bucket_name
    ON attachment (bucket_name);

CREATE INDEX idx_attachment_created_at
    ON attachment (gmt_create desc);

ALTER TABLE attachment
    ADD CONSTRAINT ck_attachment_access_type CHECK (
        access_type IN ('public', 'private')
    );

COMMENT ON INDEX idx_attachment_bucket_name IS '附件存储桶名称索引';
COMMENT ON INDEX idx_attachment_created_at IS '附件创建时间倒序索引';

COMMENT ON TABLE attachment IS '附件信息表，用于记录上传到对象存储中的文件信息';

COMMENT ON COLUMN attachment.id IS '附件id，业务主键';
COMMENT ON COLUMN attachment.storage_type IS '存储类型，例如：rustfs、s3、oss、cos';
COMMENT ON COLUMN attachment.bucket_name IS '对象存储桶名称，例如：mini-erp';
COMMENT ON COLUMN attachment.object_key IS '对象在存储桶中的唯一key，例如：product/2026/09/abc.png';
COMMENT ON COLUMN attachment.original_name IS '用户上传时的原始文件名称，例如：img_6232.png';
COMMENT ON COLUMN attachment.content_type IS '文件mime类型，例如：image/png、image/jpeg、application/pdf';
COMMENT ON COLUMN attachment.file_size IS '文件大小，单位：字节（byte）';
COMMENT ON COLUMN attachment.etag IS '对象存储返回的etag，用于标识对象版本或内容特征，不建议作为严格文件哈希使用';
COMMENT ON COLUMN attachment.access_type IS '访问类型：public-公开访问，private-私有访问；私有附件需要生成预签名url访问';
COMMENT ON COLUMN attachment.gmt_create IS '创建时间';
COMMENT ON COLUMN attachment.gmt_modified IS '最后修改时间';
COMMENT ON COLUMN attachment.update_user IS '最后修改人id';
COMMENT ON COLUMN attachment.create_user IS '创建人id';
COMMENT ON COLUMN attachment.is_deleted IS '逻辑删除标记：false-未删除，true-已删除';

CREATE TABLE vault_account (
    id                       bigint NOT NULL PRIMARY KEY,
    owner_id                 bigint NOT NULL,
    webauthn_user_handle     bytea NOT NULL,
    auth_epoch               bigint DEFAULT 1 NOT NULL,
    credential_revision      bigint DEFAULT 1 NOT NULL,
    recovery_required        boolean DEFAULT true NOT NULL,
    active_recovery_batch_id uuid,
    gmt_create               timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified             timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user              bigint,
    update_user              bigint,
    is_deleted               boolean DEFAULT false NOT NULL,
    delete_user              bigint,
    gmt_deleted              timestamp with time zone
);

ALTER TABLE vault_account
    ADD UNIQUE (owner_id);

ALTER TABLE vault_account
    ADD UNIQUE (webauthn_user_handle);

ALTER TABLE vault_account
    ADD CONSTRAINT vault_account_id_check CHECK (
        id > 0
    );

ALTER TABLE vault_account
    ADD CONSTRAINT vault_account_webauthn_user_handle_check CHECK (
        octet_length(webauthn_user_handle) = 32
    );

ALTER TABLE vault_account
    ADD CONSTRAINT vault_account_auth_epoch_check CHECK (
        auth_epoch BETWEEN 1 AND 9007199254740991
    );

ALTER TABLE vault_account
    ADD CONSTRAINT vault_account_credential_revision_check CHECK (
        credential_revision BETWEEN 1 AND 9007199254740991
    );

ALTER TABLE vault_account
    ADD CONSTRAINT ck_account_recovery_ready CHECK (
        recovery_required OR active_recovery_batch_id IS NOT NULL
    );

ALTER TABLE vault_account
    ADD CONSTRAINT ck_vault_account_delete_audit CHECK (
        (NOT is_deleted AND delete_user IS NULL AND gmt_deleted IS NULL)
        OR (is_deleted AND gmt_deleted IS NOT NULL)
    );

COMMENT ON TABLE vault_account IS '密码库独立认证账户；不保存主密码、账户密钥、恢复密钥或条目明文';

COMMENT ON COLUMN vault_account.id IS '内部逻辑 ID，由应用使用 IdWorker / ASSIGN_ID 生成';
COMMENT ON COLUMN vault_account.owner_id IS '现有不可变系统用户 ID；API ownerSubject 为其规范十进制字符串';
COMMENT ON COLUMN vault_account.webauthn_user_handle IS '随机 WebAuthn 用户句柄，固定 32 字节，不使用用户名或邮箱';
COMMENT ON COLUMN vault_account.auth_epoch IS '认证代次；请求必须与会话代次相等，敏感变更在数据库事务内递增';
COMMENT ON COLUMN vault_account.credential_revision IS '凭据集合版本，用于新增、撤销和恢复操作的并发检查';
COMMENT ON COLUMN vault_account.recovery_required IS '首次绑定或身份恢复后，未确认新一批 MFA 恢复码时禁止数据接口';
COMMENT ON COLUMN vault_account.active_recovery_batch_id IS '当前有效 MFA 恢复码批次；未确认的批次不能用于恢复';
COMMENT ON COLUMN vault_account.gmt_create IS '创建时间';
COMMENT ON COLUMN vault_account.gmt_modified IS '更新时间，由应用更新，DEFAULT 不会自动更新';
COMMENT ON COLUMN vault_account.create_user IS '创建人系统用户 ID，由服务端填充；系统任务或未知身份事件可为空';
COMMENT ON COLUMN vault_account.update_user IS '最近更新人系统用户 ID，由服务端填充；系统任务可为空';
COMMENT ON COLUMN vault_account.is_deleted IS '逻辑删除标记，false=有效、true=已删除';
COMMENT ON COLUMN vault_account.delete_user IS '执行逻辑删除的系统用户 ID；系统清理任务可为空，不使用伪造的用户 ID';
COMMENT ON COLUMN vault_account.gmt_deleted IS '逻辑删除时间，删除时与标记及删除人一起写入';

CREATE TABLE vault_passkey (
    id              bigint NOT NULL PRIMARY KEY,
    account_id      bigint NOT NULL,
    credential_id   bytea NOT NULL,
    public_key_cose bytea NOT NULL,
    signature_count bigint DEFAULT 0 NOT NULL,
    transports      text[] DEFAULT '{}' NOT NULL,
    aaguid          uuid NOT NULL,
    backup_eligible boolean NOT NULL,
    backup_state    boolean NOT NULL,
    label           varchar(128) NOT NULL,
    last_used_at    timestamp with time zone,
    revoked_at      timestamp with time zone,
    gmt_create      timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified    timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user     bigint,
    update_user     bigint,
    is_deleted      boolean DEFAULT false NOT NULL,
    delete_user     bigint,
    gmt_deleted     timestamp with time zone
);

ALTER TABLE vault_passkey
    ADD UNIQUE (credential_id);

CREATE INDEX idx_vault_passkey_account
    ON vault_passkey (account_id);

CREATE INDEX idx_vault_passkey_active
    ON vault_passkey (account_id, id)
    WHERE ((revoked_at IS NULL) AND (is_deleted = false));

ALTER TABLE vault_passkey
    ADD CONSTRAINT vault_passkey_id_check CHECK (
        id > 0
    );

ALTER TABLE vault_passkey
    ADD CONSTRAINT vault_passkey_credential_id_check CHECK (
        octet_length(credential_id) BETWEEN 1 AND 1024
    );

ALTER TABLE vault_passkey
    ADD CONSTRAINT vault_passkey_public_key_cose_check CHECK (
        octet_length(public_key_cose) BETWEEN 1 AND 4096
    );

ALTER TABLE vault_passkey
    ADD CONSTRAINT vault_passkey_signature_count_check CHECK (
        signature_count BETWEEN 0 AND 4294967295
    );

ALTER TABLE vault_passkey
    ADD CONSTRAINT vault_passkey_transports_check CHECK (
        transports <@ ARRAY[
            'usb',
            'nfc',
            'ble',
            'internal',
            'hybrid',
            'smart-card'
        ]
    );

ALTER TABLE vault_passkey
    ADD CONSTRAINT vault_passkey_label_check CHECK (
        char_length(label) BETWEEN 1 AND 128
    );

ALTER TABLE vault_passkey
    ADD CONSTRAINT ck_passkey_backup CHECK (
        NOT backup_state OR backup_eligible
    );

ALTER TABLE vault_passkey
    ADD CONSTRAINT ck_vault_passkey_delete_audit CHECK (
        (NOT is_deleted AND delete_user IS NULL AND gmt_deleted IS NULL)
        OR (is_deleted AND gmt_deleted IS NOT NULL)
    );

ALTER TABLE vault_passkey
    ADD CONSTRAINT ck_vault_passkey_delete_state CHECK (
        NOT is_deleted OR revoked_at IS NOT NULL
    );

COMMENT ON TABLE vault_passkey IS 'WebAuthn 凭据；保存公钥和验证元数据，不保存认证器私钥';

COMMENT ON COLUMN vault_passkey.id IS '内部逻辑 ID，由应用使用 IdWorker / ASSIGN_ID 生成';
COMMENT ON COLUMN vault_passkey.account_id IS '所属密码库认证账户';
COMMENT ON COLUMN vault_passkey.credential_id IS 'WebAuthn 凭据 ID；HTTP 中使用无填充 Base64url';
COMMENT ON COLUMN vault_passkey.public_key_cose IS '验证库输出的 COSE 公钥';
COMMENT ON COLUMN vault_passkey.signature_count IS '签名计数，由 WebAuthn 库按认证器类型执行检查，不自行要求每次必增';
COMMENT ON COLUMN vault_passkey.transports IS '认证器传输提示；不作为认证成功依据';
COMMENT ON COLUMN vault_passkey.aaguid IS '认证器型号标识，由已验证的注册结果取得';
COMMENT ON COLUMN vault_passkey.backup_eligible IS '凭据是否允许同步或备份';
COMMENT ON COLUMN vault_passkey.backup_state IS '凭据是否已备份；不能在不支持备份时为真';
COMMENT ON COLUMN vault_passkey.label IS '用户可见名称，仅作为纯文本展示';
COMMENT ON COLUMN vault_passkey.last_used_at IS '最近一次成功认证时间';
COMMENT ON COLUMN vault_passkey.revoked_at IS '撤销时间；被撤销的凭据不得用于认证';
COMMENT ON COLUMN vault_passkey.gmt_create IS '创建时间';
COMMENT ON COLUMN vault_passkey.gmt_modified IS '更新时间，由应用更新，DEFAULT 不会自动更新';
COMMENT ON COLUMN vault_passkey.create_user IS '创建人系统用户 ID，由服务端填充；系统任务或未知身份事件可为空';
COMMENT ON COLUMN vault_passkey.update_user IS '最近更新人系统用户 ID，由服务端填充；系统任务可为空';
COMMENT ON COLUMN vault_passkey.is_deleted IS '逻辑删除标记，false=有效、true=已删除';
COMMENT ON COLUMN vault_passkey.delete_user IS '执行逻辑删除的系统用户 ID；系统清理任务可为空，不使用伪造的用户 ID';
COMMENT ON COLUMN vault_passkey.gmt_deleted IS '逻辑删除时间，删除时与标记及删除人一起写入';

CREATE TABLE vault_auth_recovery_code (
    id           bigint NOT NULL PRIMARY KEY,
    account_id   bigint NOT NULL,
    batch_id     uuid NOT NULL,
    code_digest  bytea NOT NULL,
    confirmed_at timestamp with time zone,
    consumed_at  timestamp with time zone,
    revoked_at   timestamp with time zone,
    gmt_create   timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user  bigint,
    update_user  bigint,
    is_deleted   boolean DEFAULT false NOT NULL,
    delete_user  bigint,
    gmt_deleted  timestamp with time zone
);

ALTER TABLE vault_auth_recovery_code
    ADD UNIQUE (code_digest);

CREATE INDEX idx_vault_recovery_account_batch
    ON vault_auth_recovery_code (account_id, batch_id);

ALTER TABLE vault_auth_recovery_code
    ADD CONSTRAINT vault_auth_recovery_code_id_check CHECK (
        id > 0
    );

ALTER TABLE vault_auth_recovery_code
    ADD CONSTRAINT vault_auth_recovery_code_code_digest_check CHECK (
        octet_length(code_digest) = 32
    );

ALTER TABLE vault_auth_recovery_code
    ADD CONSTRAINT ck_recovery_code_consumed CHECK (
        consumed_at IS NULL OR confirmed_at IS NOT NULL
    );

ALTER TABLE vault_auth_recovery_code
    ADD CONSTRAINT ck_vault_auth_recovery_code_delete_audit CHECK (
        (NOT is_deleted AND delete_user IS NULL AND gmt_deleted IS NULL)
        OR (is_deleted AND gmt_deleted IS NOT NULL)
    );

ALTER TABLE vault_auth_recovery_code
    ADD CONSTRAINT ck_vault_auth_recovery_code_delete_state CHECK (
        NOT is_deleted OR consumed_at IS NOT NULL OR revoked_at IS NOT NULL
    );

COMMENT ON TABLE vault_auth_recovery_code IS '仅用于重新绑定 Passkey 的一次性 MFA 恢复码摘要；与客户端解密恢复密钥 RK 完全分离';

COMMENT ON COLUMN vault_auth_recovery_code.id IS '内部逻辑 ID，由应用使用 IdWorker / ASSIGN_ID 生成';
COMMENT ON COLUMN vault_auth_recovery_code.account_id IS '所属认证账户';
COMMENT ON COLUMN vault_auth_recovery_code.batch_id IS '恢复码批次；只有账户 active_recovery_batch_id 指向的批次有效';
COMMENT ON COLUMN vault_auth_recovery_code.code_digest IS '独立随机 32 字节恢复码的 SHA-256 摘要；明文仅生成时返回一次';
COMMENT ON COLUMN vault_auth_recovery_code.confirmed_at IS '该批次经用户重新导入校验后的确认时间';
COMMENT ON COLUMN vault_auth_recovery_code.consumed_at IS '单次原子消费时间';
COMMENT ON COLUMN vault_auth_recovery_code.revoked_at IS '替换批次或安全操作后的撤销时间';
COMMENT ON COLUMN vault_auth_recovery_code.gmt_create IS '创建时间';
COMMENT ON COLUMN vault_auth_recovery_code.gmt_modified IS '更新时间，由应用更新，DEFAULT 不会自动更新';
COMMENT ON COLUMN vault_auth_recovery_code.create_user IS '创建人系统用户 ID，由服务端填充；系统任务或未知身份事件可为空';
COMMENT ON COLUMN vault_auth_recovery_code.update_user IS '最近更新人系统用户 ID，由服务端填充；系统任务可为空';
COMMENT ON COLUMN vault_auth_recovery_code.is_deleted IS '逻辑删除标记，false=有效、true=已删除';
COMMENT ON COLUMN vault_auth_recovery_code.delete_user IS '执行逻辑删除的系统用户 ID；系统清理任务可为空，不使用伪造的用户 ID';
COMMENT ON COLUMN vault_auth_recovery_code.gmt_deleted IS '逻辑删除时间，删除时与标记及删除人一起写入';

CREATE TABLE vault_info (
    id                  bigint NOT NULL PRIMARY KEY,
    vault_id            uuid NOT NULL,
    account_id          bigint NOT NULL,
    status              varchar(16) NOT NULL,
    active_generation   bigint,
    meta_revision       bigint DEFAULT 1 NOT NULL,
    collection_revision bigint DEFAULT 1 NOT NULL,
    gmt_create          timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified        timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user         bigint,
    update_user         bigint,
    is_deleted          boolean DEFAULT false NOT NULL,
    delete_user         bigint,
    gmt_deleted         timestamp with time zone
);

ALTER TABLE vault_info
    ADD UNIQUE (vault_id);

ALTER TABLE vault_info
    ADD UNIQUE (account_id);

ALTER TABLE vault_info
    ADD CONSTRAINT vault_info_id_check CHECK (
        id > 0
    );

ALTER TABLE vault_info
    ADD CONSTRAINT vault_info_status_check CHECK (
        status IN ('EMPTY', 'ACTIVE', 'RESTORING')
    );

ALTER TABLE vault_info
    ADD CONSTRAINT vault_info_active_generation_check CHECK (
        active_generation BETWEEN 1 AND 9007199254740991
    );

ALTER TABLE vault_info
    ADD CONSTRAINT vault_info_meta_revision_check CHECK (
        meta_revision BETWEEN 1 AND 9007199254740991
    );

ALTER TABLE vault_info
    ADD CONSTRAINT vault_info_collection_revision_check CHECK (
        collection_revision BETWEEN 1 AND 9007199254740991
    );

ALTER TABLE vault_info
    ADD CONSTRAINT ck_vault_active_pointer CHECK (
        (status = 'EMPTY' AND active_generation IS NULL)
        OR (status = 'ACTIVE' AND active_generation IS NOT NULL)
        OR status = 'RESTORING'
    );

ALTER TABLE vault_info
    ADD CONSTRAINT ck_vault_info_delete_audit CHECK (
        (NOT is_deleted AND delete_user IS NULL AND gmt_deleted IS NULL)
        OR (is_deleted AND gmt_deleted IS NOT NULL)
    );

COMMENT ON TABLE vault_info IS '个人密码库元数据；一个认证账户仅有一个库';

COMMENT ON COLUMN vault_info.id IS '内部逻辑 ID，由应用使用 IdWorker / ASSIGN_ID 生成';
COMMENT ON COLUMN vault_info.vault_id IS '公开协议库 ID，由客户端生成随机 UUID，以规范小写字符串参与 AAD';
COMMENT ON COLUMN vault_info.account_id IS '所属认证账户，所有归属条件从认证会话推导';
COMMENT ON COLUMN vault_info.status IS 'EMPTY=未初始化占位，ACTIVE=可读取活动代，RESTORING=恢复暂存中';
COMMENT ON COLUMN vault_info.active_generation IS '当前活动代；空库占位为 NULL，逻辑关联 vault_generation，由 Service 事务校验';
COMMENT ON COLUMN vault_info.meta_revision IS '元数据与活动密钥槽版本';
COMMENT ON COLUMN vault_info.collection_revision IS '当前代条目或密钥槽集合版本';
COMMENT ON COLUMN vault_info.gmt_create IS '创建时间';
COMMENT ON COLUMN vault_info.gmt_modified IS '更新时间，由应用更新，DEFAULT 不会自动更新';
COMMENT ON COLUMN vault_info.create_user IS '创建人系统用户 ID，由服务端填充；系统任务或未知身份事件可为空';
COMMENT ON COLUMN vault_info.update_user IS '最近更新人系统用户 ID，由服务端填充；系统任务可为空';
COMMENT ON COLUMN vault_info.is_deleted IS '逻辑删除标记，false=有效、true=已删除';
COMMENT ON COLUMN vault_info.delete_user IS '执行逻辑删除的系统用户 ID；系统清理任务可为空，不使用伪造的用户 ID';
COMMENT ON COLUMN vault_info.gmt_deleted IS '逻辑删除时间，删除时与标记及删除人一起写入';

CREATE TABLE vault_generation (
    id           bigint NOT NULL PRIMARY KEY,
    vault_id     bigint NOT NULL,
    generation   bigint NOT NULL,
    key_epoch    bigint NOT NULL,
    status       varchar(16) NOT NULL,
    gmt_create   timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    retired_at   timestamp with time zone,
    gmt_modified timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user  bigint,
    update_user  bigint,
    is_deleted   boolean DEFAULT false NOT NULL,
    delete_user  bigint,
    gmt_deleted  timestamp with time zone
);

ALTER TABLE vault_generation
    ADD UNIQUE (vault_id, generation);

CREATE UNIQUE INDEX uk_vault_generation_active
    ON vault_generation (vault_id)
    WHERE status = 'ACTIVE' AND is_deleted = false;

CREATE INDEX idx_vault_generation_cleanup
    ON vault_generation (retired_at, id)
    WHERE status IN ('RETIRED', 'ABORTED');

ALTER TABLE vault_generation
    ADD CONSTRAINT vault_generation_id_check CHECK (
        id > 0
    );

ALTER TABLE vault_generation
    ADD CONSTRAINT vault_generation_generation_check CHECK (
        generation BETWEEN 1 AND 9007199254740991
    );

ALTER TABLE vault_generation
    ADD CONSTRAINT vault_generation_key_epoch_check CHECK (
        key_epoch BETWEEN 1 AND 9007199254740991
    );

ALTER TABLE vault_generation
    ADD CONSTRAINT vault_generation_status_check CHECK (
        status IN ('STAGING', 'ACTIVE', 'RETIRED', 'ABORTED')
    );

ALTER TABLE vault_generation
    ADD CONSTRAINT ck_vault_generation_delete_audit CHECK (
        (NOT is_deleted AND delete_user IS NULL AND gmt_deleted IS NULL)
        OR (is_deleted AND gmt_deleted IS NOT NULL)
    );

ALTER TABLE vault_generation
    ADD CONSTRAINT ck_vault_generation_delete_state CHECK (
        NOT is_deleted OR status IN ('RETIRED', 'ABORTED')
    );

COMMENT ON TABLE vault_generation IS '密码库代次控制记录；清理密文后保留最小记录供轮换回执引用';

COMMENT ON COLUMN vault_generation.id IS '内部逻辑 ID，由应用使用 IdWorker / ASSIGN_ID 生成';
COMMENT ON COLUMN vault_generation.vault_id IS '内部密码库逻辑 ID';
COMMENT ON COLUMN vault_generation.generation IS '库内单调递增代次，取消后不重复使用';
COMMENT ON COLUMN vault_generation.key_epoch IS '客户端密钥代次；普通修改主密码保持不变';
COMMENT ON COLUMN vault_generation.status IS 'STAGING=待提交，ACTIVE=活动，RETIRED=旧代，ABORTED=取消或超时';
COMMENT ON COLUMN vault_generation.gmt_create IS '创建时间';
COMMENT ON COLUMN vault_generation.retired_at IS '退出活动或暂存状态的时间，供密文清理任务使用';
COMMENT ON COLUMN vault_generation.gmt_modified IS '更新时间，由应用更新，DEFAULT 不会自动更新';
COMMENT ON COLUMN vault_generation.create_user IS '创建人系统用户 ID，由服务端填充；系统任务或未知身份事件可为空';
COMMENT ON COLUMN vault_generation.update_user IS '最近更新人系统用户 ID，由服务端填充；系统任务可为空';
COMMENT ON COLUMN vault_generation.is_deleted IS '逻辑删除标记，false=有效、true=已删除';
COMMENT ON COLUMN vault_generation.delete_user IS '执行逻辑删除的系统用户 ID；系统清理任务可为空，不使用伪造的用户 ID';
COMMENT ON COLUMN vault_generation.gmt_deleted IS '逻辑删除时间，删除时与标记及删除人一起写入';

CREATE TABLE vault_key_slot (
    id             bigint NOT NULL PRIMARY KEY,
    vault_id       bigint NOT NULL,
    generation     bigint NOT NULL,
    slot_id        uuid NOT NULL,
    slot_type      varchar(16) NOT NULL,
    key_id         uuid NOT NULL,
    format_version smallint NOT NULL,
    algorithm      varchar(16) NOT NULL,
    iv             bytea NOT NULL,
    ciphertext     bytea NOT NULL,
    kdf_profile    varchar(64),
    kdf_salt       bytea,
    wrap_salt      bytea,
    recovery_salt  bytea,
    gmt_create     timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified   timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user    bigint,
    update_user    bigint,
    is_deleted     boolean DEFAULT false NOT NULL,
    delete_user    bigint,
    gmt_deleted    timestamp with time zone
);

ALTER TABLE vault_key_slot
    ADD UNIQUE (slot_id);

CREATE UNIQUE INDEX uk_vault_key_slot_active
    ON vault_key_slot (vault_id, generation, slot_type)
    WHERE is_deleted = false;

CREATE INDEX idx_vault_key_slot_deleted
    ON vault_key_slot (gmt_deleted, id)
    WHERE (is_deleted = true);

ALTER TABLE vault_key_slot
    ADD CONSTRAINT vault_key_slot_id_check CHECK (
        id > 0
    );

ALTER TABLE vault_key_slot
    ADD CONSTRAINT vault_key_slot_generation_check CHECK (
        generation BETWEEN 1 AND 9007199254740991
    );

ALTER TABLE vault_key_slot
    ADD CONSTRAINT vault_key_slot_slot_type_check CHECK (
        slot_type IN ('NORMAL', 'RECOVERY')
    );

ALTER TABLE vault_key_slot
    ADD CONSTRAINT vault_key_slot_format_version_check CHECK (
        format_version = 1
    );

ALTER TABLE vault_key_slot
    ADD CONSTRAINT vault_key_slot_algorithm_check CHECK (
        algorithm = 'A256GCM'
    );

ALTER TABLE vault_key_slot
    ADD CONSTRAINT vault_key_slot_iv_check CHECK (
        octet_length(iv) = 12
    );

ALTER TABLE vault_key_slot
    ADD CONSTRAINT vault_key_slot_ciphertext_check CHECK (
        octet_length(ciphertext) = 48
    );

ALTER TABLE vault_key_slot
    ADD CONSTRAINT vault_key_slot_kdf_profile_check CHECK (
        kdf_profile = 'ARGON2ID_V19_M65536_T3_P4_L32'
    );

ALTER TABLE vault_key_slot
    ADD CONSTRAINT vault_key_slot_kdf_salt_check CHECK (
        octet_length(kdf_salt) = 16
    );

ALTER TABLE vault_key_slot
    ADD CONSTRAINT vault_key_slot_wrap_salt_check CHECK (
        octet_length(wrap_salt) = 32
    );

ALTER TABLE vault_key_slot
    ADD CONSTRAINT vault_key_slot_recovery_salt_check CHECK (
        octet_length(recovery_salt) = 32
    );

ALTER TABLE vault_key_slot
    ADD CONSTRAINT ck_key_slot_parameters CHECK (
        (slot_type = 'NORMAL' AND kdf_profile IS NOT NULL
            AND kdf_salt IS NOT NULL AND wrap_salt IS NOT NULL AND recovery_salt IS NULL)
        OR (slot_type = 'RECOVERY' AND kdf_profile IS NULL
            AND kdf_salt IS NULL AND wrap_salt IS NULL AND recovery_salt IS NOT NULL)
    );

ALTER TABLE vault_key_slot
    ADD CONSTRAINT ck_vault_key_slot_delete_audit CHECK (
        (NOT is_deleted AND delete_user IS NULL AND gmt_deleted IS NULL)
        OR (is_deleted AND gmt_deleted IS NOT NULL)
    );

COMMENT ON TABLE vault_key_slot IS '每代正常与恢复 VMK 密钥槽；仅保存公开参数和经过认证加密的 VMK';

COMMENT ON COLUMN vault_key_slot.id IS '内部逻辑 ID，由应用使用 IdWorker / ASSIGN_ID 生成';
COMMENT ON COLUMN vault_key_slot.vault_id IS '内部密码库逻辑 ID';
COMMENT ON COLUMN vault_key_slot.generation IS '所属代次';
COMMENT ON COLUMN vault_key_slot.slot_id IS '公开密钥槽 ID；每次重建槽生成新值';
COMMENT ON COLUMN vault_key_slot.slot_type IS 'NORMAL=主密码加账户密钥，RECOVERY=独立恢复密钥';
COMMENT ON COLUMN vault_key_slot.key_id IS 'NORMAL 对应 accountKeyId，RECOVERY 对应 recoveryKeyId；不是秘密本身';
COMMENT ON COLUMN vault_key_slot.format_version IS '密文盒版本，v1 仅支持 1';
COMMENT ON COLUMN vault_key_slot.algorithm IS '认证加密算法，v1 固定 A256GCM';
COMMENT ON COLUMN vault_key_slot.iv IS '每次加密独立生成的 12 字节 IV';
COMMENT ON COLUMN vault_key_slot.ciphertext IS '32 字节 VMK 密文及末尾 16 字节 GCM 标签';
COMMENT ON COLUMN vault_key_slot.kdf_profile IS '正常槽固定 KDF 档案，不接收任意内存或迭代参数';
COMMENT ON COLUMN vault_key_slot.kdf_salt IS '正常槽公开 Argon2 盐';
COMMENT ON COLUMN vault_key_slot.wrap_salt IS '正常槽公开 HKDF 盐';
COMMENT ON COLUMN vault_key_slot.recovery_salt IS '恢复槽公开 HKDF 盐';
COMMENT ON COLUMN vault_key_slot.gmt_create IS '创建时间';
COMMENT ON COLUMN vault_key_slot.gmt_modified IS '更新时间，由应用更新，DEFAULT 不会自动更新';
COMMENT ON COLUMN vault_key_slot.create_user IS '创建人系统用户 ID，由服务端填充；系统任务或未知身份事件可为空';
COMMENT ON COLUMN vault_key_slot.update_user IS '最近更新人系统用户 ID，由服务端填充；系统任务可为空';
COMMENT ON COLUMN vault_key_slot.is_deleted IS '逻辑删除标记，false=有效、true=已删除';
COMMENT ON COLUMN vault_key_slot.delete_user IS '执行逻辑删除的系统用户 ID；系统清理任务可为空，不使用伪造的用户 ID';
COMMENT ON COLUMN vault_key_slot.gmt_deleted IS '逻辑删除时间，删除时与标记及删除人一起写入';

CREATE TABLE vault_item (
    id                            bigint NOT NULL PRIMARY KEY,
    vault_id                      bigint NOT NULL,
    generation                    bigint NOT NULL,
    key_epoch                     bigint NOT NULL,
    item_id                       uuid NOT NULL,
    content_version               bigint NOT NULL,
    row_version                   bigint NOT NULL,
    wrapped_dek_format_version    smallint NOT NULL,
    wrapped_dek_algorithm         varchar(16) NOT NULL,
    wrapped_dek_iv                bytea NOT NULL,
    wrapped_dek_ciphertext        bytea NOT NULL,
    encrypted_item_format_version smallint NOT NULL,
    encrypted_item_algorithm      varchar(16) NOT NULL,
    encrypted_item_iv             bytea NOT NULL,
    encrypted_item_ciphertext     bytea NOT NULL,
    gmt_create                    timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified                  timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user                   bigint,
    update_user                   bigint,
    is_deleted                    boolean DEFAULT false NOT NULL,
    delete_user                   bigint,
    gmt_deleted                   timestamp with time zone
);

ALTER TABLE vault_item
    ADD UNIQUE (vault_id, generation, item_id);

CREATE INDEX idx_vault_item_deleted
    ON vault_item (gmt_deleted, id)
    WHERE (is_deleted = true);

CREATE INDEX vault_item_deleted_page_idx
    ON vault_item (vault_id asc, generation asc, gmt_deleted desc, item_id asc)
    WHERE (is_deleted = true);

CREATE INDEX vault_item_deleted_expiry_idx
    ON vault_item (gmt_deleted, vault_id)
    WHERE (is_deleted = true);

ALTER TABLE vault_item
    ADD CONSTRAINT vault_item_id_check CHECK (
        id > 0
    );

ALTER TABLE vault_item
    ADD CONSTRAINT vault_item_generation_check CHECK (
        generation BETWEEN 1 AND 9007199254740991
    );

ALTER TABLE vault_item
    ADD CONSTRAINT vault_item_key_epoch_check CHECK (
        key_epoch BETWEEN 1 AND 9007199254740991
    );

ALTER TABLE vault_item
    ADD CONSTRAINT vault_item_content_version_check CHECK (
        content_version BETWEEN 1 AND 9007199254740991
    );

ALTER TABLE vault_item
    ADD CONSTRAINT vault_item_row_version_check CHECK (
        row_version BETWEEN 1 AND 9007199254740991
    );

ALTER TABLE vault_item
    ADD CONSTRAINT vault_item_wrapped_dek_format_version_check CHECK (
        wrapped_dek_format_version = 1
    );

ALTER TABLE vault_item
    ADD CONSTRAINT vault_item_wrapped_dek_algorithm_check CHECK (
        wrapped_dek_algorithm = 'A256GCM'
    );

ALTER TABLE vault_item
    ADD CONSTRAINT vault_item_wrapped_dek_iv_check CHECK (
        octet_length(wrapped_dek_iv) = 12
    );

ALTER TABLE vault_item
    ADD CONSTRAINT vault_item_wrapped_dek_ciphertext_check CHECK (
        octet_length(wrapped_dek_ciphertext) = 48
    );

ALTER TABLE vault_item
    ADD CONSTRAINT vault_item_encrypted_item_format_version_check CHECK (
        encrypted_item_format_version = 1
    );

ALTER TABLE vault_item
    ADD CONSTRAINT vault_item_encrypted_item_algorithm_check CHECK (
        encrypted_item_algorithm = 'A256GCM'
    );

ALTER TABLE vault_item
    ADD CONSTRAINT vault_item_encrypted_item_iv_check CHECK (
        octet_length(encrypted_item_iv) = 12
    );

ALTER TABLE vault_item
    ADD CONSTRAINT vault_item_encrypted_item_ciphertext_check CHECK (
        octet_length(encrypted_item_ciphertext) BETWEEN 17 AND 16400
    );

ALTER TABLE vault_item
    ADD CONSTRAINT ck_vault_item_delete_audit CHECK (
        (NOT is_deleted AND delete_user IS NULL AND gmt_deleted IS NULL)
        OR (is_deleted AND gmt_deleted IS NOT NULL)
    );

COMMENT ON TABLE vault_item IS '整条加密的密码条目；暂存和旧代共用本表，不保存可搜索明文或长期历史版本';

COMMENT ON COLUMN vault_item.id IS '内部逻辑 ID，由应用使用 IdWorker / ASSIGN_ID 生成';
COMMENT ON COLUMN vault_item.vault_id IS '内部密码库逻辑 ID';
COMMENT ON COLUMN vault_item.generation IS '所属代次；普通查询只能读取活动代';
COMMENT ON COLUMN vault_item.key_epoch IS '密钥代次，由 Service 在事务内校验与所属代一致';
COMMENT ON COLUMN vault_item.item_id IS '公开条目 ID，库内跨轮换保持稳定';
COMMENT ON COLUMN vault_item.content_version IS '用于 AAD 的内容版本；普通编辑递增，完整轮换保持原值';
COMMENT ON COLUMN vault_item.row_version IS '服务端行版本；普通编辑递增，新代重新从 1 开始';
COMMENT ON COLUMN vault_item.wrapped_dek_format_version IS '条目密钥密文盒版本';
COMMENT ON COLUMN vault_item.wrapped_dek_algorithm IS '条目密钥认证加密算法';
COMMENT ON COLUMN vault_item.wrapped_dek_iv IS '包装 DEK 使用的独立随机 IV';
COMMENT ON COLUMN vault_item.wrapped_dek_ciphertext IS '32 字节 DEK 密文及 16 字节认证标签';
COMMENT ON COLUMN vault_item.encrypted_item_format_version IS '条目内容密文盒版本';
COMMENT ON COLUMN vault_item.encrypted_item_algorithm IS '条目内容认证加密算法';
COMMENT ON COLUMN vault_item.encrypted_item_iv IS '加密条目使用的独立随机 IV';
COMMENT ON COLUMN vault_item.encrypted_item_ciphertext IS '最多 16 KiB 明文对应的密文与 16 字节认证标签';
COMMENT ON COLUMN vault_item.gmt_create IS '创建时间';
COMMENT ON COLUMN vault_item.gmt_modified IS '更新时间，由应用更新，DEFAULT 不会自动更新';
COMMENT ON COLUMN vault_item.create_user IS '创建人系统用户 ID，由服务端填充；系统任务或未知身份事件可为空';
COMMENT ON COLUMN vault_item.update_user IS '最近更新人系统用户 ID，由服务端填充；系统任务可为空';
COMMENT ON COLUMN vault_item.is_deleted IS '逻辑删除标记，false=有效、true=已删除';
COMMENT ON COLUMN vault_item.delete_user IS '执行逻辑删除的系统用户 ID；系统清理任务可为空，不使用伪造的用户 ID';
COMMENT ON COLUMN vault_item.gmt_deleted IS '逻辑删除时间，删除时与标记及删除人一起写入';

CREATE TABLE vault_rotation (
    id                           bigint NOT NULL PRIMARY KEY,
    rotation_id                  uuid NOT NULL,
    vault_id                     bigint NOT NULL,
    mode                         varchar(16) NOT NULL,
    status                       varchar(16) NOT NULL,
    source_generation            bigint,
    target_generation            bigint NOT NULL,
    expected_meta_revision       bigint NOT NULL,
    expected_collection_revision bigint NOT NULL,
    started_auth_epoch           bigint NOT NULL,
    session_binding_id           uuid NOT NULL,
    expected_item_count          integer NOT NULL,
    verified_manifest_digest     bytea,
    commit_receipt               jsonb,
    expires_at                   timestamp with time zone NOT NULL,
    finished_at                  timestamp with time zone,
    gmt_create                   timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified                 timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user                  bigint,
    update_user                  bigint,
    is_deleted                   boolean DEFAULT false NOT NULL,
    delete_user                  bigint,
    gmt_deleted                  timestamp with time zone
);

ALTER TABLE vault_rotation
    ADD UNIQUE (rotation_id);

ALTER TABLE vault_rotation
    ADD UNIQUE (vault_id, target_generation);

CREATE UNIQUE INDEX uk_vault_rotation_open
    ON vault_rotation (vault_id)
    WHERE status = 'UPLOADING' AND is_deleted = false;

CREATE INDEX idx_vault_rotation_source
    ON vault_rotation (vault_id, source_generation);

CREATE INDEX idx_vault_rotation_expiry
    ON vault_rotation (expires_at, id)
    WHERE status = 'UPLOADING';

ALTER TABLE vault_rotation
    ADD CONSTRAINT vault_rotation_id_check CHECK (
        id > 0
    );

ALTER TABLE vault_rotation
    ADD CONSTRAINT vault_rotation_mode_check CHECK (
        mode IN ('ROTATION', 'RESTORE')
    );

ALTER TABLE vault_rotation
    ADD CONSTRAINT vault_rotation_status_check CHECK (
        status IN ('UPLOADING', 'COMMITTED', 'CANCELLED', 'EXPIRED')
    );

ALTER TABLE vault_rotation
    ADD CONSTRAINT vault_rotation_source_generation_check CHECK (
        source_generation BETWEEN 1 AND 9007199254740991
    );

ALTER TABLE vault_rotation
    ADD CONSTRAINT vault_rotation_target_generation_check CHECK (
        target_generation BETWEEN 1 AND 9007199254740991
    );

ALTER TABLE vault_rotation
    ADD CONSTRAINT vault_rotation_expected_meta_revision_check CHECK (
        expected_meta_revision BETWEEN 1 AND 9007199254740991
    );

ALTER TABLE vault_rotation
    ADD CONSTRAINT vault_rotation_expected_collection_revision_check CHECK (
        expected_collection_revision BETWEEN 1 AND 9007199254740991
    );

ALTER TABLE vault_rotation
    ADD CONSTRAINT vault_rotation_started_auth_epoch_check CHECK (
        started_auth_epoch BETWEEN 1 AND 9007199254740991
    );

ALTER TABLE vault_rotation
    ADD CONSTRAINT vault_rotation_expected_item_count_check CHECK (
        expected_item_count >= 0
    );

ALTER TABLE vault_rotation
    ADD CONSTRAINT vault_rotation_verified_manifest_digest_check CHECK (
        octet_length(verified_manifest_digest) = 32
    );

ALTER TABLE vault_rotation
    ADD CONSTRAINT vault_rotation_commit_receipt_check CHECK (
        jsonb_typeof(commit_receipt) = 'object' AND octet_length(commit_receipt::text) <= 4096
    );

ALTER TABLE vault_rotation
    ADD CONSTRAINT ck_rotation_source CHECK (
        (mode = 'ROTATION' AND source_generation IS NOT NULL)
        OR mode = 'RESTORE'
    );

ALTER TABLE vault_rotation
    ADD CONSTRAINT ck_rotation_generation CHECK (
        source_generation IS NULL OR target_generation > source_generation
    );

ALTER TABLE vault_rotation
    ADD CONSTRAINT ck_rotation_deadline CHECK (
        expires_at > gmt_create
        AND expires_at <= gmt_create + INTERVAL '30 minutes'
    );

ALTER TABLE vault_rotation
    ADD CONSTRAINT ck_rotation_terminal CHECK (
        (status = 'UPLOADING' AND finished_at IS NULL)
        OR (status <> 'UPLOADING' AND finished_at IS NOT NULL)
    );

ALTER TABLE vault_rotation
    ADD CONSTRAINT ck_rotation_receipt CHECK (
        (status = 'COMMITTED' AND commit_receipt IS NOT NULL AND verified_manifest_digest IS NOT NULL)
        OR (status <> 'COMMITTED' AND commit_receipt IS NULL AND verified_manifest_digest IS NULL)
    );

ALTER TABLE vault_rotation
    ADD CONSTRAINT ck_vault_rotation_delete_audit CHECK (
        (NOT is_deleted AND delete_user IS NULL AND gmt_deleted IS NULL)
        OR (is_deleted AND gmt_deleted IS NOT NULL)
    );

ALTER TABLE vault_rotation
    ADD CONSTRAINT ck_vault_rotation_delete_state CHECK (
        NOT is_deleted OR status IN ('COMMITTED', 'CANCELLED', 'EXPIRED')
    );

COMMENT ON TABLE vault_rotation IS '完整轮换与备份恢复任务；终态回执持久化，用于提交响应丢失后的结果确认';

COMMENT ON COLUMN vault_rotation.id IS '内部逻辑 ID，由应用使用 IdWorker / ASSIGN_ID 生成';
COMMENT ON COLUMN vault_rotation.rotation_id IS '公开任务 ID，不代替账户和会话授权';
COMMENT ON COLUMN vault_rotation.vault_id IS '目标密码库';
COMMENT ON COLUMN vault_rotation.mode IS 'ROTATION=已有库换密钥，RESTORE=向未初始化或空库恢复备份';
COMMENT ON COLUMN vault_rotation.status IS 'UPLOADING=可上传验证，其他状态为不可逆终态';
COMMENT ON COLUMN vault_rotation.source_generation IS '开始时的活动代；目标未初始化时为 NULL';
COMMENT ON COLUMN vault_rotation.target_generation IS '全新暂存代，取消后不复用';
COMMENT ON COLUMN vault_rotation.expected_meta_revision IS '开始时锁定的元数据版本';
COMMENT ON COLUMN vault_rotation.expected_collection_revision IS '开始时锁定的集合版本';
COMMENT ON COLUMN vault_rotation.started_auth_epoch IS '开始时的认证代次；外部敏感变更后禁止旧任务继续提交';
COMMENT ON COLUMN vault_rotation.session_binding_id IS '服务端生成的逻辑会话标识；会话 ID 更新时保持，不是 Cookie 或 Session ID';
COMMENT ON COLUMN vault_rotation.expected_item_count IS '登记的预期条目数量；提交还必须检查逐项集合';
COMMENT ON COLUMN vault_rotation.verified_manifest_digest IS '客户端完整下载校验后提交的规范暂存密文清单摘要，不代表服务器验证了明文';
COMMENT ON COLUMN vault_rotation.commit_receipt IS '仅含提交结果、代次和版本的公开回执，不能含秘密或会话令牌';
COMMENT ON COLUMN vault_rotation.expires_at IS '最长 30 分钟绝对截止时间；二次认证不会延长';
COMMENT ON COLUMN vault_rotation.finished_at IS '提交、取消或超时的终态时间';
COMMENT ON COLUMN vault_rotation.gmt_create IS '创建时间';
COMMENT ON COLUMN vault_rotation.gmt_modified IS '更新时间，由应用更新，DEFAULT 不会自动更新';
COMMENT ON COLUMN vault_rotation.create_user IS '创建人系统用户 ID，由服务端填充；系统任务或未知身份事件可为空';
COMMENT ON COLUMN vault_rotation.update_user IS '最近更新人系统用户 ID，由服务端填充；系统任务可为空';
COMMENT ON COLUMN vault_rotation.is_deleted IS '逻辑删除标记，false=有效、true=已删除';
COMMENT ON COLUMN vault_rotation.delete_user IS '执行逻辑删除的系统用户 ID；系统清理任务可为空，不使用伪造的用户 ID';
COMMENT ON COLUMN vault_rotation.gmt_deleted IS '逻辑删除时间，删除时与标记及删除人一起写入';

CREATE TABLE vault_rotation_expected_item (
    id                     bigint NOT NULL PRIMARY KEY,
    rotation_id            bigint NOT NULL,
    item_id                uuid NOT NULL,
    source_content_version bigint,
    source_row_version     bigint,
    target_content_version bigint NOT NULL,
    gmt_create             timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified           timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user            bigint,
    update_user            bigint,
    is_deleted             boolean DEFAULT false NOT NULL,
    delete_user            bigint,
    gmt_deleted            timestamp with time zone
);

CREATE UNIQUE INDEX uk_vault_rotation_expected_item_rotation_item
    ON vault_rotation_expected_item (rotation_id, item_id);

ALTER TABLE vault_rotation_expected_item
    ADD CONSTRAINT vault_rotation_expected_item_id_check CHECK (
        id > 0
    );

ALTER TABLE vault_rotation_expected_item
    ADD CONSTRAINT vault_rotation_expected_item_source_content_version_check CHECK (
        source_content_version BETWEEN 1 AND 9007199254740991
    );

ALTER TABLE vault_rotation_expected_item
    ADD CONSTRAINT vault_rotation_expected_item_source_row_version_check CHECK (
        source_row_version BETWEEN 1 AND 9007199254740991
    );

ALTER TABLE vault_rotation_expected_item
    ADD CONSTRAINT vault_rotation_expected_item_target_content_version_check CHECK (
        target_content_version BETWEEN 1 AND 9007199254740991
    );

ALTER TABLE vault_rotation_expected_item
    ADD CONSTRAINT ck_rotation_expected_source CHECK (
        (source_content_version IS NULL) = (source_row_version IS NULL)
    );

ALTER TABLE vault_rotation_expected_item
    ADD CONSTRAINT ck_vault_rotation_expected_item_delete_audit CHECK (
        (NOT is_deleted AND delete_user IS NULL AND gmt_deleted IS NULL)
        OR (is_deleted AND gmt_deleted IS NOT NULL)
    );

COMMENT ON TABLE vault_rotation_expected_item IS '轮换开始时冻结的逐项集合，防止只按条目数量提交造成缺项或调包';

COMMENT ON COLUMN vault_rotation_expected_item.id IS '内部记录 ID，由应用使用 IdWorker / ASSIGN_ID 生成';
COMMENT ON COLUMN vault_rotation_expected_item.rotation_id IS '内部轮换任务逻辑 ID';
COMMENT ON COLUMN vault_rotation_expected_item.item_id IS '预期目标条目 ID';
COMMENT ON COLUMN vault_rotation_expected_item.source_content_version IS '轮换源内容版本；备份恢复模式为 NULL';
COMMENT ON COLUMN vault_rotation_expected_item.source_row_version IS '轮换源行版本；备份恢复模式为 NULL';
COMMENT ON COLUMN vault_rotation_expected_item.target_content_version IS '完整轮换保持源版本；备份恢复在新上下文中固定从 1 开始';
COMMENT ON COLUMN vault_rotation_expected_item.gmt_create IS '创建时间';
COMMENT ON COLUMN vault_rotation_expected_item.gmt_modified IS '更新时间，由应用更新，DEFAULT 不会自动更新';
COMMENT ON COLUMN vault_rotation_expected_item.create_user IS '创建人系统用户 ID，由服务端填充；系统任务或未知身份事件可为空';
COMMENT ON COLUMN vault_rotation_expected_item.update_user IS '最近更新人系统用户 ID，由服务端填充；系统任务可为空';
COMMENT ON COLUMN vault_rotation_expected_item.is_deleted IS '逻辑删除标记，false=有效、true=已删除';
COMMENT ON COLUMN vault_rotation_expected_item.delete_user IS '执行逻辑删除的系统用户 ID；系统清理任务可为空，不使用伪造的用户 ID';
COMMENT ON COLUMN vault_rotation_expected_item.gmt_deleted IS '逻辑删除时间，删除时与标记及删除人一起写入';

CREATE TABLE vault_rotation_batch (
    id             bigint NOT NULL PRIMARY KEY,
    rotation_id    bigint NOT NULL,
    batch_id       uuid NOT NULL,
    request_digest bytea NOT NULL,
    item_count     integer NOT NULL,
    gmt_create     timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified   timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user    bigint,
    update_user    bigint,
    is_deleted     boolean DEFAULT false NOT NULL,
    delete_user    bigint,
    gmt_deleted    timestamp with time zone
);

ALTER TABLE vault_rotation_batch
    ADD UNIQUE (rotation_id, batch_id);

ALTER TABLE vault_rotation_batch
    ADD CONSTRAINT vault_rotation_batch_id_check CHECK (
        id > 0
    );

ALTER TABLE vault_rotation_batch
    ADD CONSTRAINT vault_rotation_batch_request_digest_check CHECK (
        octet_length(request_digest) = 32
    );

ALTER TABLE vault_rotation_batch
    ADD CONSTRAINT vault_rotation_batch_item_count_check CHECK (
        item_count BETWEEN 1 AND 100
    );

ALTER TABLE vault_rotation_batch
    ADD CONSTRAINT ck_vault_rotation_batch_delete_audit CHECK (
        (NOT is_deleted AND delete_user IS NULL AND gmt_deleted IS NULL)
        OR (is_deleted AND gmt_deleted IS NOT NULL)
    );

COMMENT ON TABLE vault_rotation_batch IS '暂存批次持久化回执；批次登记与条目写入在同一数据库事务内完成';

COMMENT ON COLUMN vault_rotation_batch.id IS '内部逻辑 ID，由应用使用 IdWorker / ASSIGN_ID 生成';
COMMENT ON COLUMN vault_rotation_batch.rotation_id IS '内部轮换任务逻辑 ID';
COMMENT ON COLUMN vault_rotation_batch.batch_id IS '客户端批次 ID，同任务内唯一';
COMMENT ON COLUMN vault_rotation_batch.request_digest IS '规范请求 SHA-256 摘要；同批次不同内容必须拒绝';
COMMENT ON COLUMN vault_rotation_batch.item_count IS '本批次条目数量；请求体还需限制为 1 MiB';
COMMENT ON COLUMN vault_rotation_batch.gmt_create IS '创建时间';
COMMENT ON COLUMN vault_rotation_batch.gmt_modified IS '更新时间，由应用更新，DEFAULT 不会自动更新';
COMMENT ON COLUMN vault_rotation_batch.create_user IS '创建人系统用户 ID，由服务端填充；系统任务或未知身份事件可为空';
COMMENT ON COLUMN vault_rotation_batch.update_user IS '最近更新人系统用户 ID，由服务端填充；系统任务可为空';
COMMENT ON COLUMN vault_rotation_batch.is_deleted IS '逻辑删除标记，false=有效、true=已删除';
COMMENT ON COLUMN vault_rotation_batch.delete_user IS '执行逻辑删除的系统用户 ID；系统清理任务可为空，不使用伪造的用户 ID';
COMMENT ON COLUMN vault_rotation_batch.gmt_deleted IS '逻辑删除时间，删除时与标记及删除人一起写入';

CREATE TABLE vault_idempotency_record (
    id              bigint NOT NULL PRIMARY KEY,
    account_id      bigint NOT NULL,
    operation       varchar(32) NOT NULL,
    idempotency_key uuid NOT NULL,
    request_digest  bytea NOT NULL,
    http_status     smallint NOT NULL,
    response_body   jsonb NOT NULL,
    gmt_create      timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified    timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user     bigint,
    update_user     bigint,
    is_deleted      boolean DEFAULT false NOT NULL,
    delete_user     bigint,
    gmt_deleted     timestamp with time zone
);

ALTER TABLE vault_idempotency_record
    ADD CONSTRAINT vault_idempotency_record_account_id_operation_idempotency_k_key UNIQUE (account_id, operation, idempotency_key);

ALTER TABLE vault_idempotency_record
    ADD CONSTRAINT vault_idempotency_record_id_check CHECK (
        id > 0
    );

ALTER TABLE vault_idempotency_record
    ADD CONSTRAINT vault_idempotency_record_operation_check CHECK (
        operation IN (
            'INITIALIZE', 'CREATE_ITEM', 'UPDATE_ITEM', 'DELETE_ITEM', 'DELETE_GROUP',
            'BATCH_ITEMS', 'RESTORE_ITEM', 'PURGE_ITEM', 'CHANGE_MASTER', 'ROTATION_START',
            'ROTATION_COMMIT', 'ROTATION_CANCEL', 'ROTATION_RESUME', 'RESTORE_START'
        )
    );

ALTER TABLE vault_idempotency_record
    ADD CONSTRAINT vault_idempotency_record_request_digest_check CHECK (
        octet_length(request_digest) = 32
    );

ALTER TABLE vault_idempotency_record
    ADD CONSTRAINT vault_idempotency_record_http_status_check CHECK (
        http_status BETWEEN 200 AND 299
    );

ALTER TABLE vault_idempotency_record
    ADD CONSTRAINT vault_idempotency_record_response_body_check CHECK (
        jsonb_typeof(response_body) = 'object' AND octet_length(response_body::text) <= 65536
    );

ALTER TABLE vault_idempotency_record
    ADD CONSTRAINT ck_vault_idempotency_record_delete_audit CHECK (
        (NOT is_deleted AND delete_user IS NULL AND gmt_deleted IS NULL)
        OR (is_deleted AND gmt_deleted IS NOT NULL)
    );

COMMENT ON TABLE vault_idempotency_record IS '业务写请求的持久化幂等回执；与对应业务变更同事务提交，不依赖 Redis';

COMMENT ON COLUMN vault_idempotency_record.id IS '内部逻辑 ID，由应用使用 IdWorker / ASSIGN_ID 生成';
COMMENT ON COLUMN vault_idempotency_record.account_id IS '所属认证账户';
COMMENT ON COLUMN vault_idempotency_record.operation IS '业务操作类型；批次幂等使用 rotation_batch';
COMMENT ON COLUMN vault_idempotency_record.idempotency_key IS '客户端随机幂等键';
COMMENT ON COLUMN vault_idempotency_record.request_digest IS '绑定账户、操作及规范业务参数的 SHA-256 摘要';
COMMENT ON COLUMN vault_idempotency_record.http_status IS '已成功提交结果的真实 HTTP 状态';
COMMENT ON COLUMN vault_idempotency_record.response_body IS '仅保存最小公开 JSON 回执；禁止保存任何解密秘密、MFA 恢复码或会话令牌';
COMMENT ON COLUMN vault_idempotency_record.gmt_create IS '创建时间';
COMMENT ON COLUMN vault_idempotency_record.gmt_modified IS '更新时间，由应用更新，DEFAULT 不会自动更新';
COMMENT ON COLUMN vault_idempotency_record.create_user IS '创建人系统用户 ID，由服务端填充；系统任务或未知身份事件可为空';
COMMENT ON COLUMN vault_idempotency_record.update_user IS '最近更新人系统用户 ID，由服务端填充；系统任务可为空';
COMMENT ON COLUMN vault_idempotency_record.is_deleted IS '逻辑删除标记，false=有效、true=已删除';
COMMENT ON COLUMN vault_idempotency_record.delete_user IS '执行逻辑删除的系统用户 ID；系统清理任务可为空，不使用伪造的用户 ID';
COMMENT ON COLUMN vault_idempotency_record.gmt_deleted IS '逻辑删除时间，删除时与标记及删除人一起写入';

CREATE TABLE vault_session_revocation_outbox (
    id              bigint NOT NULL PRIMARY KEY,
    account_id      bigint NOT NULL,
    auth_epoch      bigint NOT NULL,
    status          varchar(16) DEFAULT 'PENDING' NOT NULL,
    attempts        integer DEFAULT 0 NOT NULL,
    available_at    timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    lease_until     timestamp with time zone,
    last_error_code varchar(64),
    completed_at    timestamp with time zone,
    gmt_create      timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified    timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user     bigint,
    update_user     bigint,
    is_deleted      boolean DEFAULT false NOT NULL,
    delete_user     bigint,
    gmt_deleted     timestamp with time zone
);

ALTER TABLE vault_session_revocation_outbox
    ADD UNIQUE (account_id, auth_epoch);

CREATE INDEX idx_vault_revocation_ready
    ON vault_session_revocation_outbox (available_at, id)
    WHERE status = 'PENDING';

CREATE INDEX idx_vault_revocation_lease
    ON vault_session_revocation_outbox (lease_until, id)
    WHERE status = 'PROCESSING';

ALTER TABLE vault_session_revocation_outbox
    ADD CONSTRAINT vault_session_revocation_outbox_id_check CHECK (
        id > 0
    );

ALTER TABLE vault_session_revocation_outbox
    ADD CONSTRAINT vault_session_revocation_outbox_auth_epoch_check CHECK (
        auth_epoch BETWEEN 1 AND 9007199254740991
    );

ALTER TABLE vault_session_revocation_outbox
    ADD CONSTRAINT vault_session_revocation_outbox_status_check CHECK (
        status IN ('PENDING', 'PROCESSING', 'DONE')
    );

ALTER TABLE vault_session_revocation_outbox
    ADD CONSTRAINT vault_session_revocation_outbox_attempts_check CHECK (
        attempts >= 0
    );

ALTER TABLE vault_session_revocation_outbox
    ADD CONSTRAINT ck_revocation_lease CHECK (
        (status = 'PROCESSING' AND lease_until IS NOT NULL)
        OR (status <> 'PROCESSING' AND lease_until IS NULL)
    );

ALTER TABLE vault_session_revocation_outbox
    ADD CONSTRAINT ck_revocation_completed CHECK (
        (status = 'DONE' AND completed_at IS NOT NULL)
        OR (status <> 'DONE' AND completed_at IS NULL)
    );

ALTER TABLE vault_session_revocation_outbox
    ADD CONSTRAINT ck_vault_session_revocation_outbox_delete_audit CHECK (
        (NOT is_deleted AND delete_user IS NULL AND gmt_deleted IS NULL)
        OR (is_deleted AND gmt_deleted IS NOT NULL)
    );

ALTER TABLE vault_session_revocation_outbox
    ADD CONSTRAINT ck_vault_session_revocation_outbox_delete_state CHECK (
        NOT is_deleted OR status = 'DONE'
    );

COMMENT ON TABLE vault_session_revocation_outbox IS '数据库事务内产生的 Redis 旧会话撤销任务；认证代次是立即生效的授权依据';

COMMENT ON COLUMN vault_session_revocation_outbox.id IS '内部逻辑 ID，由应用使用 IdWorker / ASSIGN_ID 生成';
COMMENT ON COLUMN vault_session_revocation_outbox.account_id IS '待清理会话的认证账户';
COMMENT ON COLUMN vault_session_revocation_outbox.auth_epoch IS '清理会话代次小于该值的会话，不能删除之后新建的会话';
COMMENT ON COLUMN vault_session_revocation_outbox.status IS 'PENDING=待重试，PROCESSING=持有租约，DONE=已完成';
COMMENT ON COLUMN vault_session_revocation_outbox.attempts IS '处理次数';
COMMENT ON COLUMN vault_session_revocation_outbox.available_at IS '下一次可领取时间，失败按退避策略重试';
COMMENT ON COLUMN vault_session_revocation_outbox.lease_until IS '工作线程租约截止，崩溃后可重新领取';
COMMENT ON COLUMN vault_session_revocation_outbox.last_error_code IS '服务端固定错误码，不记录异常正文或 Session ID';
COMMENT ON COLUMN vault_session_revocation_outbox.completed_at IS '完成清理时间';
COMMENT ON COLUMN vault_session_revocation_outbox.gmt_create IS '创建时间';
COMMENT ON COLUMN vault_session_revocation_outbox.gmt_modified IS '更新时间，由应用更新，DEFAULT 不会自动更新';
COMMENT ON COLUMN vault_session_revocation_outbox.create_user IS '创建人系统用户 ID，由服务端填充；系统任务或未知身份事件可为空';
COMMENT ON COLUMN vault_session_revocation_outbox.update_user IS '最近更新人系统用户 ID，由服务端填充；系统任务可为空';
COMMENT ON COLUMN vault_session_revocation_outbox.is_deleted IS '逻辑删除标记，false=有效、true=已删除';
COMMENT ON COLUMN vault_session_revocation_outbox.delete_user IS '执行逻辑删除的系统用户 ID；系统清理任务可为空，不使用伪造的用户 ID';
COMMENT ON COLUMN vault_session_revocation_outbox.gmt_deleted IS '逻辑删除时间，删除时与标记及删除人一起写入';

CREATE TABLE vault_audit_event (
    id           bigint NOT NULL PRIMARY KEY,
    account_id   bigint,
    vault_id     bigint,
    action       varchar(32) NOT NULL,
    result       varchar(16) NOT NULL,
    error_code   varchar(64),
    request_id   uuid NOT NULL,
    gmt_create   timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user  bigint,
    update_user  bigint,
    is_deleted   boolean DEFAULT false NOT NULL,
    delete_user  bigint,
    gmt_deleted  timestamp with time zone
);

CREATE INDEX idx_vault_audit_account_time
    ON vault_audit_event (account_id asc, gmt_create desc, id asc);

CREATE INDEX idx_vault_audit_vault_time
    ON vault_audit_event (vault_id asc, gmt_create desc, id asc);

ALTER TABLE vault_audit_event
    ADD CONSTRAINT vault_audit_event_id_check CHECK (
        id > 0
    );

ALTER TABLE vault_audit_event
    ADD CONSTRAINT vault_audit_event_action_check CHECK (
        action IN (
            'LOGIN', 'LOGOUT', 'PASSKEY_REGISTER', 'PASSKEY_AUTHENTICATE', 'PASSKEY_REVOKE',
            'MFA_RECOVERY', 'RECOVERY_CODES_ISSUE', 'RECOVERY_CODES_CONFIRM', 'INITIALIZE',
            'ITEM_CREATE', 'ITEM_UPDATE', 'ITEM_DELETE', 'ITEM_RESTORE', 'ITEM_PURGE',
            'CHANGE_MASTER', 'ROTATION_START', 'ROTATION_COMMIT', 'ROTATION_CANCEL',
            'ROTATION_RESUME', 'ROTATION_EXPIRE', 'RESTORE_START', 'BACKUP_DOWNLOAD', 'SESSION_REJECT'
        )
    );

ALTER TABLE vault_audit_event
    ADD CONSTRAINT vault_audit_event_result_check CHECK (
        result IN ('SUCCESS', 'DENIED', 'FAILURE')
    );

ALTER TABLE vault_audit_event
    ADD CONSTRAINT ck_vault_audit_event_delete_audit CHECK (
        (NOT is_deleted AND delete_user IS NULL AND gmt_deleted IS NULL)
        OR (is_deleted AND gmt_deleted IS NOT NULL)
    );

COMMENT ON TABLE vault_audit_event IS '认证、密文下载和写入审计；不记录请求正文、条目内容、恢复码或密钥文件';

COMMENT ON COLUMN vault_audit_event.id IS '内部逻辑 ID，由应用使用 IdWorker / ASSIGN_ID 生成';
COMMENT ON COLUMN vault_audit_event.account_id IS '可识别时的认证账户；未知账户登录失败可以为空';
COMMENT ON COLUMN vault_audit_event.vault_id IS '所属密码库；初始化前的认证事件可以为空';
COMMENT ON COLUMN vault_audit_event.action IS '固定审计动作；不允许客户端指定任意动作字符串';
COMMENT ON COLUMN vault_audit_event.result IS '审计结果';
COMMENT ON COLUMN vault_audit_event.error_code IS '服务端固定机器错误码；不拼接用户输入';
COMMENT ON COLUMN vault_audit_event.request_id IS '服务端生成的请求追踪 ID';
COMMENT ON COLUMN vault_audit_event.gmt_create IS '创建时间';
COMMENT ON COLUMN vault_audit_event.gmt_modified IS '更新时间，由应用更新，DEFAULT 不会自动更新';
COMMENT ON COLUMN vault_audit_event.create_user IS '创建人系统用户 ID，由服务端填充；系统任务或未知身份事件可为空';
COMMENT ON COLUMN vault_audit_event.update_user IS '最近更新人系统用户 ID，由服务端填充；系统任务可为空';
COMMENT ON COLUMN vault_audit_event.is_deleted IS '逻辑删除标记，false=有效、true=已删除';
COMMENT ON COLUMN vault_audit_event.delete_user IS '执行逻辑删除的系统用户 ID；系统清理任务可为空，不使用伪造的用户 ID';
COMMENT ON COLUMN vault_audit_event.gmt_deleted IS '逻辑删除时间，删除时与标记及删除人一起写入';

CREATE TABLE vault_site (
    id           bigint NOT NULL PRIMARY KEY,
    gmt_create   timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user  bigint,
    update_user  bigint,
    is_deleted   boolean DEFAULT false NOT NULL,
    status       smallint DEFAULT 1 NOT NULL,
    site_name    varchar(128) NOT NULL,
    site_domain  varchar(256) NOT NULL,
    sort_order   integer DEFAULT 0
);

CREATE UNIQUE INDEX uk_vs_sd
    ON vault_site (site_domain)
    WHERE is_deleted = false;

ALTER TABLE vault_site
    ADD CONSTRAINT ck_vault_site_status CHECK (
        status IN (0, 1)
    );

COMMENT ON TABLE vault_site IS '密码库站点';

COMMENT ON COLUMN vault_site.id IS '主键';
COMMENT ON COLUMN vault_site.gmt_create IS '创建时间';
COMMENT ON COLUMN vault_site.gmt_modified IS '更新时间';
COMMENT ON COLUMN vault_site.create_user IS '创建者';
COMMENT ON COLUMN vault_site.update_user IS '更新者';
COMMENT ON COLUMN vault_site.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN vault_site.status IS '状态(1:正常; 0:禁用)';
COMMENT ON COLUMN vault_site.site_name IS '站点名称';
COMMENT ON COLUMN vault_site.site_domain IS '站点域名';
COMMENT ON COLUMN vault_site.sort_order IS '排序';

-- 商品管理（对应 20261119_product_management.sql）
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
    ADD CONSTRAINT ck_product_sku_status CHECK (
        status IN ('ENABLED', 'DISABLED')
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

-- 报价单（对应 20261122_quotation.sql）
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
        daily_sequence > 0
    );

ALTER TABLE quotation
    ADD CONSTRAINT ck_quotation_currency CHECK (
        currency IN ('CNY', 'TWD')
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
    ADD CONSTRAINT ck_agent_status CHECK (
        status IN ('ENABLED', 'DISABLED')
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
    base_salary                 numeric(20,6)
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
    ADD CONSTRAINT ck_team_profile_change_snapshot CHECK (
        jsonb_typeof(after_data) = 'object'
        AND (before_data IS NULL OR jsonb_typeof(before_data) = 'object')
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


-- 订单（对应 20261203_order.sql 和 20261215_f0_order_upgrade.sql）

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
    ADD CONSTRAINT ck_payment_account_status CHECK (
        status IN ('ENABLED', 'DISABLED')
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
    ADD CONSTRAINT ck_cost_item_source CHECK (
        source IN ('MANUAL', 'PURCHASE')
    );

ALTER TABLE cost_item
    ADD CONSTRAINT ck_cost_item_status CHECK (
        status IN ('ENABLED', 'DISABLED')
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
    total_amount                numeric(20,6) NOT NULL,
    invoice_type                varchar(16) DEFAULT 'NONE' NOT NULL,
    tax_rate                    numeric(5,2),
    tax_amount                  numeric(20,6) DEFAULT 0 NOT NULL,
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
    cancelled_at                timestamp with time zone,
    original_amount             numeric(20,6) NOT NULL,
    subtotal_amount             numeric(20,6) NOT NULL,
    discount_rate               numeric(5,2),
    discounted_amount           numeric(20,6)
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
    ADD CONSTRAINT ck_sales_order_amounts CHECK (
        original_amount >= 0 AND original_amount <> 'NaN'
        AND subtotal_amount BETWEEN 0 AND original_amount
        AND total_amount BETWEEN 0 AND subtotal_amount
    );

ALTER TABLE sales_order
    ADD CONSTRAINT ck_sales_order_discount CHECK (
        (discount_rate IS NULL OR discounted_amount IS NULL)
        AND (discount_rate IS NULL OR discount_rate BETWEEN 0 AND 100)
        AND (discounted_amount IS NULL OR discounted_amount BETWEEN 0 AND subtotal_amount)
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
    ADD CONSTRAINT ck_sales_order_request CHECK (
        (request_id IS NULL AND request_hash IS NULL)
        OR (request_id IS NOT NULL AND create_user IS NOT NULL AND request_hash IS NOT NULL)
    );

ALTER TABLE sales_order
    ADD CONSTRAINT ck_sales_order_cancel CHECK (
        status <> 'CANCELLED' OR (status_before_cancel IS NOT NULL
            AND status_before_cancel IN ('RECEIVING', 'PENDING_COMPLETION')
            AND cancelled_by IS NOT NULL AND cancel_role_code IS NOT NULL AND cancelled_at IS NOT NULL)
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
COMMENT ON COLUMN sales_order.total_amount IS '应用整单优惠后的订单总售价（不含税）；报价转入与原最终报价金额一致';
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
COMMENT ON COLUMN sales_order.original_amount IS '各行原价合计';
COMMENT ON COLUMN sales_order.subtotal_amount IS '各行成交额合计，即整单优惠前金额';
COMMENT ON COLUMN sales_order.discount_rate IS '整单应付比例，90 表示 9 折，与整单优惠后金额互斥';
COMMENT ON COLUMN sales_order.discounted_amount IS '手填的整单优惠后金额，与整单折扣互斥';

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
    original_amount   numeric(20,6) NOT NULL,
    discount_rate     numeric(5,2),
    discounted_amount numeric(20,6),
    line_amount       numeric(20,6) NOT NULL,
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
COMMENT ON COLUMN sales_order_item.discount_rate IS '行应付比例，90 表示 9 折，与行优惠后金额互斥';
COMMENT ON COLUMN sales_order_item.discounted_amount IS '手填的整行优惠后金额，与行折扣互斥';
COMMENT ON COLUMN sales_order_item.line_amount IS '应用行优惠后的整行成交额';
COMMENT ON COLUMN sales_order_item.remark IS '商品行备注，纯文本';
COMMENT ON COLUMN sales_order_item.sort_order IS '商品行展示顺序，同值时按主键排序';

CREATE TABLE sales_order_payment (
    id                  bigint NOT NULL PRIMARY KEY,
    gmt_create          timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified        timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user         bigint,
    update_user         bigint,
    is_deleted          boolean DEFAULT false NOT NULL,
    order_id            bigint NOT NULL,
    category            varchar(16) NOT NULL,
    amount              numeric(20,6) NOT NULL,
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

CREATE INDEX idx_sales_order_payment_order_status
    ON sales_order_payment (order_id, status)
    WHERE is_deleted = false;

CREATE INDEX idx_sales_order_payment_status_created
    ON sales_order_payment (status, gmt_create DESC, id DESC)
    WHERE is_deleted = false;

CREATE UNIQUE INDEX uk_sales_order_payment_previous
    ON sales_order_payment (previous_payment_id)
    WHERE previous_payment_id IS NOT NULL;

CREATE UNIQUE INDEX uk_sales_order_payment_creator_request
    ON sales_order_payment (create_user, request_id)
    WHERE request_id IS NOT NULL;

ALTER TABLE sales_order_payment
    ADD CONSTRAINT ck_sales_order_payment_category CHECK (
        category IN ('DEPOSIT', 'BALANCE', 'FULL', 'CASH_ON_DELIVERY')
    );

ALTER TABLE sales_order_payment
    ADD CONSTRAINT ck_sales_order_payment_amount CHECK (
        amount > 0 AND amount <> 'NaN'
    );

ALTER TABLE sales_order_payment
    ADD CONSTRAINT ck_sales_order_payment_source CHECK (
        source IN ('SALESPERSON', 'FINANCE')
    );

ALTER TABLE sales_order_payment
    ADD CONSTRAINT ck_sales_order_payment_status CHECK (
        (status IN ('PENDING', 'EFFECTIVE', 'REJECTED') AND status_before_void IS NULL)
        OR (status = 'VOIDED' AND status_before_void IS NOT NULL
            AND status_before_void IN ('PENDING', 'EFFECTIVE', 'REJECTED'))
    );

ALTER TABLE sales_order_payment
    ADD CONSTRAINT ck_sales_order_payment_review CHECK (
        COALESCE(status_before_void, status) = 'PENDING'
        OR (reviewed_at IS NOT NULL AND (source = 'FINANCE' OR reviewed_by IS NOT NULL))
    );

ALTER TABLE sales_order_payment
    ADD CONSTRAINT ck_sales_order_payment_previous CHECK (
        previous_payment_id IS NULL OR previous_payment_id <> id
    );

ALTER TABLE sales_order_payment
    ADD CONSTRAINT ck_sales_order_payment_request CHECK (
        (request_id IS NULL AND request_hash IS NULL)
        OR (request_id IS NOT NULL AND create_user IS NOT NULL AND request_hash IS NOT NULL)
    );

COMMENT ON TABLE sales_order_payment IS '订单逐笔收款，保存录入来源、审核结果及当时的收款账户快照，只有已生效记录计入收齐判断';

COMMENT ON COLUMN sales_order_payment.id IS '主键';
COMMENT ON COLUMN sales_order_payment.gmt_create IS '创建时间，也是收款录入时间';
COMMENT ON COLUMN sales_order_payment.gmt_modified IS '更新时间，审核及补正时由应用维护';
COMMENT ON COLUMN sales_order_payment.create_user IS '录入人系统用户 ID';
COMMENT ON COLUMN sales_order_payment.update_user IS '更新者';
COMMENT ON COLUMN sales_order_payment.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN sales_order_payment.order_id IS '所属订单 ID（逻辑关联）';
COMMENT ON COLUMN sales_order_payment.category IS '收款分类：DEPOSIT=订金，BALANCE=尾款，FULL=全款，CASH_ON_DELIVERY=货到付款';
COMMENT ON COLUMN sales_order_payment.amount IS '收款金额，使用订单币种，大于 0，最多两位小数';
COMMENT ON COLUMN sales_order_payment.paid_at IS '收款业务时间，与录入时间分别记录';
COMMENT ON COLUMN sales_order_payment.payment_account_id IS '录入时选择的收款账户 ID（逻辑关联），账户改名或停用不改写本快照';
COMMENT ON COLUMN sales_order_payment.account_title IS '收款账户标题快照';
COMMENT ON COLUMN sales_order_payment.account_no IS '收款账号快照，保留前导零';
COMMENT ON COLUMN sales_order_payment.account_name IS '收款账户户名快照';
COMMENT ON COLUMN sales_order_payment.bank_code IS '收款银行代码快照，可为空';
COMMENT ON COLUMN sales_order_payment.bank_name IS '收款银行名称快照';
COMMENT ON COLUMN sales_order_payment.branch_name IS '收款分行名称快照，可为空';
COMMENT ON COLUMN sales_order_payment.source IS '录入来源：SALESPERSON=销售录入，FINANCE=财务直接录入并生效';
COMMENT ON COLUMN sales_order_payment.status IS '收款状态：PENDING=待审核，EFFECTIVE=已生效，REJECTED=已驳回，VOIDED=订单取消作废，仅已生效计入收齐判断';
COMMENT ON COLUMN sales_order_payment.remark IS '收款备注，纯文本';
COMMENT ON COLUMN sales_order_payment.reviewed_by IS '审核人系统用户 ID，财务直接录入时为空，不伪造人工审核';
COMMENT ON COLUMN sales_order_payment.reviewed_at IS '审核通过或驳回时间，财务直接录入时为生效时间';
COMMENT ON COLUMN sales_order_payment.reject_reason IS '驳回原因，仅驳回记录填写';
COMMENT ON COLUMN sales_order_payment.previous_payment_id IS '被补正的已驳回收款 ID（逻辑关联），补正重新提交为新记录并保留原记录';
COMMENT ON COLUMN sales_order_payment.version IS '收款版本，修改、审核和作废均递增，审核时核对期望版本';
COMMENT ON COLUMN sales_order_payment.status_before_void IS '订单取消前的收款状态，作废后保留原审核字段';
COMMENT ON COLUMN sales_order_payment.request_id IS '原始提交的客户端幂等键，同一创建账号在本表内不得重复使用';
COMMENT ON COLUMN sales_order_payment.request_hash IS '服务端计算的首次提交内容 SHA-256 十六进制摘要，后续修改不覆盖';

CREATE TABLE sales_order_payment_attachment (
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

CREATE UNIQUE INDEX uk_sales_order_payment_attachment_payment_attachment
    ON sales_order_payment_attachment (payment_id, attachment_id)
    WHERE is_deleted = false;

CREATE INDEX idx_sales_order_payment_attachment_payment_sort
    ON sales_order_payment_attachment (payment_id, sort_order, id)
    WHERE is_deleted = false;

CREATE INDEX idx_sales_order_payment_attachment_attachment
    ON sales_order_payment_attachment (attachment_id);

COMMENT ON TABLE sales_order_payment_attachment IS '收款凭证附件关联，每笔收款至少一份成功上传的附件由应用在提交时校验';

COMMENT ON COLUMN sales_order_payment_attachment.id IS '主键';
COMMENT ON COLUMN sales_order_payment_attachment.gmt_create IS '创建时间';
COMMENT ON COLUMN sales_order_payment_attachment.gmt_modified IS '更新时间';
COMMENT ON COLUMN sales_order_payment_attachment.create_user IS '创建者';
COMMENT ON COLUMN sales_order_payment_attachment.update_user IS '更新者';
COMMENT ON COLUMN sales_order_payment_attachment.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN sales_order_payment_attachment.payment_id IS '所属收款 ID（逻辑关联）';
COMMENT ON COLUMN sales_order_payment_attachment.attachment_id IS '凭证附件 ID（逻辑关联 attachment.id）';
COMMENT ON COLUMN sales_order_payment_attachment.sort_order IS '凭证展示顺序，同值时按主键排序';

CREATE TABLE sales_order_cost (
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
    amount            numeric(20,6) NOT NULL,
    occurred_at       timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    remark            varchar(1024),
    create_role_code  varchar(32)
);

CREATE INDEX idx_sales_order_cost_order
    ON sales_order_cost (order_id)
    WHERE is_deleted = false;

-- 同一采购即使解除销售订单关联，也不能在另一订单再次生成成本。
CREATE UNIQUE INDEX uk_sales_order_cost_purchase_source
    ON sales_order_cost (purchase_order_id)
    WHERE purchase_order_id IS NOT NULL;

ALTER TABLE sales_order_cost
    ADD CONSTRAINT ck_sales_order_cost_source CHECK (
        (source = 'MANUAL' AND purchase_order_id IS NULL)
        OR (source = 'PURCHASE' AND purchase_order_id IS NOT NULL)
    );

ALTER TABLE sales_order_cost
    ADD CONSTRAINT ck_sales_order_cost_amount CHECK (
        amount > 0 AND amount <> 'NaN'
    );

COMMENT ON TABLE sales_order_cost IS '订单已确认成本，人工成本与采购验收通过后自动归集的采购成本分开记录，均使用 CNY';

COMMENT ON COLUMN sales_order_cost.id IS '主键';
COMMENT ON COLUMN sales_order_cost.gmt_create IS '创建时间，也是成本录入时间';
COMMENT ON COLUMN sales_order_cost.gmt_modified IS '更新时间';
COMMENT ON COLUMN sales_order_cost.create_user IS '录入人系统用户 ID';
COMMENT ON COLUMN sales_order_cost.update_user IS '更新者';
COMMENT ON COLUMN sales_order_cost.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN sales_order_cost.order_id IS '所属订单 ID（逻辑关联）';
COMMENT ON COLUMN sales_order_cost.cost_item_id IS '成本项 ID（逻辑关联），采购成本使用系统采购成本项';
COMMENT ON COLUMN sales_order_cost.cost_item_name IS '录入时的成本项名称快照，后续改名不覆盖';
COMMENT ON COLUMN sales_order_cost.source IS '成本来源：MANUAL=人工录入，PURCHASE=采购验收通过自动归集；同一采购不重复计入';
COMMENT ON COLUMN sales_order_cost.purchase_order_id IS '采购成本来源采购单 ID（逻辑关联 purchase_order），人工录入为空';
COMMENT ON COLUMN sales_order_cost.amount IS '成本金额，固定 CNY，大于 0，最多两位小数';
COMMENT ON COLUMN sales_order_cost.occurred_at IS '成本发生时间';
COMMENT ON COLUMN sales_order_cost.remark IS '成本备注，纯文本';
COMMENT ON COLUMN sales_order_cost.create_role_code IS '创建时的当前角色编码，历史记录可能为空';

CREATE TABLE sales_order_completion (
    id                    bigint NOT NULL PRIMARY KEY,
    gmt_create            timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified          timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user           bigint,
    update_user           bigint,
    is_deleted            boolean DEFAULT false NOT NULL,
    order_id              bigint NOT NULL,
    order_amount          numeric(20,6) NOT NULL,
    settlement_amount     numeric(20,6) NOT NULL,
    reference_rate        numeric(20,6),
    reference_rate_source varchar(16) NOT NULL,
    purchase_cost_amount  numeric(20,6) NOT NULL,
    other_cost_amount     numeric(20,6) NOT NULL,
    total_cost_amount     numeric(20,6) NOT NULL,
    profit_amount         numeric(20,6) NOT NULL,
    create_role_code      varchar(32),
    preview_version       varchar(32),
    account_id            bigint,
    account_version       integer,
    settled_at            timestamp with time zone,
    settlement_remark     varchar(1024),
    auto_post_at          timestamp with time zone,
    gross_commission      numeric(20,6),
    agent_commission_share numeric(20,6),
    agent_profit_share    numeric(20,6),
    salesperson_amount    numeric(20,6),
    agent_amount          numeric(21,6),
    final_profit_amount   numeric(21,6),
    fund_transaction_id   bigint,
    version               integer DEFAULT 0 NOT NULL
);

CREATE UNIQUE INDEX uk_sales_order_completion_order
    ON sales_order_completion (order_id);

CREATE UNIQUE INDEX uk_sales_order_completion_transaction
    ON sales_order_completion (fund_transaction_id)
    WHERE fund_transaction_id IS NOT NULL;

CREATE INDEX idx_sales_order_completion_pending
    ON sales_order_completion (auto_post_at, id)
    WHERE auto_post_at IS NOT NULL AND fund_transaction_id IS NULL;

CREATE INDEX idx_sales_order_completion_month
    ON sales_order_completion (gmt_create, id)
    WHERE auto_post_at IS NOT NULL;

ALTER TABLE sales_order_completion
    ADD CONSTRAINT ck_sales_order_completion_amounts CHECK (
        order_amount >= 0 AND order_amount <> 'NaN'
        AND settlement_amount >= 0 AND settlement_amount <> 'NaN'
        AND purchase_cost_amount >= 0 AND purchase_cost_amount <> 'NaN'
        AND other_cost_amount >= 0 AND other_cost_amount <> 'NaN'
        AND total_cost_amount = purchase_cost_amount + other_cost_amount
        AND profit_amount = settlement_amount - total_cost_amount
    );

ALTER TABLE sales_order_completion
    ADD CONSTRAINT ck_sales_order_completion_reference_rate CHECK (
        (reference_rate_source = 'NOT_APPLICABLE' AND reference_rate IS NULL)
        OR (reference_rate_source IN ('MANUAL', 'DERIVED')
            AND reference_rate > 0 AND reference_rate <> 'NaN')
    );

ALTER TABLE sales_order_completion
    ADD CONSTRAINT ck_sales_order_completion_settlement CHECK (
        (auto_post_at IS NULL AND account_id IS NULL AND account_version IS NULL
            AND settled_at IS NULL AND settlement_remark IS NULL AND fund_transaction_id IS NULL)
        OR (auto_post_at IS NOT NULL AND account_id IS NOT NULL AND account_version IS NOT NULL
            AND settled_at IS NOT NULL AND preview_version IS NOT NULL
            AND create_user IS NOT NULL AND create_role_code IS NOT NULL AND is_deleted = false)
    );

ALTER TABLE sales_order_completion
    ADD CONSTRAINT ck_sales_order_completion_commission CHECK (
        (auto_post_at IS NULL AND gross_commission IS NULL AND agent_commission_share IS NULL
            AND agent_profit_share IS NULL AND salesperson_amount IS NULL
            AND agent_amount IS NULL AND final_profit_amount IS NULL)
        OR (auto_post_at IS NOT NULL AND gross_commission IS NOT NULL
            AND agent_commission_share IS NOT NULL AND agent_profit_share IS NOT NULL
            AND salesperson_amount IS NOT NULL AND agent_amount IS NOT NULL AND final_profit_amount IS NOT NULL
            AND gross_commission >= 0 AND gross_commission <> 'NaN'
            AND agent_commission_share BETWEEN 0 AND gross_commission
            AND agent_profit_share >= 0 AND agent_profit_share <> 'NaN'
            AND (profit_amount > 0 OR (gross_commission = 0 AND agent_profit_share = 0))
            AND salesperson_amount = round(gross_commission - agent_commission_share, 2)
            AND agent_amount = round(agent_commission_share + agent_profit_share, 2)
            AND final_profit_amount = profit_amount - salesperson_amount - agent_amount)
    );

COMMENT ON TABLE sales_order_completion IS '每单唯一的财务完结记录，待入账时保存预览，入账后冻结结算、成本、计提和最终利润';

COMMENT ON COLUMN sales_order_completion.id IS '主键';
COMMENT ON COLUMN sales_order_completion.gmt_create IS '创建时间，也是财务完结时间';
COMMENT ON COLUMN sales_order_completion.gmt_modified IS '更新时间';
COMMENT ON COLUMN sales_order_completion.create_user IS '完结人系统用户 ID';
COMMENT ON COLUMN sales_order_completion.update_user IS '更新者';
COMMENT ON COLUMN sales_order_completion.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN sales_order_completion.order_id IS '所属订单 ID（逻辑关联），全表唯一，表示一张订单只能完结一次';
COMMENT ON COLUMN sales_order_completion.order_amount IS '完结时的订单总售价快照，不含本次另加的税金';
COMMENT ON COLUMN sales_order_completion.settlement_amount IS '服务商实际 CNY 结算金额，允许 0，收入和利润共用，不另拆税';
COMMENT ON COLUMN sales_order_completion.reference_rate IS '结算参考汇率，方向为 1 单位订单售价币种折合多少 CNY，最多六位小数';
COMMENT ON COLUMN sales_order_completion.reference_rate_source IS '参考汇率来源：MANUAL=财务填写，DERIVED=按结算金额除以总售价推导，NOT_APPLICABLE=总售价为 0 或无法推导';
COMMENT ON COLUMN sales_order_completion.purchase_cost_amount IS '完结确认时的采购成本合计，来自各关联采购自动归集的成本';
COMMENT ON COLUMN sales_order_completion.other_cost_amount IS '完结确认时的非采购来源成本合计';
COMMENT ON COLUMN sales_order_completion.total_cost_amount IS '完结确认时的全部订单成本，等于采购成本与其他成本之和';
COMMENT ON COLUMN sales_order_completion.profit_amount IS '提成前利润 P，等于结算金额减全部确认成本，允许为负';
COMMENT ON COLUMN sales_order_completion.create_role_code IS '创建时的当前角色编码，历史记录可能为空';
COMMENT ON COLUMN sales_order_completion.preview_version IS '最近确认的收款、采购和成本等来源版本摘要，历史未知时为空';
COMMENT ON COLUMN sales_order_completion.account_id IS '公司入账账户 ID，关联 company_account';
COMMENT ON COLUMN sales_order_completion.account_version IS '选择公司账户时的资料版本，关联 company_account_change';
COMMENT ON COLUMN sales_order_completion.settled_at IS '服务商实际结算时间，对应收入流水发生时间';
COMMENT ON COLUMN sales_order_completion.settlement_remark IS '结算依据说明';
COMMENT ON COLUMN sales_order_completion.auto_post_at IS '原完结时间满 10 个自然日的计划入账时间，修订不重置，旧完结记录为空';
COMMENT ON COLUMN sales_order_completion.gross_commission IS '销售原始提成 S，CNY 六位小数';
COMMENT ON COLUMN sales_order_completion.agent_commission_share IS '代理从销售提成转分的 A1，CNY 六位小数，无代理为 0';
COMMENT ON COLUMN sales_order_completion.agent_profit_share IS '代理从公司利润分配的 A2，CNY 六位小数，无代理为 0';
COMMENT ON COLUMN sales_order_completion.salesperson_amount IS '销售净提成，S 减 A1 后四舍五入到分';
COMMENT ON COLUMN sales_order_completion.agent_amount IS '代理佣金，A1 加 A2 后四舍五入到分';
COMMENT ON COLUMN sales_order_completion.final_profit_amount IS '公司最终利润，P 减销售净提成和代理佣金，允许为负';
COMMENT ON COLUMN sales_order_completion.fund_transaction_id IS '入账成功时关联唯一 ORDER_SETTLEMENT 收入流水，待入账及旧完结记录为空';
COMMENT ON COLUMN sales_order_completion.version IS '完结记录乐观锁版本，修订和成功入账时递增，入账后冻结';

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
        create_user IS NOT NULL
    );

ALTER TABLE sales_order_change
    ADD CONSTRAINT ck_sales_order_change_snapshot CHECK (
        jsonb_typeof(after_data) = 'object'
        AND (before_data IS NULL OR jsonb_typeof(before_data) = 'object')
    );

ALTER TABLE sales_order_change
    ADD CONSTRAINT ck_sales_order_change_completion CHECK (
        target_type <> 'COMPLETION' OR (before_data IS NOT NULL AND is_deleted = false)
    );

COMMENT ON TABLE sales_order_change IS '销售订单、商品行、客户收款及完结修订记录，只追加';

COMMENT ON COLUMN sales_order_change.id IS '主键';
COMMENT ON COLUMN sales_order_change.gmt_create IS '创建时间';
COMMENT ON COLUMN sales_order_change.gmt_modified IS '更新时间';
COMMENT ON COLUMN sales_order_change.create_user IS '创建者';
COMMENT ON COLUMN sales_order_change.update_user IS '更新者';
COMMENT ON COLUMN sales_order_change.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN sales_order_change.order_id IS '所属订单 ID（逻辑关联 sales_order）';
COMMENT ON COLUMN sales_order_change.target_type IS '变更对象：ORDER=订单，ORDER_ITEM=商品行，PAYMENT=客户收款，COMPLETION=完结记录';
COMMENT ON COLUMN sales_order_change.target_id IS '变更对象主键';
COMMENT ON COLUMN sales_order_change.target_version IS '变更后版本，商品行使用订单版本，其他对象使用自身版本';
COMMENT ON COLUMN sales_order_change.action IS '操作：UPDATE_REMARK=修改备注，CANCEL=取消订单，CREATE=登记收款或补正，UPDATE=修改收款，APPROVE=通过，REJECT=驳回，VOID=作废收款，REVISE=入账前修订';
COMMENT ON COLUMN sales_order_change.operator_role_code IS '操作时的当前角色编码';
COMMENT ON COLUMN sales_order_change.before_data IS '操作前业务快照，新增收款时为空';
COMMENT ON COLUMN sales_order_change.after_data IS '操作后业务快照，按对象和操作类型分别授权读取';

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
    ADD CONSTRAINT ck_company_account_currency CHECK (currency = 'CNY');

ALTER TABLE company_account
    ADD CONSTRAINT ck_company_account_purpose CHECK (purpose IN ('RECEIPT', 'PAYMENT', 'BOTH'));

ALTER TABLE company_account
    ADD CONSTRAINT ck_company_account_status CHECK (status IN ('ENABLED', 'DISABLED'));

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
        jsonb_typeof(after_data) = 'object' AND after_data <> '{}'
        AND create_user IS NOT NULL AND is_deleted = false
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
    opening_balance    numeric(20,6) NOT NULL,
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
        create_user IS NOT NULL AND is_deleted = false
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
    counterparty            varchar(256),
    original_transaction_id bigint,
    status                  varchar(16) NOT NULL,
    account_id              bigint,
    account_version         integer,
    amount                  numeric(20,6),
    occurred_at             timestamp with time zone,
    posted_at               timestamp with time zone,
    ledger_number           varchar(64),
    account_sequence        bigint,
    balance_before          numeric(20,6),
    balance_after           numeric(20,6),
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
        (transaction_type <> 'ORDER_SETTLEMENT' OR order_id IS NOT NULL) AND is_deleted = false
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
        AND (amount IS NULL OR amount <> 'NaN')
        AND (status = 'PENDING' OR (account_id IS NOT NULL AND amount IS NOT NULL AND occurred_at IS NOT NULL))
    );

ALTER TABLE fund_transaction
    ADD CONSTRAINT ck_fund_transaction_posting CHECK (
        (status = 'POSTED'
            AND posted_at IS NOT NULL AND posted_at >= occurred_at
            AND ledger_number IS NOT NULL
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
        (create_user IS NOT NULL OR create_role_code = 'SYSTEM')
        AND (status IN ('PENDING', 'UNKNOWN')
            OR (confirmed_at IS NOT NULL AND confirm_role_code IS NOT NULL
                AND (confirmed_by IS NOT NULL OR confirm_role_code = 'SYSTEM')))
    );

ALTER TABLE fund_transaction
    ADD CONSTRAINT ck_fund_transaction_request CHECK (
        (request_id IS NULL AND request_hash IS NULL)
        OR (request_id IS NOT NULL AND create_user IS NOT NULL AND request_hash IS NOT NULL)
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
    book_balance       numeric(20,6) NOT NULL,
    bank_balance       numeric(20,6) NOT NULL,
    operator_role_code varchar(32) NOT NULL,
    remark             varchar(1024) NOT NULL
);

CREATE INDEX idx_company_account_reconciliation_time
    ON company_account_reconciliation (account_id, checked_at DESC, id DESC);

ALTER TABLE company_account_reconciliation
    ADD CONSTRAINT ck_company_account_reconciliation_snapshot CHECK (
        account_sequence >= 0 AND book_balance <> 'NaN' AND bank_balance >= 0 AND bank_balance <> 'NaN'
        AND create_user IS NOT NULL AND is_deleted = false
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

-- F4 销售工资与代理佣金发放（5 张）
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

-- F5 销售订单问题、损失确认与赔付追溯（5 张）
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
