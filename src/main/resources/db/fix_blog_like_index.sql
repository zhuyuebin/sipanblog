-- ====================================
-- 修复点赞记录表唯一索引
-- ====================================
-- 问题说明：
-- 原唯一索引 uk_user_target 不包含 deleted 字段，
-- 导致软删除后无法重新创建相同记录的点赞。
-- 
-- 解决方案：
-- 将唯一索引改为包含 deleted 字段的组合索引。
-- ====================================

-- 1. 检查并删除旧的唯一索引
-- 注意：如果索引不存在会报错，可以忽略
SET @schema = DATABASE();
SELECT @index_name := index_name 
FROM information_schema.statistics 
WHERE table_schema = @schema 
  AND table_name = 'blog_like_record' 
  AND index_name = 'uk_user_target';

-- 动态执行删除索引（如果存在）
SET @sql = CONCAT('ALTER TABLE `blog_like_record` DROP INDEX `', IFNULL(@index_name, 'uk_user_target'), '`');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2. 添加新的组合唯一索引（包含 deleted 字段）
ALTER TABLE `blog_like_record` 
ADD UNIQUE KEY `uk_user_target_deleted` (`user_id`, `target_type`, `target_id`, `deleted`);

-- ====================================
-- 验证索引是否创建成功
-- ====================================
SHOW INDEX FROM `blog_like_record`;

-- ====================================
-- 使用说明
-- ====================================
-- 执行此脚本后：
-- 1. 用户取消点赞时，记录会被软删除（deleted=1）
-- 2. 用户可以重新对同一目标点赞
--    因为 (user_id, target_type, target_id, 0) 和 (user_id, target_type, target_id, 1) 是不同的
-- 3. 查询时 MyBatis-Plus 会自动添加 deleted=0 的条件
-- 
-- 注意：建议在生产环境执行前先在测试环境验证
