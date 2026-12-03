-- ================================================
-- 博客点赞管理功能 - 数据库补丁脚本
-- 用于在现有数据库基础上添加点赞管理菜单权限
-- 执行时间：2026-03-17
-- ================================================

-- 检查点赞管理菜单是否已存在，不存在则插入
INSERT INTO `sys_permission` (`id`, `permission_code`, `permission_name`, `type`, `parent_id`, `path`, `route`, `icon`, `sort_order`, `visible`)
SELECT 
    '20000000000000000000000000000014',
    'blog:like',
    '点赞管理',
    1,
    '20000000000000000000000000000005',
    '/blog/like',
    '/blog/like',
    'like',
    4,
    1
WHERE NOT EXISTS (
    SELECT 1 FROM `sys_permission` WHERE `permission_code` = 'blog:like'
);

-- 为 ADMIN 角色分配点赞管理权限（如果未分配）
-- 注意：id 列是 CHAR(36)，'3' + 34 位补零序号 + '1' = 36 位（原 35 位会超长报 1406）
INSERT INTO `sys_role_permission_rel` (`id`, `role_id`, `permission_id`)
SELECT 
    CONCAT('3', LPAD(ROW_NUMBER() OVER (ORDER BY p.id), 34, '0'), '1') as id,
    '10000000000000000000000000000001' as role_id,
    p.id as permission_id
FROM `sys_permission` p
WHERE p.permission_code = 'blog:like'
AND NOT EXISTS (
    SELECT 1 
    FROM `sys_role_permission_rel` rpr 
    WHERE rpr.role_id = '10000000000000000000000000000001' 
    AND rpr.permission_id = p.id
);

-- 为 USER 角色分配点赞管理查看权限（可选）
INSERT INTO `sys_role_permission_rel` (`id`, `role_id`, `permission_id`)
SELECT 
    '30000000000000000000000000000006',
    '10000000000000000000000000000002',
    '20000000000000000000000000000014'
WHERE NOT EXISTS (
    SELECT 1 
    FROM `sys_role_permission_rel` 
    WHERE role_id = '10000000000000000000000000000002' 
    AND permission_id = '20000000000000000000000000000014'
);

-- 验证插入结果
SELECT '点赞管理菜单权限已添加成功！' as result;
SELECT * FROM `sys_permission` WHERE `permission_code` = 'blog:like';
