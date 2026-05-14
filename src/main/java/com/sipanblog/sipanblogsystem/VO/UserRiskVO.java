package com.sipanblog.sipanblogsystem.VO;

import lombok.Data;

/**
 * 用户风险VO
 */
@Data
public class UserRiskVO {
    /**
     * 用户ID
     */
    private String userId;
    
    /**
     * 用户名
     */
    private String username;
    
    /**
     * 风险评分
     */
    private Double riskScore;
    
    /**
     * 评论总数
     */
    private Long totalComments;
    
    /**
     * 被举报次数
     */
    private Long reportCount;
    
    /**
     * 垃圾评论数
     */
    private Long spamCount;
}
