-- 检查并修复未分配系统角色的用户
-- 用于解决未分配角色的账户登录后台管理系统的问题
-- 执行时间：2026-03-25

-- 1. 查看所有用户的角色分配情况
SELECT '=== 当前所有用户的角色分配情况 ===' AS info;
SELECT 
    u.id AS user_id,
    u.username,
    u.user_type,
    u.status,
    r.id AS role_id,
    r.role_code,
    r.role_name,
    CASE 
        WHEN r.role_code IN ('ADMIN', 'USER') THEN '✓ 有系统角色'
        ELSE '✗ 无系统角色'
    END AS system_role_status
FROM sys_auth_index u
LEFT JOIN sys_user_role_rel rel ON u.id = rel.user_id
LEFT JOIN sys_role r ON rel.role_id = r.id
ORDER BY u.username;

-- 2. 统计未分配系统角色的用户数量
SELECT '=== 未分配系统角色的用户统计 ===' AS info;
SELECT 
    COUNT(DISTINCT u.id) AS total_users_without_system_role,
    SUM(CASE WHEN u.user_type = 1 THEN 1 ELSE 0 END) AS register_users,
    SUM(CASE WHEN u.user_type = 2 THEN 1 ELSE 0 END) AS realname_users,
    SUM(CASE WHEN u.user_type = 3 THEN 1 ELSE 0 END) AS admin_users
FROM sys_auth_index u
WHERE u.id NOT IN (
    SELECT user_id 
    FROM sys_user_role_rel 
    WHERE user_id IS NOT NULL
)
OR u.id IN (
    SELECT rel.user_id 
    FROM sys_user_role_rel rel
    JOIN sys_role r ON rel.role_id = r.id
    WHERE r.role_code NOT IN ('ADMIN', 'USER')
);

-- 3. 查看哪些用户没有角色
SELECT '=== 完全没有角色的用户列表 ===' AS info;
SELECT 
    u.id AS user_id,
    u.username,
    u.email,
    u.user_type,
    CASE u.user_type
        WHEN 1 THEN '注册用户'
        WHEN 2 THEN '实名用户'
        WHEN 3 THEN '管理员'
    END AS user_type_name
FROM sys_auth_index u
WHERE u.id NOT IN (
    SELECT user_id 
    FROM sys_user_role_rel 
    WHERE user_id IS NOT NULL
)
ORDER BY u.create_time DESC;

-- 4. 查看有角色但不是系统角色（ADMIN/USER）的用户
SELECT '=== 有角色但非系统角色的用户列表 ===' AS info;
SELECT 
    u.id AS user_id,
    u.username,
    u.email,
    r.role_code,
    r.role_name
FROM sys_auth_index u
JOIN sys_user_role_rel rel ON u.id = rel.user_id
JOIN sys_role r ON rel.role_id = r.id
WHERE r.role_code NOT IN ('ADMIN', 'USER')
ORDER BY u.username;

-- 5. 为没有角色的注册用户分配 USER 角色
SELECT '=== 开始修复：为注册用户分配 USER 角色 ===' AS info;

INSERT INTO sys_user_role_rel (id, user_id, role_id)
SELECT 
    CONCAT('userrole', LPAD(ROW_NUMBER() OVER (ORDER BY u.id), 36, '0'), '1') AS id,
    u.id AS user_id,
    (SELECT id FROM sys_role WHERE role_code = 'USER') AS role_id
FROM sys_auth_index u
WHERE u.id NOT IN (SELECT user_id FROM sys_user_role_rel WHERE user_id IS NOT NULL)
  AND u.user_type = 1  -- 普通注册用户
  AND (SELECT id FROM sys_role WHERE role_code = 'USER') IS NOT NULL;

-- 6. 为实名用户分配 USER 角色（如果没有角色）
INSERT INTO sys_user_role_rel (id, user_id, role_id)
SELECT 
    CONCAT('userrole', LPAD(ROW_NUMBER() OVER (ORDER BY u.id), 36, '0'), '2') AS id,
    u.id AS user_id,
    (SELECT id FROM sys_role WHERE role_code = 'USER') AS role_id
FROM sys_auth_index u
WHERE u.id NOT IN (SELECT user_id FROM sys_user_role_rel WHERE user_id IS NOT NULL)
  AND u.user_type = 2  -- 实名用户
  AND (SELECT id FROM sys_role WHERE role_code = 'USER') IS NOT NULL;

-- 7. 验证修复结果
SELECT '=== 修复后的用户角色分配情况 ===' AS info;
SELECT 
    u.id AS user_id,
    u.username,
    u.user_type,
    r.role_code,
    r.role_name,
    CASE 
        WHEN r.role_code IN ('ADMIN', 'USER') THEN '✓ 已修复'
        ELSE '✗ 仍需处理'
    END AS fix_status
FROM sys_auth_index u
LEFT JOIN sys_user_role_rel rel ON u.id = rel.user_id
LEFT JOIN sys_role r ON rel.role_id = r.id
ORDER BY u.username;

-- 8. 最终统计
SELECT '=== 修复完成统计 ===' AS info;
SELECT 
    '已完成修复' AS status,
    COUNT(DISTINCT u.id) AS users_with_system_role
FROM sys_auth_index u
JOIN sys_user_role_rel rel ON u.id = rel.user_id
JOIN sys_role r ON rel.role_id = r.id
WHERE r.role_code IN ('ADMIN', 'USER');

SELECT 
    '仍需处理' AS status,
    COUNT(DISTINCT u.id) AS users_without_system_role
FROM sys_auth_index u
WHERE u.id NOT IN (
    SELECT user_id 
    FROM sys_user_role_rel 
    WHERE user_id IS NOT NULL
)
OR u.id IN (
    SELECT rel.user_id 
    FROM sys_user_role_rel rel
    JOIN sys_role r ON rel.role_id = r.id
    WHERE r.role_code NOT IN ('ADMIN', 'USER')
);
