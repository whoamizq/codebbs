package com.whoamizq.codebbs.storage;

import java.io.InputStream;

/**
 * Pluggable file storage abstraction (Local filesystem by default, optional S3/MinIO/OSS/R2).
 */
public interface StorageProvider {

    /**
     * Upload a file and return a publicly accessible URL or relative web path.
     */
    String upload(InputStream inputStream, long size, String contentType, String originalFilename);
}
