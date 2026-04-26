-- 为 sys_auth_index 表添加首次登录标志字段
ALTER TABLE `sys_auth_index` 
ADD COLUMN `is_first_login` TINYINT DEFAULT 1 COMMENT '是否首次登录（需要强制修改密码）：0-否，1-是' 
AFTER `last_login_ip`;

-- 设置现有用户的 is_first_login 为 0（假设现有用户已经修改过密码）
UPDATE `sys_auth_index` SET `is_first_login` = 0 WHERE `is_first_login` IS NULL;
