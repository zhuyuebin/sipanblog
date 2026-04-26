package com.sipanblog.sipanblogsystem.Component;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.Statement;

/**
 * 数据库初始化组件
 * 在应用启动时自动检查并创建缺失的表
 */
@Slf4j
@Component
public class DatabaseInitializer implements CommandLineRunner {

    @Autowired
    private DataSource dataSource;

    @Override
    public void run(String... args) throws Exception {
        log.info("开始检查数据库表结构...");
        
        try (Connection connection = dataSource.getConnection()) {
            DatabaseMetaData metaData = connection.getMetaData();
            
            // 检查 sys_notification 表是否存在
            if (!isTableExists(metaData, "sys_notification")) {
                log.warn("表 sys_notification 不存在，开始创建...");
                createSysNotificationTable(connection);
                log.info("表 sys_notification 创建成功");
            } else {
                log.debug("表 sys_notification 已存在");
            }
            
            log.info("数据库表结构检查完成");
        } catch (Exception e) {
            log.error("数据库初始化失败", e);
            throw e;
        }
    }

    /**
     * 检查表是否存在
     */
    private boolean isTableExists(DatabaseMetaData metaData, String tableName) throws Exception {
        try (ResultSet rs = metaData.getTables(null, null, tableName, new String[]{"TABLE"})) {
           return rs.next();
        }
    }

    /**
     * 创建系统通知表
     */
    private void createSysNotificationTable(Connection connection) throws Exception {
        String sql = """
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
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统通知表'
            """;
        
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }


}
