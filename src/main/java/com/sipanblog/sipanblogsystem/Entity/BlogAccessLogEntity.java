package com.sipanblog.sipanblogsystem.Entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 博客访问日志表实体类
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("blog_access_log")
public class BlogAccessLogEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键 UUID
     */
    @TableId(value = "id", type = IdType.ASSIGN_UUID)
    private String id;

    /**
     * 文章 ID (关联 blog_post.id)
     */
    private String postId;

    /**
     * 访问用户 ID (匿名访问为 null)
     */
    private String userId;

    /**
     * 访问者 IP 地址
     */
    private String ipAddress;

    /**
     * 访问时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime accessTime;

    /**
     * User-Agent
     */
    private String userAgent;
}
