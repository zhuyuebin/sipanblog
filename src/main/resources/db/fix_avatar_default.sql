-- 为现有用户设置默认头像
-- 解决数据库 avatar 字段为空导致头像无法显示的问题

-- 1. 更新注册用户详情表
UPDATE usr_register 
SET avatar = '/default/avatar.png' 
WHERE avatar IS NULL OR avatar = '';

-- 2. 更新管理员用户详情表
UPDATE usr_admin 
SET avatar = '/default/avatar.png' 
WHERE avatar IS NULL OR avatar = '';

-- 3. 更新实名用户详情表
UPDATE usr_realname 
SET avatar = '/default/avatar.png' 
WHERE avatar IS NULL OR avatar = '';

-- 验证更新结果
SELECT 'usr_register' AS table_name, COUNT(*) AS null_avatar_count FROM usr_register WHERE avatar IS NULL OR avatar = ''
UNION ALL
SELECT 'usr_admin' AS table_name, COUNT(*) AS null_avatar_count FROM usr_admin WHERE avatar IS NULL OR avatar = ''
UNION ALL
SELECT 'usr_realname' AS table_name, COUNT(*) AS null_avatar_count FROM usr_realname WHERE avatar IS NULL OR avatar = '';
