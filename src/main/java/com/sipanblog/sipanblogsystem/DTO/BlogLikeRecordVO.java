package com.sipanblog.sipanblogsystem.DTO;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 点赞记录 VO（用于后端管理页面展示）
 */
@Data
public class BlogLikeRecordVO {

    /**
     * 点赞记录 ID
     */
    private String id;

    /**
     * 用户 ID
     */
    private String userId;

    /**
     * 用户名
     */
    private String username;

    /**
     * 用户昵称
     */
    private String nickname;

    /**
     * 目标类型（1-文章，2-评论）
     */
    private Integer targetType;

    /**
     * 目标类型描述
     */
    private String targetTypeDesc;

    /**
     * 目标 ID（文章 ID 或评论 ID）
     */
    private String targetId;

    /**
     * 文章标题（如果目标是文章）
     */
    private String postTitle;

    /**
     * 评论内容（如果目标是评论）
     */
    private String commentContent;

    /**
     * 点赞时间
     */
    private LocalDateTime createTime;
}
