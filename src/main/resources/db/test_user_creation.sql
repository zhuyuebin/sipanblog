-- 测试数据：管理员创建用户
-- 1. 首先运行 update_user_schema.sql 添加 isFirstLogin 字段

-- 2. 插入测试用户（模拟管理员创建）
-- 注意：需要先有角色数据

-- 查询 ADMIN 角色 ID
SELECT id FROM sys_role WHERE role_code = 'ADMIN';

-- 假设查到的角色 ID 为 'admin-role-id'（替换为实际值）
-- 插入认证索引
INSERT INTO sys_auth_index (id, username, email, HashPassword, user_type, biz_user_id, status, is_first_login) 
VALUES ('test-user-001', 'testuser', 'test@example.com', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iDJfX1S4gO5G5qMDpC5sR4vK1jZC', 1, 'test-user-001', 1, 1);

-- 插入注册用户详情
INSERT INTO usr_register (id, nickname, email, phone) 
VALUES ('test-user-001', '测试用户', 'test@example.com', '13800138000');

-- 分配角色（需要替换为实际的 ADMIN 角色 ID）
INSERT INTO sys_user_role_rel (id, user_id, role_id) 
VALUES ('rel-001', 'test-user-001', 'admin-role-id');

-- 3. 验证登录时会返回 needChangePassword = true
-- SELECT * FROM sys_auth_index WHERE username = 'testuser';
