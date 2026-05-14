package com.sipanblog.sipanblogsystem.VO;

import lombok.Data;

/**
 * 每日统计数据VO
 */
@Data
public class DailyStatVO {
    /**
     * 日期
     */
    private String date;
    
    /**
     * 总评论数
     */
    private Long totalComments;
    
    /**
     * 垃圾评论数
     */
    private Long spamComments;
    
    /**
     * 垃圾率
     */
    private Double spamRate;
    
    /**
     * 已审核数量
     */
    private Long reviewedCount;
}
