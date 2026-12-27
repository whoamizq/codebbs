<div align="center">
  <img src="src/main/resources/static/images/logo.png" alt="CodeBBS Logo" width="96" height="96" />

  <h1>CodeBBS</h1>

  <p>
    <strong>An Open-Source, Bilingual (EN / 中文), Single-JAR AI &amp; Engineering Community</strong><br/>
    <sub>轻量、高质感、支持中英双语切换与单 JAR 部署的开源 AI 实践与技术分享社区</sub>
  </p>

  <p>
    <img src="https://img.shields.io/badge/Java-17%20LTS-0f172a?style=flat-square&logo=openjdk&logoColor=white" alt="Java 17" />
    <img src="https://img.shields.io/badge/Spring%20Boot-3.4.5-4f46e5?style=flat-square&logo=springboot&logoColor=white" alt="Spring Boot 3.4" />
    <img src="https://img.shields.io/badge/i18n-EN%20%7C%20%E4%B8%AD%E6%96%87-059669?style=flat-square" alt="Bilingual EN/ZH" />
    <img src="https://img.shields.io/badge/MySQL-8.0%20LONGBLOB-0284c7?style=flat-square&logo=mysql&logoColor=white" alt="MySQL 8" />
    <img src="https://img.shields.io/badge/Redis-7.x-dc2626?style=flat-square&logo=redis&logoColor=white" alt="Redis" />
    <img src="https://img.shields.io/badge/License-MIT-10b981?style=flat-square" alt="MIT License" />
  </p>
</div>

---

## 界面展示 · UI Showcase

### 首页 · 中/英文国际化 + 浅色/深色自动适配（顶栏一键切换）

| 中文 · 浅色模式（Light Mode） | English · Dark Mode（国际站深色） |
| :---: | :---: |
| ![首页中文浅色模式](doc/screenshots/home-light.png) | ![首页英文深色模式](doc/screenshots/home-dark.png) |

### 文章详情（代码高亮 + 一键复制 + 自动目录 TOC）与 Markdown 编辑器

| 文章详情与自动目录（Dark Mode） | Markdown 创作编辑器 |
| :---: | :---: |
| ![文章详情页](doc/screenshots/detail-dark.png) | ![发布编辑器页](doc/screenshots/publish-light.png) |

---

## 核心特性 · Key Features

- **全栈中/英双语国际化（i18n）**：基于 Spring `CookieLocaleResolver` + `LocaleChangeInterceptor` + `MessageSource`，覆盖前端页面、后端校验提示、全局异常与通知文案；首次访问自动识别浏览器语言，顶栏一键切换 **EN / 中文** 并持久化。
- **现代 AI 社区质感风 + 三态主题**：黑白高对比基调 + 柔和微彩语义分类点缀 + 网格流光 Hero + 实时社区 KPI 数据条；默认**跟随系统**自动适配浅色/深色主题，支持顶栏切换、`/` 快捷键聚焦搜索与**标题 + 正文联合检索**。
- **成员公开主页与活跃榜单**：新增 `/user/{id}` 成员主页（简介、发文/获赞/浏览统计与分页作品），内置 **热门精选 Top 5**、**活跃贡献者榜（Top Contributors）** 与管理员专属黑金头像/曜金徽标。
- **Markdown 服务端安全渲染 + SEO / RSS 就绪**：发帖支持工具栏、实时预览、按钮传图与 `Ctrl+V` 截图直贴；详情页与评论均通过 **CommonMark (GFM) + Jsoup 白名单** 在服务端直出安全 HTML（零闪屏、搜索引擎友好），前端自动增强**目录（TOC）**与**代码高亮 + 一键复制**；内置 `/robots.txt`、动态 `/sitemap.xml`、`/rss.xml`、Open Graph / Canonical 与 JSON-LD 结构化数据。
- **完整账号闭环、安全加固与管理后台**：首次启动自动初始化默认管理员（`admin` / `admin123456`），支持本地注册/登录（BCrypt + `HttpOnly` / `SameSite=Lax` Cookie）、资料与头像上传（`/profile/settings`）、修改/找回密码、可选 GitHub OAuth、可选 SMTP 邮件通知、分页管理后台 `/admin`（帖子治理 / 成员管理 / **数据库动态标签管理**）、删帖级联清理，以及基于 Redis 的 `@RateLimit` 接口防刷保护。
- **可选 OpenAI 兼容 AI 助手**：支持接入 DeepSeek、OpenAI、OpenRouter 或本地 Ollama（默认关闭，配置环境变量即启用），提供**文章一键 AI 总结（TL;DR + Redis 24h 缓存）**与发帖页 **AI 智能推荐标签**。
- **单 JAR / 容器化一键部署 + 三合一可插拔存储**：默认端口 `18181`，内置 `/health` 健康检查与非 root Alpine 镜像，Thymeleaf + WebJars 全内嵌无外部 CDN 依赖；支持 **MySQL `LONGBLOB`（默认 `mysql`）**、**本地目录（`local`）** 与 **S3 / MinIO / OSS / R2（`s3`）**。

---

## 快速开始 · Quick Start

### 1. 启动 MySQL 和 Redis

```bash
docker compose up -d
```

> 如需本地测试 MinIO S3 存储：`docker compose --profile s3 up -d`  
> 如需 Docker 一键拉起全栈（MySQL + Redis + CodeBBS 应用）：`docker compose --profile app up -d --build`

### 2. 启动应用（默认端口 `18181`）

确保本机已安装 **JDK 17+**，在项目根目录运行：

```bash
# Linux / macOS
./mvnw spring-boot:run

# Windows PowerShell
.\mvnw.cmd spring-boot:run
```

首次启动会自动通过 Flyway 执行 `V1`–`V4` 建表并初始化默认管理员与社区标签：
- 访问地址：`http://localhost:18181`（切换语言可点击顶栏 `EN / 中文`，或直接访问 `?lang=en` / `?lang=zh`）
- 默认管理员：`admin` / `admin123456`（管理后台：`http://localhost:18181/admin`，**上线前请务必修改密码**）

### 3. 打包为单 JAR 部署

```bash
./mvnw clean package -DskipTests
java -jar target/codebbs-1.0.0.jar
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
| `ADMIN_NAME` / `ADMIN_EMAIL` | `Community Admin` / `admin@codebbs.local` | 默认管理员昵称与绑定邮箱 |
| `AUTH_EXPOSE_RESET_LINK` | `false` | 调试开关：是否在页面直接回显找回密码链接（生产保持 `false`） |
| `AUTH_COOKIE_SECURE` | `false` | HTTPS 生产环境建议设为 `true`（认证 Cookie 默认已开启 `HttpOnly` + `SameSite=Lax`） |
| `SITE_NAME` / `SITE_SUBTITLE` | `CodeBBS` | 站点名称与副标题 |
| `APP_BASE_URL` | `http://localhost:18181` | 对外访问根域名（用于 Canonical、Sitemap、RSS 与邮件站内链接） |
| `GITHUB_CLIENT_ID` / `GITHUB_CLIENT_SECRET` | 空（不开启） | 配置后登录页自动展示「Continue with GitHub」 |
| `GITHUB_REDIRECT_URI` | `http://localhost:18181/callback` | GitHub OAuth 回调地址 |
| `STORAGE_TYPE` | `mysql` | 存储模式：`mysql`（默认 LONGBLOB）、`local`（本地目录）、`s3`（S3/MinIO） |
| `STORAGE_MYSQL_URL_PREFIX` | `/files` | MySQL 存储图片访问路径前缀 |
| `STORAGE_LOCAL_DIR` | `./uploads` | 本地存储目录（`STORAGE_TYPE=local` 生效） |
| `STORAGE_S3_ENDPOINT` / `STORAGE_S3_BUCKET` | 空 | S3 / MinIO / OSS / R2 端点与桶名 |
| `STORAGE_S3_ACCESS_KEY` / `STORAGE_S3_SECRET_KEY` | 空 | S3 兼容存储密钥 |
| `STORAGE_S3_PUBLIC_URL_PREFIX` | 空 | S3 对外访问域名前缀 |
| `MAIL_ENABLED` / `MAIL_HOST` / `MAIL_PORT` | `false` / 空 / `587` | 可选 SMTP 邮件通知开关与服务器（找回密码 + 新回复异步提醒） |
| `MAIL_USERNAME` / `MAIL_PASSWORD` / `MAIL_FROM` | 空 / `noreply@codebbs.local` | SMTP 发件账号、授权码与发件人地址 |
| `AI_ENABLED` | `false` | 可选 AI 助手开关（开启后显示文章 AI 总结 & 发帖推荐标签） |
| `AI_BASE_URL` / `AI_MODEL` | `https://api.deepseek.com/v1` / `deepseek-chat` | 兼容 OpenAI 协议的接口地址与模型名（支持 DeepSeek / OpenAI / Ollama） |
| `AI_API_KEY` | 空 | 模型 API Key（本地 Ollama 可留空） |

---

## 线上案例 · Live Production Example

- [ServerCfg](https://servercfghub.com) — A production game-server documentation & [free browser config generators](https://servercfghub.com/tools) site (Palworld, Enshrouded, Minecraft, Valheim, Project Zomboid & Docker) built on top of this codebase.

## 项目文档与贡献

- [更新日志（CHANGELOG）](CHANGELOG.md)
- [贡献指南（CONTRIBUTING）](CONTRIBUTING.md)
- [升级与迭代工单看板](doc/upgrade-tickets.md)
- [现状分析报告](doc/project-audit.md)
- [升级与开源重构路线图](doc/upgrade-roadmap.md)
- [移除、替换与修复明细清单](doc/cleanup-checklist.md)

## 联系作者 · Contact

欢迎通过 [GitHub Issues](https://github.com/whoamizq/codebbs/issues) 提建议或交流；如需微信交流，可点击展开或直接跳转到 [微信二维码页面](doc/images/wechat.jpg)：

<details>
  <summary>💬 点击展开作者微信二维码（Click to view WeChat QR）</summary>
  <br/>
  <a href="doc/images/wechat.jpg" title="点击查看大图扫码">
    <img src="doc/images/wechat.jpg" alt="Author WeChat QR" width="140" />
  </a>
</details>

## 开源协议

本项目基于 [MIT License](LICENSE) 开源。
