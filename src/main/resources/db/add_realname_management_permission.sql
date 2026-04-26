-- 添加"实名用户管理"菜单权限（仅超级管理员可见）
-- 执行时间：2026-03-11

-- 1. 添加父级菜单权限（系统管理下的子菜单）
INSERT INTO sys_permission (id, permission_code, permission_name, type, parent_id, path, route, icon, sort_order, visible, description, create_time, update_time, deleted, version)
VALUES (
    '20000000000000000000000000000014',  -- ID
    'system:realname',                    -- 权限编码
    '实名用户管理',                         -- 权限名称
    1,                                     -- 类型：1-菜单
    '20000000000000000000000000000001',  -- 父权限 ID（系统管理）
    '/system/realname',                   -- 路径
    '/system/realname',                   -- 前端路由
    'idcard',                             -- 图标
    4,                                    -- 排序（在实名认证审核之后）
    1,                                    -- 可见
    '查看系统内所有已通过的实名认证信息，仅超级管理员可访问',
    NOW(),
    NOW(),
    0,
    0
);

-- 2. 将权限分配给超级管理员角色（ADMIN 角色，ID: 10000000000000000000000000000001）
INSERT INTO sys_role_permission_rel (id, role_id, permission_id, create_time, deleted, version)
VALUES (
    'bf6457011c8011f1be29005056c00001',  -- ID
    '10000000000000000000000000000001',  -- 超级管理员角色 ID
    '20000000000000000000000000000014',  -- 实名用户管理权限 ID
    NOW(),
    0,
    0
);

-- 验证插入结果
SELECT 
    p.permission_code,
    p.permission_name,
    p.path,
    r.role_name,
    '权限配置成功' as status
FROM sys_permission p
JOIN sys_role_permission_rel rpr ON p.id = rpr.permission_id
JOIN sys_role r ON rpr.role_id = r.id
WHERE p.permission_code = 'system:realname';
