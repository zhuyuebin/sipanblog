-- ============================================
-- 修复数据库字段缺失问题
-- 为 sys_auth_index 表添加 is_first_login 字段
-- ============================================

-- 检查字段是否已存在，如果不存在则添加
SET @dbname = DATABASE();
SET @tablename = 'sys_auth_index';
SET @columnname = 'is_first_login';

SET @preparedStatement = (SELECT IF(
  (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE
      TABLE_SCHEMA = @dbname
      AND TABLE_NAME = @tablename
      AND COLUMN_NAME = @columnname
  ) > 0,
  "SELECT 1",
  CONCAT("ALTER TABLE ", @tablename, " ADD COLUMN `is_first_login` TINYINT DEFAULT 1 COMMENT '是否首次登录（需要强制修改密码）：0-否，1-是' AFTER `last_login_ip`")
));

PREPARE alterIfNotExists FROM @preparedStatement;
EXECUTE alterIfNotExists;
DEALLOCATE PREPARE alterIfNotExists;

-- 设置现有用户的 is_first_login 为 0（假设现有用户已经修改过密码）
UPDATE `sys_auth_index` SET `is_first_login` = 0 WHERE `is_first_login` IS NULL;

-- 验证字段是否添加成功
SELECT COLUMN_NAME, DATA_TYPE, COLUMN_DEFAULT, COLUMN_COMMENT 
FROM INFORMATION_SCHEMA.COLUMNS 
WHERE TABLE_SCHEMA = @dbname 
  AND TABLE_NAME = @tablename 
  AND COLUMN_NAME = @columnname;
