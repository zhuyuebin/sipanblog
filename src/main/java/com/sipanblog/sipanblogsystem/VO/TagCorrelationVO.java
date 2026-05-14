package com.sipanblog.sipanblogsystem.VO;

import lombok.Data;

/**
 * 标签相关性VO（热力图数据）
 */
@Data
public class TagCorrelationVO {
    /**
     * 标签1名称
     */
    private String tag1;
    
    /**
     * 标签2名称
     */
    private String tag2;
    
    /**
     * 相关系数 (0-1)
     */
    private Double correlationScore;
    
    /**
     * 共现用户数
     */
    private Long coOccurrenceCount;
}
