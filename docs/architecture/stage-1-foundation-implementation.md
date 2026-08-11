# 阶段 1：正式技术底座实施说明（已废弃）

- 状态：已废弃
- 负责人：待确认
- 创建日期：2026-08-10
- 最近更新：2026-08-10
- 替代文档：[DOC-08 项目管理与实施计划](refactoring-master-plan.md)、[DOC-06 测试与验收方案](../testing/README.md)、[DOC-09 版本与变更记录](../CHANGELOG.md)

> 本文档的交付状态、测试结论和版本信息已分别归并到上述权威文档，不再作为当前实施或验收依据。保留本文仅用于历史追溯。

## 1. 阶段目标

在不修改历史参考项目和现有原型的前提下，建立 Tranyu LTC 正式前后端工程、基础身份权限模型、租户隔离、数据权限、审计以及统一 API 规范，为元数据、流程、规则和 LTC 领域模块提供稳定底座。

## 2. 已交付内容

### 2.1 正式工程

- `apps/server`：Spring Boot 4.1、Java 17、MyBatis、MySQL 8、Redis；
- `apps/admin-web`：Vue 3、Vite、TypeScript、Element Plus、Pinia、Vue Router；
- 后端按 `platform-foundation` 与 `ltc-application` 划分 Maven 模块；
- 旧 TypeScript/React 原型原样保留，正式新功能不再写入原型目录。

### 2.2 基础治理能力

- 租户、组织、用户、角色、功能权限、用户角色和角色权限数据模型；
- `ALL`、`ORGANIZATION`、`SELF` 三类确定性数据范围；
- 缺少租户上下文时默认拒绝业务访问；
- 请求租户与已认证会话租户不一致时默认拒绝访问；
- Redis 服务端认证会话、BCrypt 密码哈希及 CSRF 防护；
- 请求编号、租户日志上下文和数据库审计记录；
- 可选的环境变量驱动首次管理员初始化，不提交明文账号密码。

### 2.3 API 与管理端

- 统一 `/ltc/v1.0/` 路径、响应、错误和分页结构；
- 提供当前租户、当前用户、组织、用户、角色、数据权限和审计查询接口；
- 提供管理端登录、经营工作台和平台基础管理页面；
- 页面具备加载、失败和空数据状态。

## 3. 数据表

首个 Flyway 版本建立：

- `l_tenant`
- `l_organization`
- `l_user`
- `l_role`
- `l_permission`
- `l_user_role`
- `l_role_permission`
- `l_data_permission`
- `l_audit_log`

所有新表使用 `l_` 前缀、`utf8mb4` 字符集、明确主键与联合索引，并包含租户和审计设计。

## 4. 当前边界

- 当前交付为正式底座首个可编译版本，尚未接入 LTC 业务领域；
- 基础对象当前以安全查询和初始化能力为主，完整增删改、审批和批量导入后续按需求用例补齐；
- 数据权限只执行受控范围，不执行数据库中保存的任意 SQL 或脚本表达式；
- 尚未完成 MySQL、Redis 联调环境的端到端接口测试；
- 管理端产物已通过构建，后续需继续进行按组件加载和包体优化。

## 5. 验收清单

| 验收项 | 状态 | 说明 |
| --- | --- | --- |
| Spring Boot 4.1 / Java 17 工程 | 通过 | Maven 打包成功 |
| Vue 3 / Vite / Element Plus 工程 | 通过 | TypeScript 与生产构建成功 |
| API 前缀与统一响应 | 通过 | 使用 `/ltc/v1.0/` 和统一响应结构 |
| 租户缺失默认拒绝 | 通过 | 请求过滤器强制校验 |
| 功能权限 | 通过 | Spring Method Security 校验权限编码 |
| 数据权限 | 通过 | 确定性范围解析并覆盖单元测试 |
| 密码与会话安全 | 通过 | BCrypt、Redis 会话、CSRF，无前端密钥 |
| MySQL 8 迁移脚本 | 通过 | Flyway V1 静态检查，待环境联调 |
| 审计 | 通过 | 记录用户、租户、请求、结果与耗时 |
| 端到端运行验证 | 待完成 | 需启动本地 MySQL 8 与 Redis |

## 6. LTC 基线符合性

| 领域 | 结论 |
| --- | --- |
| 技术栈 | 通过：Spring Boot 4.1、Java 17、MyBatis、MySQL 8、Redis、Vue 3、Vite、Element Plus |
| 页面规范 | 通过：管理端统一 Element Plus，具备加载、错误和空状态 |
| 功能规范 | 通过：最小权限、租户隔离、数据范围、敏感信息保护和审计 |
| 数据库规范 | 通过：`l_` 前缀、`utf8mb4`、关系与索引明确、无真实凭据 |
| 代码规范 | 通过：正式工程与原型隔离，统一响应和异常，完成最小构建验证 |

## 7. 需求实现追踪

| 需求范围 | 对应需求编号 | 实现位置 | 当前结论 |
| --- | --- | --- | --- |
| 正式工程 | FND-001 | `apps/server`、`apps/admin-web` | 已实现 |
| 租户隔离 | FND-002、FND-003 | `RequestContextFilter`、`TenantGuardInterceptor` | 已实现并有单元测试 |
| 认证与会话 | FND-004、FND-005 | Spring Security、Redis Session、BCrypt、CSRF | 已实现，待端到端联调 |
| 组织、用户、角色 | FND-006～FND-008 | `platform-foundation` 查询服务与 Mapper | 首版安全查询已实现 |
| 数据权限 | FND-009 | `DataScopeService` | 三类范围已实现并有单元测试 |
| 审计与 API | FND-010、FND-011 | `AuditInterceptor`、统一响应和异常处理 | 已实现 |
| 初始化 | FND-012 | `BootstrapAdminRunner` | 已实现，凭据仅来自环境变量 |
| 管理端与健康检查 | FND-013、FND-014 | 管理端页面、就绪与健康接口 | 已实现 |

历史详细验收场景见已废弃的[阶段 1 底座需求](../product/stage-1-foundation-requirements.md)；当前验收依据以 [DOC-01](../product/product-vision-and-scope.md) 和 [DOC-06](../testing/README.md) 为准。
