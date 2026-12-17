-- V3: Add user role/email, question category/pinned/featured, password reset tokens, and question reactions (like/bookmark)

ALTER TABLE `user`
    ADD COLUMN `email` VARCHAR(120) DEFAULT NULL COMMENT '绑定邮箱' AFTER `name`,
    ADD COLUMN `role` VARCHAR(20) NOT NULL DEFAULT 'USER' COMMENT '角色: ADMIN/USER' AFTER `email`,
    ADD KEY `idx_user_email` (`email`);

ALTER TABLE `question`
    ADD COLUMN `category` VARCHAR(32) NOT NULL DEFAULT 'ai' COMMENT '分类: ai/prompt/qa/debug/resource/share' AFTER `tag`,
    ADD COLUMN `pinned` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否置顶' AFTER `category`,
    ADD COLUMN `featured` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否精华' AFTER `pinned`,
    ADD KEY `idx_question_category` (`category`),
    ADD KEY `idx_question_pinned_gmt` (`pinned`, `gmt_create`);

CREATE TABLE IF NOT EXISTS `password_reset_token` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `user_id` BIGINT NOT NULL,
    `token` VARCHAR(64) NOT NULL,
    `expires_at` BIGINT NOT NULL,
    `used` TINYINT(1) NOT NULL DEFAULT 0,
    `gmt_create` BIGINT NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_password_reset_token` (`token`),
    KEY `idx_password_reset_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `question_reaction` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `user_id` BIGINT NOT NULL,
    `question_id` BIGINT NOT NULL,
    `type` TINYINT NOT NULL COMMENT '1=LIKE, 2=BOOKMARK',
    `gmt_create` BIGINT NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_question_type` (`user_id`, `question_id`, `type`),
    KEY `idx_reaction_user_type` (`user_id`, `type`),
    KEY `idx_reaction_question_type` (`question_id`, `type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
