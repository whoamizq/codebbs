-- MySQL binary image/file storage table (default storage provider)

CREATE TABLE IF NOT EXISTS `file_storage` (
    `id` VARCHAR(64) NOT NULL COMMENT '文件唯一标识',
    `original_name` VARCHAR(255) NOT NULL COMMENT '原始文件名',
    `content_type` VARCHAR(100) NOT NULL COMMENT 'MIME类型',
    `file_size` BIGINT NOT NULL COMMENT '文件大小(字节)',
    `data` LONGBLOB NOT NULL COMMENT '图片二进制',
    `gmt_create` BIGINT NOT NULL COMMENT '创建时间戳',
    PRIMARY KEY (`id`),
    KEY `idx_file_storage_gmt_create` (`gmt_create`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
