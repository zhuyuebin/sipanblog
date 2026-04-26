-- 测试数据：实名认证申请（包含加密和未加密的身份证号对比）
-- 注意：此 SQL 仅用于参考，实际应该通过 Java 代码调用 AesUtil.encrypt() 生成加密数据

-- ============================================
-- 方案一：直接运行 Java 测试类创建测试数据
-- ============================================
-- 启动 Spring Boot 应用后，RealnameDataTester 组件会自动运行
-- 它会在控制台输出加密后的身份证号，并创建测试数据

-- ============================================
-- 方案二：手动插入测试数据（需要先获取加密值）
-- ============================================

-- 1. 先插入一个测试用户到 sys_auth_index
INSERT INTO sys_auth_index (id, username, email, HashPassword, user_type, biz_user_id, status) 
VALUES ('test-realname-user-001', 'realnametest', 'realnametest@example.com', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iDJfX1S4gO5G5qMDpC5sR4vK1jZC', 2, 'test-realname-user-001', 1);

-- 2. 插入注册用户详情
INSERT INTO usr_register (id, nickname, email, phone) 
VALUES ('test-realname-user-001', '实名认证测试用户', 'realnametest@example.com', '13800138001');

-- 3. 【重要】插入实名认证申请 - 使用加密的身份证号
-- 注意：下面的 id_card 值需要用 Java 代码生成的 AES 密文替换
-- 示例密文格式（Base64 编码）：U2FsdGVkX1+ABC123...
INSERT INTO usr_realname (id, nickname, real_name, id_card, phone, certification_status, create_time) 
VALUES (
    'test-realname-user-001', 
    '张三', 
    '张三', 
    'ENCRYPTED_ID_CARD_HERE', -- 【必须替换为真实的 AES 加密值】
    '13800138001', 
    0, -- 审核中
    NOW()
);

-- ============================================
-- 验证查询
-- ============================================

-- 4. 查看实名认证申请信息
SELECT 
    r.id,
    r.nickname,
    r.real_name,
    r.id_card AS encrypted_id_card,
    r.phone,
    CASE r.certification_status 
        WHEN 0 THEN '审核中'
        WHEN 1 THEN '已通过'
        WHEN 2 THEN '拒绝'
        ELSE '未知'
    END AS status_name,
    r.create_time
FROM usr_realname r
WHERE r.id = 'test-realname-user-001';

-- 5. 【验证是否加密】
-- 如果 id_card 字段显示的是明文 110101199001011234，说明没有加密 ❌
-- 如果显示的是一串 Base64 编码的密文（如 U2FsdGVkX1...），说明已经加密 ✅

-- 6. 查看所有待审核的实名认证申请
SELECT 
    r.id,
    r.real_name,
    r.phone,
    r.certification_status,
    r.create_time,
    u.username,
    u.email
FROM usr_realname r
LEFT JOIN sys_auth_index u ON r.id = u.biz_user_id
WHERE r.certification_status = 0
ORDER BY r.create_time DESC;

-- ============================================
-- 测试数据清理
-- ============================================
-- DELETE FROM usr_realname WHERE id = 'test-realname-user-001';
-- DELETE FROM sys_auth_index WHERE id = 'test-realname-user-001';
