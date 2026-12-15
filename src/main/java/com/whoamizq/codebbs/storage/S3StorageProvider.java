package com.whoamizq.codebbs.storage;

import com.whoamizq.codebbs.config.AppProperties;
import com.whoamizq.codebbs.exception.CustomizeErrorCode;
import com.whoamizq.codebbs.exception.CustomizeException;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.InputStream;
import java.net.URI;

/**
 * S3-compatible object storage provider (supports AWS S3, MinIO, Aliyun OSS, Cloudflare R2, Tencent COS).
 */
@Service
@Slf4j
@ConditionalOnProperty(prefix = "app.storage", name = "type", havingValue = "s3")
public class S3StorageProvider implements StorageProvider {

    private final AppProperties appProperties;
    private final S3Client s3Client;

    public S3StorageProvider(AppProperties appProperties) {
        this.appProperties = appProperties;
        AppProperties.Storage.S3 s3Props = appProperties.getStorage().getS3();
        if (StringUtils.isAnyBlank(s3Props.getBucket(), s3Props.getAccessKey(), s3Props.getSecretKey())) {
            throw new IllegalStateException("S3 storage is enabled, but bucket/access-key/secret-key are missing");
        }

        S3ClientBuilder builder = S3Client.builder()
                .region(Region.of(StringUtils.defaultIfBlank(s3Props.getRegion(), "us-east-1")))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(s3Props.getAccessKey(), s3Props.getSecretKey())))
                .serviceConfiguration(S3Configuration.builder()
                        .pathStyleAccessEnabled(s3Props.isPathStyleAccess())
                        .build());

        if (StringUtils.isNotBlank(s3Props.getEndpoint())) {
            builder.endpointOverride(URI.create(s3Props.getEndpoint()));
        }
        this.s3Client = builder.build();
    }

    @Override
    public String upload(InputStream inputStream, long size, String contentType, String originalFilename) {
        String key = StorageValidationUtil.validateAndGenerateKey(
                originalFilename, contentType, size, appProperties.getStorage().getMaxSizeBytes());
        AppProperties.Storage.S3 s3Props = appProperties.getStorage().getS3();

        try {
            PutObjectRequest request = PutObjectRequest.builder()
                    .bucket(s3Props.getBucket())
                    .key(key)
                    .contentType(StringUtils.defaultIfBlank(contentType, "application/octet-stream"))
                    .build();

            s3Client.putObject(request, RequestBody.fromInputStream(inputStream, size));
            return buildPublicUrl(s3Props, key);
        } catch (Exception e) {
            log.error("Failed to upload file to S3 bucket {}: {}", s3Props.getBucket(), originalFilename, e);
            throw new CustomizeException(CustomizeErrorCode.FILE_UPLOAD_FAIL);
        }
    }

    private String buildPublicUrl(AppProperties.Storage.S3 s3Props, String key) {
        if (StringUtils.isNotBlank(s3Props.getPublicUrlPrefix())) {
            String prefix = s3Props.getPublicUrlPrefix();
            if (prefix.endsWith("/")) {
                prefix = prefix.substring(0, prefix.length() - 1);
            }
            return prefix + "/" + key;
        }
        if (StringUtils.isNotBlank(s3Props.getEndpoint())) {
            String endpoint = s3Props.getEndpoint();
            if (endpoint.endsWith("/")) {
                endpoint = endpoint.substring(0, endpoint.length() - 1);
            }
            return endpoint + "/" + s3Props.getBucket() + "/" + key;
        }
        return "https://" + s3Props.getBucket() + ".s3." + s3Props.getRegion() + ".amazonaws.com/" + key;
    }

    @PreDestroy
    public void close() {
        s3Client.close();
    }
}
