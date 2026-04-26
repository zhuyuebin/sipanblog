-- 检查当前所有用户的头像数据
USE sipanblogsystem;

SELECT '=== 用户头像数据统计 ===' AS info;

-- 1. 统计各表 avatar 字段情况
SELECT 'sys_auth_index' AS table_name, 
       COUNT(*) AS total_users,
       SUM(CASE WHEN avatar IS NULL THEN 1 ELSE 0 END) AS null_avatar,
       SUM(CASE WHEN avatar = '' THEN 1 ELSE 0 END) AS empty_avatar,
       SUM(CASE WHEN avatar LIKE '/files/%' THEN 1 ELSE 0 END) AS with_files_prefix,
       SUM(CASE WHEN avatar NOT LIKE '/files/%' AND avatar IS NOT NULL AND avatar != '' THEN 1 ELSE 0 END) AS without_prefix
FROM sys_auth_index
WHERE deleted = 0
UNION ALL
SELECT 'usr_register' AS table_name, 
       COUNT(*) AS total_users,
       SUM(CASE WHEN avatar IS NULL THEN 1 ELSE 0 END) AS null_avatar,
       SUM(CASE WHEN avatar = '' THEN 1 ELSE 0 END) AS empty_avatar,
       0 AS with_files_prefix,
       0 AS without_prefix
FROM usr_register
WHERE deleted = 0;

-- 2. 显示所有用户的头像路径详情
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
    auth.avatar AS auth_avatar,
    reg.avatar AS register_avatar,
    auth.create_time
FROM sys_auth_index auth
LEFT JOIN usr_register reg ON auth.biz_user_id = reg.id
WHERE auth.deleted = 0
ORDER BY auth.create_time DESC;

-- 3. 查找需要修复的头像路径（不包含 /files/ 前缀）
SELECT '=== 需要修复的头像路径 ===' AS info;
SELECT 
    auth.id AS user_id,
    auth.username,
    auth.avatar AS current_avatar,
    CONCAT('/files/', IF(auth.avatar LIKE '/%', SUBSTRING(auth.avatar, 2), auth.avatar)) AS suggested_fix
FROM sys_auth_index auth
WHERE auth.deleted = 0
  AND auth.avatar IS NOT NULL
  AND auth.avatar != ''
  AND auth.avatar NOT LIKE '/files/%';
