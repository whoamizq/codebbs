# 移除、替换与修复明细清单

本清单与 [project-audit.md](./project-audit.md)、[upgrade-roadmap.md](./upgrade-roadmap.md) 配套使用，记录本次升级与开源重构的完成状态。

---

## 1. 已移除 / 调整的文件与代码

### 1.1 敏感与个人残留
- [x] `src/main/resources/application.properties`（已移除明文密钥，迁移为无密钥 `application.yml` + 环境变量）
- [x] `src/main/resources/templates/wechat.html` & `wechat.jpg`（按需求**保留微信引流能力**，改为通过 `app.wechat.*` 配置开关/标题/文案/二维码路径）
- [x] `src/main/resources/templates/error.html` 中对 `wechat.jpg` 的硬编码引用（已重构为简洁错误页）
- [x] `src/main/resources/templates/footer.html` 中的 2020 版权、腾讯云赞助、硬编码历史 IP（改为 `app.site.footer` 配置）
- [x] `src/main/resources/templates/import.html` 中注释的 Google Analytics 与站长验证代码
- [x] `src/main/resources/static/images/codebbs-tan.png`（已移除 1.14 MB 无关大图）

### 1.2 未接入业务的死代码与数据库脚本
- [x] `AdMapper.java`、`NavMapper.java`
- [x] `Ad.java`、`AdExample.java`、`Nav.java`、`NavExample.java`
- [x] `AdMapper.xml`、`NavMapper.xml`
- [x] `V13__Create_nav_table.sql`、`V14__Create_ad_table.sql`
- [x] `src/main/resources/generatorConfig.xml`
- [x] `UCloudProvider.java`、`JsonData.java`、`UserLike.java`、`LikedCountDTO.java`

### 1.3 冗余 Maven 依赖与无用注解
- [x] `pom.xml`：移除 `com.alibaba:fastjson:1.2.47`（高危漏洞，改为内置 Jackson）
- [x] `pom.xml`：移除 `spring-boot-starter-jdbc`（与 MyBatis Starter 重复）
- [x] `pom.xml`：移除 `cn.ucloud.ufile:ufile-client-java`（替换为 `StorageProvider` + 本地/S3）
- [x] `pom.xml`：移除 `okhttp`（替换为 Spring 6 内置 `RestClient`）
- [x] `CodebbsApplication.java`：移除未实际生效的 `@EnableCaching`

### 1.4 冗余静态资源
- [x] 移除旧版 Bootstrap 3 未压缩文件、`.map` 文件、jQuery 3.4.1、Moment.js 与全部 `editor.md` 冗余资源
- [x] 通过 WebJars 内嵌 Bootstrap 5.3 + Bootstrap Icons + Marked + DOMPurify（单 JAR 自包含，无需外部 CDN）

---

## 2. 已升级与替换项

- [x] **JDK**：`1.8` → `17`
- [x] **Spring Boot**：`2.2.4.RELEASE` → `3.4.5`
- [x] **MyBatis Starter**：`2.0.1` → `3.0.4`
- [x] **MySQL 驱动**：`mysql:mysql-connector-java:8.0.11` → `com.mysql:mysql-connector-j`（BOM 管理）
- [x] **Lombok / Commons-Lang3**：移除手动锁定的旧版本，改由 Spring Boot BOM 管理
- [x] **Flyway**：从旧版插件改为 `flyway-core` + `flyway-mysql` 自动迁移，并合并为 `V1__init_schema.sql`
- [x] **Maven Wrapper**：Maven `3.6.3` → `3.9.9`
- [x] **Servlet API**：全项目 `javax.servlet.*` → `jakarta.servlet.*`
- [x] **Redis 配置项**：`spring.redis.*` → `spring.data.redis.*`
- [x] **配置文件**：`application.yml`（环境变量占位符）+ `application-local.yml.example`
- [x] **包名整理**：`com.whoamizq.codebbs.codebbs` → `com.whoamizq.codebbs`
- [x] **对象存储**：`StorageProvider` 接口 + 默认 `MysqlStorageProvider`（`file_storage.data LONGBLOB`）+ 可选 `LocalStorageProvider` / `S3StorageProvider`（支持 MinIO / AWS S3 / OSS / R2）
- [x] **服务端口**：默认端口更新为 `18181`
- [x] **前端主题**：参考 `arena.ai/leaderboard` 重构黑白极简风格，支持跟随系统自动适配与手动切换（浅色 / 深色 / 自动）
- [x] **登录认证**：修复 GitHub OAuth，并新增基于 BCrypt 的本地账号注册/登录

---

## 3. 已修复的功能与安全 Bug

- [x] `GithubProvider.java`：改用 Spring 6 `RestClient` + `Authorization: Bearer <token>` + `Accept: application/json`
- [x] `CustomizeErrorController.java`：修复 `@RequestMapping` 拼写错误，移除已废弃的 `getErrorPath()`
- [x] `PublishController.java` & `QuestionService.java`：补充登录校验与作者归属校验（修复 IDOR 越权编辑）
- [x] `FileController.java`：补充登录校验、5MB 大小与图片后缀/MIME 白名单校验
- [x] `LikedController.java` & `RedisServiceImpl.java` & `LikeSyncTasks.java`：移除未鉴权 `/getLikedData`；改为 `POST /api/comments/{id}/like` 防刷赞；规范关闭 `Cursor`；定时同步点赞数到 MySQL
- [x] `RedisConfig.java`：改用 `StringRedisTemplate`，移除不安全的 `enableDefaultTyping`
- [x] `codebbs.js`：纯原生 ES6 JS，二级评论改用 `textContent` 防存储型 XSS；移除硬编码 `client_id`
- [x] `navigation.html`：移除硬编码 `client_id`，改由后端 `/oauth/github` 生成授权跳转
- [x] `QuestionService.java` & `NotificationService.java` & `PaginationDTO.java`：修复空表分页异常、`showFirstPage` 布尔逻辑与 N+1 查询
- [x] `*.xml` Mapper 文件：所有表名统一改为小写（兼容 Linux MySQL）
- [x] `WebConfig.java`：`SessionInterceptor` 排除静态资源与 `/uploads/**`；映射本地上传目录
- [x] `TagCache.java`：清理含空格脏标签，重构为 AI 实践与技术分享标签体系

---

## 4. 已新增的开源基础文件

- [x] `LICENSE`（MIT）
- [x] 重写根目录 `README.md`
- [x] `docker-compose.yml`（MySQL 8 + Redis 7 + 可选 MinIO）
- [x] `Dockerfile`（JDK 17 多阶段构建）
- [x] `src/main/resources/application-local.yml.example`
- [x] `.github/workflows/ci.yml`
- [ ] **发布前人工操作**：在 GitHub / UCloud / 云数据库侧轮换旧凭据，并在推送公开仓库前清洗 Git 历史（`git filter-repo`）或新起干净仓库
