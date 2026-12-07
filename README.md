# mini-erp

一个基于 Spring Boot 4 的迷你 ERP 后端项目，目前包含用户创建、登录认证、JWT 鉴权、MyBatis-Plus 数据访问和 PostgreSQL 数据库接入。

## 技术栈

- Java 21
- Spring Boot 4.0.5
- Spring MVC
- Spring Security
- MyBatis-Plus 3.5.15
- PostgreSQL
- Druid 连接池
- JJWT 0.13.0
- Lombok
- Log4j2

## 文档维护

产品需求、业务流程、UI 设计和交互原型统一由 [mini-erp-design](../../Design/mini-erp-design/README.md) 维护，本仓库不再保留重复设计方案。

- 商品需求与 V8 验收：[商品管理设计](../../Design/mini-erp-design/docs/requirements/product-management/product-management-design.md)。
- 报价规则与 V14 验收：[报价需求与交互设计](../../Design/mini-erp-design/docs/requirements/sales-management/quotation-implementation-plan.md)。
- UI 原型与历史版本：[统一原型工作区](../../Design/mini-erp-design/prototypes/index.html)。本仓库不再保存 `docs/prototypes/` 副本。
- 销售员与代理：[业务方案](../../Design/mini-erp-design/docs/requirements/team-management/salesperson-agent-implementation-plan.md)、[后端存储约定](docs/salesperson-agent-storage.md)、[增量建表脚本](docs/sql/20261202_salesperson_agent.sql)。
- 订单：[需求与交互规划](../../Design/mini-erp-design/docs/requirements/sales-management/order-management-plan.md)、[后端存储约定](docs/order-storage.md)、[订单与财务接口](docs/order-api.md)、[增量建表脚本](docs/sql/20261203_order.sql)、[权限菜单脚本](docs/sql/20261203_order_permissions.sql)。
- 后端接口及实现约定：[商品接口](docs/product-api.md)、[商品分类接口](docs/product-category-api.md)、[报价接口](docs/quotation-api.md)。SQL 和迁移脚本继续维护在 `docs/sql/`。

密码库与官网附件的现有接入文档仍保留在 `docs/`，设计仓库尚无对应的完整需求文档，不能作为已迁移的重复资料删除。设计文档目录只读，需要调整时按 `AGENTS.md` 先询问用户。

## 项目结构

```text
src/main/java/com/muzhi/minierp
├── annotation      # 自定义注解，例如 OpenApi
├── config          # Spring Security、MyBatis-Plus 配置
├── controller      # 接口层
├── entity          # 数据库实体
├── enums           # 枚举
├── exception       # 业务异常与全局异常处理
├── handler         # MyBatis-Plus 字段填充
├── mapper          # Mapper 接口
├── model           # 请求、响应、登录用户模型
├── security        # JWT 与认证授权相关逻辑
└── service         # 业务服务
```

## 环境要求

- JDK 21+
- PostgreSQL 13+
- Maven 3.9+，或直接使用项目内置的 Maven Wrapper

macOS / Linux 如果 `mvnw` 没有执行权限，可以先执行：

```bash
chmod +x mvnw
```

## 配置说明

主配置文件：

```text
src/main/resources/application.yaml
src/main/resources/application-dev.yaml
```

开发环境默认端口：

```yaml
server:
  port: 8081
```

数据库配置示例：

```yaml
spring:
  datasource:
    type: com.alibaba.druid.pool.DruidDataSource
    driver-class-name: org.postgresql.Driver
    url: jdbc:postgresql://127.0.0.1:5432/mini_erp
    username: your_username
    password: your_password
```

JWT 配置示例：

```yaml
security:
  jwt:
    issuer: https://www.muzhi.store
    secret: your-strong-jwt-secret
    expire-minutes: 60
```

生产环境建议通过环境变量或部署平台的 Secret 配置覆盖敏感信息，例如：

```bash
export SPRING_DATASOURCE_URL=jdbc:postgresql://127.0.0.1:5432/mini_erp
export SPRING_DATASOURCE_USERNAME=your_username
export SPRING_DATASOURCE_PASSWORD=your_password
export SECURITY_JWT_SECRET=your-strong-jwt-secret
```

## 异常信息国际化

异常响应根据请求头 `Accept-Language` 选择语言，支持 `en-US`、`zh-CN`、`zh-TW`，未指定或不支持的语言使用简体中文。

资源按模块管理，每组包含默认英文、简体中文和繁体中文三个文件：

```text
src/main/resources/i18n/
├── common/messages{,_zh_CN,_zh_TW}.properties   # HTTP 状态、通用断言
├── system/messages{,_zh_CN,_zh_TW}.properties   # 用户、认证、菜单、角色
└── website/messages{,_zh_CN,_zh_TW}.properties  # 官网商品、语言内容校验
```

`application.yaml` 的 `spring.messages.basename` 注册以上三个资源组。增加模块时，新建该模块的三种语言文件并追加 basename；同一编码的三种译文应同步维护，业务编码以模块名开头，避免跨文件冲突。

Controller 和 Service 通过断言或业务异常传递编码，由全局异常处理器统一翻译：

```java
Assert.isNull(menu, "system.menu.not-found", "菜单不存在");
Assert.isNotNull(parentMenu, "system.menu.top-level-already-exists",
        "客户端[{0}]顶级菜单已存在", clientId);
throw new BusinessException("website.product.slug-already-exists", "商品 slug 已存在", cause);
```

动态内容使用 `{0}`、`{1}` 等 `MessageFormat` 占位符，参数随异常传递。资源中找不到编码时使用默认提示，并替换占位符；原来的纯文本断言调用仍然可用。英文模板中如需单引号，按 `MessageFormat` 规则写成两个单引号。

## 数据库说明

当前项目使用 PostgreSQL，并在 MyBatis-Plus 分页插件中配置了数据库类型：

```java
new PaginationInnerInterceptor(DbType.POSTGRE_SQL)
```

逻辑删除字段使用 PostgreSQL `boolean` 类型时，删除值应使用 `true` / `false`：

```yaml
mybatis-plus:
  global-config:
    db-config:
      logic-delete-value: true
      logic-not-delete-value: false
```

注意 PostgreSQL 不会自动把 `boolean` 与 `0` / `1` 互相比较，SQL 条件应写成：

```sql
where is_deleted = false
```

而不是：

```sql
where is_deleted = 0
```

## 启动项目

使用 Maven Wrapper 启动：

```bash
./mvnw spring-boot:run
```

启动成功后，服务地址为：

```text
http://localhost:8081
```

## 构建与测试

运行测试：

```bash
./mvnw test
```

打包：

```bash
./mvnw clean package
```

运行构建产物：

```bash
java -jar target/mini-erp-0.0.1-SNAPSHOT.jar
```

## 接口示例

### 创建用户

```http
POST /user/create
Content-Type: application/json
Authorization: Bearer <token>
```

```json
{
  "username": "admin",
  "password": "123456",
  "realName": "管理员",
  "mobile": "13800000000"
}
```

### 用户登录

登录接口标记了 `@OpenApi`，不需要携带 JWT。

```http
POST /auth/login
Content-Type: application/json
```

```json
{
  "username": "admin",
  "password": "123456"
}
```

响应中的 `token` 用于访问受保护接口：

```http
Authorization: Bearer <token>
```

### 获取当前用户

```http
GET /auth/getCurrentUser
Authorization: Bearer <token>
```

## 开发约定

- 公开接口使用 `@OpenApi` 标记。
- 受保护接口需要在请求头中携带 `Authorization: Bearer <token>`。
- 用户密码入库前会经过用户名加盐和 `PasswordEncoder` 编码。
- `gmtCreate`、`gmtModified`、`createUser`、`updateUser` 由 MyBatis-Plus 自动填充。
- 逻辑删除字段 `is_deleted` 建议在 PostgreSQL 中使用 `boolean` 类型，并在 Java 实体中使用 `boolean` / `Boolean`。
