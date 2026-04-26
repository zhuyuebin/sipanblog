-- 更新 blog_post 表的 status 字段注释
ALTER TABLE `blog_post` 
MODIFY COLUMN `status` TINYINT DEFAULT 1 COMMENT '0-草稿，1-待审核，2-已发布，3-已拒绝，4-下架';

-- 迁移现有数据的状态值（如果需要）
-- 原来的 1(已发布) -> 现在的 2(已发布)
-- 原来的 2(下架) -> 现在的 4(下架)
UPDATE `blog_post` SET `status` = 2 WHERE `status` = 1;
UPDATE `blog_post` SET `status` = 4 WHERE `status` = 2;

-- 说明：
-- 新创建的文章默认状态为 1(待审核)
-- 管理员审核通过后状态变为 2(已发布)
-- 管理员审核拒绝后状态变为 3(已拒绝)
