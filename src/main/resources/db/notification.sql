-- ==================== 系统通知表 ====================
DROP TABLE IF EXISTS `sys_notification`;
CREATE TABLE `sys_notification` (
    `id` CHAR(36) NOT NULL COMMENT '主键 UUID',
    `type` TINYINT NOT NULL COMMENT '通知类型：1-系统通知，2-审核通知，3-私信，4-评论通知，5-点赞通知',
    `user_id` CHAR(36) NOT NULL COMMENT '接收用户 ID',
    `sender_id` CHAR(36) DEFAULT NULL COMMENT '发送用户 ID（系统通知为 null）',
    `title` VARCHAR(200) DEFAULT NULL COMMENT '标题',
    `content` TEXT COMMENT '内容',
    `is_read` TINYINT DEFAULT 0 COMMENT '是否已读：0-未读，1-已读',
    `biz_type` VARCHAR(50) DEFAULT NULL COMMENT '业务类型（如：realname_audit, blog_post, comment）',
    `biz_id` CHAR(36) DEFAULT NULL COMMENT '业务 ID',
    `extra_data` TEXT COMMENT '扩展数据（JSON 格式）',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `read_time` DATETIME DEFAULT NULL COMMENT '阅读时间',
    `deleted` TINYINT DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_is_read` (`is_read`),
    KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统通知表';

-- ==================== 实名认证表示例数据 ====================
-- 注意：usr_realname 表已经在 init.sql 中创建，这里只添加说明
-- id_card 字段现在存储的是 AES 加密后的 Base64 字符串
