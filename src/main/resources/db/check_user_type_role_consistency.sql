-- 检查用户类型 (userType) 和角色 (role) 的一致性
-- 用于诊断和修复 userType 与 role 不匹配的问题

-- 1. 查看所有用户的 userType 和 role 对照
SELECT '=== 用户类型与角色对照表 ===' AS info;
SELECT 
    u.id,
    u.username,
    u.user_type,
    CASE u.user_type
        WHEN 1 THEN '1-注册用户'
        WHEN 2 THEN '2-实名用户'
        WHEN 3 THEN '3-管理员'
        ELSE '未知'
    END AS user_type_name,
    GROUP_CONCAT(r.role_code SEPARATOR ', ') AS roles,
    CASE 
        WHEN u.user_type = 3 AND FIND_IN_SET('ADMIN', GROUP_CONCAT(r.role_code)) > 0 
            THEN '✅ 一致 (管理员类型+ADMIN 角色)'
        WHEN u.user_type = 3 AND NOT FIND_IN_SET('ADMIN', GROUP_CONCAT(r.role_code)) > 0 
            THEN '⚠️ 不一致 (管理员类型但无 ADMIN 角色)'
        WHEN u.user_type != 3 AND FIND_IN_SET('ADMIN', GROUP_CONCAT(r.role_code)) > 0 
            THEN '⚠️ 不一致 (非管理员类型但有 ADMIN 角色)'
        WHEN COUNT(r.id) = 0 
            THEN '❌ 无角色'
        ELSE '✓ 普通用户'
    END AS consistency_status
FROM sys_auth_index u
LEFT JOIN sys_user_role_rel rel ON u.id = rel.user_id
LEFT JOIN sys_role r ON rel.role_id = r.id
WHERE u.deleted = 0
GROUP BY u.id, u.username, u.user_type
ORDER BY consistency_status, u.username;

-- 2. 查找 userType=3(管理员) 但没有 ADMIN 角色的用户
SELECT '=== 管理员类型但没有 ADMIN 角色的用户 ===' AS info;
SELECT 
    u.id,
    u.username,
    u.email,
    u.phone,
    'userType=3(管理员)' AS user_type,
    COALESCE(GROUP_CONCAT(r.role_code SEPARATOR ', '), '无角色') AS current_roles,
    '需要分配 ADMIN 角色' AS fix_suggestion
FROM sys_auth_index u
LEFT JOIN sys_user_role_rel rel ON u.id = rel.user_id
LEFT JOIN sys_role r ON rel.role_id = r.id
WHERE u.user_type = 3 
  AND u.deleted = 0
GROUP BY u.id, u.username, u.email, u.phone
HAVING NOT FIND_IN_SET('ADMIN', GROUP_CONCAT(r.role_code)) > 0;

-- 3. 查找非管理员类型但有 ADMIN 角色的用户（异常情况）
SELECT '=== 非管理员类型但有 ADMIN 角色的用户 ===' AS info;
SELECT 
    u.id,
    u.username,
    u.user_type,
    CASE u.user_type
        WHEN 1 THEN '1-注册用户'
        WHEN 2 THEN '2-实名用户'
        ELSE '未知'
    END AS user_type_name,
    GROUP_CONCAT(r.role_code SEPARATOR ', ') AS roles,
    '建议将 userType 改为 3(管理员) 或移除 ADMIN 角色' AS fix_suggestion
FROM sys_auth_index u
JOIN sys_user_role_rel rel ON u.id = rel.user_id
JOIN sys_role r ON rel.role_id = r.id
WHERE u.user_type != 3 
  AND u.deleted = 0
  AND r.role_code = 'ADMIN'
GROUP BY u.id, u.username, u.user_type;

-- 4. 统计各类不一致情况的数量
SELECT '=== 数据统计 ===' AS info;
SELECT 
    '总用户数' AS category, 
    COUNT(*) AS count 
FROM sys_auth_index 
WHERE deleted = 0
UNION ALL
SELECT 
    '管理员类型且有 ADMIN 角色 (正常)' AS category, 
    COUNT(*) AS count 
FROM sys_auth_index u
JOIN sys_user_role_rel rel ON u.id = rel.user_id
JOIN sys_role r ON rel.role_id = r.id
WHERE u.user_type = 3 AND r.role_code = 'ADMIN' AND u.deleted = 0
UNION ALL
SELECT 
    '管理员类型但无 ADMIN 角色 (需修复)' AS category, 
    COUNT(DISTINCT u.id) AS count 
FROM sys_auth_index u
LEFT JOIN sys_user_role_rel rel ON u.id = rel.user_id
LEFT JOIN sys_role r ON rel.role_id = r.id
WHERE u.user_type = 3 AND u.deleted = 0
GROUP BY u.id
HAVING NOT FIND_IN_SET('ADMIN', GROUP_CONCAT(r.role_code)) > 0
UNION ALL
SELECT 
    '非管理员类型但有 ADMIN 角色 (异常)' AS category, 
    COUNT(*) AS count 
FROM sys_auth_index u
JOIN sys_user_role_rel rel ON u.id = rel.user_id
JOIN sys_role r ON rel.role_id = r.id
WHERE u.user_type != 3 AND r.role_code = 'ADMIN' AND u.deleted = 0;

-- 5. 修复脚本：为管理员类型 (userType=3) 但没有 ADMIN 角色的用户分配 ADMIN 角色
SELECT '=== 修复脚本（请谨慎执行）===' AS info;

-- 先查看需要修复的用户
SELECT '需要修复的用户列表:' AS description;
SELECT 
    u.id AS user_id,
    u.username,
    '分配 ADMIN 角色' AS action
FROM sys_auth_index u
LEFT JOIN sys_user_role_rel rel ON u.id = rel.user_id
LEFT JOIN sys_role r ON rel.role_id = r.id
WHERE u.user_type = 3 
  AND u.deleted = 0
GROUP BY u.id, u.username
HAVING NOT FIND_IN_SET('ADMIN', GROUP_CONCAT(r.role_code)) > 0;

-- 如果需要修复，取消下面注释并替换角色 ID
/*
INSERT INTO sys_user_role_rel (id, user_id, role_id)
SELECT 
    CONCAT('fix_rel_', LPAD(ROW_NUMBER() OVER (ORDER BY u.id), 10, '0')),
    u.id,
    (SELECT id FROM sys_role WHERE role_code = 'ADMIN' LIMIT 1)
FROM sys_auth_index u
LEFT JOIN sys_user_role_rel rel ON u.id = rel.user_id
LEFT JOIN sys_role r ON rel.role_id = r.id
WHERE u.user_type = 3 
  AND u.deleted = 0
GROUP BY u.id
HAVING NOT FIND_IN_SET('ADMIN', GROUP_CONCAT(r.role_code)) > 0;
*/

-- 6. 验证联合校验逻辑的测试查询
SELECT '=== 联合校验模拟测试 ===' AS info;
SELECT 
    u.username,
    u.user_type,
    GROUP_CONCAT(r.role_code SEPARATOR ', ') AS roles,
    CASE 
        WHEN u.user_type = 3 AND FIND_IN_SET('ADMIN', GROUP_CONCAT(r.role_code)) > 0 
            THEN '✅ 允许登录后台'
        ELSE '❌ 禁止登录后台'
    END AS can_access_admin_panel
FROM sys_auth_index u
LEFT JOIN sys_user_role_rel rel ON u.id = rel.user_id
LEFT JOIN sys_role r ON rel.role_id = r.id
WHERE u.deleted = 0
GROUP BY u.id, u.username, u.user_type
ORDER BY can_access_admin_panel DESC, u.username;
