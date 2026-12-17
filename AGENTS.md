# 项目编码约定

适用于整个仓库。基于现有代码整理；对历史上混用的写法，新增或修改的代码按下述规则统一，不顺带重排无关代码。

## 修改范围

- 禁止修改前端代码，包括前端项目 `/Users/muzhi/WorkSpace/PersonalProject/Web/mini-erp-web` 中的源码、样式、资源、依赖及配置文件。
- 后端需求涉及前端配合时，仅说明所需的前端调整，不直接修改前端文件。

## 设计文档

- 当前项目的设计文档目录为 `/Users/muzhi/WorkSpace/PersonalProject/Design/mini-erp-design`，实施过程中可只读查阅。
- 产品需求、业务流程、UI 设计和交互原型统一由 `mini-erp-design` 维护，本仓库不新增或重复维护这类设计文档。
- 本仓库保留后端接口契约、实现与联调说明、SQL 和迁移脚本；删除已有设计文档前，须确认设计仓库已承接对应业务规则且逻辑一致，并保留后端独有的实现约定。
- 禁止修改设计文档目录中的任何内容，包括新增、编辑、删除、重命名或移动文件。
- 实施过程中如确有必要调整设计文档，必须先说明原因并询问用户；获得用户同意后，再给出对应设计文档的具体修改方案，不直接修改设计文档。

## 分层与命名

- Java 25、Spring Boot、MyBatis-Plus、Lombok、MapStruct Plus；依赖和版本以 `pom.xml` 为准。
- 基础包为 `com.muzhi.minierp`，业务按 `system`、`website` 等模块放入对应的 `controller`、`service`、`mapper`、`entity`、`vo` 包。
- 命名沿用 `XxxController`、`IXxxService`、`XxxServiceImpl`、`XxxMapper`、`XxxVO`。Controller 接收并校验参数，Service 处理业务与事务，Mapper 访问数据库；接口返回 `JsonResult<T>`。
- Controller 和 Service 中不定义非必要的内部类。实体、VO 和独立的业务数据模型放在对应包的独立文件中。
- HTTP 接口入参和出参必须使用明确类型的实体、VO 或协议模型，包括嵌套字段；禁止使用 `Map`、`JSONObject`、`JSONArray` 等无明确字段结构的类型，也不能用 `Object` 或原始泛型规避。
- 每个 HTTP 接口使用明确的请求类型，按业务操作拆分路由，不通过操作编码或多态入参选择请求类型。多个接口可以复用同一个类型，各自校验必填字段，Service 按操作的字段白名单写入。
- 依赖注入使用 `@RequiredArgsConstructor` 配合 `private final` 字段。实体/VO 沿用 Lombok；VO 继承实体时使用 `@EqualsAndHashCode(callSuper = true)`。
- 先按业务对象复用已有实体或 VO，同一对象的新增、修改、状态变更等操作默认共用模型。仅有必填字段、校验规则或可写字段的差异，不单独创建 `XxxCreateVO`、`XxxUpdateVO` 等操作型模型。
- 已有模型无法自然表达请求或响应结构，或需要隔离敏感字段、权限或数据语义时，可以新增独立类型。结构相同的操作参数或结果仍应复用，例如多个删除接口共用带 ID 和期望版本的 record。
- 确需扩展实体时，VO 尽量继承对应实体，只声明子节点、关联列表、展示字段等额外字段，不重复声明或遮蔽实体已有字段。

## Service 组织与业务职责

### 优先复用业务对象的 Service

- 默认按实体对应的业务对象组织 Service。该对象的查询、维护、业务校验和状态流转优先放在已有 Service 中，普通分页、详情、统计和关联查询优先复用对应 Mapper。
- 多个 Controller 和定时任务可以共用同一 Service。不因增加页面、接口、操作或任务而单独创建 Service，不要求每张表与 Service 一一对应。
- 跨业务操作优先复用已有的校验、状态判断和写入能力。避免实体 Service 留空，却由通用的 Support、Helper 或 Manager 直接操作其 Mapper 并承担整套业务。
- 在明确的事务边界内可以按需直接调用 Mapper，不绕过已有业务约束。调整职责前检查调用方和依赖方向，避免循环依赖。

### 独立服务与组件

- 涉及跨业务对象的统一流程、独立事务、多个模块共用的核心规则，或查询本身有独立的数据范围和复杂统计逻辑时，可以保留或新增独立服务。新增前先检查已有实现能否承担，并说明独立职责及调用方。
- 定时任务负责触发和调度，业务规则放在对应 Service 中。多处复用的复杂财务公式可放在独立 Calculator 中，纯计算组件不访问数据库、不鉴权、不写业务状态。
- 不把多个业务对象无关的查询、校验、写入和转换集中到通用辅助类中。不为简单透传、控制文件行数、一次性计算或尚无实际需求的后续阶段新增抽象，也不为减少类的数量把无关职责合并到一个 Service。

### 事务边界与重构验证

- 单笔批处理、独立事务和失败记录需要隔离时，保留有效的 Spring 事务代理边界，避免同类内部调用使事务注解失效。
- 移动业务方法时保留权限、校验、异常处理、事务传播、锁顺序和幂等约束，同步更新调用方、测试及受影响的后端文档。涉及资金或批处理时，验证失败回滚、单笔隔离和并发防重。

## 注释

- 中文注释，类沿用现有 Javadoc 模板及 `@author`、`@since`；字段用多行 Javadoc 简述业务含义，类型/状态字段链接对应枚举。
- 类和方法上的注释统一使用多行 Javadoc（`/** ... */`），不使用单行 `//` 或普通块注释 `/* ... */`。
- 接口方法和复杂方法写清用途，按需补充 `@param`、`@return`；实现方法不重复接口注释。
- 方法内用独占一行的 `// 说明` 解释业务约束或原因，避免逐句解释代码和保留废弃代码。

## 排版

- 使用 4 个空格缩进，不用 Tab；左花括号不另起一行，`else` / `catch` 紧接前一个 `}`，即使只有一条语句也保留花括号。
- 字段之间、方法之间、不同业务步骤之间空一行；注释、注解与所修饰的声明紧邻。不要连续堆叠空行，不留行尾空格。
- 新文件使用 UTF-8、LF，文件末尾保留一个换行；旧文件存在 LF/CRLF 混用，修改时保持该文件的原有行尾，避免整文件产生差异。

## 语句与方法调用

- 局部变量统一使用显式类型，不使用 `var`，适用于业务代码和测试代码；增强 `for` 循环和 try-with-resources 中的变量同样遵循此约定。
- 优先拆分语句、逐步换行：查询构造、数据库访问、业务计算等调用不要嵌套在其他方法的实参中，先用有业务含义的局部变量接收结果，再传参；不要仅把嵌套调用的参数换行。
- 查询条件先声明 Wrapper，再逐条设置；简单调用可保持单行。长参数列表按参数换行，续行增加两级缩进，关闭的 `);` 与调用起始行对齐；必须保留的长链式调用从 `.` 前换行。

```java
// 反例：参数换行后仍嵌套查询构造与数据库调用。
Assert.isTrue(
        super.baseMapper.exists(Wrappers.<WebsiteProductCategory>lambdaQuery().eq(WebsiteProductCategory::getCode, code)),
        "website.product-category.code-already-exists",
        "商品分类编码已存在"
);

// 正例：构造条件、查询、校验分别执行。
LambdaQueryWrapper<WebsiteProductCategory> codeQuery = Wrappers.lambdaQuery();
codeQuery.eq(WebsiteProductCategory::getCode, code);
boolean codeExisted = baseMapper.exists(codeQuery);
Assert.isTrue(codeExisted, "website.product-category.code-already-exists", "商品分类编码已存在");
```

## 本类与父类访问

- 本类实例方法显式写 `this.方法(...)`；参数和局部变量直接使用变量名。
- 本类字段仅在 Java Bean（如 Entity、VO、Model）访问自身数据属性时使用 `this.字段`，例如 setter 中的 `this.username = username`。Service、Controller 等类中注入的 Mapper、Service、工具组件等依赖直接使用字段名调用，如 `userMapper.insert(user)`，不加 `this`；此规则按字段用途区分，不是按字段类型是否为 Spring Bean 区分。
- 调用父类实现写 `super.方法(...)`；访问父类可见的实例字段写 `super.字段`，例如 `ServiceImpl` 提供的 `super.baseMapper`。父类的 `private` 字段通过其可访问的 getter/setter 操作，不能直接访问。
- `super` 会选择父类实现；需要当前类重写逻辑时使用 `this`，不能为了格式而改变动态分派。接口默认方法的正常调用使用 `this`；显式选择直接父接口的默认实现才使用 `接口名.super.方法(...)`。
- 静态工具方法使用 `类名.方法(...)`，不通过 `this` / `super` / 对象调用；本类常量可直接使用常量名，外部常量、枚举保留所属类型。Lombok 的静态日志字段使用 `log.info(...)` 等现有写法。

```java
// SysUserServiceImpl：本类方法、本类依赖、父类字段。
SysUser dbUser = this.findByUsername(user.getUsername());
String encodedPassword = passwordEncoder.encode(password);
baseMapper.insert(user);

// UserServiceImpl：本类注入的 Mapper 直接使用字段名。
userMapper.insert(user);

// Java Bean 的 setter：自身数据属性使用 this。
public void setUsername(String username) {
    this.username = username;
}

// UserPrincipal：父类私有字段通过父类 setter 修改，自身数据属性用 this。
super.setUsername(username);
super.setPassword(null);
this.enabled = enabled;

// 静态方法与枚举。
Long id = IdWorker.getId();
user.setStatus(SysUserStatus.ENABLED.value());
```

## Bean 转换

- 统一使用项目的 `BeanConvertUtils`（MapStruct Plus），不新增 `BeanUtils.copyProperties`、JSON 序列化中转或另一套转换工具。
- 参考 `SysMenuVO`、`WebsiteProductI18nVO`，在源/目标类型上配置对应的 `@AutoMappers` / `@AutoMapper(target = Xxx.class)`，确认所需转换方向能生成映射；不要修改 `target/generated-sources` 中的生成代码。
- 单对象用 `convert`，列表用 `mapList`，其他集合用 `mapCollection`。当前工具对 `null` 单对象返回 `null`，对 `null`/空集合返回空集合；调用前按业务要求处理必填校验。
- 转换后显式处理主键、关联 ID、默认值和不允许客户端修改的字段；更新时只写允许修改的字段，不能把整个请求对象无差别覆盖到数据库实体。

```java
WebsiteProductI18n translation = BeanConvertUtils.convert(query, WebsiteProductI18n.class);
translation.setId(IdWorker.getId());
translation.setProductId(productId);

List<SysMenuVO> menus = BeanConvertUtils.mapList(allMenuList, SysMenuVO.class);
Collection<SysMenuVO> menuViews = BeanConvertUtils.mapCollection(menuCollection, SysMenuVO.class);
```

## 枚举与常量

- 业务类型、状态、分类等有限取值统一用枚举定义和校验，不在业务代码中直接比较 `1`、`2`、`"FEATURE"` 等编码，也不用 `ordinal()` 持久化。
- 同一业务域的枚举集中放在 `enums/XxxEnum.java`，外层为接口，内部按维度定义枚举；以 `WebsiteProductEnum.DetailItemType`、`WebsiteProductEnum.MediaItemType` 为准。订单可采用下列结构（仅为示例，不代表现有订单模型）。

```java
public interface OrderEnum {

    @Getter
    enum Type {

        PURCHASE("PURCHASE", "采购"),
        SALE("SALE", "销售");

        private final String code;

        private final String name;

        Type(String code, String name) {
            this.code = code;
            this.name = name;
        }
    }

    @Getter
    enum Status {

        CREATED("CREATED", "已创建"),
        COMPLETED("COMPLETED", "已完成");

        private final String code;

        private final String name;

        Status(String code, String name) {
            this.code = code;
            this.name = name;
        }
    }
}
```

- 枚举值使用大写下划线，字段使用 `private final`、`@Getter` 和显式构造器；编码类型与数据库/API 保持一致，不能为了统一结构修改已有编码。
- 方法参数优先接收具体枚举，如 `this.validateDetailItem(features, WebsiteProductEnum.DetailItemType.FEATURE)`；枚举对象用 `==` / `!=` 比较，字符串编码用 `OrderEnum.Type.PURCHASE.getCode().equals(code)`，不要用 `==` 比较字符串或包装数值。
- 外部编码的合法性检查集中在对应枚举的 `ofCode` / `eq` 等方法中，参考 `SysLocale.ofCode`、`SysUserStatus.eq`；需要时补充方法，再校验未知值，不能静默回退为正常状态。既有独立枚举继续复用，新增同域维度采用接口嵌套结构。
- Controller、Service 中尽量不定义类级常量。普通正则、默认参数及仅当前方法使用的数量/阈值直接在方法内定义，使用有业务含义的局部变量，如 `Pattern slugPattern = Pattern.compile("[a-z0-9]+(?:-[a-z0-9]+)*")`、`int defaultSortOrder = 0`、`int minimumCount = 4`。
- 避免含义不明的魔法数字和业务字符串：类型/状态使用枚举；确需跨方法、跨类共享的固定值优先复用已有常量，按业务归属集中定义，需要动态调整的值使用配置，不为单次使用机械抽取常量。普通循环起点、空数组长度等 `0` 可直接使用，集合容量无依据时使用默认构造器。

## 接口参数校验

- 一般入参校验放在 Controller：不依赖数据库或其他业务数据的必填、空值、字符串格式/长度、数值范围、集合数量、枚举编码合法性及入参字段间的关系校验，在调用 Service 前完成；先判空再访问属性或遍历集合，重复校验可提取为 Controller 私有方法。
- 依赖数据库或其他业务数据的校验放在 Service，如记录是否存在、编码是否重复、关联数据是否有效、当前业务状态是否允许操作；Controller 不为校验直接查询 Mapper。需保证一致性的校验与写入放在同一事务中。
- 使用本项目的 `com.muzhi.minierp.util.Assert`：**条件命中即抛异常**。例如 `Assert.isNull(dbUser, code, message)` 在对象为 `null` 时抛出，`Assert.isTrue(invalid, code, message)` 在条件为 `true` 时抛出；不要套用 Spring Assert 的语义。
- 业务异常使用 `BusinessException`，提供国际化 key 和中文兜底；占位符采用 `{0}`，参数单独传入。新增提示同步维护 `src/main/resources/i18n/{模块}/messages*.properties` 的各语言版本。

## 分页参数

- 分页接口的请求参数统一命名为 `pageNum`、`pageSize`，分别表示页码和每页数量；Controller、Service 的对应方法参数和 Javadoc 保持一致，不使用 `current`、`pageNo` 等其他名称。
- Mapper 接收的 `IPage` / `Page` 对象可以继续命名为 `page`，此规则针对页码和每页数量两个数值参数。
- 分页参数校验的国际化提示统一维护在 `src/main/resources/i18n/common/messages*.properties`，各业务模块复用公共 key，不在模块资源中重复定义。

## 持久化与验证

- 查询优先使用 `Wrappers.lambdaQuery()` 和实体方法引用。自定义 SQL 放在 `src/main/resources/mapper/{模块}`，与 Mapper 方法及 `@Param` 对应，参数使用 `#{...}`。
- 多表写入在 Service 入口使用 `@Transactional(rollbackFor = Exception.class)`；主键沿用 `IdWorker` / `ASSIGN_ID`，审计字段沿用自动填充，逻辑删除按实体及现有配置处理。
- Java 改动按影响范围运行 `mvn -Dtest=测试类名 test` 或 `mvn test`；涉及 Bean 映射需通过编译验证生成映射。仅文档修改检查内容和差异即可；验证受环境限制时如实说明。

## PostgreSQL SQL 规范

### 建表与命名

- SQL 关键字使用大写，如 `CREATE TABLE`、`WHERE`、`CHECK` 和 `COMMENT ON COLUMN`。表名、列名、索引名和约束名使用小写下划线，类型名和布尔字面量 `true`、`false` 使用小写。缩进使用 4 个空格。
- 表名按业务归属统一命名。主表使用完整业务名称，如 `sales_order`、`purchase_order`。专属从表使用 `<完整主表名>_<用途>`，如 `sales_order_completion`、`sales_order_payment_attachment`、`purchase_order_receipt_item`。即使由其他模块处理，也保留所属主表的完整前缀。
- 独立单据和公共配置按自身业务命名，如 `payment_order`、`reimbursement_order`、`payment_account`、`cost_item`。多个业务对象共用的表按共同业务域命名，如 `purchase_change`、`purchase_attachment`，不套用某一张主表的前缀。
- 表改名时同步更新索引名、约束名、建表及删表脚本、实体映射、Mapper SQL、测试和后端文档中的相关引用。
- 每张表依次写基本的 `CREATE TABLE`（列定义和主键）、索引和约束（唯一约束、唯一索引、普通索引、`CHECK`）、`COMMENT ON TABLE`、`COMMENT ON COLUMN`。索引注释放在索引和约束部分，字段注释按列定义顺序写，表注释和字段注释使用中文。
- 排序列统一命名为 `sort_order`。
- 业务表的乐观锁版本号统一使用 PostgreSQL `integer`，列定义为 `version integer DEFAULT 0 NOT NULL`。Java 对应类型为 `Integer`，实体的乐观锁字段使用 MyBatis-Plus `@Version`。快照和历史记录中引用的版本号保持相同类型，不加 `@Version`。密码库沿用现有版本字段约定。
- 字符串列的长度优先使用 2 的幂（2、4、8、16、32、64、128、256、512、1024、2048 等），选择能容纳业务所需内容的最小档位。业务或外部协议明确要求数据库按特定长度约束时，使用实际长度。

### 默认字段

- 新建业务表先按顺序声明 `id`、`gmt_create`、`gmt_modified`、`create_user`、`update_user`、`is_deleted`，随后声明业务字段。默认字段的注释按下方建表示例填写。
- `gmt_create`、`gmt_modified` 使用 `timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL`。默认值用于插入，更新记录时由应用维护 `gmt_modified`。
- `create_user`、`update_user` 使用 `bigint` 保存系统用户 ID，由应用填充。系统任务没有操作人时允许为空。
- `is_deleted` 使用 `boolean DEFAULT false NOT NULL`，其中 `false` 表示未删除，`true` 表示已逻辑删除。

### 主键与索引

- 每张表必须显式声明 `PRIMARY KEY`。新表默认使用单列 `id bigint NOT NULL PRIMARY KEY`，由应用沿用 `IdWorker` / `ASSIGN_ID` 生成。多列业务键用组合唯一索引保证唯一，如 `vault_rotation_expected_item (rotation_id, item_id)`。
- 新建唯一索引使用 `uk_<表名>_<用途>`，普通索引使用 `idx_<表名>_<用途>`。主键已提供唯一索引，同一列组合只需一份索引承担相同的唯一性规则。
- 允许逻辑删除后复用的业务键使用部分唯一索引，写 `WHERE is_deleted = false`，并保留原有业务过滤条件。无逻辑删除列的表，以及删除后仍需保留唯一性的业务键，使用全表唯一索引或唯一约束。

### 数据库与业务校验分工

- 数据库保留主键、必要的 `NOT NULL`、类型、长度、精度、默认值及业务唯一性。单号、来源、有效记录、幂等键等并发防重必须有唯一约束或唯一索引，不能仅靠 Service 先查后写。请求键与摘要成组保存，按操作人防重时必须有操作人。
- `CHECK` 只保留稳定的单行数据约束，如金额、数量及比例范围、关键金额等式、资金方向与余额守恒、来源及关联 ID 的对应关系、关键历史记录禁止逻辑删除。数值范围要考虑 PostgreSQL 的 `NaN` 和可空字段，必填不能仅靠比较表达式。
- 启停、资金状态、影响部分唯一索引或决定数据含义的类型编码可用简单的 `IN (...)` 兜底。可扩展的业务分类、日志操作与对象组合、快照字段白名单由 Java 维护，数据库不重复枚举整套流程。
- Controller 校验空白、格式、业务长度、原始小数位、排序值、外部枚举及入参字段组合，给出国际化提示。`numeric(p,s)` 可能在检查前舍入，不能代替原始精度校验。单号格式、摘要编码由生成方负责。
- Service 在事务内校验权限、关联归属、审批与状态流转、跨行合计、累计实付及剩余额度。按需加锁并校验更新行数。普通乐观锁版本沿用 `integer DEFAULT 0 NOT NULL` 和 `@Version`，不另加 `version >= 0` 检查。
- 精简约束前核对所有写入入口和测试，保留关键财务及审计保障。修改版本建表脚本时同步 `docs/sql/schema.sql`，在临时 PostgreSQL 对比按版本安装与空库直建结果。已安装的库不会自动变更，需要调整存量库时另写迁移脚本。

### 约束与表达式

- 在保持 SQL 语义一致的前提下，优先使用可读性更高的写法。PostgreSQL 能正确推断所需类型时，省略显式类型转换。
- 检查约束统一写成独立的 `ALTER TABLE ... ADD CONSTRAINT ... CHECK (...)`。固定值列表用 `IN (...)`，包含上下限的区间用 `BETWEEN ... AND ...`。组合条件保留表达业务分支的括号，省略单个比较或判空条件外围的冗余括号。
- 默认值、比较和数组字面量优先使用 PostgreSQL 可直接推断的写法，例如 `DEFAULT 'PENDING'`、`WHERE status = 'PENDING'`、`transports <@ ARRAY['usb', 'nfc']`。仅在类型无法推断或转换具有业务含义时保留显式转换，例如用 `octet_length(response_body::text)` 计算 JSONB 文本的字节数。时间间隔使用 `INTERVAL '30 minutes'` 这样的带单位字面量。
- 修改建表脚本后，在临时 PostgreSQL 中执行验证。等价改写核对相关默认值、约束和索引定义，涉及区间或唯一性变化时验证边界值和重复记录。

### 建表示例

```sql
CREATE TABLE example_item (
    id           bigint NOT NULL PRIMARY KEY,
    gmt_create   timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    gmt_modified timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    create_user  bigint,
    update_user  bigint,
    is_deleted   boolean DEFAULT false NOT NULL,
    code         varchar(64) NOT NULL,
    status       varchar(16) DEFAULT 'PENDING' NOT NULL,
    sort_order   integer DEFAULT 0 NOT NULL
);

CREATE UNIQUE INDEX uk_example_item_code
    ON example_item (code)
    WHERE is_deleted = false;

CREATE INDEX idx_example_item_pending_sort
    ON example_item (sort_order, id)
    WHERE status = 'PENDING' AND is_deleted = false;

ALTER TABLE example_item
    ADD CONSTRAINT ck_example_item_status CHECK (
        status IN ('PENDING', 'DONE')
    );

COMMENT ON TABLE example_item IS '示例条目';

COMMENT ON COLUMN example_item.id IS '主键';
COMMENT ON COLUMN example_item.gmt_create IS '创建时间';
COMMENT ON COLUMN example_item.gmt_modified IS '更新时间';
COMMENT ON COLUMN example_item.create_user IS '创建者';
COMMENT ON COLUMN example_item.update_user IS '更新者';
COMMENT ON COLUMN example_item.is_deleted IS '是否删除(false:否; true:是)';
COMMENT ON COLUMN example_item.code IS '条目编码';
COMMENT ON COLUMN example_item.status IS '处理状态';
COMMENT ON COLUMN example_item.sort_order IS '展示顺序';
```

## 编码与执行原则

以下行为准则旨在减少大语言模型常见的编码错误，可与项目专属规范结合使用。**这些准则更重视谨慎，而非速度；对于简单任务，请自行判断。**

### 先思考，再编码

**不要擅自假设。不要隐瞒疑惑。明确说明取舍。**

实现之前：

- 明确说明你的假设。不确定时，先提问。
- 如果存在多种理解，请列出来，不要默默选定一种。
- 如果有更简单的方法，请说明。必要时提出异议。
- 如果有不清楚的地方，先停下来。指出疑惑，并提问。

### 简单优先

**用最少的代码解决问题。不做推测性的设计。**

- 不添加需求之外的功能。
- 不为只使用一次的代码引入抽象。
- 不添加未经要求的“灵活性”或“可配置性”。
- 不为不可能出现的场景添加错误处理。
- 如果写了 200 行，而 50 行就能实现，请重写。

问自己：“资深工程师会认为这过于复杂吗？”如果会，就简化。

### 精准修改

**只修改必要的部分。只清理自己造成的问题。**

编辑现有代码时：

- 不要顺手“改进”相邻的代码、注释或格式。
- 不要重构没有问题的代码。
- 遵循现有风格，即使你原本会采用不同写法。
- 如果发现无关的无用代码，请指出，不要删除。

当你的修改导致代码不再被使用时：

- 删除因你的修改而不再使用的导入、变量或函数。
- 除非用户要求，否则不要删除原本就存在的无用代码。

判断标准：每一行修改都应能直接对应用户的需求。

### 目标驱动执行

**定义成功标准。反复执行，直到验证通过。**

将任务转化为可验证的目标：

- “添加校验” → “为无效输入编写测试，然后让测试通过”
- “修复缺陷” → “编写能复现缺陷的测试，然后让测试通过”
- “重构 X” → “确保重构前后测试均通过”

对于多步骤任务，请列出简要计划：

```text
1. [步骤] → 验证：[检查项]
2. [步骤] → 验证：[检查项]
3. [步骤] → 验证：[检查项]
```

明确的成功标准能让你独立迭代。模糊的标准（如“让它能用”）则需要不断澄清。

**这些准则有效的表现是：** 差异中不必要的修改更少，因过度复杂而返工的情况更少，澄清问题发生在实现之前，而不是出错之后。
