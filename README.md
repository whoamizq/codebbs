<div align="center">
  <img src="src/main/resources/static/images/logo.png" alt="CodeBBS Logo" width="96" height="96" />

  <h1>CodeBBS 码谈</h1>

  <p>
    <strong>一个轻量、高质感、单 JAR 部署的开源 AI 实践、技术分享与问题解决社区</strong>
  </p>

  <p>
    <img src="https://img.shields.io/badge/Java-17%20LTS-0f172a?style=flat-square&logo=openjdk&logoColor=white" alt="Java 17" />
    <img src="https://img.shields.io/badge/Spring%20Boot-3.4.5-4f46e5?style=flat-square&logo=springboot&logoColor=white" alt="Spring Boot 3.4" />
    <img src="https://img.shields.io/badge/MySQL-8.0%20LONGBLOB-0284c7?style=flat-square&logo=mysql&logoColor=white" alt="MySQL 8" />
    <img src="https://img.shields.io/badge/Redis-7.x-dc2626?style=flat-square&logo=redis&logoColor=white" alt="Redis" />
    <img src="https://img.shields.io/badge/License-MIT-10b981?style=flat-square" alt="MIT License" />
  </p>
</div>

---

## 界面展示

### 首页 · 浅色 / 深色模式（默认跟随系统自动适配，支持顶栏一键切换）

| 浅色模式（Light Mode） | 深色模式（Dark Mode） |
| :---: | :---: |
| ![首页浅色模式](doc/screenshots/home-light.png) | ![首页深色模式](doc/screenshots/home-dark.png) |

### 文章详情（语法高亮 + 一键复制 + 自动目录 TOC）与 Markdown 创作编辑器

| 文章详情与自动目录（深色模式） | Markdown 编辑器与分类标签 |
| :---: | :---: |
| ![文章详情页](doc/screenshots/detail-dark.png) | ![发布编辑器页](doc/screenshots/publish-light.png) |

---

## 核心特性

### 视觉与阅读体验
- **现代 AI 社区质感风 + 三态主题**：黑白高对比基调 + 柔和微彩语义分类点缀 + 网格流光 Hero + 实时社区 KPI 数据条；默认**跟随系统**自动适配浅色/深色主题，支持顶栏一键切换（浅色 / 深色 / 自动）与 `/` 快捷键聚焦搜索。
- **富信息卡片与榜单**：首页展示分类微彩徽章、置顶/精华标识、2 行正文摘要与互动数据；侧边栏内置 **热门精选 Top 5**、热门标签云与可配置的微信二维码引流卡片（深色模式下自动白底衬框，确保可扫）。
- **Markdown 创作与阅读增强**：内置工具栏、实时预览、按钮传图与 `Ctrl+V` 截图直贴；阅读页内置 **自动生成右侧文章目录（TOC）**、**代码块语法高亮 + 一键复制按钮** 与 `marked` + `DOMPurify` 安全渲染防 XSS。

### 账号安全与社区治理
- **开箱即用的默认管理员**：首次启动自动初始化管理员账号（默认 `admin` / `admin123456`，可通过环境变量配置，登录后请及时修改密码）。
- **完整账号闭环**：支持本地注册/登录（BCrypt）、**个人资料编辑与头像上传**（`/profile/settings`）、**修改密码**、**找回/重置密码**（`/forgot-password`，15 分钟一次性令牌）以及可选的 **GitHub OAuth** 登录。
- **内容治理与轻量管理后台**：支持 6 大分类（AI 实践 / Prompt 分享 / 技术问答 / 踩坑排错 / 工具资源 / 综合分享），管理员可在 `/admin` 或帖子详情页一键 **置顶、加精、删帖、调整成员角色与重置用户密码**。
- **互动体系**：支持文章赞同、文章收藏（个人中心「我的收藏」）、多级评论、未读站内通知，以及基于 Redis 的评论点赞（防刷赞 + 定时持久化落库 MySQL）。

### 极简运维与存储
- **单 JAR 一键部署**：Thymeleaf + WebJars 内嵌全部前端资源，无需独立前端构建和外部 CDN，默认监听端口 `18181`。
- **三合一可插拔文件存储**：
  - **MySQL 二进制存储（默认 `mysql`）**：存入 `file_storage` 表（`data LONGBLOB NOT NULL COMMENT '图片二进制'`），通过 `GET /files/{id}` 强缓存读取，单 JAR 迁移无需挂载磁盘卷。
  - **本地目录（`local`）**：存入 `./uploads` 并映射 `/uploads/**`。
  - **S3 兼容对象存储（`s3`）**：支持 MinIO、AWS S3、阿里云 OSS、腾讯云 COS、Cloudflare R2。

---

## 快速开始

### 1. 启动 MySQL 和 Redis

```bash
docker compose up -d
```

> 如需本地测试 MinIO S3 存储：`docker compose --profile s3 up -d`

### 2. 启动应用（默认端口 `18181`）

确保本机已安装 **JDK 17+**，在项目根目录运行：

```bash
# Linux / macOS
./mvnw spring-boot:run

# Windows PowerShell
.\mvnw.cmd spring-boot:run
```

首次启动会自动通过 Flyway 执行 `V1`–`V3` 数据库迁移并初始化默认管理员账号：
- 访问地址：`http://localhost:18181`
- 默认管理员：`admin` / `admin123456`（管理后台：`http://localhost:18181/admin`，**上线前请务必修改密码**）

### 3. 打包为单 JAR 部署

```bash
./mvnw clean package -DskipTests
java -jar target/codebbs-1.0.0-SNAPSHOT.jar
```

---

## 常用配置说明

所有敏感配置均已外置，支持通过**环境变量**或复制 `src/main/resources/application-local.yml.example` 为 `application-local.yml`（已加入 `.gitignore`）覆盖。

| 环境变量 | 默认值 | 说明 |
| --- | --- | --- |
| `SERVER_PORT` | `18181` | 服务监听端口 |
| `DB_HOST` / `DB_PORT` / `DB_NAME` | `localhost` / `3306` / `codebbs` | MySQL 连接信息 |
| `DB_USERNAME` / `DB_PASSWORD` | `root` / `codebbs123` | MySQL 凭据 |
| `REDIS_HOST` / `REDIS_PORT` / `REDIS_PASSWORD` | `localhost` / `6379` / 空 | Redis 连接信息 |
| `ADMIN_INIT_ENABLED` | `true` | 是否在首次启动自动创建默认管理员 |
| `ADMIN_USERNAME` / `ADMIN_PASSWORD` | `admin` / `admin123456` | 默认管理员用户名与初始密码（生产务必覆盖） |
| `ADMIN_NAME` / `ADMIN_EMAIL` | `社区管理员` / `admin@codebbs.local` | 默认管理员昵称与绑定邮箱 |
| `AUTH_EXPOSE_RESET_LINK` | `false` | 调试开关：是否在页面直接回显找回密码链接（生产保持 `false`，服务端日志始终可见） |
| `SITE_NAME` / `SITE_SUBTITLE` | `CodeBBS 码谈` | 站点名称与副标题 |
| `WECHAT_ENABLED` / `WECHAT_QRCODE_URL` | `true` / `/images/wechat.jpg` | 侧边栏微信二维码引流卡片开关与图片路径 |
| `GITHUB_CLIENT_ID` / `GITHUB_CLIENT_SECRET` | 空（不开启） | 配置后登录页自动展示「使用 GitHub 登录」 |
| `GITHUB_REDIRECT_URI` | `http://localhost:18181/callback` | GitHub OAuth 回调地址 |
| `STORAGE_TYPE` | `mysql` | 存储模式：`mysql`（默认 LONGBLOB）、`local`（本地目录）、`s3`（S3/MinIO） |
| `STORAGE_MYSQL_URL_PREFIX` | `/files` | MySQL 存储图片访问路径前缀 |
| `STORAGE_LOCAL_DIR` | `./uploads` | 本地存储目录（`STORAGE_TYPE=local` 生效） |
| `STORAGE_S3_ENDPOINT` / `STORAGE_S3_BUCKET` | 空 | S3 / MinIO / OSS / R2 端点与桶名 |
| `STORAGE_S3_ACCESS_KEY` / `STORAGE_S3_SECRET_KEY` | 空 | S3 兼容存储密钥 |
| `STORAGE_S3_PUBLIC_URL_PREFIX` | 空 | S3 对外访问域名前缀 |

---

## 项目文档与迭代工单

- [升级与迭代工单看板（已完成 & 待做 Backlog）](doc/upgrade-tickets.md)
- [现状分析报告](doc/project-audit.md)
- [升级与开源重构路线图](doc/upgrade-roadmap.md)
- [移除、替换与修复明细清单](doc/cleanup-checklist.md)

## 开源协议

本项目基于 [MIT License](LICENSE) 开源。
