# 迁移治理

本目录保存参考源治理、资产登记、迁移批次和验证记录。任何来自旧 LTC 项目的代码、SQL、页面、配置或文档，在进入新平台前都必须登记。

## 阶段 0 文档

- [参考代码只读规则](reference-source-policy.md)
- [参考源版本登记](reference-source-register.md)
- [迁移资产清单](migration-asset-manifest.md)
- [迁移验证标准](migration-validation-standard.md)
- [旧资产复用清单](legacy-asset-reuse-inventory.md)

## 当前约束

- `/Users/jocelyn/Documents/tranyu-ltc`：只读参考源；
- `/Users/jocelyn/Documents/LTC-code`：只读参考源；
- `/Users/jocelyn/Documents/tranyu-platform`：唯一整改目标项目。

禁止从参考源复制真实环境配置、凭证、日志、构建产物、私钥和未经确认授权的二进制依赖。
