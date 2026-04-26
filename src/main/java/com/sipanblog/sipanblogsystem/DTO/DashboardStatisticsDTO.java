package com.sipanblog.sipanblogsystem.DTO;

import lombok.Data;

/**
 * 仪表盘统计数据 DTO
 */
@Data
public class DashboardStatisticsDTO {

    /**
     * 用户总数
     */
    private Long userCount = 0L;

    /**
     * 文章总数
     */
    private Long postCount = 0L;

    /**
     * 评论总数
     */
    private Long commentCount = 0L;

    /**
     * 今日 PV（访问次数）
     */
    private Long todayPv = 0L;
    
    /**
     * 今日 UV（独立访客数）
     */
    private Long todayUv = 0L;

    /**
     * 待审核文章数
     */
    private Long pendingPostCount = 0L;

    /**
     * 待审核评论数
     */
    private Long pendingCommentCount = 0L;

    /**
     * 待审核实名认证数
     */
    private Long pendingRealnameCount = 0L;
    
    /**
     * 待审核举报数
     */
    private Long pendingReportCount = 0L;
    
    /**
     * 图片资源总数
     */
    private Long imageCount = 0L;
    
    /**
     * 图片总占用空间（MB）
     */
    private Double imageSizeMB = 0.0;
    
    /**
     * 附件资源总数
     */
    private Long attachmentCount = 0L;
    
    /**
     * 附件总占用空间（MB）
     */
    private Double attachmentSizeMB = 0.0;
    
    /**
     * 今日点赞数
     */
    private Long todayLikeCount = 0L;
}
