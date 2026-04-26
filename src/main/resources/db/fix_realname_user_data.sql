-- 修复实名认证后用户数据不一致问题
-- 执行时间：2026-04-16
-- 用途：修复实名认证通过后，用户类型变更导致的数据查询问题

USE sipanblogsystem;

-- 1. 检查所有实名用户的头像和数据一致性
SELECT '=== 检查实名用户数据一致性 ===' AS info;
SELECT 
    auth.id AS user_id,
    auth.username,
    auth.user_type,
    auth.avatar AS sys_auth_avatar,
    reg.nickname AS register_nickname,
    realname.nickname AS realname_nickname,
    CASE 
        WHEN auth.user_type = 2 AND realname.id IS NULL THEN '❌ 错误：userType=2 但 usr_realname 无记录'
        WHEN auth.user_type = 2 AND auth.avatar IS NULL THEN '⚠️ 警告：实名用户没有头像'
        WHEN auth.user_type = 2 THEN '✅ 正常'
        ELSE '其他状态'
    END AS status_check
FROM sys_auth_index auth
LEFT JOIN usr_register reg ON auth.biz_user_id = reg.id
LEFT JOIN usr_realname realname ON auth.biz_user_id = realname.id
WHERE auth.deleted = 0
  AND auth.user_type = 2  -- 只检查实名用户
ORDER BY auth.create_time DESC;

-- 2. 修复：确保所有 userType=2 的用户在 usr_realname 表中有对应记录
SELECT '=== 修复缺失的 usr_realname 记录 ===' AS info;

-- 查找 userType=2 但在 usr_realname 表中没有记录的用户
SELECT 
    auth.id AS user_id,
    auth.username,
    auth.biz_user_id,
    '需要创建 usr_realname 记录' AS action
FROM sys_auth_index auth
LEFT JOIN usr_realname realname ON auth.biz_user_id = realname.id
WHERE auth.user_type = 2 
  AND auth.deleted = 0
  AND realname.id IS NULL;

-- 3. 为这些用户创建 usr_realname 记录（从 usr_register 复制数据）
-- ⚠️ 注意：这个操作需要根据实际情况谨慎执行
/*
INSERT INTO usr_realname (id, nickname, email, phone, real_name, id_card, certification_status, certification_time, create_time, update_time, deleted, version)
SELECT 
    auth.biz_user_id,
    reg.nickname,
    reg.email,
    reg.phone,
    '待补充',  -- real_name 需要从实名认证申请中获取
    '待补充',  -- id_card 需要从实名认证申请中获取
    1,         -- certification_status = APPROVED
    NOW(),     -- certification_time
    reg.create_time,
    NOW(),
    0,         -- deleted = 0
    0          -- version = 0
FROM sys_auth_index auth
INNER JOIN usr_register reg ON auth.biz_user_id = reg.id
LEFT JOIN usr_realname realname ON auth.biz_user_id = realname.id
WHERE auth.user_type = 2 
  AND auth.deleted = 0
  AND realname.id IS NULL;
*/

-- 4. 验证修复结果
SELECT '=== 修复后的验证 ===' AS info;
SELECT 
    COUNT(*) AS total_realname_users,
    SUM(CASE WHEN realname.id IS NOT NULL THEN 1 ELSE 0 END) AS has_realname_record,
    SUM(CASE WHEN realname.id IS NULL THEN 1 ELSE 0 END) AS missing_realname_record,
    SUM(CASE WHEN auth.avatar IS NOT NULL AND auth.avatar != '' THEN 1 ELSE 0 END) AS has_avatar,
    SUM(CASE WHEN auth.avatar IS NULL OR auth.avatar = '' THEN 1 ELSE 0 END) AS no_avatar
FROM sys_auth_index auth
LEFT JOIN usr_realname realname ON auth.biz_user_id = realname.id
WHERE auth.user_type = 2 
  AND auth.deleted = 0;

-- 5. 显示所有用户的头像状态
SELECT '=== 所有用户头像状态 ===' AS info;
SELECT 
    auth.id AS user_id,
    auth.username,
    auth.user_type,
    CASE auth.user_type
        WHEN 1 THEN '注册用户'
        WHEN 2 THEN '实名用户'
        WHEN 3 THEN '管理员'
        ELSE '未知'
    END AS user_type_name,
    auth.avatar,
    CASE 
        WHEN auth.avatar IS NULL OR auth.avatar = '' THEN '❌ 无头像（将显示默认头像）'
        WHEN auth.avatar LIKE '/files/%' THEN '✅ 头像路径正确'
        ELSE '⚠️ 头像路径可能需要检查'
    END AS avatar_status
FROM sys_auth_index auth
WHERE auth.deleted = 0
ORDER BY auth.user_type, auth.username;
