package com.whoamizq.codebbs;

import com.whoamizq.codebbs.cache.TagCache;
import com.whoamizq.codebbs.config.AppProperties;
import com.whoamizq.codebbs.dto.PaginationDTO;
import com.whoamizq.codebbs.dto.QuestionDTO;
import com.whoamizq.codebbs.enums.CategoryEnum;
import com.whoamizq.codebbs.exception.CustomizeException;
import com.whoamizq.codebbs.mapper.FileStorageMapper;
import com.whoamizq.codebbs.mapper.PasswordResetTokenMapper;
import com.whoamizq.codebbs.mapper.UserExtMapper;
import com.whoamizq.codebbs.mapper.UserMapper;
import com.whoamizq.codebbs.model.FileStorage;
import com.whoamizq.codebbs.model.PasswordResetToken;
import com.whoamizq.codebbs.model.User;
import com.whoamizq.codebbs.service.UserService;
import com.whoamizq.codebbs.storage.LocalStorageProvider;
import com.whoamizq.codebbs.storage.MysqlStorageProvider;
import com.whoamizq.codebbs.storage.StorageValidationUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
        assertThat(dto.getExcerpt()).contains("Prompt").contains("[代码片段]").doesNotContain("##");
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
        var source = new org.springframework.context.support.ResourceBundleMessageSource();
        source.setBasename("messages");
        source.setDefaultEncoding("UTF-8");
        source.setFallbackToSystemLocale(false);

        assertThat(source.getMessage("nav.publish", null, java.util.Locale.ENGLISH)).isEqualTo("New Post");
        assertThat(source.getMessage("nav.publish", null, java.util.Locale.SIMPLIFIED_CHINESE)).isEqualTo("发布");
        assertThat(source.getMessage("sidebar.contributors", null, java.util.Locale.ENGLISH)).isEqualTo("Top Contributors");
        assertThat(source.getMessage("sidebar.contributors", null, java.util.Locale.SIMPLIFIED_CHINESE)).isEqualTo("活跃贡献者");
    }
}
