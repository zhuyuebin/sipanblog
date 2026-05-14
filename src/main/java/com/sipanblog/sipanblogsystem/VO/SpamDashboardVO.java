package com.sipanblog.sipanblogsystem.VO;

import lombok.Data;
import java.util.List;

/**
 * 垃圾评论分析Dashboard数据VO
 */
@Data
public class SpamDashboardVO {
    /**
     * 今日评论总数
     */
    private Long todayCommentCount;
    
    /**
     * 今日评论变化率（较昨日）
     */
    private Double todayCommentChangeRate;
    
    /**
     * 今日垃圾评论数
     */
    private Long todaySpamCount;
    
    /**
     * 今日垃圾评论率
     */
    private Double todaySpamRate;
    
    /**
     * 垃圾率变化
     */
    private Double spamRateChange;
    
    /**
     * 待审核评论数
     */
    private Long pendingReviewCount;
    
    /**
     * 待审核变化数
     */
    private Long pendingReviewChange;
    
    /**
     * 识别准确率
     */
    private Double accuracyRate;
    
    /**
     * 准确率变化
     */
    private Double accuracyChange;
    
    /**
     * 近7天统计数据
     */
    private List<DailyStatVO> last7DaysStats;
}
