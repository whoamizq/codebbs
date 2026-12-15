package com.whoamizq.codebbs.storage;

import com.whoamizq.codebbs.config.AppProperties;
import com.whoamizq.codebbs.exception.CustomizeErrorCode;
import com.whoamizq.codebbs.exception.CustomizeException;
import com.whoamizq.codebbs.mapper.FileStorageMapper;
import com.whoamizq.codebbs.model.FileStorage;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.UUID;

/**
 * Default MySQL LONGBLOB storage provider for zero-volume single-JAR deployment.
 */
@Service
@Slf4j
@ConditionalOnProperty(prefix = "app.storage", name = "type", havingValue = "mysql", matchIfMissing = true)
public class MysqlStorageProvider implements StorageProvider {

    private final AppProperties appProperties;
    private final FileStorageMapper fileStorageMapper;

    public MysqlStorageProvider(AppProperties appProperties, FileStorageMapper fileStorageMapper) {
        this.appProperties = appProperties;
        this.fileStorageMapper = fileStorageMapper;
    }

    @Override
    public String upload(InputStream inputStream, long size, String contentType, String originalFilename) {
        StorageValidationUtil.validateAndGenerateKey(
                originalFilename, contentType, size, appProperties.getStorage().getMaxSizeBytes());

        String ext = originalFilename.substring(originalFilename.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        String fileId = UUID.randomUUID().toString().replace("-", "") + "." + ext;

        try {
            byte[] bytes = inputStream.readAllBytes();
            if (bytes.length == 0 || bytes.length > appProperties.getStorage().getMaxSizeBytes()) {
                throw new CustomizeException(CustomizeErrorCode.FILE_UPLOAD_FAIL);
            }

            FileStorage entity = new FileStorage();
            entity.setId(fileId);
            entity.setOriginalName(StringUtils.left(originalFilename, 255));
            entity.setContentType(resolveContentType(contentType, ext));
            entity.setFileSize((long) bytes.length);
            entity.setData(bytes);
            entity.setGmtCreate(System.currentTimeMillis());
            fileStorageMapper.insert(entity);

            String prefix = appProperties.getStorage().getMysql().getUrlPrefix();
            if (prefix.endsWith("/")) {
                prefix = prefix.substring(0, prefix.length() - 1);
            }
            return prefix + "/" + fileId;
        } catch (IOException e) {
            log.error("Failed to read uploaded file into MySQL storage: {}", originalFilename, e);
            throw new CustomizeException(CustomizeErrorCode.FILE_UPLOAD_FAIL);
        }
    }

    private String resolveContentType(String contentType, String ext) {
        if (StringUtils.isNotBlank(contentType)) {
            return contentType;
        }
        return switch (ext) {
            case "jpg", "jpeg" -> "image/jpeg";
            case "png" -> "image/png";
            case "gif" -> "image/gif";
            case "webp" -> "image/webp";
            default -> "application/octet-stream";
        };
    }
}
