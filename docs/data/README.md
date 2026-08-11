# 数据资料索引

本目录保存逻辑模型、物理表结构、数据字典、迁移和回滚等受控附件。数据库实现规则以 [DOC-05 技术实现规范](../api/api-conventions.md) 为唯一权威来源，领域语义以 [DOC-02 业务与领域设计](../domain/README.md) 为准。

基本约束：

- LTC 业务表使用 `l_` 前缀；
- 金额字段默认使用 `decimal(10,2)`；
- 字符集使用 `utf8mb4`；
- 所有租户业务表明确包含租户标识和索引；
- 破坏性变更必须包含备份与回滚步骤。

当前物理实现：

- 阶段 1 基础治理：`V1__create_platform_foundation.sql`；
- 阶段 2 元数据底座：[`V2__create_metadata_foundation.sql`](../../apps/server/ltc-application/src/main/resources/db/migration/V2__create_metadata_foundation.sql)；
- 阶段 2 字段业务语义：[`V3__add_metadata_field_semantics.sql`](../../apps/server/ltc-application/src/main/resources/db/migration/V3__add_metadata_field_semantics.sql)；
- 阶段 2 关系语义完整性：[`V4__add_metadata_relation_integrity.sql`](../../apps/server/ltc-application/src/main/resources/db/migration/V4__add_metadata_relation_integrity.sql)，增加 `l_meta_relation.inverse_relation_id`、自引用外键和唯一约束；
- V2～V4 均采用非破坏性向前迁移，不修改已执行脚本，不提供自动破坏性降级；应用回退保留新字段、约束和数据，配置回滚由业务发布能力实现。
