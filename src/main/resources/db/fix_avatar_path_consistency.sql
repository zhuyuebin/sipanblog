-- 修复 avatar 字段路径统一性
-- 将所有 avatar 字段设置为以 / 开头的完整路径格式

-- 1. 更新 usr_register 表的默认头像（添加 / 前缀）
UPDATE usr_register 
SET avatar = CONCAT('/', avatar) 
WHERE avatar IS NOT NULL 
  AND avatar != '' 
  AND avatar NOT LIKE '/%'
  AND (avatar = 'default/avatar.png' OR avatar LIKE 'upload-files/%');

-- 2. 更新 usr_realname 表的默认头像（添加 / 前缀）
UPDATE usr_realname 
SET avatar = CONCAT('/', avatar) 
WHERE avatar IS NOT NULL 
  AND avatar != '' 
  AND avatar NOT LIKE '/%'
  AND (avatar = 'default/avatar.png' OR avatar LIKE 'upload-files/%');

-- 3. 更新 usr_admin 表的默认头像（添加 / 前缀）
UPDATE usr_admin 
SET avatar = CONCAT('/', avatar) 
WHERE avatar IS NOT NULL 
  AND avatar != '' 
  AND avatar NOT LIKE '/%'
  AND (avatar = 'default/avatar.png' OR avatar LIKE 'upload-files/%');

-- 验证更新结果
SELECT '=== 更新后的头像路径统计 ===' AS info;

SELECT 'usr_register' AS table_name, 
       COUNT(*) AS total_count,
       SUM(CASE WHEN avatar LIKE '/%' THEN 1 ELSE 0 END) AS with_slash_prefix,
       SUM(CASE WHEN avatar = '/default/avatar.png' THEN 1 ELSE 0 END) AS default_avatar_count
FROM usr_register
UNION ALL
SELECT 'usr_realname' AS table_name, 
       COUNT(*) AS total_count,
       SUM(CASE WHEN avatar LIKE '/%' THEN 1 ELSE 0 END) AS with_slash_prefix,
       SUM(CASE WHEN avatar = '/default/avatar.png' THEN 1 ELSE 0 END) AS default_avatar_count
FROM usr_realname
UNION ALL
SELECT 'usr_admin' AS table_name, 
       COUNT(*) AS total_count,
       SUM(CASE WHEN avatar LIKE '/%' THEN 1 ELSE 0 END) AS with_slash_prefix,
       SUM(CASE WHEN avatar = '/default/avatar.png' THEN 1 ELSE 0 END) AS default_avatar_count
FROM usr_admin;

-- 显示所有用户的头像路径
SELECT 
    auth.id AS user_id,
    auth.username,
    auth.user_type,
    CASE auth.user_type
        WHEN 1 THEN '注册用户'
        WHEN 2 THEN '实名用户'
        WHEN 3 THEN '管理员'
        ELSE '未知'
    END AS user_type_name,
    reg.avatar AS register_avatar,
    realname.avatar AS realname_avatar,
    admin.avatar AS admin_avatar
FROM sys_auth_index auth
LEFT JOIN usr_register reg ON auth.biz_user_id = reg.id
LEFT JOIN usr_realname realname ON auth.biz_user_id = realname.id
LEFT JOIN usr_admin admin ON auth.biz_user_id = admin.id
WHERE auth.deleted = 0
ORDER BY auth.create_time DESC;
