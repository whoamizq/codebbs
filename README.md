# CodeBBS 码谈

> 一个轻量、黑白极简、单 JAR 部署的开源 **AI 实践、技术分享与问题解决社区**。  
> 基于 **Java 17 + Spring Boot 3.4 + MyBatis + Flyway + Redis + Thymeleaf + Bootstrap 5** 构建。

## 核心特性

- **黑白极简界面 + 三态主题**：参考 `arena.ai/leaderboard` 的极简高密度信息流风格，默认**跟随系统**自动适配浅色/深色主题，并支持顶栏手动切换（浅色 / 深色 / 跟随系统）及 `/` 快捷键聚焦搜索。
- **单 JAR 一键启动**：Thymeleaf 服务端渲染 + WebJars 内嵌全部前端资源，无需独立前端构建与外部 CDN，打包为单个可执行 JAR 即可直接部署（默认端口 `18181`）。
- **三合一可插拔图片存储**：
  - **MySQL 二进制存储（默认 `mysql`）**：直接存入 `file_storage` 表（`data LONGBLOB NOT NULL COMMENT '图片二进制'`），通过 `GET /files/{id}` 强缓存读取，单 JAR 迁移无需挂载本地磁盘目录。
  - **本地文件系统（`local`）**：写入 `./uploads` 并通过 `/uploads/**` 访问。
  - **S3 兼容对象存储（`s3`）**：支持 MinIO、AWS S3、阿里云 OSS、腾讯云 COS、Cloudflare R2。
- **双模式认证登录**：内置本地账号注册/登录（BCrypt 加密），同时支持按需配置 **GitHub OAuth** 登录。
- **Markdown 创作与安全渲染**：内置编辑工具栏、实时预览、按钮传图与 `Ctrl+V` 截图直贴上传；阅读页使用 `marked` + `DOMPurify` 安全渲染防 XSS。
- **多级评论、通知与 Redis 点赞**：支持问题评论、二级回复、站内未读通知，以及基于 Redis 的评论点赞（防重复刷赞 + 定时落库同步至 MySQL）。
- **AI 与技术标签体系 + 可配置引流卡片**：内置 AI/大模型、开发语言、框架工程、云原生数据库与排错标签，并保留可配置的侧边栏微信二维码卡片。

## 快速开始

### 1. 启动 MySQL 和 Redis

```bash
docker compose up -d
```

> 如需本地测试 MinIO S3 存储：`docker compose --profile s3 up -d`

### 2. 启动应用（默认端口 `18181`）

确保本机已安装 **JDK 17+**，运行：

```bash
# Linux / macOS
./mvnw spring-boot:run

# Windows PowerShell
.\mvnw.cmd spring-boot:run
```

首次启动会自动通过 Flyway 执行 `V1__init_schema.sql` 与 `V2__Create_file_storage_table.sql` 完成建表。  
访问地址：`http://localhost:18181`

### 3. 打包为单 JAR 部署

```bash
./mvnw clean package -DskipTests
java -jar target/codebbs-1.0.0-SNAPSHOT.jar
```

## 常用配置说明

所有敏感配置均已外置，支持通过**环境变量**或复制 `src/main/resources/application-local.yml.example` 为 `application-local.yml`（已加入 `.gitignore`）覆盖。

| 环境变量 | 默认值 | 说明 |
| --- | --- | --- |
| `SERVER_PORT` | `18181` | 服务监听端口 |
| `DB_HOST` / `DB_PORT` / `DB_NAME` | `localhost` / `3306` / `codebbs` | MySQL 连接信息 |
| `DB_USERNAME` / `DB_PASSWORD` | `root` / `codebbs123` | MySQL 凭据 |
| `REDIS_HOST` / `REDIS_PORT` / `REDIS_PASSWORD` | `localhost` / `6379` / 空 | Redis 连接信息 |
| `SITE_NAME` / `SITE_SUBTITLE` | `CodeBBS 码谈` | 站点名称与副标题 |
| `WECHAT_ENABLED` / `WECHAT_QRCODE_URL` | `true` / `/images/wechat.jpg` | 侧边栏微信二维码引流卡片开关与图片地址 |
| `GITHUB_CLIENT_ID` / `GITHUB_CLIENT_SECRET` | 空（不开启） | 配置后登录页自动展示「使用 GitHub 登录」 |
| `GITHUB_REDIRECT_URI` | `http://localhost:18181/callback` | GitHub OAuth 回调地址 |
| `STORAGE_TYPE` | `mysql` | 文件存储类型：`mysql`（默认 LONGBLOB）、`local`（本地目录）、`s3`（S3/MinIO） |
| `STORAGE_MYSQL_URL_PREFIX` | `/files` | MySQL 存储图片访问前缀 |
| `STORAGE_LOCAL_DIR` | `./uploads` | 本地存储目录（`STORAGE_TYPE=local` 时生效） |
| `STORAGE_S3_ENDPOINT` / `STORAGE_S3_BUCKET` | 空 | S3 / MinIO / OSS / R2 端点与桶名 |
| `STORAGE_S3_ACCESS_KEY` / `STORAGE_S3_SECRET_KEY` | 空 | S3 兼容存储密钥 |
| `STORAGE_S3_PUBLIC_URL_PREFIX` | 空 | S3 对外访问域名前缀 |

## 项目文档

- [现状分析报告](doc/project-audit.md)
- [升级与开源重构路线图](doc/upgrade-roadmap.md)
- [移除、替换与修复明细清单](doc/cleanup-checklist.md)

## 开源协议

本项目基于 [MIT License](LICENSE) 开源。
