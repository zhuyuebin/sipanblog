-- 检查当前文章数据的 SQL
SELECT 
    id,
    post_no,
    title,
    user_id,
    status,
    status AS status_desc,
    CASE 
        WHEN status = 0 THEN '草稿'
        WHEN status = 1 THEN '待审核'
        WHEN status = 2 THEN '已发布'
        WHEN status = 3 THEN '已拒绝'
        WHEN status = 4 THEN '下架'
        ELSE '未知'
    END AS status_text,
    create_time,
    publish_time
FROM blog_post
ORDER BY create_time DESC
LIMIT 20;

-- 查看文章的作者信息
SELECT 
    bp.id,
    bp.title,
    bp.status,
    CASE 
        WHEN bp.status = 0 THEN '草稿'
        WHEN bp.status = 1 THEN '待审核'
        WHEN bp.status = 2 THEN '已发布'
        WHEN bp.status = 3 THEN '已拒绝'
        WHEN bp.status = 4 THEN '下架'
        ELSE '未知'
    END AS status_text,
    sai.username AS author_name,
    bp.create_time
FROM blog_post bp
LEFT JOIN sys_auth_index sai ON bp.user_id = sai.id
ORDER BY bp.create_time DESC
LIMIT 20;

-- 更新错误状态值的示例（如果需要）
-- UPDATE blog_post SET status = 2 WHERE status = 1 AND publish_time IS NOT NULL;
-- UPDATE blog_post SET status = 1 WHERE status = 0 AND publish_time IS NULL;
