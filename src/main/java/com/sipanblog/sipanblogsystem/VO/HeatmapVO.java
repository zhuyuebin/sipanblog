package com.sipanblog.sipanblogsystem.VO;

import lombok.Data;
import java.util.List;

/**
 * 热力图数据VO
 */
@Data
public class HeatmapVO {
    /**
     * 热力图数据 [[hour, dayOfWeek, value], ...]
     */
    private List<List<Object>> data;
    
    /**
     * 最小值
     */
    private String min;
    
    /**
     * 最大值
     */
    private String max;
}
