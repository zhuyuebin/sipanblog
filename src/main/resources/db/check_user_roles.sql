-- 检查当前所有用户的角色分配和登录权限情况
-- 用于诊断为什么普通用户还能登录后台

-- 1. 查看所有用户的详细信息
SELECT '=== 所有用户详情 ===' AS info;
SELECT 
    u.id,
    u.username,
    u.email,
    u.user_type,
    CASE u.user_type
        WHEN 1 THEN '注册用户'
        WHEN 2 THEN '实名用户'
        WHEN 3 THEN '管理员'
    END AS user_type_name,
    u.status,
    u.create_time
FROM sys_auth_index u
ORDER BY u.create_time DESC;

-- 2. 查看每个用户的角色分配
SELECT '=== 用户角色分配情况 ===' AS info;
SELECT 
    u.username,
    u.user_type,
    GROUP_CONCAT(r.role_code SEPARATOR ', ') AS roles,
    CASE 
        WHEN COUNT(r.id) = 0 THEN '❌ 无角色 - 应该无法登录'
        WHEN SUM(CASE WHEN r.role_code IN ('ADMIN', 'USER') THEN 1 ELSE 0 END) > 0 
            THEN '✅ 有系统角色 - 可以登录'
        ELSE '⚠️ 只有非系统角色 - 应该无法登录'
    END AS login_permission
FROM sys_auth_index u
LEFT JOIN sys_user_role_rel rel ON u.id = rel.user_id
LEFT JOIN sys_role r ON rel.role_id = r.id
GROUP BY u.id, u.username, u.user_type
ORDER BY login_permission, u.username;

-- 3. 特别检查普通注册用户
SELECT '=== 普通注册用户（user_type=1）的角色情况 ===' AS info;
SELECT 
    u.username,
    u.email,
    GROUP_CONCAT(r.role_code SEPARATOR ', ') AS assigned_roles,
    CASE 
        WHEN COUNT(r.id) = 0 THEN '❌ 未分配角色'
        WHEN SUM(CASE WHEN r.role_code = 'USER' THEN 1 ELSE 0 END) > 0 
            THEN '✅ 已分配 USER 角色'
        ELSE '⚠️ 有其他角色但无 USER 角色'
    END AS role_status
FROM sys_auth_index u
LEFT JOIN sys_user_role_rel rel ON u.id = rel.user_id
LEFT JOIN sys_role r ON rel.role_id = r.id
WHERE u.user_type = 1  -- 注册用户
GROUP BY u.id, u.username, u.email
ORDER BY role_status DESC, u.username;

-- 4. 检查是否有 GUEST 角色的用户
SELECT '=== 拥有 GUEST 角色的用户 ===' AS info;
SELECT 
    u.username,
    u.user_type,
    GROUP_CONCAT(r.role_code SEPARATOR ', ') AS roles
FROM sys_auth_index u
JOIN sys_user_role_rel rel ON u.id = rel.user_id
JOIN sys_role r ON rel.role_id = r.id
WHERE r.role_code = 'GUEST'
GROUP BY u.id, u.username, u.user_type;

-- 5. 统计各类用户数量
SELECT '=== 用户角色统计 ===' AS info;
SELECT 
    CASE 
        WHEN COUNT(r.id) = 0 THEN '无角色用户'
        WHEN SUM(CASE WHEN r.role_code IN ('ADMIN', 'USER') THEN 1 ELSE 0 END) > 0 
            THEN '有系统角色用户'
        ELSE '仅有非系统角色用户'
    END AS category,
    COUNT(DISTINCT u.id) AS user_count
FROM sys_auth_index u
LEFT JOIN sys_user_role_rel rel ON u.id = rel.user_id
LEFT JOIN sys_role r ON rel.role_id = r.id
GROUP BY category;
