DROP TABLE IF EXISTS `sys_user_role_rel`;
CREATE TABLE `sys_user_role_rel` (
    `id` CHAR(36) NOT NULL,
    `user_id` CHAR(36) NOT NULL,
    `role_id` CHAR(36) NOT NULL,
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `deleted` TINYINT DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_role_id` (`role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户角色关联表';

DROP TABLE IF EXISTS `sys_role_permission_rel`;
CREATE TABLE `sys_role_permission_rel` (
                                           `id` CHAR(36) NOT NULL,
                                           `role_id` CHAR(36) NOT NULL,
                                           `permission_id` CHAR(36) NOT NULL,
                                           `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
                                           `deleted` TINYINT DEFAULT 0,
                                           PRIMARY KEY (`id`),
                                           KEY `idx_role_id` (`role_id`),
                                           KEY `idx_permission_id` (`permission_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色权限关联表';

DROP TABLE IF EXISTS `sys_permission`;
CREATE TABLE `sys_permission` (
    `id` CHAR(36) NOT NULL,
    `permission_code` VARCHAR(100) NOT NULL COMMENT '权限编码',
    `permission_name` VARCHAR(100) NOT NULL COMMENT '权限名称',
    `type` TINYINT DEFAULT 1 COMMENT '类型：1-菜单，2-按钮/操作，3-接口',
    `parent_id` CHAR(36) DEFAULT NULL COMMENT '父权限 ID',
    `path` VARCHAR(255) DEFAULT NULL COMMENT '路径/URL',
    `route` VARCHAR(255) DEFAULT NULL COMMENT '前端路由',
    `icon` VARCHAR(50) DEFAULT NULL COMMENT '图标',
    `sort_order` INT DEFAULT 0,
    `visible` TINYINT DEFAULT 1 COMMENT '是否可见',
    `description` VARCHAR(255) DEFAULT NULL,
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` TINYINT DEFAULT 0,
    `version` INT DEFAULT 0,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_permission_code` (`permission_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统权限表';

DROP TABLE IF EXISTS `sys_role`;
CREATE TABLE `sys_role` (
    `id` CHAR(36) NOT NULL,
    `role_code` VARCHAR(50) NOT NULL COMMENT '角色编码',
    `role_name` VARCHAR(100) NOT NULL COMMENT '角色名称',
    `description` VARCHAR(255) DEFAULT NULL,
    `sort_order` INT DEFAULT 0,
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` TINYINT DEFAULT 0,
    `version` INT DEFAULT 0,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_role_code` (`role_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统角色表';

DROP TABLE IF EXISTS `sys_auth_index`;
CREATE TABLE `sys_auth_index` (
                                  `id` CHAR(36) NOT NULL COMMENT '主键 UUID',

    -- 【核心登录字段】
                                  `username` VARCHAR(50) DEFAULT NULL COMMENT '用户名 (可空，如果允许纯手机登录)',
                                  `phone` VARCHAR(20) DEFAULT NULL COMMENT '手机号 (可用于登录)',
                                  `email` VARCHAR(100) DEFAULT NULL COMMENT '邮箱 (可用于登录)',
                                  `avatar` VARCHAR(255) DEFAULT NULL COMMENT '头像',

                                  `HashPassword` VARCHAR(256) NOT NULL COMMENT '加密密码',

    -- 【业务路由字段】
                                  `user_type` TINYINT NOT NULL COMMENT '1-注册, 2-实名, 3-管理员',
                                  `biz_user_id` CHAR(36) NOT NULL COMMENT '对应详情表的ID',

                                  `status` TINYINT DEFAULT 1 COMMENT '0-封禁, 1-正常',
                                  `last_login_time` DATETIME DEFAULT NULL,
                                  `last_login_ip` VARCHAR(50) DEFAULT NULL,
                                  `is_first_login` TINYINT DEFAULT 1 COMMENT '是否首次登录（需要强制修改密码）：0-否，1-是',

                                  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
                                  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                                  `deleted` TINYINT DEFAULT 0,
                                  `version` INT DEFAULT 0,

                                  PRIMARY KEY (`id`),
    -- 【关键索引设计】
                                  UNIQUE KEY `uk_username` (`username`),
                                  UNIQUE KEY `uk_phone` (`phone`),
                                  UNIQUE KEY `uk_email` (`email`),
                                  KEY `idx_biz_user` (`user_type`, `biz_user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='统一用户认证索引表';

DROP TABLE IF EXISTS `usr_register`;
CREATE TABLE `usr_register` (
                                `id` CHAR(36) NOT NULL COMMENT '主键 UUID (与 sys_auth_index.biz_user_id 对应)',

                                `nickname` VARCHAR(50) DEFAULT NULL COMMENT '昵称',
                                `email` VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
                                `phone` VARCHAR(20) DEFAULT NULL COMMENT '手机号',

                                `bio` VARCHAR(500) DEFAULT NULL COMMENT '个人简介',

                                `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
                                `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                                `deleted` TINYINT DEFAULT 0,
                                `version` INT DEFAULT 0,

                                PRIMARY KEY (`id`),
                                KEY `idx_phone` (`phone`),
                                KEY `idx_email` (`email`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='注册用户详情表';

DROP TABLE IF EXISTS `usr_realname`;
CREATE TABLE `usr_realname` (
                                `id` CHAR(36) NOT NULL COMMENT '主键 UUID (与 sys_auth_index.biz_user_id 对应)',

                                `nickname` VARCHAR(50) DEFAULT NULL COMMENT '昵称',
                                `email` VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
                                `phone` VARCHAR(20) NOT NULL COMMENT '手机号 (实名必填)',

                                `real_name` VARCHAR(50) NOT NULL COMMENT '真实姓名',
                                `id_card` VARCHAR(64) NOT NULL COMMENT '身份证号 (AES加密存储)',
                                `certification_status` TINYINT DEFAULT 1 COMMENT '认证状态: 0-审核中, 1-已通过, 2-拒绝',
                                `certification_time` DATETIME DEFAULT NULL COMMENT '认证通过时间',

                                `bio` VARCHAR(500) DEFAULT NULL COMMENT '个人简介',

                                `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
                                `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                                `deleted` TINYINT DEFAULT 0,
                                `version` INT DEFAULT 0,

                                PRIMARY KEY (`id`),
                                UNIQUE KEY `uk_id_card` (`id_card`), -- 身份证号唯一
                                KEY `idx_phone` (`phone`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实名用户详情表';

DROP TABLE IF EXISTS `usr_admin`;
CREATE TABLE `usr_admin` (
                             `id` CHAR(36) NOT NULL COMMENT '主键UUID (与 sys_auth_index.biz_user_id 对应)',

                             `admin_name` VARCHAR(50) NOT NULL COMMENT '管理员显示名',
                             `avatar` VARCHAR(255) DEFAULT NULL COMMENT '头像',

                             `role_code` VARCHAR(50) DEFAULT 'SUPER_ADMIN' COMMENT '角色编码 (如: SUPER_ADMIN, CONTENT_ADMIN)',
                             `data_scope` TINYINT DEFAULT 1 COMMENT '数据权限范围: 1-全部, 2-本部门, 3-仅自己',

                             `last_operate_time` DATETIME DEFAULT NULL COMMENT '最后操作时间',
                             `last_operate_module` VARCHAR(50) DEFAULT NULL COMMENT '最后操作模块',

                             `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
                             `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                             `deleted` TINYINT DEFAULT 0,
                             `version` INT DEFAULT 0,

                             PRIMARY KEY (`id`),
                             KEY `idx_role_code` (`role_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='管理员用户详情表';

DROP TABLE IF EXISTS `blog_tag`;
CREATE TABLE `blog_tag` (
                            `id` CHAR(36) NOT NULL,
                            `tag_name` VARCHAR(50) NOT NULL,
                            `tag_code` VARCHAR(50) NOT NULL,
                            `description` VARCHAR(255) DEFAULT NULL,
                            `sort_order` INT DEFAULT 0,
                            `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
                            `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                            `deleted` TINYINT DEFAULT 0,
                            `version` INT DEFAULT 0,
                            PRIMARY KEY (`id`),
                            UNIQUE KEY `uk_tag_code` (`tag_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='博客标签表';

DROP TABLE IF EXISTS `blog_post`;
CREATE TABLE `blog_post` (
                             `id` CHAR(36) NOT NULL,
                             `post_no` VARCHAR(64) NOT NULL COMMENT '业务编号 (Java生成)',
                             `user_id` CHAR(36) NOT NULL COMMENT '作者ID (关联 sys_auth_index.id)',
                             `title` VARCHAR(200) NOT NULL,
                             `summary` VARCHAR(500) DEFAULT NULL,
                             `content` LONGTEXT NOT NULL,
                             `cover_image` VARCHAR(255) DEFAULT NULL,
                             `view_count` BIGINT DEFAULT 0,
                             `like_count` BIGINT DEFAULT 0,
                             `comment_count` BIGINT DEFAULT 0,
                             `status` TINYINT DEFAULT 1 COMMENT '0-草稿，1-待审核，2-已发布，3-已拒绝，4-下架',
                             `is_top` TINYINT DEFAULT 0,
                             `can_comment` TINYINT DEFAULT 1,
                             `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
                             `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                             `publish_time` DATETIME DEFAULT NULL,
                             `deleted` TINYINT DEFAULT 0,
                             `version` INT DEFAULT 0,
                             PRIMARY KEY (`id`),
                             UNIQUE KEY `uk_post_no` (`post_no`),
                             KEY `idx_user_id` (`user_id`),
                             KEY `idx_status` (`status`),
                             KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='博客文章表';

DROP TABLE IF EXISTS `blog_post_tag_rel`;
CREATE TABLE `blog_post_tag_rel` (
                                     `id` CHAR(36) NOT NULL,
                                     `post_id` CHAR(36) NOT NULL,
                                     `tag_id` CHAR(36) NOT NULL,
                                     `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
                                     `deleted` TINYINT DEFAULT 0,
                                     PRIMARY KEY (`id`),
                                     UNIQUE KEY `uk_post_tag` (`post_id`, `tag_id`),
                                     KEY `idx_tag_id` (`tag_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文章与标签关联表';

DROP TABLE IF EXISTS `blog_comment`;
CREATE TABLE `blog_comment` (
                                `id` CHAR(36) NOT NULL,
                                `comment_no` VARCHAR(64) NOT NULL,
                                `post_id` CHAR(36) NOT NULL,
                                `user_id` CHAR(36) NOT NULL COMMENT '评论者ID (全局用户ID)',
                                `parent_id` CHAR(36) DEFAULT NULL,
                                `reply_user_id` CHAR(36) DEFAULT NULL,
                                `content` TEXT NOT NULL,
                                `like_count` BIGINT DEFAULT 0,
                                `status` TINYINT DEFAULT 1 COMMENT '0-审核中, 1-显示, 2-隐藏',
                                `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
                                `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                                `deleted` TINYINT DEFAULT 0,
                                `version` INT DEFAULT 0,
                                PRIMARY KEY (`id`),
                                UNIQUE KEY `uk_comment_no` (`comment_no`),
                                KEY `idx_post_id` (`post_id`),
                                KEY `idx_user_id` (`user_id`),
                                KEY `idx_parent_id` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='博客评论表';

DROP TABLE IF EXISTS `blog_comment_report`;
CREATE TABLE `blog_comment_report` (
                                    `id` CHAR(36) NOT NULL,
                                    `comment_id` CHAR(36) NOT NULL COMMENT '评论 ID',
                                    `reporter_id` CHAR(36) NOT NULL COMMENT '举报人 ID',
                                    `comment_author_id` CHAR(36) NOT NULL COMMENT '被举报评论的作者 ID',
                                    `reason` VARCHAR(500) DEFAULT NULL COMMENT '举报原因',
                                    `status` TINYINT DEFAULT 0 COMMENT '举报状态：0-待审核，1-已处理，2-已忽略',
                                    `audit_result` TINYINT DEFAULT 0 COMMENT '审核结果：0-待处理，1-举报成立，2-举报不成立',
                                    `auditor_id` CHAR(36) DEFAULT NULL COMMENT '审核人 ID',
                                    `audit_time` DATETIME DEFAULT NULL COMMENT '审核时间',
                                    `audit_remark` VARCHAR(500) DEFAULT NULL COMMENT '审核备注',
                                    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
                                    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                                    `deleted` TINYINT DEFAULT 0,
                                    `version` INT DEFAULT 0,
                                    PRIMARY KEY (`id`),
                                    KEY `idx_comment_id` (`comment_id`),
                                    KEY `idx_reporter_id` (`reporter_id`),
                                    KEY `idx_status` (`status`),
                                    KEY `idx_audit_result` (`audit_result`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='博客评论举报表';

DROP TABLE IF EXISTS `sys_sensitive_word`;
CREATE TABLE `sys_sensitive_word` (
    `id` CHAR(36) NOT NULL COMMENT '主键 UUID',
    `word` VARCHAR(100) NOT NULL COMMENT '敏感词内容',
    `category` VARCHAR(50) DEFAULT 'general' COMMENT '分类：general-通用, ad-广告, spam-灌水, illegal-违规, abuse-人身攻击',
    `risk_level` TINYINT DEFAULT 2 COMMENT '风险等级：1-低, 2-中, 3-高, 4-严重',
    `weight` INT DEFAULT 20 COMMENT '权重分值（检测到该词增加的风险分）',
    `description` VARCHAR(255) DEFAULT NULL COMMENT '描述/说明',
    `status` TINYINT DEFAULT 1 COMMENT '状态：0-禁用, 1-启用',
    `create_by` CHAR(36) DEFAULT NULL COMMENT '创建人ID',
    `update_by` CHAR(36) DEFAULT NULL COMMENT '更新人ID',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '逻辑删除：0-未删除, 1-已删除',
    `version` INT DEFAULT 0 COMMENT '版本号',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_word` (`word`),
    KEY `idx_category` (`category`),
    KEY `idx_status` (`status`),
    KEY `idx_risk_level` (`risk_level`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='敏感词配置表';

DROP TABLE IF EXISTS `blog_like_record`;
CREATE TABLE `blog_like_record` (
                                    `id` CHAR(36) NOT NULL,
                                    `user_id` CHAR(36) NOT NULL,
                                    `target_type` TINYINT NOT NULL COMMENT '1-文章，2-评论',
                                    `target_id` CHAR(36) NOT NULL,
                                    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
                                    `deleted` TINYINT DEFAULT 0,
                                    PRIMARY KEY (`id`),
                                    UNIQUE KEY `uk_user_target_deleted` (`user_id`, `target_type`, `target_id`, `deleted`),
                                    KEY `idx_target` (`target_type`, `target_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='点赞记录表';

DROP TABLE IF EXISTS `blog_access_log`;
CREATE TABLE `blog_access_log` (
    `id` CHAR(36) NOT NULL COMMENT '主键 UUID',
    `post_id` CHAR(36) NOT NULL COMMENT '文章 ID (关联 blog_post.id)',
    `user_id` CHAR(36) DEFAULT NULL COMMENT '访问用户 ID (匿名访问为 null)',
    `ip_address` VARCHAR(50) DEFAULT NULL COMMENT '访问者 IP 地址',
    `access_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '访问时间',
    `user_agent` TEXT DEFAULT NULL COMMENT 'User-Agent',
    PRIMARY KEY (`id`),
    KEY `idx_post_id` (`post_id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_access_time` (`access_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='博客访问日志表';

DROP TABLE IF EXISTS `sys_resource`;
CREATE TABLE `sys_resource` (
                                `id` CHAR(36) NOT NULL,
                                `resource_no` VARCHAR(64) NOT NULL,
                                `user_id` CHAR(36) NOT NULL,
                                `file_name` VARCHAR(255) NOT NULL,
                                `file_url` VARCHAR(500) NOT NULL,
                                `file_type` VARCHAR(100) DEFAULT NULL COMMENT '文件类型（简短格式，如：file/docx, image/jpeg）',
                                `file_size` BIGINT DEFAULT 0,
                                `width` INT DEFAULT 0,
                                `height` INT DEFAULT 0,
                                `duration` INT DEFAULT 0,
                                `biz_type` TINYINT DEFAULT 1,
                                `audit_status` TINYINT DEFAULT 1 COMMENT '审核状态：1-待审核，2-审核通过，3-审核不通过',
                                `audit_time` DATETIME DEFAULT NULL COMMENT '审核时间',
                                `auditor_id` CHAR(36) DEFAULT NULL COMMENT '审核人 ID',
                                `audit_remark` VARCHAR(500) DEFAULT NULL COMMENT '审核备注（拒绝原因）',
                                `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
                                `deleted` TINYINT DEFAULT 0,
                                PRIMARY KEY (`id`),
                                UNIQUE KEY `uk_resource_no` (`resource_no`),
                                KEY `idx_user_id` (`user_id`),
                                KEY `idx_audit_status` (`audit_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统资源文件表';

DROP TABLE IF EXISTS `sys_oper_log`;
CREATE TABLE `sys_oper_log` (
                                `id` CHAR(36) NOT NULL COMMENT '主键UUID',

    -- 【核心关联】
                                `user_id` CHAR(36) DEFAULT NULL COMMENT '操作用户ID (关联 sys_auth_index.id，允许为空表示匿名或系统任务)',
                                `user_type` TINYINT DEFAULT 0 COMMENT '用户类型冗余: 0-未知, 1-注册, 2-实名, 3-管理员 (方便快速筛选)',
                                `username` VARCHAR(50) DEFAULT NULL COMMENT '操作用户名冗余 (快照，防止用户改名后日志对不上)',

    -- 【操作详情】
                                `module` VARCHAR(50) NOT NULL COMMENT '功能模块 (如: 用户管理, 博客文章, 系统配置)',
                                `business_type` TINYINT DEFAULT 0 COMMENT '业务类型 (0-其它, 1-新增, 2-修改, 3-删除, 4-导出, 5-导入, 6-授权)',
                                `method` VARCHAR(200) DEFAULT NULL COMMENT '请求方法 (类名.方法名)',
                                `request_method` VARCHAR(10) DEFAULT NULL COMMENT '请求方式 (GET, POST, PUT, DELETE)',
                                `oper_name` VARCHAR(50) DEFAULT NULL COMMENT '操作名称/描述 (如: 新增文章, 删除评论)',

    -- 【请求数据】
                                `oper_url` VARCHAR(255) NOT NULL COMMENT '请求URL',
                                `oper_ip` VARCHAR(50) DEFAULT NULL COMMENT '主机地址',
                                `oper_location` VARCHAR(255) DEFAULT NULL COMMENT '操作地点 (通过IP解析)',
                                `user_agent` VARCHAR(500) DEFAULT NULL COMMENT '浏览器/客户端标识',

    -- 【参数与结果】
                                `oper_param` TEXT COMMENT '请求参数 (JSON格式)',
                                `json_result` TEXT COMMENT '返回结果 (JSON格式，建议只存关键信息或错误信息，避免过大)',
                                `status` TINYINT DEFAULT 1 COMMENT '操作状态 (0-失败, 1-成功)',
                                `error_msg` TEXT COMMENT '错误消息 (如果失败)',

    -- 【性能监控】
                                `cost_time` BIGINT DEFAULT 0 COMMENT '消耗时间 (毫秒)',

    -- 【时间】
                                `oper_time` DATETIME NOT NULL COMMENT '操作时间',
                                `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间 (通常同 oper_time)',

    -- 【MyBatis-Plus 标准字段】
                                `deleted` TINYINT DEFAULT 0 COMMENT '逻辑删除 (日志通常物理删除或归档，此字段可选)',
                                `version` INT DEFAULT 0 COMMENT '版本号',

                                PRIMARY KEY (`id`),

    -- 【关键索引设计】
                                KEY `idx_user_id` (`user_id`), -- 查某人的所有操作
                                KEY `idx_oper_time` (`oper_time`), -- 按时间范围查询
                                KEY `idx_module_type` (`module`, `business_type`), -- 查某模块的特定操作
                                KEY `idx_status` (`status`), -- 查失败的操作
                                KEY `idx_user_time` (`user_id`, `oper_time`) -- 组合索引，优化后台列表分页查询
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统操作日志表';

DROP TABLE IF EXISTS `sys_notification`;
CREATE TABLE `sys_notification` (
    `id` CHAR(36) NOT NULL COMMENT '主键 UUID',
    `type` TINYINT NOT NULL COMMENT '通知类型：1-系统通知，2-审核通知，3-私信，4-评论通知，5-点赞通知',
    `user_id` CHAR(36) NOT NULL COMMENT '接收用户 ID',
    `sender_id` CHAR(36) DEFAULT NULL COMMENT '发送用户 ID（系统通知为 null）',
    `title` VARCHAR(200) DEFAULT NULL COMMENT '标题',
    `content` TEXT COMMENT '内容',
    `is_read` TINYINT DEFAULT 0 COMMENT '是否已读：0-未读，1-已读',
    `biz_type` VARCHAR(50) DEFAULT NULL COMMENT '业务类型（如：realname_audit, blog_post, comment）',
    `biz_id` CHAR(36) DEFAULT NULL COMMENT '业务 ID',
    `extra_data` TEXT COMMENT '扩展数据（JSON 格式）',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `read_time` DATETIME DEFAULT NULL COMMENT '阅读时间',
    `deleted` TINYINT DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_is_read` (`is_read`),
    KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统通知表';

-- ==================== 初始化数据 ====================

-- 1. 初始化角色数据
INSERT INTO `sys_role` (`id`, `role_code`, `role_name`, `description`, `sort_order`) VALUES
('10000000000000000000000000000001', 'ADMIN', '超级管理员', '拥有系统所有权限', 1),
('10000000000000000000000000000002', 'USER', '普通用户', '普通注册用户', 2),
('10000000000000000000000000000003', 'GUEST', '访客', '未登录用户', 3);

-- 2. 初始化权限/菜单数据
-- 系统管理菜单
INSERT INTO `sys_permission` (`id`, `permission_code`, `permission_name`, `type`, `parent_id`, `path`, `route`, `icon`, `sort_order`, `visible`) VALUES
('20000000000000000000000000000001', 'system', '系统管理', 1, NULL, '/system', '/system', 'setting', 1, 1),
('20000000000000000000000000000002', 'system:user', '用户管理', 1, '20000000000000000000000000000001', '/system/user', '/system/user', 'user', 1, 1),
('20000000000000000000000000000003', 'system:role', '角色管理', 1, '20000000000000000000000000000001', '/system/role', '/system/role', 'peoples', 2, 1),
('20000000000000000000000000000004', 'system:permission', '权限管理', 1, '20000000000000000000000000000001', '/system/permission', '/system/permission', 'lock', 3, 1),
('20000000000000000000000000000015', 'system:realname', '实名用户管理', 1, '20000000000000000000000000000001', '/system/realname', '/system/realname', 'idcard', 4, 1),

-- 博客管理菜单
('20000000000000000000000000000005', 'blog', '博客管理', 1, NULL, '/blog', '/blog', 'documentation', 2, 1),
('20000000000000000000000000000006', 'blog:post', '文章管理', 1, '20000000000000000000000000000005', '/blog/post', '/blog/post', 'edit', 1, 1),
('20000000000000000000000000000007', 'blog:tag', '标签管理', 1, '20000000000000000000000000000005', '/blog/tag', '/blog/tag', 'tag', 2, 1),
('20000000000000000000000000000008', 'blog:comment', '评论管理', 1, '20000000000000000000000000000005', '/blog/comment', '/blog/comment', 'message', 3, 1),
('20000000000000000000000000000014', 'blog:like', '点赞管理', 1, '20000000000000000000000000000005', '/blog/like', '/blog/like', 'like', 4, 1),

-- 操作按钮权限
('20000000000000000000000000000009', 'system:user:add', '新增用户', 2, '20000000000000000000000000000002', NULL, NULL, NULL, 1, 1),
('20000000000000000000000000000010', 'system:user:edit', '编辑用户', 2, '20000000000000000000000000000002', NULL, NULL, NULL, 2, 1),
('20000000000000000000000000000011', 'system:user:delete', '删除用户', 2, '20000000000000000000000000000002', NULL, NULL, NULL, 3, 1),
('20000000000000000000000000000012', 'blog:post:publish', '发布文章', 2, '20000000000000000000000000000006', NULL, NULL, NULL, 1, 1),
('20000000000000000000000000000013', 'blog:post:delete', '删除文章', 2, '20000000000000000000000000000006', NULL, NULL, NULL, 2, 1);

-- 3. 为 ADMIN 角色分配所有权限
-- 注意：id 列是 CHAR(36)，所以生成串总长必须 <=36：
--   '3' + 34 位补零序号 + '1' = 36 位（之前误写成 35 位补零会超长，MySQL 8 严格模式报 1406）
INSERT INTO `sys_role_permission_rel` (`id`, `role_id`, `permission_id`) 
SELECT 
    CONCAT('3', LPAD(ROW_NUMBER() OVER (ORDER BY id), 34, '0'), '1') as id,
    '10000000000000000000000000000001' as role_id,
    id as permission_id
FROM `sys_permission`;

-- 4. 为 USER 角色分配基础权限
INSERT INTO `sys_role_permission_rel` (`id`, `role_id`, `permission_id`) VALUES
('30000000000000000000000000000001', '10000000000000000000000000000002', '20000000000000000000000000000005'),
('30000000000000000000000000000002', '10000000000000000000000000000002', '20000000000000000000000000000006'),
('30000000000000000000000000000003', '10000000000000000000000000000002', '20000000000000000000000000000007'),
('30000000000000000000000000000004', '10000000000000000000000000000002', '20000000000000000000000000000008'),
('30000000000000000000000000000005', '10000000000000000000000000000002', '20000000000000000000000000000012');

-- 5. 初始化超级管理员账号
-- 【重要】超级管理员信息：
--   - 用户名：admin
--   - 密码：Admin@123456（首次登录后请修改密码）
--   - 显示名：超级管理员
--   - 用户类型：3（管理员）
-- 【说明】密码使用 BCrypt 加密，对应明文密码为 "Admin@123456"
-- 【生成方式】使用 PasswordEncoderUtil 或 GenerateAdminPassword 测试类生成
INSERT INTO `sys_auth_index` (`id`, `username`, `phone`, `email`, `HashPassword`, `user_type`, `biz_user_id`, `status`) VALUES
('admin0000000000000000000000000001', 'admin', NULL, 'admin@sipanblog.com', '$2a$10$cP2ljkke6/BEQxSYhWYWIu4nJtOifAjD9n0nb6iQYxJVqXsfX0qHu', 3, 'admin0000000000000000000000000001', 1);

-- 插入管理员详情表
INSERT INTO `usr_admin` (`id`, `admin_name`, `avatar`, `role_code`, `data_scope`) VALUES
('admin0000000000000000000000000001', '超级管理员', NULL, 'SUPER_ADMIN', 1);

-- 为超级管理员分配 ADMIN 角色
INSERT INTO `sys_user_role_rel` (`id`, `user_id`, `role_id`) VALUES
('userrole0000000000000000000000001', 'admin0000000000000000000000000001', '10000000000000000000000000000001');

-- 6. 初始化敏感词数据
INSERT INTO `sys_sensitive_word` (`id`, `word`, `category`, `risk_level`, `weight`, `description`, `status`) VALUES
(UUID(), '加微信', 'ad', 3, 30, '引导添加微信', 1),
(UUID(), '兼职', 'ad', 2, 20, '兼职推广', 1),
(UUID(), '刷单', 'illegal', 4, 40, '刷单违法活动', 1),
(UUID(), '赚钱', 'ad', 2, 20, '赚钱推广', 1),
(UUID(), '优惠', 'ad', 1, 15, '优惠活动', 1),
(UUID(), '促销', 'ad', 1, 15, '促销活动', 1),
(UUID(), '广告', 'ad', 2, 20, '广告推广', 1),
(UUID(), 'http://', 'spam', 2, 25, '外部链接', 1),
(UUID(), 'https://', 'spam', 2, 25, '外部链接', 1),
(UUID(), 'www.', 'spam', 2, 20, '网址链接', 1),
(UUID(), '.com', 'spam', 1, 10, '域名后缀', 1),
(UUID(), '.cn', 'spam', 1, 10, '域名后缀', 1);