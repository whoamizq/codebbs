# CodeBBS 升级与迭代工单看板

本文档用于跟踪 `codebbs` 的版本升级、功能补齐与后续开源规划工单。

---

## 已完成工单（V1 基础重构 + V2 视觉/国际化 + V3 社区体验 + V4 标签/邮件/AI + v1.0.0 开源闭环）

| 工单号 | 模块 | 内容摘要 | 优先级 | 状态 |
| --- | --- | --- | --- | --- |
| **T-001** | 安全与框架升级 | 升级至 JDK 17 + Spring Boot 3.4.5 + MyBatis 3.0.4 + Flyway 自动迁移；移除高危 Fastjson、旧 OkHttp 与泄露密钥 | P0 | ✅ 已完成 |
| **T-002** | 存储抽象 | 移除 UCloud 强绑定；实现默认 **MySQL `LONGBLOB`**（`file_storage`）+ 可选 **Local** / **S3(MinIO/OSS/R2)** 三合一存储 | P0 | ✅ 已完成 |
| **T-003** | 认证与默认管理员 | 修复 GitHub OAuth（`RestClient` + `Bearer`）；新增本地 BCrypt 注册/登录与启动自动初始化默认管理员（`admin`） | P0 | ✅ 已完成 |
| **T-004** | 账号管理闭环 | 个人资料编辑（昵称、邮箱、简介、头像上传）、修改密码、找回密码（15 分钟一次性重置令牌） | P0 | ✅ 已完成 |
| **T-005** | 内容分类与治理 | 新增 6 大内容分类（AI 实践 / Prompt / 问答 / 排错 / 资源 / 综合）、置顶 / 精华 / 删帖与轻量管理后台 `/admin` | P1 | ✅ 已完成 |
| **T-006** | 互动与收藏 | 新增文章点赞、收藏及个人中心「我的收藏」Tab；评论点赞保留 Redis 并定时落库 MySQL | P1 | ✅ 已完成 |
| **T-007** | 视觉与阅读体验 | 升级为现代 AI 社区质感风（网格流光 Hero、KPI 数据条、微彩分类摘要卡片、热门 Top 5、活跃贡献者榜、自动 TOC 目录、代码高亮与一键复制、浅/深/自动三态主题、重绘品牌与角色 Logo） | P1 | ✅ 已完成 |
| **T-008** | 开源工程化与全栈 i18n | 端口调整为 `18181`，Docker Compose、GitHub Actions CI、MIT 协议，以及覆盖前后端校验/异常/通知的完整中/英双语切换 | P1 | ✅ 已完成 |
| **T-009** | 邮件通知（SMTP） | 接入 `spring-boot-starter-mail`，支持可选 SMTP 开关发送找回密码邮件与异步新评论提醒邮件，未配置时零报错降级 | P1 | ✅ 已完成 |
| **T-010** | 标题 + 正文联合搜索 | 升级检索 SQL 同时匹配 `title` 与 `description`，支持关键字联合全文检索（后续可按需接入 `FULLTEXT` / Meilisearch） | P1 | ✅ 已完成 |
| **T-011** | 评论 Markdown 与治理 | 评论内容支持安全 Markdown 渲染（含代码块高亮与一键复制），支持作者本人或管理员删除评论并级联更新计数 | P2 | ✅ 已完成 |
| **T-012** | 用户公开主页 | 新增 `/user/{id}` 成员公开主页，展示简介、加入日期、发文/获赞/浏览统计与分页文章列表，全站作者名/头像可点击跳转 | P2 | ✅ 已完成 |
| **T-013** | 标签后台管理 | 新增 Flyway `V4` 建 `community_tag` 表并预置默认标签，支持管理员在 `/admin?tab=tags` 动态增删标签并内存缓存刷新 | P2 | ✅ 已完成 |
| **T-014** | Redis 接口限流 | 基于 Redis 实现 `@RateLimit` + `RateLimitInterceptor`，保护登录、注册、找回密码、发帖、评论、上传与 AI 接口（Redis 异常时优雅降级放行） | P2 | ✅ 已完成 |
| **T-015** | AI 辅助能力（可选） | 对接 OpenAI 兼容 API（DeepSeek / OpenAI / OpenRouter / Ollama），支持文章详情页**一键 AI 总结（TL;DR + Redis 24h 缓存）**与发帖页**AI 智能推荐标签** | P3 | ✅ 已完成 |
| **T-016** | 服务端 Markdown 与 SEO/RSS | 引入 CommonMark (GFM) + Jsoup 服务端安全直出文章与评论 HTML；补齐语义化 `<h1>`、Open Graph / Canonical / JSON-LD，以及 `/robots.txt`、`/sitemap.xml`、`/rss.xml`、`/health` | P1 | ✅ 已完成 |
| **T-017** | v1.0.0 开源闭环与安全加固 | Cookie 加固（`SameSite=Lax` + 可选 `Secure`）、删帖级联清理评论、管理后台帖子/成员分页、国际版默认文案收口、`.dockerignore` 与非 root `Dockerfile` 健康检查、`CONTRIBUTING.md` / `CHANGELOG.md` / Issue 模板 | P1 | ✅ 已完成 |

---

## 后续可选扩展（Optional Future Ideas）

以下事项为开源社区长期演进的可选方向，不阻塞 `v1.0.0` 发布：

| 工单号 | 模块 | 工单说明 | 优先级 | 状态 |
| --- | --- | --- | --- | --- |
| **T-018** | 多端登录扩展 | 支持 Google / Gitee / 微信扫码 OAuth 扩展与多账号绑定解绑 | P3 | 🔲 待做 |
| **T-019** | 自动化集成测试 | 基于 Testcontainers（MySQL + Redis）补充完整端到端集成测试 | P3 | 🔲 待做 |

---

## 开源发布前提醒（人工操作）

- [ ] 如旧 Git 历史曾包含 2020 年生产密钥，确认已全部作废/轮换，并评估是否使用 `git filter-repo` 清洗历史。
- [ ] 生产部署时务必通过环境变量覆盖默认管理员密码 `ADMIN_PASSWORD` 与数据库密码 `DB_PASSWORD`。
