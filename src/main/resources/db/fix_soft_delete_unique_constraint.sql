-- ====================================
-- 修复软删除数据无法重新创建的问题
-- ====================================
-- 问题说明：
-- 当角色、标签等数据被软删除后，由于唯一索引的存在，
-- 无法重新创建相同编码的数据。
-- 
-- 解决方案：
-- 将单一字段的唯一索引改为与 deleted 字段的组合唯一索引，
-- 这样已删除的数据编码可以重新使用。
-- ====================================

-- 1. 系统角色表 - 修复 role_code 唯一索引
-- 删除原有唯一索引
ALTER TABLE `sys_role` DROP INDEX `uk_role_code`;

-- 添加新的组合唯一索引
ALTER TABLE `sys_role` 
ADD UNIQUE KEY `uk_role_code_deleted` (`role_code`, `deleted`);

-- 2. 博客标签表 - 修复 tag_code 唯一索引
ALTER TABLE `blog_tag` DROP INDEX `uk_tag_code`;
ALTER TABLE `blog_tag` 
ADD UNIQUE KEY `uk_tag_code_deleted` (`tag_code`, `deleted`);

-- 3. 统一用户认证索引表 - 修复 username、phone、email 唯一索引
ALTER TABLE `sys_auth_index` DROP INDEX `uk_username`;
ALTER TABLE `sys_auth_index` DROP INDEX `uk_phone`;
ALTER TABLE `sys_auth_index` DROP INDEX `uk_email`;

ALTER TABLE `sys_auth_index` 
ADD UNIQUE KEY `uk_username_deleted` (`username`, `deleted`),
ADD UNIQUE KEY `uk_phone_deleted` (`phone`, `deleted`),
ADD UNIQUE KEY `uk_email_deleted` (`email`, `deleted`);

-- 4. 实名用户详情表 - 修复 id_card 唯一索引
ALTER TABLE `usr_realname` DROP INDEX `uk_id_card`;
ALTER TABLE `usr_realname` 
ADD UNIQUE KEY `uk_id_card_deleted` (`id_card`, `deleted`);

-- 5. 博客文章表 - 修复 post_no 唯一索引
ALTER TABLE `blog_post` DROP INDEX `uk_post_no`;
ALTER TABLE `blog_post` 
ADD UNIQUE KEY `uk_post_no_deleted` (`post_no`, `deleted`);

-- 6. 系统权限表 - 修复 permission_code 唯一索引
ALTER TABLE `sys_permission` DROP INDEX `uk_permission_code`;
ALTER TABLE `sys_permission` 
ADD UNIQUE KEY `uk_permission_code_deleted` (`permission_code`, `deleted`);

-- 7. 系统资源表 - 修复 resource_no 唯一索引
ALTER TABLE `sys_resource` DROP INDEX `uk_resource_no`;
ALTER TABLE `sys_resource` 
ADD UNIQUE KEY `uk_resource_no_deleted` (`resource_no`, `deleted`);

-- 8. 博客评论表 - 修复 comment_no 唯一索引
ALTER TABLE `blog_comment` DROP INDEX `uk_comment_no`;
ALTER TABLE `blog_comment` 
ADD UNIQUE KEY `uk_comment_no_deleted` (`comment_no`, `deleted`);

-- 9. 点赞记录表 - 修复唯一索引（user_id + target_type + target_id）
-- 这个表需要特殊处理，因为它的唯一索引是三个字段的组合
ALTER TABLE `blog_like_record` DROP INDEX `uk_user_target`;
ALTER TABLE `blog_like_record` 
ADD UNIQUE KEY `uk_user_target_deleted` (`user_id`, `target_type`, `target_id`, `deleted`);

-- 10. 文章与标签关联表 - 修复唯一索引（post_id + tag_id）
ALTER TABLE `blog_post_tag_rel` DROP INDEX `uk_post_tag`;
ALTER TABLE `blog_post_tag_rel` 
ADD UNIQUE KEY `uk_post_tag_deleted` (`post_id`, `tag_id`, `deleted`);

-- ====================================
-- 验证索引是否创建成功
-- ====================================
-- 查看 sys_role 表的索引
SHOW INDEX FROM `sys_role`;

-- 查看 blog_tag 表的索引
SHOW INDEX FROM `blog_tag`;

-- 查看 sys_auth_index 表的索引
SHOW INDEX FROM `sys_auth_index`;

-- ====================================
-- 使用说明
-- ====================================
-- 执行此脚本后，已软删除的数据可以重新创建相同编码的新记录
-- 例如：删除了一个 role_code='TEST_ROLE' 的角色后，可以再次创建相同编码的角色
-- 
-- 注意：此修改不会影响现有的业务逻辑，查询时仍然会自动过滤已删除的数据
