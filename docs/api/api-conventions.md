# 技术实现规范

- 文档编号：DOC-05
- 文档版本：1.6.0
- 状态：评审中
- 负责人：待确认
- 评审人：待确认
- 批准人：待确认
- 创建日期：2026-08-10
- 最近更新：2026-08-11
- 适用产品版本：0.1.x～0.2.x
- 关联文档：[应用架构设计](../architecture/module-boundaries.md)、[技术架构设计](../architecture/technical-architecture-design.md)、[测试与验收方案](../testing/README.md)、[部署运维与安全手册](../operations/README.md)

## 1. 文档职责

本文是 Tranyu Platform 工程实现规则的唯一权威来源，统一约束技术基线、工程结构、API、数据库、事务、缓存、安全、日志和验证方式。具体业务需求以 DOC-01 为准，架构原因和部署拓扑以 DOC-04 为准。

## 2. 技术与工程基线

| 领域 | 固定基线 |
| --- | --- |
| 后端 | Spring Boot 4.1、Java 17 |
| 持久层 | MyBatis/MyBatis-Plus |
| 数据库 | MySQL 8 |
| 缓存与会话 | Redis |
| 管理端 | Vue 3、Vite、Element Plus |
| H5 | Vue 3、Vite、Vant |
| API | `/ltc/v1.0/` |

上述基线不得被临时需求或局部实现静默改变。确需调整时，必须先修改本文并获得明确批准。

正式工程结构：

```text
apps/server/
├── platform-foundation/
└── ltc-application/
apps/admin-web/
deploy/local/
```

历史原型和只读参考项目不得作为正式新功能的直接开发目录。

## 3. 路径与版本

- LTC 业务接口统一使用 `/ltc/v1.0/` 前缀；
- 当前基础接口位于 `/ltc/v1.0/foundation/`；
- 登录、退出和 CSRF 接口位于 `/ltc/v1.0/auth/`；
- 健康检查使用 `/actuator/health`，不承载业务数据。

## 4. 请求上下文

除公开健康检查外，每个请求必须携带：

| 请求头 | 必填 | 说明 |
| --- | --- | --- |
| `X-Tenant-Id` | 是 | 当前租户编号，必须为正整数 |
| `X-Request-Id` | 否 | 客户端请求编号；缺失时由服务端生成 |
| `X-XSRF-TOKEN` | 写操作 | 浏览器会话的 CSRF 防护令牌 |

服务端必须根据已认证用户再次校验租户、功能权限和数据范围，不能仅信任前端传入的租户编号。

## 5. 统一响应

```json
{
  "success": true,
  "code": "OK",
  "message": "操作成功",
  "data": {},
  "requestId": "请求追踪编号",
  "timestamp": "2026-08-10T07:00:00Z"
}
```

分页数据统一使用 `items`、`total`、`page` 和 `pageSize`。失败响应不返回异常堆栈、数据库信息和敏感字段。

## 6. 状态码与错误码

| HTTP 状态 | 使用场景 |
| --- | --- |
| `200` | 查询或操作成功 |
| `400` | 参数错误、缺少租户或业务校验失败 |
| `401` | 未登录或会话失效 |
| `403` | 功能权限或数据权限不足 |
| `404` | 资源不存在 |
| `409` | 状态冲突、版本冲突或重复请求 |
| `500` | 未预期的服务端错误 |

业务错误码使用大写下划线形式，例如 `TENANT_REQUIRED`、`VALIDATION_FAILED`、`DATA_SCOPE_DENIED`。

## 7. 认证与安全

- 管理端使用 Redis 服务端会话，浏览器只保存 HttpOnly 会话 Cookie；
- 密码只提交至后端认证接口，数据库仅保存 BCrypt 哈希；
- 前端不得保存密码、长期 Token 或第三方服务密钥；
- 所有生产流量必须使用 HTTPS；
- 写操作必须进行 CSRF、权限、数据范围和业务状态校验；
- 日志不得记录密码、Cookie、Token 或完整敏感个人信息。

Spring Boot 4.1 的 Flyway 与 Redis Session 集成必须使用对应 Spring Boot Starter，以获得与当前版本匹配的自动配置。管理端应先从 `/ltc/v1.0/auth/csrf` 获取当前令牌，再按返回的请求头名称显式提交；不得依赖 HTTP 客户端从 Cookie 自动复制原始令牌覆盖服务端返回值。

## 8. 审计

业务接口记录租户、操作人、请求编号、动作、结果、来源 IP、耗时和时间。审计写入失败不得掩盖原业务异常，但必须产生服务端错误日志和监控告警。

## 9. 模块与代码规则

1. 模块之间通过公开接口、命令、查询或领域事件协作，禁止跨模块访问 Mapper 和内部表。
2. Controller 不承载领域规则；应用服务定义用例和事务边界；领域服务实现可复用业务规则。
3. 优先复用现有组件、工具和服务，不建立同功能平行实现。
4. 统一使用现有响应、异常和日志机制，不在单个模块中定义竞争格式。
5. 一次变更聚焦一个关注点，避免无关的大范围机械修改。
6. 后端权限校验是最终依据，前端隐藏按钮只改善体验，不能替代权限控制。

## 10. 数据库规则

- LTC 业务表使用 `l_` 前缀；
- 字符集使用 `utf8mb4` 并保持排序规则一致；
- 金额字段默认使用 `decimal(10,2)`，改变精度必须经过基线评审；
- 租户业务表必须具有 `tenant_id` 及匹配查询模式的联合索引；
- 主键、外键语义、唯一约束和索引策略必须明确；
- SQL 变更使用可追踪版本脚本，破坏性变更必须提供备份、迁移、校验和回滚方案；
- 查询必须参数化，不拼接用户输入或执行数据库保存的任意 SQL/脚本；
- 生产数据库凭据不得进入代码、文档和提交历史。

## 11. 事务、幂等与一致性

1. 单一业务事实写入使用本地事务保证原子性。
2. 合同签订、变更审批、开票、回款和配置发布等核心写操作必须设计幂等键。
3. 跨模块副作用通过领域事件和 Outbox 演进，禁止以跨模块直接写表替代一致性设计。
4. 异步任务必须持久化、可重试、可追踪，并提供人工补偿入口。
5. 金额、状态和版本冲突必须返回明确业务错误，不允许静默覆盖。

## 12. Redis 与缓存

- Redis 用于集中会话、短期缓存、限流、幂等结果和必要的分布式协调；
- 缓存键必须包含环境、租户和业务命名空间；
- 缓存不得作为合同、回款、利润等核心事实的唯一存储；
- 缓存必须具有过期、失效和重建策略；
- 分布式锁必须设置租约时间，并保证数据库约束是最终一致性防线。

## 13. 日志与可观测性

- 每个请求生成或透传合法 `X-Request-Id`；
- 日志上下文至少包含请求编号和租户编号，认证后可包含脱敏用户标识；
- 禁止记录密码、Cookie、Token、私钥及完整敏感字段；
- 错误日志应包含错误码和可定位上下文，不向客户端返回堆栈；
- 健康、指标、日志和链路追踪遵循 DOC-04 与 DOC-07 的运行要求。

## 14. 前端实现规则

1. 管理端统一使用 Element Plus，H5 统一使用 Vant，不引入竞争 UI 体系。
2. 优先复用既有布局、Token、基础组件和业务组件。
3. 页面必须具备加载、成功、失败、空数据和无权限状态。
4. 敏感字段按权限脱敏，前端代码和浏览器请求不得包含第三方服务密钥。
5. API 调用统一经过请求层处理租户、CSRF、错误和会话失效。

## 15. 元数据 MVP 实现规范

### 15.1 工程位置

阶段 2 在 `apps/server` 下新增 `metadata-center` Maven 模块，并由 `ltc-application` 装配。模块内部按 definition、validation、release、runtime 和 transfer 分包，不得把模型发布逻辑写入 `platform-foundation`。

管理端在 `apps/admin-web` 现有工程中增加模型中心、设计器、版本中心和动态运行页，继续使用现有请求层、会话、租户和 Element Plus 组件体系。

### 15.2 API 路径

元数据 API 统一位于 `/ltc/v1.0/metadata/`：

| 能力 | 路径约定 |
| --- | --- |
| 模型、字段、关系、页面、动作 | `/models` 及其子资源 |
| 校验、预览和差异 | `/models/{modelId}/versions/{versionId}/validation`、`preview`、`diff` |
| 提交、审批、发布和回滚 | `/releases` 及其状态动作子资源 |
| 运行态结构 | `/runtime/models/{modelCode}/schema` |
| 运行态记录 | `/runtime/models/{modelCode}/records` |
| 配置包 | `/packages/export`、`/packages/import/validation`、`/packages/import` |

写操作必须携带 CSRF 令牌；发布、回滚和配置包导入必须携带幂等键。资源状态冲突返回 HTTP 409，不允许以 HTTP 200 包装失败结果。

当前 Definition/Validation 切片已实现：

| 方法 | 路径 | 权限 | 状态 |
| --- | --- | --- | --- |
| GET | `/models` | `metadata:model:read` | 已实现模型分页、关键字查询及 `DRAFT/PUBLISHED/INACTIVE` 状态筛选 |
| POST | `/models` | `metadata:model:write` | 已实现模型与 V1 草稿版本原子创建 |
| GET | `/models/{modelId}` | `metadata:model:read` | 已实现活动草稿优先读取 |
| GET | `/models/{modelId}/versions/{versionId}` | `metadata:model:read` | 已实现指定版本及字段读取 |
| POST | `/models/{modelId}/versions/{versionId}/fields` | `metadata:model:write` | 已实现草稿字段新增 |
| PUT | `/models/{modelId}/versions/{versionId}/fields/{fieldId}` | `metadata:model:write` | 已实现草稿字段修改，字段编码不可变 |
| POST | `/models/{modelId}/versions/{versionId}/relations` | `metadata:model:write` | 已实现草稿关系新增及可选反向关系原子绑定 |
| PUT | `/models/{modelId}/versions/{versionId}/relations/{relationId}` | `metadata:model:write` | 已实现草稿关系修改、旧反向解绑和新反向绑定 |
| GET | `/models/{modelId}/versions/{versionId}/relations/{relationId}/impact` | `metadata:model:read` | 已实现反向关系和字段语义依赖的只读影响查询 |
| DELETE | `/models/{modelId}/versions/{versionId}/relations/{relationId}` | `metadata:model:write` | 已实现软删除；有反向关系或字段依赖时返回 HTTP 409 |
| POST | `/models/{modelId}/versions/{versionId}/validation` | `metadata:version:validate` | 已实现最小结构校验 |

尚未实现的路径继续作为设计约定，不得返回模拟成功结果。

### 15.3 权限编码

至少建立以下独立权限，不使用单一“元数据管理员”权限绕过职责边界：

- `metadata:model:read`、`metadata:model:write`；
- `metadata:version:validate`、`metadata:version:submit`；
- `metadata:version:approve`、`metadata:version:publish`、`metadata:version:rollback`；
- `metadata:record:read`、`metadata:record:write`；
- `metadata:package:export`、`metadata:package:import`；
- `metadata:audit:read`。

生产环境审批服务必须校验审批人与提交人不同。Local/Test 的人员分离可以配置关闭，但权限校验、状态机和审计仍必须执行。

### 15.4 定义与运行态规则

1. 字段类型由后端枚举和类型处理器注册，不接受客户端自定义 Java 类、SQL 类型或脚本处理器。
2. 页面定义只保存受控组件类型、布局和字段引用，不保存可执行前端代码。
3. 动作定义只引用后端注册动作编码，不接受类名、方法名、URL 或脚本作为执行入口。
4. 发布版本使用不可变快照；更新定义必须创建新草稿。
5. 运行态记录写入时同时校验模型版本、字段、权限、数据范围和乐观锁版本。
6. 查询排序和筛选字段必须来自后端已发布定义及允许列表，并转换为参数化查询。
7. 配置包不包含运行态业务数据、密码、Token、私钥、环境主键或未脱敏个人信息。
8. 元数据 Snowflake 主键超过 JavaScript 安全整数范围，API 必须将模型、版本、字段及相关引用 ID 序列化为十进制字符串；前端不得转换为 `number` 后再请求。
9. `MANY_TO_ONE`、`ONE_TO_ONE` 必须配置 `REFERENCE` 源字段；`ONE_TO_ONE` 源字段必须唯一。同一版本内同一源引用字段不得绑定多个关系。
10. `MANY_TO_ONE`、`ONE_TO_ONE` 的 `targetFieldCode` 是目标关联键：空值或 `id` 表示系统主键，其他字段必须在目标模型中声明唯一。
11. `ONE_TO_MANY` 的 `targetFieldCode` 是目标模型的反向引用字段，可以非唯一但必须是 `REFERENCE`，且必须与所绑定反向关系的 `sourceFieldCode` 一致。
12. 正反向关系只能在同一租户的可编辑版本之间绑定，必须互为目标模型并满足 `MANY_TO_ONE ↔ ONE_TO_MANY` 或 `ONE_TO_ONE ↔ ONE_TO_ONE`；绑定、换绑和解绑在单一本地事务中完成。
13. 删除关系前必须查询服务端影响结果；存在反向关系或字段语义 `relationCode` 依赖时返回 `METADATA_RELATION_DELETE_BLOCKED`（HTTP 409），前端禁用删除按钮不能替代该服务端保护。

建议错误码包括 `METADATA_MODEL_NOT_FOUND`、`METADATA_VERSION_CONFLICT`、`METADATA_VALIDATION_FAILED`、`METADATA_APPROVAL_REQUIRED`、`METADATA_DUTY_CONFLICT`、`METADATA_RELEASE_FAILED`、`METADATA_FIELD_NOT_SEARCHABLE` 和 `METADATA_REFERENCE_UNRESOLVED`。

### 15.5 数据迁移与回滚

- 阶段 2 表结构通过新的 Flyway 版本脚本创建，不修改已执行的 V1；
- 所有表使用 `l_` 前缀、`utf8mb4` 和明确的租户联合索引；
- 应用回滚不能删除已产生的配置版本和扩展记录；旧应用版本不兼容新表时只停止使用，不执行破坏性降级脚本；
- 配置回滚是业务发布动作，生成新版本，与数据库 Schema 回滚相互独立；
- 上线前必须验证重复迁移、空库迁移、现有 V1 数据库升级及失败恢复。

当前实现基线由 V2～V4 连续迁移组成：V2 建立 `l_meta_model`、`l_meta_version`、`l_meta_field`、`l_meta_relation`、`l_meta_view`、`l_meta_action`、`l_meta_release`、`l_meta_record`、`l_meta_record_index` 和 `l_meta_record_relation`；V3 增加字段业务语义；V4 为 `l_meta_relation.inverse_relation_id` 增加自引用外键和唯一约束。V4 是非破坏性向前迁移，应用回退时保留字段和配对数据，不自动删除约束。所有业务写入必须由应用生成主键并显式写入租户；不得依赖客户端租户、数据库自增主键跨环境映射或直接扫描 JSON 完成列表检索。

## 16. 最小验证要求

- 后端变更至少完成编译、相关单元测试或模块测试；
- 前端变更至少完成 TypeScript 检查和生产构建；
- 数据库变更完成 SQL 静态安全检查，并验证迁移及回滚策略；
- 权限、租户、金额、状态和幂等相关变更必须有针对性测试；
- 文档变更检查元数据、版本、链接和需求追踪一致性。

## 17. 变更记录

| 版本 | 日期 | 变更内容 | 变更人 |
| --- | --- | --- | --- |
| 1.0.0 | 2026-08-10 | 将 API 规范升级为 DOC-05，归并工程、数据库、安全和代码规则 | Codex |
| 1.1.0 | 2026-08-10 | 补充 Spring Boot 4.1 Starter 集成和管理端 CSRF 提交规则 | Codex |
| 1.2.0 | 2026-08-10 | 增加元数据模块、API、权限、运行态和迁移实现规范 | Codex |
| 1.3.0 | 2026-08-10 | 登记 Flyway V2 十张元数据表及其租户、版本、索引和非破坏性回退实现基线 | Codex |
| 1.4.0 | 2026-08-10 | 登记元数据模型、草稿版本、字段和校验 API 的实际实现状态 | Codex |
| 1.5.0 | 2026-08-10 | 增加模型目录状态筛选及元数据 Snowflake ID 字符串传输契约 | Codex |
| 1.6.0 | 2026-08-11 | 登记关系增改、影响查询和受保护删除接口，明确双向绑定、目标键及一对多反向引用字段规则，并纳入 Flyway V4 | Codex |
