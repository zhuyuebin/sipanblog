package com.sipanblog.sipanblogsystem.VO;

import lombok.Data;
import java.util.List;

/**
 * 兴趣多样性指数VO
 */
@Data
public class InterestDiversityVO {
    /**
     * 日期列表
     */
    private List<String> dates;
    
    /**
     * 平均标签数（人均访问的不同标签数量）
     */
    private List<Double> avgTagCountList;
    
    /**
     * 多样性指数（基于信息熵计算）
     */
    private List<Double> diversityIndexList;
    
    /**
     * 总用户数
     */
    private List<Long> totalUsersList;
}
