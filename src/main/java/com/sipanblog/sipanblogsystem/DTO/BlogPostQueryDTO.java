package com.sipanblog.sipanblogsystem.DTO;

import lombok.Data;

/**
 * 博客文章查询参数 DTO
 */
@Data
public class BlogPostQueryDTO {

    /**
     * 当前页码
     */
    private Integer pageNum = 1;

    /**
     * 每页大小
     */
    private Integer pageSize = 10;

    /**
     * 标题关键词（模糊查询）
     */
    private String titleKeyword;

    /**
     * 作者 ID
     */
    private String userId;

    /**
     * 状态：0-草稿，1-发布，2-下架
     */
    private Integer status;

    /**
     * 标签 ID
     */
    private String tagId;

    /**
     * 排序字段
     */
    private String orderBy = "create_time";

    /**
     * 排序方式：asc, desc
     */
    private String order= "desc";
}
