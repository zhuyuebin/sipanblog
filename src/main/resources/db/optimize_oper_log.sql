-- ==================== 操作日志表性能优化 ====================
-- 执行时间: 2026-04-20
-- 说明: 针对4000+条数据的查询性能优化

-- 1. 检查当前表大小和行数
SELECT 
    TABLE_NAME AS '表名',
    TABLE_ROWS AS '行数',
    ROUND(DATA_LENGTH / 1024 / 1024, 2) AS '数据大小(MB)',
    ROUND(INDEX_LENGTH / 1024 / 1024, 2) AS '索引大小(MB)',
    ROUND((DATA_LENGTH + INDEX_LENGTH) / 1024 / 1024, 2) AS '总大小(MB)'
FROM information_schema.TABLES 
WHERE TABLE_SCHEMA = DATABASE() 
  AND TABLE_NAME = 'sys_oper_log';

-- 2. 检查TEXT字段的平均大小（可能导致查询慢的主要原因）
SELECT 
    COUNT(*) AS total_rows,
    ROUND(AVG(LENGTH(oper_param)) / 1024, 2) AS avg_param_kb,
    ROUND(AVG(LENGTH(json_result)) / 1024, 2) AS avg_result_kb,
    ROUND(AVG(LENGTH(error_msg)) / 1024, 2) AS avg_error_kb,
    MAX(LENGTH(oper_param)) AS max_param_bytes,
    MAX(LENGTH(json_result)) AS max_result_bytes
FROM sys_oper_log;

-- 3. 验证现有索引
SHOW INDEX FROM sys_oper_log;

-- 4. 分析慢查询（如果开启了慢查询日志）
-- EXPLAIN SELECT * FROM sys_oper_log ORDER BY oper_time DESC LIMIT 10;

-- 5. 【可选】如果发现TEXT字段过大，可以考虑清理历史数据
-- DELETE FROM sys_oper_log WHERE oper_time < DATE_SUB(NOW(), INTERVAL 6 MONTH);

-- 6. 【可选】优化表结构（碎片整理）
-- OPTIMIZE TABLE sys_oper_log;

-- 7. 测试查询性能
SET profiling = 1;
SELECT id, username, module, business_type, oper_ip, status, cost_time, oper_time 
FROM sys_oper_log 
ORDER BY oper_time DESC 
LIMIT 10;
SHOW PROFILES;
SET profiling = 0;
