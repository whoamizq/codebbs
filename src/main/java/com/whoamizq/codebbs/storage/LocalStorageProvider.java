package com.whoamizq.codebbs.storage;

import com.whoamizq.codebbs.config.AppProperties;
import com.whoamizq.codebbs.exception.CustomizeErrorCode;
import com.whoamizq.codebbs.exception.CustomizeException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

/**
 * Default local filesystem storage provider for zero-config single-JAR deployment.
 */
@Service
@Slf4j
@ConditionalOnProperty(prefix = "app.storage", name = "type", havingValue = "local")
public class LocalStorageProvider implements StorageProvider {

    private final AppProperties appProperties;

    public LocalStorageProvider(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @Override
    public String upload(InputStream inputStream, long size, String contentType, String originalFilename) {
        String key = StorageValidationUtil.validateAndGenerateKey(
                originalFilename, contentType, size, appProperties.getStorage().getMaxSizeBytes());

        Path baseDir = Paths.get(appProperties.getStorage().getLocal().getDir()).toAbsolutePath().normalize();
        Path targetFile = baseDir.resolve(key).normalize();
        if (!targetFile.startsWith(baseDir)) {
            throw new CustomizeException(CustomizeErrorCode.FILE_UPLOAD_FAIL);
        }

        try {
            Files.createDirectories(targetFile.getParent());
            Files.copy(inputStream, targetFile, StandardCopyOption.REPLACE_EXISTING);
            String prefix = appProperties.getStorage().getLocal().getUrlPrefix();
            if (prefix.endsWith("/")) {
                prefix = prefix.substring(0, prefix.length() - 1);
            }
            return prefix + "/" + key;
        } catch (IOException e) {
            log.error("Failed to store file locally: {}", originalFilename, e);
            throw new CustomizeException(CustomizeErrorCode.FILE_UPLOAD_FAIL);
        }
    }
}
