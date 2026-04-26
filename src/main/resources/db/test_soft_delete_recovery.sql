-- ====================================
-- 软删除数据恢复测试脚本
-- ====================================
-- 用途：测试软删除后能否重新创建相同编码的数据
-- 
-- 测试步骤：
-- 1. 先执行 fix_soft_delete_unique_constraint.sql 修复索引
-- 2. 执行本测试脚本验证修复效果
-- ====================================

-- ==================== 测试 1：角色表测试 ====================
-- 1.1 查看当前所有角色（包括已删除的）
SELECT id, role_code, role_name, deleted FROM sys_role;

-- 1.2 创建一个测试角色
INSERT INTO sys_role (id, role_code, role_name, description, sort_order, deleted) 
VALUES ('test_role_001', 'TEST_ROLE', '测试角色', '用于测试软删除功能', 100, 0);

-- 1.3 查看创建的角色
SELECT id, role_code, role_name, deleted FROM sys_role WHERE role_code = 'TEST_ROLE';

-- 1.4 软删除该角色
UPDATE sys_role SET deleted = 1 WHERE role_code = 'TEST_ROLE';

-- 1.5 查看已删除的角色（应该看不到）
SELECT id, role_code, role_name, deleted FROM sys_role WHERE role_code = 'TEST_ROLE';

-- 1.6 【关键测试】尝试重新创建相同 role_code 的角色（应该成功）
INSERT INTO sys_role (id, role_code, role_name, description, sort_order, deleted) 
VALUES ('test_role_002', 'TEST_ROLE', '新的测试角色', '重新创建的', 101, 0);

-- 1.7 验证新角色创建成功
SELECT id, role_code, role_name, deleted FROM sys_role WHERE role_code = 'TEST_ROLE' ORDER BY create_time;

-- 1.8 清理测试数据
DELETE FROM sys_role WHERE role_code = 'TEST_ROLE';


-- ==================== 测试 2：博客标签表测试 ====================
-- 2.1 创建一个测试标签
INSERT INTO blog_tag (id, tag_name, tag_code, description, sort_order, deleted) 
VALUES ('test_tag_001', '测试标签', 'TEST_TAG', '用于测试', 0, 0);

-- 2.2 软删除该标签
UPDATE blog_tag SET deleted = 1 WHERE tag_code = 'TEST_TAG';

-- 2.3 【关键测试】尝试重新创建相同 tag_code 的标签（应该成功）
INSERT INTO blog_tag (id, tag_name, tag_code, description, sort_order, deleted) 
VALUES ('test_tag_002', '新测试标签', 'TEST_TAG', '重新创建的', 0, 0);

-- 2.4 验证新标签创建成功
SELECT id, tag_name, tag_code, deleted FROM blog_tag WHERE tag_code = 'TEST_TAG' ORDER BY create_time;

-- 2.5 清理测试数据
DELETE FROM blog_tag WHERE tag_code = 'TEST_TAG';


-- ==================== 测试 3：用户认证表测试 ====================
-- 3.1 创建一个测试用户
INSERT INTO sys_auth_index (id, username, phone, email, HashPassword, user_type, biz_user_id, status, deleted) 
VALUES ('test_user_001', 'testuser', '13800138000', 'test@example.com', '$2a$10$cP2ljkke6/BEQxSYhWYWIu4nJtOifAjD9n0nb6iQYxJVqXsfX0qHu', 1, 'test_detail_001', 1, 0);

-- 3.2 软删除该用户
UPDATE sys_auth_index SET deleted = 1 WHERE username = 'testuser';

-- 3.3 【关键测试】尝试重新创建相同 username 的用户（应该成功）
INSERT INTO sys_auth_index (id, username, phone, email, HashPassword, user_type, biz_user_id, status, deleted) 
VALUES ('test_user_002', 'testuser', '13900139000', 'test2@example.com', '$2a$10$cP2ljkke6/BEQxSYhWYWIu4nJtOifAjD9n0nb6iQYxJVqXsfX0qHu', 1, 'test_detail_002', 1, 0);

-- 3.4 验证新用户创建成功
SELECT id, username, phone, email, deleted FROM sys_auth_index WHERE username = 'testuser' ORDER BY create_time;

-- 3.5 清理测试数据
DELETE FROM sys_auth_index WHERE username = 'testuser';
DELETE FROM sys_auth_index WHERE phone = '13800138000';
DELETE FROM sys_auth_index WHERE phone = '13900139000';


-- ==================== 总结 ====================
-- 如果以上测试都通过，说明软删除数据可以重新创建了！
-- 
-- 注意事项：
-- 1. 组合唯一索引允许 (role_code, 0) 和 (role_code, 1) 同时存在
-- 2. 查询时 MyBatis-Plus 会自动添加 deleted=0 的条件
-- 3. 建议在生产环境执行前先在测试环境验证
-- 
-- 如果遇到错误 "Duplicate entry for key"，说明索引修复未生效
-- 请检查是否正确执行了 fix_soft_delete_unique_constraint.sql
