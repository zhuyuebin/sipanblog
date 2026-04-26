-- ============================================
-- 检查并修复管理员角色问题
-- 用于排查新增管理员用户无法登录后台的问题
-- ============================================

-- 1. 检查是否存在 ADMIN 角色
SELECT '=== 检查 ADMIN 角色 ===' AS info;
SELECT id, role_code, role_name, status 
FROM sys_role 
WHERE role_code = 'ADMIN';

-- 2. 检查是否存在 USER 角色
SELECT '=== 检查 USER 角色 ===' AS info;
SELECT id, role_code, role_name, status 
FROM sys_role 
WHERE role_code = 'USER';

-- 3. 如果 ADMIN 角色不存在，创建它
SELECT '=== 如果上面查询没有返回 ADMIN 角色，请执行以下插入语句 ===' AS info;

-- 取消下面的注释来创建 ADMIN 角色（如果不存在）
/*
INSERT INTO sys_role (id, role_code, role_name, description, status, create_time, update_time)
VALUES (
    UUID(),
    'ADMIN',
    '管理员',
    '后台管理系统管理员角色',
    1,
    NOW(),
    NOW()
);
*/

-- 4. 如果 USER 角色不存在，创建它
-- 取消下面的注释来创建 USER 角色（如果不存在）
/*
INSERT INTO sys_role (id, role_code, role_name, description, status, create_time, update_time)
VALUES (
    UUID(),
    'USER',
    '普通用户',
    '前台博客系统普通用户角色',
    1,
    NOW(),
    NOW()
);
*/

-- 5. 检查最近创建的管理员用户及其角色分配情况
SELECT '=== 最近创建的管理员用户（userType=3）=== ' AS info;
SELECT 
    u.id AS user_id,
    u.username,
    u.user_type,
    u.status AS user_status,
    u.create_time,
    r.role_code,
    r.role_name,
    CASE 
        WHEN r.role_code = 'ADMIN' THEN '✅ 有ADMIN角色'
        WHEN r.role_code IS NULL THEN '❌ 无角色（无法登录后台）'
        ELSE '⚠️ 有其他角色'
    END AS role_status
FROM sys_auth_index u
LEFT JOIN sys_user_role_rel rel ON u.id = rel.user_id
LEFT JOIN sys_role r ON rel.role_id = r.id
WHERE u.user_type = 3
ORDER BY u.create_time DESC
LIMIT 10;

-- 6. 找出 userType=3 但没有 ADMIN 角色的用户（需要修复）
SELECT '=== 需要修复的用户：userType=3 但缺少 ADMIN 角色 ===' AS info;
SELECT 
    u.id AS user_id,
    u.username,
    u.email,
    u.phone,
    'userType=3(管理员)' AS user_type,
    COALESCE(GROUP_CONCAT(r.role_code SEPARATOR ', '), '无任何角色') AS current_roles,
    CONCAT('需要分配 ADMIN 角色，角色ID: ', 
        (SELECT id FROM sys_role WHERE role_code = 'ADMIN' LIMIT 1)
    ) AS fix_suggestion
FROM sys_auth_index u
LEFT JOIN sys_user_role_rel rel ON u.id = rel.user_id
LEFT JOIN sys_role r ON rel.role_id = r.id
WHERE u.user_type = 3 
  AND u.deleted = 0
GROUP BY u.id, u.username, u.email, u.phone
HAVING NOT FIND_IN_SET('ADMIN', GROUP_CONCAT(r.role_code)) > 0 
   OR GROUP_CONCAT(r.role_code) IS NULL;

-- 7. 自动修复脚本：为所有 userType=3 但没有 ADMIN 角色的用户分配 ADMIN 角色
SELECT '=== 自动修复脚本（请谨慎执行）===' AS info;
SELECT '执行前请先备份数据！' AS warning;

-- 取消下面的注释来执行自动修复
/*
INSERT INTO sys_user_role_rel (id, user_id, role_id)
SELECT 
    UUID() AS id,
    u.id AS user_id,
    (SELECT id FROM sys_role WHERE role_code = 'ADMIN' LIMIT 1) AS role_id
FROM sys_auth_index u
LEFT JOIN sys_user_role_rel rel ON u.id = rel.user_id
LEFT JOIN sys_role r ON rel.role_id = r.id
WHERE u.user_type = 3 
  AND u.deleted = 0
  AND (r.role_code != 'ADMIN' OR r.role_code IS NULL)
GROUP BY u.id
HAVING NOT FIND_IN_SET('ADMIN', GROUP_CONCAT(r.role_code)) > 0 
   OR GROUP_CONCAT(r.role_code) IS NULL;
*/

-- 8. 验证修复结果
SELECT '=== 验证：所有管理员用户都应该有 ADMIN 角色 ===' AS info;
SELECT 
    u.id AS user_id,
    u.username,
    u.user_type,
    GROUP_CONCAT(r.role_code SEPARATOR ', ') AS roles,
    CASE 
        WHEN FIND_IN_SET('ADMIN', GROUP_CONCAT(r.role_code)) > 0 THEN '✅ 正常'
        ELSE '❌ 异常'
    END AS status
FROM sys_auth_index u
LEFT JOIN sys_user_role_rel rel ON u.id = rel.user_id
LEFT JOIN sys_role r ON rel.role_id = r.id
WHERE u.user_type = 3 
  AND u.deleted = 0
GROUP BY u.id, u.username, u.user_type;
