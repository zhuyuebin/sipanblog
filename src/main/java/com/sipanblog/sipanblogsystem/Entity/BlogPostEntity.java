package com.sipanblog.sipanblogsystem.Entity;

import com.baomidou.mybatisplus.annotation.*;
import com.sipanblog.sipanblogsystem.Enum.CommentPermissionEnum;
import com.sipanblog.sipanblogsystem.Enum.PostStatusEnum;
import com.sipanblog.sipanblogsystem.Enum.TopStatusEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 博客文章表实体类
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("blog_post")
public class BlogPostEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键 UUID
     */
    @TableId(value = "id", type = IdType.ASSIGN_UUID)
    private String id;

    /**
     * 业务编号 (Java 生成)
     */
    private String postNo;

    /**
     * 作者 ID (关联 sys_auth_index.id)
     */
    private String userId;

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
     * 0-草稿，1-发布，2-下架
     */
    private PostStatusEnum status;

    /**
     * 是否置顶
     */
    private TopStatusEnum isTop;

    /**
     * 是否允许评论
     */
    private CommentPermissionEnum canComment;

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
     * 发布时间
     */
    private LocalDateTime publishTime;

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
