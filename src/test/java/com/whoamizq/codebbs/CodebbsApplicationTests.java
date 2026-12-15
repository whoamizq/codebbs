package com.whoamizq.codebbs;

import com.whoamizq.codebbs.cache.TagCache;
import com.whoamizq.codebbs.config.AppProperties;
import com.whoamizq.codebbs.dto.PaginationDTO;
import com.whoamizq.codebbs.exception.CustomizeException;
import com.whoamizq.codebbs.mapper.FileStorageMapper;
import com.whoamizq.codebbs.model.FileStorage;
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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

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
}
