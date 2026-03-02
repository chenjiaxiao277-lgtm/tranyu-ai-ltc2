# 创与平台产品 （Tranyu Platform）

## 介绍 ()

创与平台产品以 “可视化流程 + 灵活配置 + 一体化协同” 为核心，既能支撑小团队快速协作，也能满足中大型企业复杂项目的标准化、可度量与持续优化需求。

## 项目目录结构 (Directory Structure)
```
./

├── apps/                         # 业务应用层
│   ├── admin-web/                # 管理后台 (配置可视化流程、用户权限)
│   ├── portal-web/               # 用户主入口 (一体化协同看板)
│   └── mobile-app/               # 移动端协同工具
├── packages/                     # 共享内部库 (灵活配置的核心)
│   ├── workflow-engine/          # 可视化流程引擎核心逻辑
│   ├── ui-components/            # 基于 Ant Design Vue 的定制组件库
│   ├── schema-parser/            # 灵活配置解析器 (JSON Schema/DSL)
│   └── shared-utils/             # 通用工具函数 (日期、加密等)
├── services/                     # 后端服务层 (微服务或单体)
│   ├── gateway/                  # API 网关
│   ├── core-service/             # 核心业务逻辑
│   └── config-server/            # 配置中心 (支持标准化与可度量数据)
├── docs/                         # 项目文档 (需求、标准化规范)
├── deploy/                       # 部署配置 (K8s 部署文件、Dockerfiles)
│   ├── k8s/
│   └── docker-compose/
└── scripts/                      # CI/CD 自动化脚本
```
`