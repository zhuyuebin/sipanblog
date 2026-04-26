-- 检查 sys_auth_index 表中的重复邮箱和手机号
-- 用于诊断唯一索引冲突问题

-- 1. 查找重复的邮箱地址
SELECT '=== 重复的邮箱地址 ===' AS info;
SELECT 
    email,
    COUNT(*) as count,
    GROUP_CONCAT(username SEPARATOR ', ') AS usernames,
    GROUP_CONCAT(id SEPARATOR ', ') AS ids
FROM sys_auth_index
WHERE email IS NOT NULL AND email != ''
GROUP BY email
HAVING COUNT(*) > 1
ORDER BY COUNT(*) DESC;

-- 2. 查找重复的手机号
SELECT '=== 重复的手机号 ===' AS info;
SELECT 
    phone,
    COUNT(*) as count,
    GROUP_CONCAT(username SEPARATOR ', ') AS usernames,
    GROUP_CONCAT(id SEPARATOR ', ') AS ids
FROM sys_auth_index
WHERE phone IS NOT NULL AND phone != ''
GROUP BY phone
HAVING COUNT(*) > 1
ORDER BY COUNT(*) DESC;

-- 3. 查看已删除的用户（可能影响唯一索引）
SELECT '=== 已删除用户中的重复邮箱 ===' AS info;
SELECT 
    email,
    COUNT(*) as count,
    GROUP_CONCAT(CONCAT(username, '(deleted=', deleted, ')') SEPARATOR ', ') AS users_with_status
FROM sys_auth_index
WHERE email IS NOT NULL AND email != ''
GROUP BY email
HAVING COUNT(*) > 1
ORDER BY COUNT(*) DESC;

-- 4. 查看所有用户的邮箱和手机号分布
SELECT '=== 邮箱和手机号统计 ===' AS info;
SELECT 
    '总用户数' AS category,
    COUNT(*) AS count
FROM sys_auth_index
UNION ALL
SELECT 
    '有邮箱的用户数',
    COUNT(DISTINCT email)
FROM sys_auth_index
WHERE email IS NOT NULL AND email != ''
UNION ALL
SELECT 
    '有手机号的用户数',
    COUNT(DISTINCT phone)
FROM sys_auth_index
WHERE phone IS NOT NULL AND phone != '';

-- 5. 清理建议：如果发现重复数据，可以选择删除或修改
SELECT '=== 清理建议 ===' AS info;
SELECT '如果发现重复的邮箱或手机号，请执行以下操作之一：' AS suggestion,
       '1. 删除重复的用户记录（如果是测试数据）' AS option1,
       '2. 修改重复的邮箱或手机号为唯一值' AS option2,
       '3. 如果是已删除的记录，检查软删除逻辑是否正确' AS option3;

-- 示例：删除重复邮箱中较旧的记录（谨慎使用！）
/*
DELETE u1 FROM sys_auth_index u1
INNER JOIN sys_auth_index u2 
WHERE u1.email = u2.email 
  AND u1.create_time < u2.create_time
  AND u1.deleted = 1;  -- 只删除已标记为删除的记录
*/

-- 示例：更新重复的邮箱地址
/*
UPDATE sys_auth_index 
SET email = CONCAT(email, '_duplicate_', id)
WHERE email IN (
    SELECT email FROM (
        SELECT email FROM sys_auth_index 
        WHERE email IS NOT NULL AND email != ''
        GROUP BY email HAVING COUNT(*) > 1
    ) AS duplicate_emails
)
AND id NOT IN (
    SELECT MIN(id) FROM (
        SELECT id FROM sys_auth_index 
        WHERE email IS NOT NULL AND email != ''
        GROUP BY email HAVING COUNT(*) > 1
    ) AS keep_ids
);
*/
