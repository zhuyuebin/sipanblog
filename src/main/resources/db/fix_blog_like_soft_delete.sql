-- ====================================
-- 修复点赞记录表软删除数据无法重新创建的问题
-- ====================================
-- 问题说明：
-- 当用户取消点赞后，如果采用软删除逻辑，由于唯一索引的存在，
-- 无法重新对同一目标进行点赞。
-- 
-- 解决方案：
-- 将点赞记录表的唯一索引改为与 deleted 字段的组合唯一索引，
-- 这样已删除的点赞记录可以重新创建。
-- ====================================

-- 1. 点赞记录表 - 修复唯一索引（user_id + target_type + target_id）
-- 删除原有唯一索引
ALTER TABLE `blog_like_record` DROP INDEX `uk_user_target`;

-- 添加新的组合唯一索引（包含 deleted 字段）
ALTER TABLE `blog_like_record` 
ADD UNIQUE KEY `uk_user_target_deleted` (`user_id`, `target_type`, `target_id`, `deleted`);

-- ====================================
-- 验证索引是否创建成功
-- ====================================
-- 查看 blog_like_record 表的索引
SHOW INDEX FROM `blog_like_record`;

-- ====================================
-- 使用说明
-- ====================================
-- 执行此脚本后：
-- 1. 用户取消点赞时，记录会被软删除（deleted=1）
-- 2. 用户可以重新对同一目标点赞（因为 (user_id, target_type, target_id, 0) 和 (user_id, target_type, target_id, 1) 是不同的）
-- 3. 查询时 MyBatis-Plus 会自动添加 deleted=0 的条件，不会影响现有业务逻辑
-- 
-- 注意：建议在生产环境执行前先在测试环境验证
