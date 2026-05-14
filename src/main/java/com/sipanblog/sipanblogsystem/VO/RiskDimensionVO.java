package com.sipanblog.sipanblogsystem.VO;

import lombok.Data;
import java.util.List;

/**
 * 风险维度VO
 */
@Data
public class RiskDimensionVO {
    /**
     * 风险评分 (0-100)
     */
    private Double score;
    
    /**
     * 风险等级: LOW, MEDIUM, HIGH, CRITICAL
     */
    private String level;
    
    /**
     * 风险因素详情列表
     */
    private List<RiskFactorDetail> factors;
}
