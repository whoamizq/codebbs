-- CodeBBS Initial Schema (MySQL 8.0+)
-- Consolidated clean schema for open-source deployment

CREATE TABLE IF NOT EXISTS `user` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `account_id` VARCHAR(100) DEFAULT NULL COMMENT 'OAuth provider unique ID (e.g. GitHub user id)',
    `username` VARCHAR(50) DEFAULT NULL COMMENT 'Local login username',
    `password_hash` VARCHAR(100) DEFAULT NULL COMMENT 'BCrypt password hash for local login',
    `name` VARCHAR(50) NOT NULL COMMENT 'Display name',
    `token` VARCHAR(64) DEFAULT NULL COMMENT 'Session persistence cookie token',
    `bio` VARCHAR(256) DEFAULT NULL,
    `avatar_url` VARCHAR(256) DEFAULT '/images/default-avatar.png',
    `gmt_create` BIGINT NOT NULL,
    `gmt_modified` BIGINT NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_account_id` (`account_id`),
    UNIQUE KEY `uk_user_username` (`username`),
    KEY `idx_user_token` (`token`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `question` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `title` VARCHAR(120) NOT NULL,
    `description` MEDIUMTEXT NOT NULL,
    `creator` BIGINT NOT NULL,
    `comment_count` INT NOT NULL DEFAULT 0,
    `view_count` INT NOT NULL DEFAULT 0,
    `like_count` INT NOT NULL DEFAULT 0,
    `tag` VARCHAR(256) NOT NULL,
    `gmt_create` BIGINT NOT NULL,
    `gmt_modified` BIGINT NOT NULL,
    PRIMARY KEY (`id`),
    KEY `idx_question_creator` (`creator`),
    KEY `idx_question_gmt_create` (`gmt_create`),
    KEY `idx_question_comment_count` (`comment_count`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `comment` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `parent_id` BIGINT NOT NULL,
    `type` INT NOT NULL COMMENT '1=Question comment, 2=Sub-comment reply',
    `commentator` BIGINT NOT NULL,
    `content` VARCHAR(2048) NOT NULL,
    `like_count` BIGINT NOT NULL DEFAULT 0,
    `comment_count` INT NOT NULL DEFAULT 0,
    `gmt_create` BIGINT NOT NULL,
    `gmt_modified` BIGINT NOT NULL,
    PRIMARY KEY (`id`),
    KEY `idx_comment_parent_type` (`parent_id`, `type`),
    KEY `idx_comment_commentator` (`commentator`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `notification` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `notifier` BIGINT NOT NULL,
    `receiver` BIGINT NOT NULL,
    `outerid` BIGINT NOT NULL,
    `type` INT NOT NULL COMMENT '1=Reply question, 2=Reply comment',
    `status` INT NOT NULL DEFAULT 0 COMMENT '0=Unread, 1=Read',
    `notifier_name` VARCHAR(100) DEFAULT NULL,
    `outer_title` VARCHAR(256) DEFAULT NULL,
    `gmt_create` BIGINT NOT NULL,
    PRIMARY KEY (`id`),
    KEY `idx_notification_receiver_status` (`receiver`, `status`),
    KEY `idx_notification_gmt_create` (`gmt_create`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
