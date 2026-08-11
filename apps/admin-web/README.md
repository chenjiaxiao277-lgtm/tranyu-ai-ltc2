# Tranyu LTC Admin Web

正式管理端工程，采用 Vue 3、Vite、TypeScript、Pinia、Vue Router 和 Element Plus。

## 本地运行

```bash
pnpm install
pnpm run dev
```

开发服务默认监听 `5174`，并将 `/ltc` 请求代理至 `http://localhost:8080`。租户编号仅保存在当前浏览器标签页；认证会话由后端和 Redis 管理，前端不保存密码、Token 或第三方密钥。
