package com.sipanblog.sipanblogsystem.Entity;

import com.baomidou.mybatisplus.annotation.*;
import com.sipanblog.sipanblogsystem.Enum.CommentStatusEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 博客评论表实体类
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("blog_comment")
public class BlogCommentEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键 UUID
     */
    @TableId(value = "id", type = IdType.ASSIGN_UUID)
    private String id;

    /**
     * 评论编号
     */
    private String commentNo;

    /**
     * 文章 ID
     */
    private String postId;

    /**
     * 评论者 ID (全局用户 ID)
     */
    private String userId;

    /**
     * 父评论 ID
     */
    private String parentId;

    /**
     * 回复的用户 ID
     */
    private String replyUserId;

    /**
     * 内容
     */
    private String content;

    /**
     * 点赞次数
     */
    private Long likeCount;

    /**
     * 0-审核中，1-显示，2-隐藏
     */
    private CommentStatusEnum status;

    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /**
     * 逻辑删除
     */
    @TableLogic
    private Integer deleted;

    /**
     * 版本号
     */
    @Version
    private Integer version;
}
