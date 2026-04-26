-- 验证并修复用户头像数据
-- 用于检查 upload-avatar 后各表的数据一致性

USE sipanblogsystem;

-- 1. 查看所有用户的头像数据
SELECT '=== 所有用户头像数据 ===' AS info;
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
ORDER BY auth.username;

-- 2. 查找 avatar 不一致的用户（usr_register 和 usr_realname 的 avatar 不同）
SELECT '=== Avatar 不一致的用户 ===' AS info;
SELECT 
    auth.id AS user_id,
    auth.username,
    auth.user_type,
    reg.avatar AS register_avatar,
    realname.avatar AS realname_avatar,
    '两个表的 avatar 值不同' AS issue
FROM sys_auth_index auth
JOIN usr_register reg ON auth.biz_user_id = reg.id
JOIN usr_realname realname ON auth.biz_user_id = realname.id
WHERE auth.deleted = 0
  AND (reg.avatar IS NULL OR realname.avatar IS NULL OR reg.avatar != realname.avatar);

-- 3. 统计各表中有头像的用户数量
SELECT '=== 各表头像统计 ===' AS info;
SELECT 
    'usr_register' AS table_name,
    COUNT(*) AS total_users,
    COUNT(avatar) AS has_avatar_count,
    SUM(CASE WHEN avatar IS NOT NULL AND avatar != '' THEN 1 ELSE 0 END) AS valid_avatar_count
FROM usr_register
UNION ALL
SELECT 
    'usr_realname' AS table_name,
    COUNT(*) AS total_users,
    COUNT(avatar) AS has_avatar_count,
    SUM(CASE WHEN avatar IS NOT NULL AND avatar != '' THEN 1 ELSE 0 END) AS valid_avatar_count
FROM usr_realname
UNION ALL
SELECT 
    'usr_admin' AS table_name,
    COUNT(*) AS total_users,
    COUNT(avatar) AS has_avatar_count,
    SUM(CASE WHEN avatar IS NOT NULL AND avatar != '' THEN 1 ELSE 0 END) AS valid_avatar_count
FROM usr_admin;

-- 4. 修复脚本：将 usr_realname 的 avatar 同步到 usr_register（仅当 register 的 avatar 为空时）
-- 注意：这个脚本仅供参考，实际应该由后端代码保证数据一致性
-- SELECT '=== 修复脚本（谨慎执行）===' AS info;
-- UPDATE usr_register reg
-- JOIN usr_realname realname ON reg.id = realname.id
-- SET reg.avatar = realname.avatar
-- WHERE reg.avatar IS NULL OR reg.avatar = '';

-- 5. 查看最近上传的头像文件
SELECT '=== 最近的头像上传记录（如果有 sys_resource 表）===' AS info;
SELECT 
    file_name,
    file_url,
    user_id,
    create_time
FROM sys_resource
WHERE biz_type = 1  -- 假设 1 表示头像
ORDER BY create_time DESC
LIMIT 10;
