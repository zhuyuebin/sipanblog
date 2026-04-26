-- 修复 sys_oper_log 表的 username 字段长度问题
-- 原字段：VARCHAR(50)
-- 新字段：VARCHAR(100) - 以适应更长的用户名或 Principal 信息

ALTER TABLE `sys_oper_log` 
MODIFY COLUMN `username` VARCHAR(100) DEFAULT NULL COMMENT '操作用户名冗余 (快照，防止用户改名后日志对不上)';
