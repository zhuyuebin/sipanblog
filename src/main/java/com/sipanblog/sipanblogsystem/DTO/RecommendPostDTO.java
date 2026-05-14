package com.sipanblog.sipanblogsystem.DTO;

import lombok.Data;

import java.io.Serializable;

/**
 * 推荐文章响应DTO
 */
@Data
public class RecommendPostDTO implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    /**
     * 文章ID
     */
    private String postId;
    
    /**
     * 文章标题
     */
    private String title;
    
    /**
     * 文章摘要
     */
    private String summary;
    
    /**
     * 作者名称
     */
    private String authorName;
    
    /**
     * 作者头像
     */
    private String authorAvatar;
    
    /**
     * 相似度分数 (0-1)
     */
    private Double similarityScore;
    
    /**
     * 推荐理由（匹配的标签）
     */
    private String reason;
    
    /**
     * 浏览量
     */
    private Long viewCount;
    
    /**
     * 点赞数
     */
    private Long likeCount;
    
    /**
     * 评论数
     */
    private Long commentCount;
    
    /**
     * 创建时间
     */
    private String createTime;
}
