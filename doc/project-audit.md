# CodeBBS 项目现状分析报告

> 分析日期：2026-12-15  
> 当前仓库：`codebbs`（原“码谈 / whoami代码论坛”，2020 年作品）

---

## 1. 项目概览

`codebbs` 是一个基于传统服务端渲染（SSR）的技术问答社区系统，核心功能包括：

- GitHub OAuth 第三方登录与 Cookie/Session 会话维持
- 问题的发布、编辑、分页列表、关键词检索、标签筛选与排序（最新 / 7 天最热 / 30 天最热 / 最热 / 消灭零回复）
- Markdown 富文本编辑与图片上传（Editor.md + UCloud UFile）
- 一级评论与二级嵌套回复
- 评论回复通知与未读计数
- 基于 Redis 的评论点赞与点赞数统计
- 基于定时任务（`@Scheduled`）的热门标签计算

### 当前技术栈

| 类别 | 组件 | 当前版本 | 现状评估 |
| --- | --- | --- | --- |
| 运行时 | Java | `1.8` | 已停止公开支持，无法兼容现代 Spring Boot 3+ |
| 后端框架 | Spring Boot | `2.2.4.RELEASE` | 早已 EOL，存在多项已知安全漏洞 |
| 持久层 | MyBatis Spring Boot Starter | `2.0.1` | 过旧，且大量代码依赖 MyBatis Generator `*Example` |
| 数据库驱动 | `mysql:mysql-connector-java` | `8.0.11` | 坐标已更名为 `com.mysql:mysql-connector-j`，版本严重落后 |
| 缓存 / 点赞 | Spring Data Redis | 随 Boot 2.2.4 | 配置项前缀在 Boot 3 中已变更为 `spring.data.redis.*` |
| JSON 解析 | `com.alibaba:fastjson` | `1.2.47` | **存在高危 RCE 漏洞**，且全项目仅使用 2 处，完全多余 |
| HTTP 客户端 | `com.squareup.okhttp3:okhttp` | `3.14.1` | 已过时，Spring 6+ 可直接用内置 `RestClient` 替代 |
| 对象存储 | `cn.ucloud.ufile:ufile-client-java` | `2.4.1` | 强绑定小众云厂商，不利于开源项目开箱即用 |
| 数据库迁移 | `flyway-maven-plugin` | `5.0.7` | 仅配置了旧版 Maven 插件，未随应用自动执行 |
| 工具库 | Lombok / Commons Lang3 | `1.18.10` / `3.9` | 手动锁定了旧版本 |
| 构建包装器 | Maven Wrapper | Maven `3.6.3` / wrapper `0.5.6` | 过于陈旧 |
| 前端模板与库 | Thymeleaf + Bootstrap 3 + jQuery 3.4.1 + Editor.md + Moment.js | 2015–2019 | Editor.md 已长期停更，Moment.js 官方已进入维护弃用状态，Bootstrap 3 已淘汰 |

---

## 2. 安全风险与敏感信息审计（高危）

### 2.1 敏感凭据与服务器信息明文泄露

> **重要提醒**：以下敏感信息已存在于 Git 历史提交记录中。仅修改当前工作区文件无法消除泄露风险，必须先在各服务商处**立即轮换/作废旧密钥**，并在重新开源前通过 `git filter-repo` 清洗历史或重建干净仓库。

| 位置 | 泄露内容 | 处理方式 |
| --- | --- | --- |
| `src/main/resources/application.properties` | `github.client.id`、`github.client.secret`、生产回调 IP | 改为环境变量占位符，轮换 GitHub OAuth Secret |
| `src/main/resources/application.properties` | `ucloud.ufile.public-key`、`ucloud.ufile.private-key`、bucket 名称 | 移除或外置为环境变量，立即吊销 UCloud Token |
| `src/main/resources/application.properties` | 云服务器 MySQL IP、用户名、密码；Redis IP | 移除真实地址与密码，改用本地默认值 + 环境变量 |
| `src/main/resources/generatorConfig.xml` | 本地 MySQL 用户名与密码 | 移除硬编码凭据或移除过时的 Generator 配置 |
| `src/main/resources/templates/navigation.html` | 硬编码 GitHub `client_id` | 改为由服务端配置注入模板变量 |
| `src/main/resources/static/js/codebbs.js` | 硬编码 GitHub `client_id` | 改为从服务端渲染属性或配置接口获取 |

### 2.2 高危组件与代码安全缺陷

1. **Fastjson 1.2.47 远程代码执行漏洞（高危）**
   - 位置：`pom.xml`、`GithubProvider.java`、`CustomizeExceptionHandler.java`。
   - 影响：Fastjson 1.2.47 存在著名的 AutoType 绕过 RCE 漏洞。全项目仅使用了 `JSON.toJSONString` 与 `JSON.parseObject` 两处，可直接替换为 Spring Boot 内置的 Jackson `ObjectMapper`。

2. **越权编辑漏洞 / IDOR（高危）**
   - 位置：`PublishController.java`、`QuestionService.java`。
   - 现象：
     - `GET /publish/{id}` 未校验当前用户是否登录及是否为帖子作者。
     - `POST /publish` 更新已有帖子时，仅检查了用户已登录，未校验 `question.creator == currentUser.id`，任意登录用户均可篡改他人发布的问题。

3. **存储型 XSS 漏洞（中高危）**
   - 位置：`src/main/resources/static/js/codebbs.js`（展开二级评论逻辑）。
   - 现象：使用 jQuery `"html": comment.user.name` 与 `"html": comment.content` 直接将用户输入拼入 DOM，存在脚本注入风险，应改为 `"text"`。

4. **未鉴权接口与状态滥用（中危）**
   - `FileController.java`：`/file/upload` 未校验用户登录状态，未限制文件扩展名、MIME 类型和文件大小，且直接强转 `MultipartHttpServletRequest`。
   - `LikedController.java`：
     - `GET /getLikedData` 无任何权限校验，且直接全量扫描并返回 Redis 中的点赞 Hash 数据。
     - `/like/{id}` 与 `/unlike/{id}` 使用 `GET` 请求修改服务端状态（不符合 REST 规范且易被 CSRF / 预加载触发）。
     - 未校验用户是否已点过赞，重复调用 `/like/{id}` 可无限递增点赞数。

5. **Jackson `enableDefaultTyping` 反序列化风险（中危）**
   - 位置：`RedisConfig.java`。
   - 现象：调用了已废弃且存在多态反序列化安全风险的 `objectMapper.enableDefaultTyping(ObjectMapper.DefaultTyping.NON_FINAL)`，且 Redis 仅存储简单点赞计数与状态，无需开启全局默认类型信息。

---

## 3. 已失效功能与现有 Bug 清单

1. **GitHub OAuth 登录已完全失效**
   - 位置：`GithubProvider.java`。
   - 原因：获取用户信息仍使用 `https://api.github.com/user?access_token=...`，GitHub 已于 2021 年彻底移除 query 参数传 token 的方式，必须改为请求头 `Authorization: Bearer <accessToken>`。
   - 附带问题：`getAccessToken()` 每次请求都 `new OkHttpClient()`（造成连接池/线程池泄漏），且直接 `split("&")[0].split("=")[1]` 解析响应，若 GitHub 返回错误页或 JSON 会直接抛出 `ArrayIndexOutOfBoundsException`。

2. **自定义错误控制器注解拼写错误与过时接口**
   - 位置：`CustomizeErrorController.java`。
   - 现象：`@RequestMapping("${server.error.path:$*error.path:/error}}")` 存在明显语法拼写错误（`$*` 与多余 `}`），且 `ErrorController#getErrorPath()` 在 Spring Boot 2.5+ 已被移除。

3. **空表分页异常与首页按钮逻辑反了**
   - 位置：`QuestionService.java`、`NotificationService.java`、`PaginationDTO.java`、`index.html`、`profile.html`。
   - 现象：
     - 当数据总数为 `0` 时，`totalPage = 0`，经过 `if (page > totalPage) page = totalPage` 后 `page` 变成 `0`。
     - `NotificationService` 中 `offset = size * (page - 1)` 会得到负数，触发数据库异常；`PaginationDTO` 会将 `0` 放入页码列表。
     - `PaginationDTO` 中 `showFirstPage` 的真假逻辑写反了（不包含第 1 页时反而设为 `false`），而 `index.html` / `profile.html` 又写了 `th:if="${pagination.showFirstPage == 'false'}"`（boolean 与字符串比较）。

4. **Linux 环境下 MySQL 表名大小写敏感报错**
   - 位置：`QuestionExtMapper.xml`、`CommentExtMapper.xml`。
   - 现象：SQL 中使用大写表名 `QUESTION`、`COMMENT`，而 Flyway 建表语句为小写 `question`、`comment`，在 Linux MySQL 默认 `lower_case_table_names=0` 下会直接报错。

5. **性能、资源泄露与数据一致性隐患**
   - **静态资源重复查库**：`WebConfig.java` 将 `SessionInterceptor` 映射到 `/**`，未排除 `/css/**`、`/js/**`、`/images/**`、`/fonts/**`，导致每次加载静态资源都会执行 2 次数据库查询（查 User + 查未读通知数）。
   - **N+1 查询**：`QuestionService#list` 对每条问题循环调用 `userMapper.selectByPrimaryKey()`，应改为批量查询后按 ID 映射（类似 `CommentService` 的写法）。
   - **点赞数据未持久化 & Cursor 泄露**：点赞结果仅存于 Redis，`comment.like_count` 从未同步落库，Redis 重启后点赞全丢；`RedisServiceImpl` 中打开的 `Cursor` 未通过 `try-with-resources` 关闭。
   - **脏标签数据**：`TagCache.java` 中包含带空格的误写标签（`"缓存 tomcat"`、`"nosql memcached"`、`"atom emacs"`）。

---

## 4. 冗余代码、未完成模块与静态资源审计

1. **未接入业务的半成品模块**
   - `Ad`（广告）与 `Nav`（导航）仅有建表 SQL（`V13`、`V14`）及 MyBatis Generator 生成的 Model / Mapper / XML，全项目无任何 Controller / Service 调用。
2. **个人信息与过时运营内容**
   - 个人微信二维码 `wechat.jpg`、`wechat.html` 及 `error.html` 中的微信图片。
   - `footer.html` 中的 2020 版权、腾讯云赞助、硬编码 IP。
   - `import.html` 中注释的 Google Analytics 与站长验证代码。
   - `README.md` 顶部标注“不再更新...学习作品”，内容以个人学习笔记为主，不符合开源项目文档标准。
3. **冗余依赖与注解**
   - `pom.xml` 中 `spring-boot-starter-jdbc`（与 `mybatis-spring-boot-starter` 重复）。
   - `CodebbsApplication.java` 上无实际作用的 `@EnableCaching`。
4. **重复包名结构**
   - `com.whoamizq.codebbs.codebbs` 存在重复的 `codebbs` 层级，建议简化为 `com.whoamizq.codebbs`。
5. **静态资源膨胀**
   - `static/css` 与 `static/js` 同时提交了未压缩版、压缩版和 `.map` 文件。
   - `static/images/codebbs-tan.png` 单文件达 `1.14 MB`。
   - `editor.md` 附带大量无关文件（`images/logos/`、`plugins/test-plugin/`、`plugin-template.js`、大量未使用的 CodeMirror 主题与语言模式）。
