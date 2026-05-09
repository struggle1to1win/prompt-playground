# Prompt Playground

[![License](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)
![Java 17+](https://img.shields.io/badge/Java-17%2B-orange)
![Spring Boot 3](https://img.shields.io/badge/Spring%20Boot-3.2-green)
![Vue 3](https://img.shields.io/badge/Vue-3-4FC08D)

一个开源的 LLM Prompt 调试工具，类似 OpenAI Playground。下载后使用start.bat本地一键启动，在浏览器中调试 prompt、对比模型响应。API Key 由你提供，数据完全本地化，不上传任何信息。

---

## 功能

- **Prompt 编辑器** — 系统提示词 + 用户提示词分离编辑，支持 `{{variable}}` 变量插值，自动检测变量并生成输入框
- **多 Provider 支持** — 内置 8 个 LLM 服务商（OpenAI、Claude、DeepSeek、通义千问、文心一言、智谱、Kimi、MiniMax）
- **模型参数配置** — Provider 选择、模型名、Temperature / Top P / Max Tokens 滑块调节
- **流式响应展示** — SSE 实时流式输出，marked + highlight.js 渲染 Markdown 和代码块
- **Token 统计** — 每次调用的 Prompt + Completion tokens 展示
- **A/B 对比调试** — 多个 Provider 并排流式输出，支持展开为每个 Provider 独立编辑 Prompt
- **API Key 管理** — 配置的 CRUD 管理，Provider + API Key + Model 绑定存储，Key 脱敏展示
- **Prompt 草稿持久化** — 保存/加载完整对话（含消息历史）到 H2 数据库，localStorage 自动保存草稿
- **深色/浅色主题** — 一键切换，偏好持久化
- **完全本地化** — 所有数据存储在 `~/.prompt-playground/`，除 LLM API 调用外不上传任何信息

---

## 快速开始

### 环境要求

- JDK 17+
- Maven（或用项目自带的 `mvnw` wrapper）

### 1. 克隆 & 构建

```bash
git clone https://github.com/your-username/prompt-playground.git
cd prompt-playground

# 构建前端
cd web && npm install && npm run build && cd ..

# 打包后端（包含上一步构建的静态资源）
cd server && mvn clean package -DskipTests && cd ..
```

### 2. 启动

```bash
cd server && mvn spring-boot:run
```

浏览器打开 http://localhost:9527

### 3. 配置

1. 进入 **设置** 页面（`/settings`）
2. 添加 API Key：选择 Provider、填写模型名和 API Key
3. 进入 **工作台**（`/`）开始调试

---

## 开发

```bash
# 终端 1：后端
cd server && mvn spring-boot:run

# 终端 2：前端（Vite 开发服务器，API 代理到 :9527）
cd web && npm install && npm run dev
```

Vite 开发服务器将 `/api/*` 请求代理到 `localhost:9527`，前端热更新 + 后端实时 API。

---

## 技术栈

| 层 | 技术 | 说明 |
|---|------|------|
| 后端 | Spring Boot 3 + JDK 17+ | REST API + SSE 流式输出 |
| 前端 | Vue 3 + TypeScript + Vite | SPA 单页应用，Hash 路由 |
| UI 库 | Element Plus | 组件库 |
| 状态管理 | Pinia | 全局状态 |
| 数据库 | H2 Embedded file-mode | 本地文件存储 `~/.prompt-playground/` |
| HTTP 客户端 | OkHttp 4 | 调用 LLM API |
| Markdown | marked + highlight.js | 流式响应渲染 |
| 分发 | jpackage（计划中） | 原生安装包 (.exe / .app / .deb) |

---

## 项目结构

```
prompt-playground/
├── server/                          # Spring Boot 后端
│   ├── pom.xml
│   └── src/main/java/com/playground/
│       ├── module/
│       │   ├── llm/                 # LLM Provider 抽象 + 8 个实现
│       │   ├── compare/             # A/B 对比编排
│       │   ├── config/              # API Key / Provider 配置 CRUD
│       │   └── prompt/              # Prompt 草稿持久化
│       ├── common/                  # 共享：Result<T>、异常、JPA、CORS、日志
│       └── infra/                   # OkHttp 配置、SSE 工具类
├── web/                             # Vue 3 SPA 前端
│   ├── package.json
│   └── src/
│       ├── views/                   # Playground、Compare、Settings
│       ├── components/              # PromptEditor、ResponseViewer、ModelConfig 等
│       ├── composables/             # useStream、useCompareStream、useTheme 等
│       ├── stores/                  # Pinia store
│       ├── api/                     # Axios 实例 + 请求封装
│       └── styles/                  # CSS 设计系统 + Element Plus 主题覆盖
└── scripts/
    └── build.sh                     # CI 构建脚本
```

---

## API 概览

所有接口以 `/api/v1` 为前缀，返回统一的 `Result<T>` 格式：

```json
{ "code": 200, "message": "success", "data": ... }
```

| 方法 | 路径 | 说明 |
|------|------|------|
| `GET` | `/api/v1/providers` | 可用 Provider 列表 |
| `POST` | `/api/v1/chat/stream` | SSE 单模型流式聊天 |
| `POST` | `/api/v1/compare` | SSE 多模型对比流式聊天 |
| `GET/POST/PUT/DELETE` | `/api/v1/configs[/{id}]` | API 配置 CRUD |
| `GET/POST/PUT/DELETE` | `/api/v1/prompts[/{id}]` | Prompt 草稿 CRUD |
| `POST` | `/api/v1/prompts/auto-save` | 自动保存草稿（upsert） |

---

## License

[MIT](LICENSE)
