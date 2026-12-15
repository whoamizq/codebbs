# CodeBBS 升级与开源重构路线图

本文档用于规划 `codebbs` 从 2020 年旧版学习项目整理升级为现代、安全、开箱即用的开源项目。

---

## 1. 目标技术栈建议

### 方案 A：现代主流 LTS 路线（推荐）

适合长期维护与开源社区参与，彻底脱离 EOL 组件：

| 层次 | 目标选型 | 说明 |
| --- | --- | --- |
| Java | **Java 17 LTS 或 Java 21 LTS** | 现代 Spring Boot 生态基线 |
| 后端框架 | **Spring Boot 3.4 / 3.5** | 全量迁移 `javax.*` → `jakarta.*`，`spring.redis.*` → `spring.data.redis.*` |
| 持久层 | **MyBatis 3.0.x**（或 **MyBatis-Plus 3.5.x**） | 可选引入 MyBatis-Plus 替换繁琐的 `*Example` 生成类 |
| 数据库 | **MySQL 8.0+** + `com.mysql:mysql-connector-j` | 使用新 Maven 坐标，全小写表名与字段名 |
| 数据库迁移 | **Flyway (`flyway-core` + `flyway-mysql`)** | 应用启动时自动建表，合并历史零散脚本为干净的 `V1__init_schema.sql` |
| HTTP 客户端 | **Spring `RestClient`**（或 OkHttp 4.12+） | 使用内置 `RestClient` 可彻底移除 OkHttp 依赖 |
| JSON | **Jackson**（Spring Boot 内置） | 彻底移除 Fastjson |
| 对象存储 | **抽象 `StorageProvider` 接口** | 默认提供 **本地存储**（开箱即用），可选扩展 S3 协议（MinIO / OSS / R2） |
| 认证登录 | **GitHub OAuth + 本地账号密码登录（可选）** | 降低开源用户本地体验门槛（无需先申请 GitHub OAuth App 也能登录发帖） |
| 缓存 / 点赞 | **Redis（通过 Docker Compose 一键启动）+ 定时落库** | 也可抽象 `LikeService`，无 Redis 时自动降级到数据库 |
| 前端方案 | **轻改：Thymeleaf + Bootstrap 5 + Vditor/ByteMD + Day.js** | 改动可控、单包部署；若追求现代体验可另起 **重改：Vue 3 / React 前后端分离** |
| 构建与容器 | **Maven 3.9+ (Wrapper) + Docker + Docker Compose** | 一键启动数据库、Redis 与应用 |

### 方案 B：保守渐进路线（若短期仍受限于 Java 8）

若本机暂不安装 JDK 17+，可先完成清理与安全修复，并升级到 **Spring Boot 2.7.18**（Java 8 的最终版本），但需注意 Spring Boot 2.x 开源支持已结束，不建议作为新开源项目的长期基线。

---

## 2. 分阶段重构计划

### Phase 0：安全止血与仓库清理（必须最先完成）

1. **吊销泄露密钥**：在 GitHub OAuth Apps、UCloud 控制台、云数据库侧轮换/作废旧凭据。
2. **清理敏感配置**：
   - 将 `application.properties` 迁移为 `application.yml`，所有密钥和连接串改为环境变量占位符（如 `${DB_PASSWORD:}`）。
   - 提供 `application-local.yml.example`，并将 `application-local.yml` 加入 `.gitignore`。
   - 移除前端硬编码的 `client_id`。
3. **清理 Git 历史（开源前）**：使用 `git filter-repo` 清除历史提交中的敏感配置文件，或在新仓库以干净初始化提交发布。

### Phase 1：移除冗余与整理工程结构

1. 删除未使用的 `Ad` / `Nav` 相关 Model、Mapper、XML 和 SQL 迁移脚本。
2. 删除个人微信二维码（`wechat.html`、`wechat.jpg`）、历史版权与 IP、注释的统计脚本、超大装饰图。
3. 移除 `fastjson`、`spring-boot-starter-jdbc`、`ufile-client-java` 等冗余或强绑定依赖。
4. 整理重复包名：`com.whoamizq.codebbs.codebbs` → `com.whoamizq.codebbs`。
5. 合并 `src/main/resources/db/migration/V1`–`V12` 为结构清晰、带必要索引的 `V1__init_schema.sql`。

### Phase 2：核心框架与依赖升级

1. 升级 Maven Wrapper 至 Maven 3.9.x。
2. 升级 `pom.xml` 至 Spring Boot 3.x + Java 17/21，统一使用 Spring Boot BOM 管理版本号（移除手动锁定的旧版本）。
3. 批量迁移 `javax.servlet.*` → `jakarta.servlet.*`。
4. 更新 `CustomizeErrorController`（移除已废弃的 `getErrorPath()`，修复 `@RequestMapping` 拼写错误）。
5. 替换 `GithubProvider` 与 `CustomizeExceptionHandler` 中的 Fastjson 为 Jackson，改用 `RestClient`（或单例 `OkHttpClient`）。
6. 升级 `RedisConfig`，移除不安全的 `enableDefaultTyping`。

### Phase 3：修复缺陷、补齐安全与解耦外部服务

1. **修复 GitHub OAuth**：改用 `Authorization: Bearer <token>` 请求头，请求 token 时携带 `Accept: application/json`。
2. **修复安全漏洞**：
   - 帖子编辑/更新增加作者归属校验（修复 IDOR）。
   - 二级评论前端渲染改用 `.text()`（修复 XSS）。
   - 文件上传增加登录校验、大小限制、扩展名/MIME 白名单。
   - 点赞接口改为 `POST`，增加防重复点赞校验；移除未鉴权的 `/getLikedData`。
3. **修复业务与性能 Bug**：
   - 修复空表分页计算（`totalPage == 0` 边界）与 `showFirstPage` 布尔逻辑。
   - 统一 MyBatis XML 表名为小写（修复 Linux MySQL 报错）。
   - `SessionInterceptor` 排除静态资源路径，避免无谓查库。
   - 修复首页问题列表 N+1 查询问题；清理 `TagCache` 脏标签。
   - 修复 Redis `Cursor` 关闭问题，并补充点赞数定时同步到 MySQL（或提供无 Redis 降级实现）。
4. **抽象存储与认证**：
   - 新增 `StorageProvider` 接口，内置 `LocalStorageProvider` 作为默认实现，支持配置切换到 S3/MinIO。
   - （可选）增加本地用户名/密码注册登录（BCrypt 加密），让用户在无 GitHub OAuth 配置时也能完整体验。

### Phase 4：前端现代化与开源工程化

1. **前端清理与升级**：
   - 移除未压缩副本、`.map` 文件和无用的 `editor.md` 资源。
   - 升级 UI 至 Bootstrap 5，替换 Editor.md（如 Vditor / ByteMD）和 Moment.js（Day.js）。
2. **容器化与开发体验**：
   - 新增 `docker-compose.yml`（MySQL 8 + Redis 7）与 `Dockerfile`。
   - 补充基础单元测试与集成测试（覆盖分页、权限校验、核心 Service）。
3. **开源规范文档**：
   - 添加 `LICENSE`（推荐 MIT 或 Apache-2.0）。
   - 重写根目录 `README.md`（项目介绍、特性、技术栈、Docker 快速启动、配置说明、截图、贡献方式）。
   - 新增 `.github/workflows/ci.yml`（PR 与 Push 自动执行 `mvnw test`）。
   - 新增 `.github/ISSUE_TEMPLATE` 与 `CONTRIBUTING.md`。

---

## 3. 开源发布前验收清单

- [ ] 仓库代码与 Git 历史中不存在任何密钥、密码、真实 IP、个人微信号/二维码
- [ ] 全新环境仅执行 `docker compose up -d` + `./mvnw spring-boot:run` 即可启动运行
- [ ] 首次启动自动通过 Flyway 完成数据库初始化，无需手工导入 SQL
- [ ] 帖子列表在空数据库、单页、多页场景下均正常渲染，无分页异常
- [ ] Linux（大小写敏感 MySQL）环境下所有查询、发帖、评论、搜索功能正常
- [ ] 编辑他人帖子会被拒绝（403 / 错误提示）
- [ ] 评论中包含 `<script>alert(1)</script>` 不会被执行
- [ ] 不配置第三方云存储密钥也能正常上传图片（默认走本地存储）
- [ ] GitHub Actions CI 编译与测试全部通过
- [ ] `README.md` 与 `LICENSE` 完整准确
