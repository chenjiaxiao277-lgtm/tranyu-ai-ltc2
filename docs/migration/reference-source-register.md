# 参考源版本登记

- 状态：已批准
- 负责人：项目负责人待指定
- 创建日期：2026-08-10
- 最近更新：2026-08-10
- 登记时间：2026-08-10，Asia/Shanghai

## 1. 目标项目

| 项目 | 分支 | 提交 | 说明 |
| --- | --- | --- | --- |
| `tranyu-platform` | `main` | `d08d633efc8f50fc0dadab6ed6bc86090d598321` | 新平台整改目标；登记时存在未提交工作，不得覆盖 |

## 2. 参考源 A：tranyu-ltc 工作区

| 子项目 | 分支 | 提交/标签 | 主要用途 |
| --- | --- | --- | --- |
| 工作区根仓库 | `main` | `a63682ef82dfe065707148dad9d301c1a6ac6dbd` | 规范、模板、测试、发布资料和子项目索引 |
| `tranyu_ltc_server` | `v4.4` | `3f5ea59c58de61ac0ddc0a66264aaa9d7274a2dd` / `4.4.30` | LTC 后端业务模型和审批能力参考 |
| `tranyu_ltc_web` | `v4.4` | `bb2ca315329bd3d6e8205c10cfacb2f45def0b41` / `4.4.30` | 管理端、H5 和业务交互参考 |
| `tranyu_ltc_helm` | `master` | `f721516072100933b91981bbfcf257e38992cbb4` | 旧版部署拓扑和环境差异参考 |

登记时根仓库显示子模块状态变化。该状态属于参考源已有状态，不执行清理、还原或提交。

## 3. 参考源 B：LTC-code 工作区

| 子项目 | 分支 | 提交/标签 | 主要用途 |
| --- | --- | --- | --- |
| `tranyu_ltc_server` | `codex/uat-business-summary-baseline` | `34c2d9a2c051269d66f0605e0d8378a8d49e2b8b` / `snapshot/local-20260806` | 较新后端实现，代码复用优先参考 |
| `tranyu_ltc_web` | `codex/tranyu-prod-business-summary-hotfix` | `a0106b03d957a427bbf848f57ce21ec1ea4ed80a` / `snapshot/local-20260806` | 较新前端实现，页面复用优先参考 |
| `tranyu_ltc_helm` | `master` | `f61330793ba05f7f489f505c33e7c4edd1ab7ed7` / `snapshot/local-20260806-3-gf613307` | 较新部署实现，仅用于拓扑与差异参考 |

## 4. 参考优先级

1. 业务规则和当前实现：优先参考 `LTC-code` 对应新版本；
2. 规范、脚手架、UI Kit、测试和发布资料：优先参考 `tranyu-ltc` 根工作区；
3. 同一能力在两个参考源中存在差异时，必须登记差异，不自动选择或覆盖；
4. 参考提交发生变化后，新增登记记录，不覆盖本次快照。

## 5. 更新规则

每次迁移批次开始前重新读取提交哈希。若哈希变化，应在本文追加新的快照小节，并说明变化是否影响正在迁移的资产。
