package com.sipanblog.sipanblogsystem.DTO;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 博客文章响应 DTO
 */
@Data
public class BlogPostResponseDTO {

    /**
     * 文章 ID
     */
    private String id;

    /**
     * 业务编号
     */
    private String postNo;

    /**
     * 作者 ID
     */
    private String userId;

    /**
     * 作者名称
     */
    private String authorName;

    /**
     * 作者头像
     */
    private String authorAvatar;

    /**
     * 标题
     */
    private String title;

    /**
     * 摘要
     */
    private String summary;

    /**
     * 内容
     */
    private String content;

    /**
     * 封面图片
     */
    private String coverImage;

    /**
     * 浏览次数
     */
    private Long viewCount;

    /**
     * 点赞次数
     */
    private Long likeCount;

    /**
     * 评论次数
     */
    private Long commentCount;

    /**
     * 状态：0-草稿，1-发布，2-下架
     */
    private Integer status;

    /**
     * 是否置顶
     */
    private Integer isTop;

    /**
     * 是否允许评论
     */
    private Integer canComment;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 发布时间
     */
    private LocalDateTime publishTime;

    /**
     * 标签列表
     */
    private List<TagInfoDTO> tags;

    /**
     * 热度分数
     */
    private Double hotScore;

    /**
     * 标签信息 DTO
     */
    @Data
   public static class TagInfoDTO {
        private String id;
        private String tagName;
        private String tagCode;
    }
}
