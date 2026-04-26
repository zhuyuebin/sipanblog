package com.sipanblog.sipanblogsystem.Entity;

import com.baomidou.mybatisplus.annotation.*;
import com.sipanblog.sipanblogsystem.Enum.AuditResultEnum;
import com.sipanblog.sipanblogsystem.Enum.ReportStatusEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 博客评论举报表
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("blog_comment_report")
public class BlogCommentReportEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键 UUID
     */
    @TableId(value = "id", type = IdType.ASSIGN_UUID)
    private String id;

    /**
     * 评论 ID
     */
    private String commentId;

    /**
     * 举报人 ID
     */
    private String reporterId;

    /**
     * 被举报评论的作者 ID
     */
    private String commentAuthorId;

    /**
     * 举报原因
     */
    private String reason;

    /**
     * 举报状态：0-待审核，1-已处理，2-已忽略
     */
    private ReportStatusEnum status;

    /**
     * 审核结果：0-待处理，1-举报成立，2-举报不成立
     */
    private AuditResultEnum auditResult;

    /**
     * 审核人 ID
     */
    private String auditorId;

    /**
     * 审核时间
     */
    private LocalDateTime auditTime;

    /**
     * 审核备注
     */
    private String auditRemark;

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
