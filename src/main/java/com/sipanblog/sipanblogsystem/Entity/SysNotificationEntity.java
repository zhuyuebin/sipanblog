package com.sipanblog.sipanblogsystem.Entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 系统通知表实体类
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("sys_notification")
public class SysNotificationEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键 UUID
     */
    @TableId(value = "id", type = IdType.ASSIGN_UUID)
    private String id;

    /**
     * 通知类型 (1-系统通知，2-审核通知，3-私信，4-评论通知，5-点赞通知)
     */
    private Integer type;

    /**
     * 接收用户 ID
     */
    private String userId;

    /**
     * 发送用户 ID（系统通知为 null）
     */
    private String senderId;

    /**
     * 标题
     */
    private String title;

    /**
     * 内容
     */
    private String content;

    /**
     * 是否已读 (0-未读，1-已读)
     */
    private Integer isRead;

    /**
     * 业务类型 (如：realname_audit, blog_post, comment)
     */
    private String bizType;

    /**
     * 业务 ID
     */
    private String bizId;

    /**
     * 扩展数据 (JSON 格式)
     */
    private String extraData;

    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 阅读时间
     */
    private LocalDateTime readTime;

    /**
     * 逻辑删除
     */
    @TableLogic
    private Integer deleted;
}
