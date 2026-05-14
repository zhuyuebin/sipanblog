package com.sipanblog.sipanblogsystem.VO;

import lombok.Data;
import java.util.List;

/**
 * 评论风险分析详情VO
 */
@Data
public class CommentAnalysisVO {
    /**
     * 评论ID
     */
    private String commentId;
    
    /**
     * 评论内容
     */
    private String content;
    
    /**
     * 评论者用户名
     */
    private String username;
    
    /**
     * 综合风险评分 (0-100)
     */
    private Double totalRiskScore;
    
    /**
     * 文本风险维度
     */
    private RiskDimensionVO textRisk;
    
    /**
     * 行为风险维度
     */
    private RiskDimensionVO behaviorRisk;
    
    /**
     * 时间风险维度
     */
    private RiskDimensionVO timeRisk;
    
    /**
     * 社交风险维度
     */
    private RiskDimensionVO socialRisk;
    
    /**
     * 建议操作: AUTO_PASS, MANUAL_REVIEW, AUTO_BLOCK
     */
    private String suggestedAction;
    
    /**
     * 风险因素列表
     */
    private List<String> riskFactors;
    
    /**
     * 创建时间
     */
    private String createTime;
}
