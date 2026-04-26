-- ========================================
-- 移除 sys_resource 表的 biz_id 字段
-- 说明：简化图片资源管理，Markdown 直接使用 URL，无需关联文章 ID
-- 日期：2026-04-16
-- ========================================

-- 1. 删除 biz_id 字段
ALTER TABLE `sys_resource` DROP COLUMN IF EXISTS `biz_id`;

-- 2. 删除 biz 相关索引
ALTER TABLE `sys_resource` DROP INDEX IF EXISTS `idx_biz`;

-- 3. 验证表结构
DESCRIBE `sys_resource`;

-- 完成！现在 sys_resource 表只记录文件基本信息，不再关联具体业务
