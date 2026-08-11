# Tranyu LTC Server

正式后端工程，采用 Spring Boot 4.1、Java 17、MyBatis、MySQL 8 与 Redis。

## 模块

- `platform-foundation`：租户、组织、用户、角色、数据权限、审计及统一 Web 规范；
- `metadata-center`：业务模型、草稿版本、字段定义及结构校验，后续承载发布和运行态能力；
- `ltc-application`：应用启动、环境配置、数据库迁移和后续业务用例装配。

## 本地启动

1. 准备 MySQL 8 数据库和 Redis；
2. 按 `.env.example` 设置本地环境变量，不要提交真实密码；
3. 首次初始化可临时开启 `LTC_BOOTSTRAP_ADMIN_ENABLED`；
4. 多实例运行时为每个实例配置不同的 `LTC_METADATA_NODE_ID`（0～1023）；
5. 在当前目录执行 `mvn spring-boot:run -pl ltc-application -am`。

所有业务请求使用 `/ltc/v1.0/` 前缀，并携带 `X-Tenant-Id`。登录成功后认证会话保存在 Redis，浏览器仅持有 HttpOnly 会话 Cookie。
