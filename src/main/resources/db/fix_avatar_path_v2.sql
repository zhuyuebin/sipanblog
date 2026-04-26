-- 修复头像路径问题
-- 确保所有 avatar 字段都包含 /files/ 前缀

USE sipanblogsystem;

SELECT '=== 修复前的数据统计 ===' AS info;
SELECT 
    COUNT(*) AS total_users,
    SUM(CASE WHEN avatar IS NULL THEN 1 ELSE 0 END) AS null_avatar,
    SUM(CASE WHEN avatar = '' THEN 1 ELSE 0 END) AS empty_avatar,
    SUM(CASE WHEN avatar LIKE '/files/%' THEN 1 ELSE 0 END) AS correct_avatar,
    SUM(CASE WHEN avatar IS NOT NULL AND avatar != '' AND avatar NOT LIKE '/files/%' THEN 1 ELSE 0 END) AS need_fix
FROM sys_auth_index
WHERE deleted = 0;

-- 1. 修复不包含 /files/ 前缀的头像路径
SELECT '=== 开始修复头像路径 ===' AS info;

UPDATE sys_auth_index
SET avatar = CONCAT('/files/', IF(avatar LIKE '/%', SUBSTRING(avatar, 2), avatar)),
    update_time = NOW()
WHERE deleted = 0
  AND avatar IS NOT NULL
  AND avatar != ''
  AND avatar NOT LIKE '/files/%';

SELECT ROW_COUNT() AS '已修复的记录数';

-- 2. 为 NULL 或空字符串设置默认头像
SELECT '=== 设置默认头像 ===' AS info;

UPDATE sys_auth_index
SET avatar = '/files/default/avatar.png',
    update_time = NOW()
WHERE deleted = 0
  AND (avatar IS NULL OR avatar = '');

SELECT ROW_COUNT() AS '已设置默认头像的记录数';

-- 3. 验证修复结果
SELECT '=== 修复后的数据统计 ===' AS info;
SELECT 
    COUNT(*) AS total_users,
    SUM(CASE WHEN avatar IS NULL THEN 1 ELSE 0 END) AS null_avatar,
    SUM(CASE WHEN avatar = '' THEN 1 ELSE 0 END) AS empty_avatar,
    SUM(CASE WHEN avatar LIKE '/files/%' THEN 1 ELSE 0 END) AS correct_avatar,
    SUM(CASE WHEN avatar IS NOT NULL AND avatar != '' AND avatar NOT LIKE '/files/%' THEN 1 ELSE 0 END) AS need_fix
FROM sys_auth_index
WHERE deleted = 0;

-- 4. 显示所有用户的头像路径
SELECT '=== 所有用户头像详情 ===' AS info;
SELECT 
    auth.id AS user_id,
    auth.username,
    auth.user_type,
    auth.avatar,
    auth.create_time
FROM sys_auth_index auth
WHERE auth.deleted = 0
ORDER BY auth.create_time DESC;
