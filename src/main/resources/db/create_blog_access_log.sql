-- 创建博客访问日志表
DROP TABLE IF EXISTS `blog_access_log`;
CREATE TABLE `blog_access_log` (
    `id` CHAR(36) NOT NULL COMMENT '主键 UUID',
    `post_id` CHAR(36) NOT NULL COMMENT '文章 ID (关联 blog_post.id)',
    `user_id` CHAR(36) DEFAULT NULL COMMENT '访问用户 ID (匿名访问为 null)',
    `ip_address` VARCHAR(50) DEFAULT NULL COMMENT '访问者 IP 地址',
    `access_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '访问时间',
    `user_agent` TEXT DEFAULT NULL COMMENT 'User-Agent',
    PRIMARY KEY (`id`),
    KEY `idx_post_id` (`post_id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_access_time` (`access_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='博客访问日志表';

-- 说明：
-- 1. PV（Page View）统计：使用 COUNT(*) 计算总访问次数
-- 2. UV（Unique Visitor）统计：使用 COUNT(DISTINCT user_id) 计算独立访客数（仅统计登录用户）
-- 3. IP 统计：使用 COUNT(DISTINCT ip_address) 计算独立 IP 数
-- 4. 匿名访问时 user_id 为 NULL，但也会被计入 PV
-- 5. 建议定期清理旧数据，如保留最近 6 个月的访问记录
