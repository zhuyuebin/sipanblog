-- 修复 avatar 字段路径问题
-- 问题：数据库中存储的是 /default/avatar.png，但实际应该能访问到 classpath:/static/default/avatar.png
-- 解决方案：保持数据库路径不变，修改 WebMvcConfig 添加对应的资源映射

-- 1. 检查当前的头像路径分布
SELECT 
    CASE 
        WHEN avatar LIKE '/default/%' THEN '默认头像'
        WHEN avatar LIKE '/upload-files/%' THEN '上传头像'
        WHEN avatar IS NULL OR avatar = '' THEN '无头像'
        ELSE '其他'
    END AS avatar_type,
    COUNT(*) AS count
FROM sys_auth_index
GROUP BY avatar_type;

-- 2. 验证默认头像文件是否存在
-- 确保 src/main/resources/static/default/avatar.png 文件存在

-- 3. 无需修改数据库，因为:
-- - /default/avatar.png → /files/default/avatar.png → classpath:/static/default/avatar.png ✅
-- - /upload-files/avatar/xxx.jpg → /files/upload-files/avatar/xxx.jpg → file:upload-files/avatar/xxx.jpg ✅

-- 4. 如果需要将默认头像改为使用上传目录，执行以下 SQL:
-- UPDATE sys_auth_index 
-- SET avatar = '/upload-files/default/avatar.png'
-- WHERE avatar = '/default/avatar.png';
-- 
-- 然后需要复制文件:
-- cp src/main/resources/static/default/avatar.png upload-files/default/avatar.png
