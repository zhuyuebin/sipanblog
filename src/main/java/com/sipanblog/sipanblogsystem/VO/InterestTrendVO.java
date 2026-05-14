package com.sipanblog.sipanblogsystem.VO;

import lombok.Data;
import java.util.List;

/**
 * 标签热度趋势VO
 */
@Data
public class InterestTrendVO {
    /**
     * 标签名称
     */
    private String tagName;
    
    /**
     * 标签ID
     */
    private String tagId;
    
    /**
     * 日期列表
     */
    private List<String> dates;
    
    /**
     * PV数据（访问量）
     */
    private List<Long> pvList;
    
    /**
     * UV数据（独立访客数）
     */
    private List<Long> uvList;
}
