-- 检查并修复用户角色分配问题
-- 用于解决登录后 403 错误（用户没有角色导致权限不足）

-- 1. 检查 sys_auth_index 表中的用户
SELECT '=== 当前用户列表 ===' AS info;
SELECT id, username, user_type, status FROM sys_auth_index;

-- 2. 检查用户角色关联
SELECT '=== 当前用户角色关联 ===' AS info;
SELECT 
    u.id AS user_id,
    u.username,
    r.id AS role_id,
    r.role_code,
    r.role_name
FROM sys_auth_index u
LEFT JOIN sys_user_role_rel rel ON u.id = rel.user_id
LEFT JOIN sys_role r ON rel.role_id = r.id;

-- 3. 检查角色数据
SELECT '=== 当前角色列表 ===' AS info;
SELECT id, role_code, role_name FROM sys_role;

-- 4. 为没有角色的用户分配 USER 角色（如果存在无角色的用户）
SELECT '=== 开始修复角色分配 ===' AS info;

-- 查找没有角色的用户
INSERT INTO sys_user_role_rel (id, user_id, role_id)
SELECT 
    CONCAT('userrole', LPAD(ROW_NUMBER() OVER (ORDER BY u.id), 36, '0'), '1') AS id,
    u.id AS user_id,
    (SELECT id FROM sys_role WHERE role_code = 'USER') AS role_id
FROM sys_auth_index u
WHERE u.id NOT IN (SELECT user_id FROM sys_user_role_rel WHERE user_id IS NOT NULL)
  AND u.user_type = 1  -- 普通注册用户
  AND (SELECT id FROM sys_role WHERE role_code = 'USER') IS NOT NULL;

-- 5. 验证修复结果
SELECT '=== 修复后的用户角色关联 ===' AS info;
SELECT 
    u.id AS user_id,
    u.username,
    r.id AS role_id,
    r.role_code,
    r.role_name
FROM sys_auth_index u
LEFT JOIN sys_user_role_rel rel ON u.id = rel.user_id
LEFT JOIN sys_role r ON rel.role_id = r.id
ORDER BY u.username;
