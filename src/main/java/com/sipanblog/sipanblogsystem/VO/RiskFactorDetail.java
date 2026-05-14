package com.sipanblog.sipanblogsystem.VO;

import lombok.Data;

/**
 * 风险因素详情VO
 */
@Data
public class RiskFactorDetail {
    /**
     * 因素名称
     */
    private String name;
    
    /**
     * 因素描述
     */
    private String description;
    
    /**
     * 权重
     */
    private Double weight;
    
    /**
     * 得分
     */
    private Double score;
}
