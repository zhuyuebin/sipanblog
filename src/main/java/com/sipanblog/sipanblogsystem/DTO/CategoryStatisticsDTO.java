package com.sipanblog.sipanblogsystem.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 分类统计 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CategoryStatisticsDTO {
    
    /**
     * 分类名称
     */
    private String name;
    
    /**
     * 数量
     */
    private Long value;
}
