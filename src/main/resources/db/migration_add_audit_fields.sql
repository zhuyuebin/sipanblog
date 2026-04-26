-- 为 sys_resource 表添加审核相关字段
-- 执行时间：2026-04-17
-- 说明：添加资源文件审核功能所需的字段

-- 0. 🔥 扩展 file_type 字段长度（从 VARCHAR(50) 增加到 VARCHAR(100)）
--    虽然代码中已经将 MIME Type 转换为简短格式，但为了兼容性，还是增加长度
ALTER TABLE `sys_resource` 
MODIFY COLUMN `file_type` VARCHAR(100) DEFAULT NULL COMMENT '文件类型（简短格式，如：file/docx, image/jpeg）';

-- 1. 添加审核状态字段
ALTER TABLE `sys_resource` 
ADD COLUMN `audit_status` TINYINT DEFAULT 1 COMMENT '审核状态：1-待审核，2-审核通过，3-审核不通过' AFTER `biz_type`;

-- 2. 添加审核时间字段
ALTER TABLE `sys_resource` 
ADD COLUMN `audit_time` DATETIME DEFAULT NULL COMMENT '审核时间' AFTER `audit_status`;

-- 3. 添加审核人 ID 字段
ALTER TABLE `sys_resource` 
ADD COLUMN `auditor_id` CHAR(36) DEFAULT NULL COMMENT '审核人 ID' AFTER `audit_time`;

-- 4. 添加审核备注字段
ALTER TABLE `sys_resource` 
ADD COLUMN `audit_remark` VARCHAR(500) DEFAULT NULL COMMENT '审核备注（拒绝原因）' AFTER `auditor_id`;

-- 5. 添加审核状态索引（优化查询性能）
ALTER TABLE `sys_resource` 
ADD INDEX `idx_audit_status` (`audit_status`);

-- 验证字段是否添加成功
DESCRIBE `sys_resource`;
