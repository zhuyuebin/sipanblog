-- 将 avatar 字段从注册表和实名表移到核心认证表
-- 执行时间：2026-04-01

-- 1. 在 sys_auth_index 表中添加 avatar 字段
ALTER TABLE `sys_auth_index` 
ADD COLUMN `avatar` VARCHAR(255) DEFAULT NULL COMMENT '头像' AFTER `email`;

-- 2. 删除 usr_register 表中的 avatar 字段
ALTER TABLE `usr_register` 
DROP COLUMN `avatar`;

-- 3. 删除 usr_realname 表中的 avatar 字段
ALTER TABLE `usr_realname` 
DROP COLUMN `avatar`;

-- 4. 同步现有数据（将注册表的头像数据迁移到 sys_auth_index）
UPDATE `sys_auth_index` sai
INNER JOIN `usr_register` ur ON sai.biz_user_id = ur.id
SET sai.avatar = ur.avatar
WHERE sai.user_type = 1;

-- 5. 同步现有数据（将实名表的头像数据迁移到 sys_auth_index）
UPDATE `sys_auth_index` sai
INNER JOIN `usr_realname` ur ON sai.biz_user_id = ur.id
SET sai.avatar = ur.avatar
WHERE sai.user_type = 2;
