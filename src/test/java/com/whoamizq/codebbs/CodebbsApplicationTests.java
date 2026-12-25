package com.whoamizq.codebbs;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.whoamizq.codebbs.annotation.RateLimit;
import com.whoamizq.codebbs.cache.TagCache;
import com.whoamizq.codebbs.config.AppProperties;
import com.whoamizq.codebbs.controller.SeoController;
import com.whoamizq.codebbs.dto.PaginationDTO;
import com.whoamizq.codebbs.dto.QuestionDTO;
import com.whoamizq.codebbs.enums.CategoryEnum;
import com.whoamizq.codebbs.enums.CommentTypeEnum;
import com.whoamizq.codebbs.exception.CustomizeErrorCode;
import com.whoamizq.codebbs.exception.CustomizeException;
import com.whoamizq.codebbs.interceptor.RateLimitInterceptor;
import com.whoamizq.codebbs.mapper.CommentExtMapper;
import com.whoamizq.codebbs.mapper.CommentMapper;
import com.whoamizq.codebbs.mapper.CommunityTagMapper;
import com.whoamizq.codebbs.mapper.FileStorageMapper;
import com.whoamizq.codebbs.mapper.NotificationMapper;
import com.whoamizq.codebbs.mapper.PasswordResetTokenMapper;
import com.whoamizq.codebbs.mapper.QuestionExtMapper;
import com.whoamizq.codebbs.mapper.QuestionMapper;
import com.whoamizq.codebbs.mapper.QuestionReactionMapper;
import com.whoamizq.codebbs.mapper.UserExtMapper;
import com.whoamizq.codebbs.mapper.UserMapper;
import com.whoamizq.codebbs.model.Comment;
import com.whoamizq.codebbs.model.CommunityTag;
import com.whoamizq.codebbs.model.FileStorage;
import com.whoamizq.codebbs.model.PasswordResetToken;
import com.whoamizq.codebbs.model.Question;
import com.whoamizq.codebbs.model.User;
import com.whoamizq.codebbs.service.AiAssistantService;
import com.whoamizq.codebbs.service.CommentService;
import com.whoamizq.codebbs.service.EmailService;
import com.whoamizq.codebbs.service.MarkdownService;
import com.whoamizq.codebbs.service.QuestionService;
import com.whoamizq.codebbs.service.TagService;
import com.whoamizq.codebbs.service.UserService;
import com.whoamizq.codebbs.storage.LocalStorageProvider;
import com.whoamizq.codebbs.storage.MysqlStorageProvider;
import com.whoamizq.codebbs.storage.StorageValidationUtil;
import com.whoamizq.codebbs.utils.I18nUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.method.HandlerMethod;

import java.io.ByteArrayInputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CodebbsApplicationTests {

    @Test
    void paginationHandlesEmptyDatasetGracefully() {
        PaginationDTO<String> pagination = new PaginationDTO<>();
        pagination.setPagination(0, 1);

        assertThat(pagination.getPage()).isEqualTo(1);
        assertThat(pagination.getTotalPage()).isEqualTo(0);
        assertThat(pagination.getPages()).isEmpty();
        assertThat(pagination.isShowFirstPage()).isFalse();
        assertThat(pagination.isShowPrevious()).isFalse();
        assertThat(pagination.isShowNext()).isFalse();
        assertThat(pagination.isShowEndPage()).isFalse();
    }

    @Test
    void paginationFlagsWorkCorrectlyAcrossPages() {
        PaginationDTO<String> pagination = new PaginationDTO<>();
        pagination.setPagination(10, 6);

        assertThat(pagination.getPage()).isEqualTo(6);
        assertThat(pagination.getPages()).containsExactly(3, 4, 5, 6, 7, 8, 9);
        assertThat(pagination.isShowFirstPage()).isTrue();
        assertThat(pagination.isShowPrevious()).isTrue();
        assertThat(pagination.isShowNext()).isTrue();
        assertThat(pagination.isShowEndPage()).isTrue();
    }

    @Test
    void tagCacheValidatesAiAndTechTags() {
        assertThat(TagCache.filterInvalid("AI实践,Prompt,SpringBoot")).isEmpty();
        assertThat(TagCache.filterInvalid("AI实践,不存在的标签")).isEqualTo("不存在的标签");
    }

    @Test
    void categoryAndQuestionExcerptWorkCleanly() {
        assertThat(CategoryEnum.of("prompt")).isEqualTo(CategoryEnum.PROMPT);
        assertThat(CategoryEnum.of("unknown")).isEqualTo(CategoryEnum.SHARE);

        QuestionDTO dto = new QuestionDTO();
        dto.setDescription("## 标题\n这是一篇关于 **Prompt** 的实践分享\n```java\nSystem.out.println(\"hi\");\n```");
        try {
            LocaleContextHolder.setLocale(Locale.SIMPLIFIED_CHINESE);
            assertThat(dto.getExcerpt()).contains("Prompt").contains("[代码片段]").doesNotContain("##");

            LocaleContextHolder.setLocale(Locale.ENGLISH);
            assertThat(dto.getExcerpt()).contains("Prompt").contains("[code]").doesNotContain("##");
        } finally {
            LocaleContextHolder.resetLocaleContext();
        }
        assertThat(dto.getReadingMinutes()).isEqualTo(1);
    }

    @Test
    void storageValidationRejectsNonImageExtensions() {
        assertThatThrownBy(() -> StorageValidationUtil.validateAndGenerateKey("shell.jsp", "text/plain", 128, 1024))
                .isInstanceOf(CustomizeException.class);
        assertThatThrownBy(() -> StorageValidationUtil.validateAndGenerateKey("big.png", "image/png", 2048, 1024))
                .isInstanceOf(CustomizeException.class);
    }

    @Test
    void mysqlStorageProviderStoresBinaryBlobAndReturnsFilePath() {
        AppProperties props = new AppProperties();
        FileStorageMapper mapper = mock(FileStorageMapper.class);
        MysqlStorageProvider provider = new MysqlStorageProvider(props, mapper);

        byte[] bytes = "fake-png-binary".getBytes(StandardCharsets.UTF_8);
        String url = provider.upload(new ByteArrayInputStream(bytes), bytes.length, "image/png", "shot.png");

        assertThat(url).startsWith("/files/").endsWith(".png");
        ArgumentCaptor<FileStorage> captor = ArgumentCaptor.forClass(FileStorage.class);
        verify(mapper).insert(captor.capture());

        FileStorage saved = captor.getValue();
        assertThat(saved.getOriginalName()).isEqualTo("shot.png");
        assertThat(saved.getContentType()).isEqualTo("image/png");
        assertThat(saved.getFileSize()).isEqualTo(bytes.length);
        assertThat(saved.getData()).isEqualTo(bytes);
    }

    @Test
    void localStorageProviderWritesFileAndReturnsWebPath(@TempDir Path tempDir) throws Exception {
        AppProperties props = new AppProperties();
        props.getStorage().getLocal().setDir(tempDir.toString());
        props.getStorage().getLocal().setUrlPrefix("/uploads");

        LocalStorageProvider provider = new LocalStorageProvider(props);
        byte[] bytes = "fake-png-bytes".getBytes(StandardCharsets.UTF_8);
        String url = provider.upload(new ByteArrayInputStream(bytes), bytes.length, "image/png", "demo.png");

        assertThat(url).startsWith("/uploads/").endsWith(".png");
        Path stored = tempDir.resolve(url.substring("/uploads/".length()));
        assertThat(Files.exists(stored)).isTrue();
        assertThat(Files.readAllBytes(stored)).isEqualTo(bytes);
    }

    @Test
    void userServiceSeedsAdminAndResetsPasswordWithValidToken() {
        UserMapper userMapper = mock(UserMapper.class);
        UserExtMapper userExtMapper = mock(UserExtMapper.class);
        PasswordResetTokenMapper tokenMapper = mock(PasswordResetTokenMapper.class);
        AppProperties props = new AppProperties();
        UserService userService = new UserService(userMapper, userExtMapper, tokenMapper, props);

        when(userExtMapper.selectByUsername("admin")).thenReturn(null);
        boolean seeded = userService.ensureAdminAccount("admin", "社区管理员", "admin@codebbs.local", "admin123456");
        assertThat(seeded).isTrue();
        verify(userExtMapper).insertLocalUser(any(User.class));

        User mockUser = new User();
        mockUser.setId(42L);
        mockUser.setUsername("alice");
        mockUser.setEmail("alice@example.com");
        when(userExtMapper.selectByUsernameAndEmail("alice", "alice@example.com")).thenReturn(mockUser);

        String resetToken = userService.createPasswordResetToken("alice", "alice@example.com");
        assertThat(resetToken).isNotBlank();
        verify(tokenMapper).insert(any(PasswordResetToken.class));

        PasswordResetToken stored = new PasswordResetToken();
        stored.setId(7L);
        stored.setUserId(42L);
        stored.setToken(resetToken);
        stored.setUsed(false);
        stored.setExpiresAt(System.currentTimeMillis() + 60_000L);
        when(tokenMapper.selectByToken(resetToken)).thenReturn(stored);

        assertThat(userService.isValidResetToken(resetToken)).isTrue();
        assertThat(userService.resetPasswordByToken(resetToken, "newPass123")).isTrue();
        verify(userExtMapper).updatePasswordAndToken(eq(42L), anyString(), anyString(), anyLong());
        verify(tokenMapper).markUsed(7L);

        User adminUser = new User();
        adminUser.setRole("ADMIN");
        adminUser.setAvatarUrl("/images/default-avatar.png");
        assertThat(adminUser.getEffectiveAvatarUrl()).isEqualTo("/images/admin-avatar.png");

        User normalUser = new User();
        normalUser.setRole("USER");
        assertThat(normalUser.getEffectiveAvatarUrl()).isEqualTo("/images/default-avatar.png");

        adminUser.setAvatarUrl("/files/custom.png");
        assertThat(adminUser.getEffectiveAvatarUrl()).isEqualTo("/files/custom.png");
    }

    @Test
    void i18nBundlesContainEnglishAndChineseMessages() {
        ResourceBundleMessageSource source = new ResourceBundleMessageSource();
        source.setBasename("messages");
        source.setDefaultEncoding("UTF-8");
        source.setFallbackToSystemLocale(false);

        assertThat(source.getMessage("nav.publish", null, Locale.ENGLISH)).isEqualTo("New Post");
        assertThat(source.getMessage("nav.publish", null, Locale.SIMPLIFIED_CHINESE)).isEqualTo("发布");
        assertThat(source.getMessage("sidebar.contributors", null, Locale.ENGLISH)).isEqualTo("Top Contributors");
        assertThat(source.getMessage("sidebar.contributors", null, Locale.SIMPLIFIED_CHINESE)).isEqualTo("活跃贡献者");

        I18nUtil i18nUtil = new I18nUtil(source);
        try {
            LocaleContextHolder.setLocale(Locale.ENGLISH);
            assertThat(i18nUtil.get(CustomizeErrorCode.TOO_MANY_REQUESTS)).contains("Too many requests");
            assertThat(i18nUtil.get(new CustomizeException(CustomizeErrorCode.NO_LOGIN))).contains("sign in");

            LocaleContextHolder.setLocale(Locale.SIMPLIFIED_CHINESE);
            assertThat(i18nUtil.get(CustomizeErrorCode.TOO_MANY_REQUESTS)).contains("操作过于频繁");
            assertThat(i18nUtil.get(new CustomizeException(CustomizeErrorCode.NO_LOGIN))).contains("登录");
        } finally {
            LocaleContextHolder.resetLocaleContext();
        }
    }

    @Test
    void commentServiceDeleteEnforcesOwnershipAndDecrementsCounts() {
        CommentMapper commentMapper = mock(CommentMapper.class);
        QuestionMapper questionMapper = mock(QuestionMapper.class);
        QuestionExtMapper questionExtMapper = mock(QuestionExtMapper.class);
        UserExtMapper userExtMapper = mock(UserExtMapper.class);
        CommentExtMapper commentExtMapper = mock(CommentExtMapper.class);
        NotificationMapper notificationMapper = mock(NotificationMapper.class);

        CommentService service = new CommentService(
                commentMapper, questionMapper, questionExtMapper, userExtMapper, commentExtMapper, notificationMapper);

        Comment topComment = new Comment();
        topComment.setId(100L);
        topComment.setParentId(10L);
        topComment.setType(CommentTypeEnum.QUESTION.getType());
        topComment.setCommentator(5L);
        when(commentMapper.selectByPrimaryKey(100L)).thenReturn(topComment);

        User stranger = new User();
        stranger.setId(99L);
        stranger.setRole("USER");
        assertThatThrownBy(() -> service.deleteComment(100L, stranger))
                .isInstanceOf(CustomizeException.class)
                .extracting("code")
                .isEqualTo(CustomizeErrorCode.INVALID_OPERATION.getCode());

        User author = new User();
        author.setId(5L);
        author.setRole("USER");
        service.deleteComment(100L, author);
        verify(commentExtMapper).deleteSubCommentsByParentId(100L);
        verify(commentMapper).deleteByPrimaryKey(100L);
        verify(questionExtMapper).decCommentCount(10L);

        Comment subComment = new Comment();
        subComment.setId(200L);
        subComment.setParentId(100L);
        subComment.setType(CommentTypeEnum.COMMENT.getType());
        subComment.setCommentator(5L);
        when(commentMapper.selectByPrimaryKey(200L)).thenReturn(subComment);

        User admin = new User();
        admin.setId(1L);
        admin.setRole("ADMIN");
        service.deleteComment(200L, admin);
        verify(commentMapper).deleteByPrimaryKey(200L);
        verify(commentExtMapper).decCommentCount(100L);
    }

    static class DummyRateLimitedController {
        @RateLimit(key = "demo", maxRequests = 2, windowSeconds = 60)
        public void endpoint() {
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void rateLimitInterceptorEnforcesLimitAndFailsOpenOnRedisError() throws Exception {
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        ValueOperations<String, String> valueOps = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);

        RateLimitInterceptor interceptor = new RateLimitInterceptor(redisTemplate);
        Method method = DummyRateLimitedController.class.getMethod("endpoint");
        HandlerMethod handlerMethod = new HandlerMethod(new DummyRateLimitedController(), method);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("10.0.0.1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(valueOps.increment("cb:rl:demo:ip:10.0.0.1")).thenReturn(1L, 2L, 3L);

        assertThat(interceptor.preHandle(request, response, handlerMethod)).isTrue();
        verify(redisTemplate).expire("cb:rl:demo:ip:10.0.0.1", Duration.ofSeconds(60));
        assertThat(interceptor.preHandle(request, response, handlerMethod)).isTrue();

        assertThatThrownBy(() -> interceptor.preHandle(request, response, handlerMethod))
                .isInstanceOf(CustomizeException.class)
                .extracting("code")
                .isEqualTo(CustomizeErrorCode.TOO_MANY_REQUESTS.getCode());

        // Fail open when Redis throws an error
        when(valueOps.increment("cb:rl:demo:ip:10.0.0.1")).thenThrow(new RuntimeException("Redis down"));
        assertThat(interceptor.preHandle(request, response, handlerMethod)).isTrue();
    }

    @Test
    void tagServiceLoadsFromDbValidatesAndSupportsAdminCrud() {
        CommunityTagMapper mapper = mock(CommunityTagMapper.class);
        CommunityTag aiTag = new CommunityTag();
        aiTag.setId(1L);
        aiTag.setName("DeepSeek");
        aiTag.setCategoryKey("tag.cat.ai");
        aiTag.setSortOrder(10);

        CommunityTag javaTag = new CommunityTag();
        javaTag.setId(2L);
        javaTag.setName("Java");
        javaTag.setCategoryKey("tag.cat.lang");
        javaTag.setSortOrder(20);

        when(mapper.selectAllOrdered()).thenReturn(List.of(aiTag, javaTag));

        TagService tagService = new TagService(mapper);
        assertThat(tagService.listGroupedTags()).hasSize(2);
        assertThat(tagService.filterInvalid("DeepSeek,Java")).isEmpty();
        assertThat(tagService.filterInvalid("DeepSeek,UnknownTag")).isEqualTo("UnknownTag");

        assertThat(tagService.addTag("bad,tag", "tag.cat.ai", 10)).isEqualTo("msg.admin.tag.invalid");
        when(mapper.selectByName("DeepSeek")).thenReturn(aiTag);
        assertThat(tagService.addTag("DeepSeek", "tag.cat.ai", 10)).isEqualTo("msg.admin.tag.duplicate");

        when(mapper.selectByName("MCP")).thenReturn(null);
        assertThat(tagService.addTag("MCP", "tag.cat.ai", 15)).isNull();
        verify(mapper).insert(any(CommunityTag.class));

        tagService.deleteTag(1L);
        verify(mapper).deleteById(1L);
    }

    @Test
    @SuppressWarnings("unchecked")
    void aiAssistantRespectsEnabledFlagCachesSummariesAndFiltersTags() {
        AppProperties props = new AppProperties();
        QuestionService questionService = mock(QuestionService.class);
        TagService tagService = mock(TagService.class);
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        ValueOperations<String, String> valueOps = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);

        AiAssistantService service = new AiAssistantService(
                props, questionService, tagService, redisTemplate, new ObjectMapper());

        assertThat(service.isEnabled()).isFalse();
        assertThatThrownBy(() -> service.summarizeQuestion(1L, "en"))
                .isInstanceOf(CustomizeException.class);

        props.getAi().setEnabled(true);
        props.getAi().setModel("deepseek-chat");
        when(valueOps.get("cb:ai:summary:1:zh")).thenReturn("- 要点一\n- 要点二");

        Map<String, Object> cached = service.summarizeQuestion(1L, "zh");
        assertThat(cached.get("summary")).isEqualTo("- 要点一\n- 要点二");
        assertThat(cached.get("cached")).isEqualTo(true);

        List<String> filtered = service.filterSuggestedTags(
                "#deepseek, claude, FakeHallucinatedTag, springboot",
                List.of("DeepSeek", "Claude", "SpringBoot", "Redis"));
        assertThat(filtered).containsExactly("DeepSeek", "Claude", "SpringBoot");
    }

    @Test
    @SuppressWarnings("unchecked")
    void emailServiceDegradesWhenDisabledAndSendsWhenEnabled() {
        ObjectProvider<JavaMailSender> provider = mock(ObjectProvider.class);
        JavaMailSender mailSender = mock(JavaMailSender.class);
        AppProperties props = new AppProperties();

        EmailService emailService = new EmailService(provider, props);
        assertThat(emailService.isEnabled()).isFalse();
        assertThat(emailService.sendPasswordResetEmail("a@b.com", "alice", "/reset-password?token=123", 15)).isFalse();

        props.getMail().setEnabled(true);
        props.getMail().setFrom("noreply@codebbs.io");
        props.getMail().setBaseUrl("https://codebbs.io");
        when(provider.getIfAvailable()).thenReturn(mailSender);

        assertThat(emailService.isEnabled()).isTrue();
        assertThat(emailService.sendPasswordResetEmail("a@b.com", "alice", "/reset-password?token=abc", 15)).isTrue();

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        assertThat(captor.getValue().getTo()).containsExactly("a@b.com");
        assertThat(captor.getValue().getText()).contains("https://codebbs.io/reset-password?token=abc");
    }

    @Test
    void markdownServiceRendersGfmAndStripsXss() {
        MarkdownService markdownService = new MarkdownService();
        String md = """
                ## Overview
                Use ~~old~~ **new** [Docs](https://example.com/guide) and ![shot](/files/demo.png)

                ```java
                System.out.println("ok");
                ```

                <script>alert('xss')</script>

                <img src=x onerror=alert(1)>

                [bad](javascript:alert(1))
                """;
        String html = markdownService.renderToSafeHtml(md);

        assertThat(html).contains("<h2>Overview</h2>");
        assertThat(html).contains("<del>old</del>");
        assertThat(html).contains("<strong>new</strong>");
        assertThat(html).contains("class=\"language-java\"");
        assertThat(html).contains("src=\"/files/demo.png\"").contains("loading=\"lazy\"");
        assertThat(html).contains("href=\"https://example.com/guide\"")
                .contains("rel=\"nofollow noopener noreferrer\"")
                .contains("target=\"_blank\"");
        org.jsoup.nodes.Document parsed = org.jsoup.Jsoup.parseBodyFragment(html);
        assertThat(parsed.select("script")).isEmpty();
        assertThat(parsed.select("[onerror]")).isEmpty();
        assertThat(parsed.select("a[href^=javascript:]")).isEmpty();
        assertThat(html).doesNotContain("<script").doesNotContain("href=\"javascript:");
    }

    @Test
    void seoControllerServesRobotsSitemapRssAndHealth() throws Exception {
        QuestionService questionService = mock(QuestionService.class);
        AppProperties props = new AppProperties();
        props.getSite().setName("CodeBBS");
        props.getSite().setBaseUrl("https://codebbs.dev/");

        QuestionDTO sample = new QuestionDTO();
        sample.setId(42L);
        sample.setTitle("Spring Boot 3 & AI <Guide>");
        sample.setDescription("Hello **world**");
        sample.setGmtCreate(1_735_100_000_000L);
        sample.setGmtModified(1_735_100_000_000L);
        when(questionService.listLatestForFeed(1000)).thenReturn(List.of(sample));
        when(questionService.listLatestForFeed(20)).thenReturn(List.of(sample));

        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new SeoController(questionService, props)).build();

        mockMvc.perform(get("/robots.txt"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Disallow: /admin")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Sitemap: https://codebbs.dev/sitemap.xml")));

        mockMvc.perform(get("/sitemap.xml"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("https://codebbs.dev/question/42")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("https://codebbs.dev/?category=ai")));

        mockMvc.perform(get("/rss.xml"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("<rss version=\"2.0\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Spring Boot 3 &amp; AI &lt;Guide&gt;")));

        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.app").value("CodeBBS"));
    }

    @Test
    void questionServiceDeleteCascadesCommentsAndEnforcesOwnership() {
        QuestionMapper questionMapper = mock(QuestionMapper.class);
        UserExtMapper userExtMapper = mock(UserExtMapper.class);
        QuestionExtMapper questionExtMapper = mock(QuestionExtMapper.class);
        QuestionReactionMapper reactionMapper = mock(QuestionReactionMapper.class);
        CommentExtMapper commentExtMapper = mock(CommentExtMapper.class);

        QuestionService service = new QuestionService(
                questionMapper, userExtMapper, questionExtMapper, reactionMapper, commentExtMapper);

        Question q = new Question();
        q.setId(88L);
        q.setCreator(10L);
        when(questionExtMapper.selectFullById(88L)).thenReturn(q);

        User stranger = new User();
        stranger.setId(99L);
        stranger.setRole("USER");
        assertThatThrownBy(() -> service.deleteQuestion(88L, stranger))
                .isInstanceOf(CustomizeException.class)
                .extracting("code")
                .isEqualTo(CustomizeErrorCode.INVALID_OPERATION.getCode());

        User owner = new User();
        owner.setId(10L);
        owner.setRole("USER");
        service.deleteQuestion(88L, owner);

        verify(commentExtMapper).deleteSubCommentsByQuestionId(88L);
        verify(commentExtMapper).deleteTopCommentsByQuestionId(88L);
        verify(reactionMapper).deleteByQuestionId(88L);
        verify(questionExtMapper).deleteById(88L);
    }

    @Test
    void userServicePaginatesUsersCleanly() {
        UserMapper userMapper = mock(UserMapper.class);
        UserExtMapper userExtMapper = mock(UserExtMapper.class);
        PasswordResetTokenMapper tokenMapper = mock(PasswordResetTokenMapper.class);
        AppProperties props = new AppProperties();
        UserService userService = new UserService(userMapper, userExtMapper, tokenMapper, props);

        when(userExtMapper.countAllUsers()).thenReturn(45L);
        User u = new User();
        u.setId(1L);
        u.setName("Alice");
        when(userExtMapper.selectAllUsers(20, 20)).thenReturn(List.of(u));

        PaginationDTO<User> page = userService.listUsersPaginated(2, 20);
        assertThat(page.getPage()).isEqualTo(2);
        assertThat(page.getTotalPage()).isEqualTo(3);
        assertThat(page.getData()).hasSize(1);
    }
}
