package com.sipanblog.sipanblogsystem.Entity;

import com.baomidou.mybatisplus.annotation.*;
import com.sipanblog.sipanblogsystem.Enum.LikeTargetTypeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 点赞记录表实体类
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("blog_like_record")
public class BlogLikeRecordEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键 UUID
     */
    @TableId(value = "id", type = IdType.ASSIGN_UUID)
    private String id;

    /**
     * 用户 ID
     */
    private String userId;

    /**
     * 1-文章，2-评论
     */
    private LikeTargetTypeEnum targetType;

    /**
     * 目标 ID
     */
    private String targetId;

    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 逻辑删除
     */
    @TableLogic
    private Integer deleted;
}
