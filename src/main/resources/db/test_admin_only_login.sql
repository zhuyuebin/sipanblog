-- 测试后台管理系统登录权限限制
-- 用于验证普通用户是否被禁止登录后台

-- 1. 查看当前所有用户的角色分配
SELECT '=== 当前用户角色分配 ===' AS info;
SELECT 
    u.username,
    u.user_type,
    CASE u.user_type
        WHEN 1 THEN '注册用户'
        WHEN 2 THEN '实名用户'
        WHEN 3 THEN '管理员'
    END AS user_type_name,
    GROUP_CONCAT(r.role_code SEPARATOR ', ') AS roles,
    CASE 
        WHEN COUNT(r.id) = 0 THEN '❌ 无角色 - 无法登录任何系统'
        WHEN SUM(CASE WHEN r.role_code = 'ADMIN' THEN 1 ELSE 0 END) > 0 
            THEN '✅ 有 ADMIN 角色 - 可以登录后台 + 前台'
        WHEN SUM(CASE WHEN r.role_code = 'USER' THEN 1 ELSE 0 END) > 0 
            THEN '⚠️ 仅有 USER 角色 - 只能登录前台，不能登录后台'
        ELSE '⚠️ 其他角色 - 权限未定义'
    END AS permission_status
FROM sys_auth_index u
LEFT JOIN sys_user_role_rel rel ON u.id = rel.user_id
LEFT JOIN sys_role r ON rel.role_id = r.id
GROUP BY u.id, u.username, u.user_type
ORDER BY permission_status, u.username;

-- 2. 测试用例：创建一个只有 USER 角色的测试用户
SELECT '=== 创建测试用户（仅有 USER 角色）===' AS info;

-- 查找 USER 角色 ID
SELECT id, role_code, role_name FROM sys_role WHERE role_code = 'USER';

-- 假设查到的 USER 角色 ID 为 'user-role-id'（请替换为实际值）
-- 插入测试用户
INSERT INTO sys_auth_index (id, username, email, HashPassword, user_type, biz_user_id, status) 
VALUES (
    'test-user-no-admin-001', 
    'testuser_no_admin', 
    'test@example.com', 
    '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iDJfX1S4gO5G5qMDpC5sR4vK1jZC', 
    1, 
    'test-user-no-admin-001', 
    1
);

-- 插入用户详情
INSERT INTO usr_register (id, nickname, email, phone) 
VALUES ('test-user-no-admin-001', '测试用户（无管理员权限）', 'test@example.com', '13800138000');

-- 分配 USER 角色（不分配 ADMIN 角色）
INSERT INTO sys_user_role_rel (id, user_id, role_id) 
VALUES ('rel-test-001', 'test-user-no-admin-001', '请替换为 USER 角色的实际 ID');

SELECT '测试用户创建完成！' AS result;
SELECT '用户名：testuser_no_admin' AS info;
SELECT '密码：Test@123456' AS info;
SELECT '角色：USER（仅前台用户）' AS info;
SELECT '预期结果：该用户无法登录后台管理系统' AS info;

-- 3. 验证：尝试用这个用户登录后台应该失败
-- 这需要通过前端或 API 测试工具进行测试

-- 4. 清理测试数据（如果需要）
-- DELETE FROM sys_user_role_rel WHERE user_id = 'test-user-no-admin-001';
-- DELETE FROM usr_register WHERE id = 'test-user-no-admin-001';
-- DELETE FROM sys_auth_index WHERE id = 'test-user-no-admin-001';

-- 5. 统计各类用户数量
SELECT '=== 用户权限统计 ===' AS info;
SELECT 
    CASE 
        WHEN COUNT(r.id) = 0 THEN '无角色用户（无法登录）'
        WHEN SUM(CASE WHEN r.role_code = 'ADMIN' THEN 1 ELSE 0 END) > 0 
            THEN '有 ADMIN 角色（可登录后台 + 前台）'
        WHEN SUM(CASE WHEN r.role_code = 'USER' THEN 1 ELSE 0 END) > 0 
            THEN '仅有 USER 角色（只能登录前台）'
        ELSE '其他角色'
    END AS category,
    COUNT(DISTINCT u.id) AS user_count
FROM sys_auth_index u
LEFT JOIN sys_user_role_rel rel ON u.id = rel.user_id
LEFT JOIN sys_role r ON rel.role_id = r.id
GROUP BY category;
