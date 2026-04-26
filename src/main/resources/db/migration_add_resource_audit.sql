-- ========================================
-- 为 sys_resource 表添加资源审核字段
-- 说明：实现图片资源的审核功能
-- 日期：2026-04-17
-- ========================================

-- 1. 添加审核状态字段
ALTER TABLE `sys_resource` 
ADD COLUMN `audit_status` TINYINT NOT NULL DEFAULT 1 COMMENT '审核状态：1-待审核，2-审核通过，3-审核不通过' AFTER `biz_type`;

-- 2. 添加审核时间字段
ALTER TABLE `sys_resource` 
ADD COLUMN `audit_time` DATETIME DEFAULT NULL COMMENT '审核时间' AFTER `audit_status`;

-- 3. 添加审核人 ID 字段
ALTER TABLE `sys_resource` 
ADD COLUMN `auditor_id` CHAR(36) DEFAULT NULL COMMENT '审核人 ID' AFTER `audit_time`;

-- 4. 添加审核备注字段
ALTER TABLE `sys_resource` 
ADD COLUMN `audit_remark` VARCHAR(500) DEFAULT NULL COMMENT '审核备注（拒绝原因）' AFTER `auditor_id`;

-- 5. 为已有数据设置默认值（全部设为待审核）
UPDATE `sys_resource` SET `audit_status` = 1 WHERE `audit_status` IS NULL;

-- 6. 添加索引优化查询性能
ALTER TABLE `sys_resource` ADD INDEX `idx_audit_status` (`audit_status`);

-- 7. 验证表结构
DESCRIBE `sys_resource`;

-- 完成！现在 sys_resource 表支持资源审核功能
