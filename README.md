# 创与 LTC（Tranyu Platform）

创与 LTC 是面向重型装备、工程机械、非标自动化、EPC 工程总包和工业系统集成企业的 AI 原生业务平台。平台以统一数据模型连接线索、商机、投标、合同、项目交付、变更、成本、应收回款和 ITR 售后服务，帮助项目型企业打通从销售到交付、从利润核算到现金回收的完整经营闭环。

## 核心业务链路

```text
线索 → 商机 → 投标与报价 → 合同 → 项目交付 → 变更与签证
     → 成本与利润核算 → 应收与回款 → ITR 售后与维保
```

## 核心能力

- 重工装备与 EPC 行业原生业务模型；
- 可配置的业务对象、字段、关系和页面；
- 可配置的审批、任务及业务协同流程；
- 可版本化、可解释的业务规则引擎；
- 项目收入、成本、毛利和回款一体化分析；
- AI 辅助建模、流程生成、风险识别和经营分析；
- SaaS 多租户与私有化部署双模式支持。

## 当前状态

项目当前处于产品重构和平台化建设阶段。现有原型用于验证基础交互和部分业务概念，完整 LTC 闭环、配置平台与 AI Agent 能力将依据产品及架构文档分阶段建设。

## 文档入口

- [项目简介](docs/product/project-introduction.md)
- [产品定位与范围](docs/product/product-vision-and-scope.md)
- [技术架构设计](docs/architecture/technical-architecture-design.md)
- [文档中心](docs/README.md)

## 项目目录

```text
├── apps/server/       # Spring Boot 4.1 正式后端
├── apps/admin-web/    # Vue 3 正式管理端
├── apps/backend/      # 历史后端原型
├── apps/frontend/     # 历史前端原型
├── deploy/            # 本地及后续部署配置
└── docs/              # 产品、架构、安全、迁移和运营文档
```
