-- 修复 avatar 字段同步问题
-- 将 usr_realname 表的 avatar 同步到 usr_register 表
-- 这样可以确保两个表的 avatar 数据一致

-- 更新所有 usr_register 表中 avatar 为 NULL 或与 usr_realname 不同的记录
UPDATE usr_register r
INNER JOIN sys_auth_index a ON r.id = a.biz_user_id
INNER JOIN usr_realname n ON a.biz_user_id = n.id
SET r.avatar = n.avatar,
    r.update_time = NOW()
WHERE (r.avatar IS NULL OR r.avatar != n.avatar)
  AND a.user_type = 2;  -- user_type = 2 表示实名用户

-- 输出受影响的行数
SELECT ROW_COUNT() AS '已同步的记录数';
