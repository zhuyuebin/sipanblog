package com.sipanblog.sipanblogsystem.DTO;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * 更新博客文章请求 DTO
 */
@Data
public class BlogPostUpdateRequestDTO {

    /**
     * 文章 ID
     */
    @NotBlank(message = "文章 ID 不能为空")
    private String postId;

    /**
     * 标题
     */
    @Size(max = 200, message = "标题长度不能超过 200 个字符")
    private String title;

    /**
     * 摘要
     */
    @Size(max = 500, message = "摘要长度不能超过 500 个字符")
    private String summary;

    /**
     * 内容（支持 Markdown/HTML）
     */
    private String content;

    /**
     * 封面图片 URL
     */
    private String coverImage;

    /**
     * 标签 ID 列表
     */
    private List<String> tagIds;
    
    /**
     * 标签名列表（用于自动创建标签）
     */
    private List<String> tagNames;

    /**
     * 是否允许评论
     */
    private Integer canComment;

    /**
     * 状态：0-草稿，1-发布，2-下架
     */
    private Integer status;
}
