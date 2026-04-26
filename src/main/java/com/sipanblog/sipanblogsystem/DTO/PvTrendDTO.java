package com.sipanblog.sipanblogsystem.DTO;

import lombok.Data;

import java.util.List;

/**
 * 访问趋势数据 DTO
 */
@Data
public class PvTrendDTO {
    
    /**
     * 日期
     */
    private String date;
    
    /**
     * PV 数量（访问次数）
     */
    private Long pvCount;
    
    /**
     * UV 数量（独立访客数）
     */
    private Long uvCount;
    
    public PvTrendDTO(String date, Long pvCount, Long uvCount) {
        this.date = date;
        this.pvCount = pvCount;
        this.uvCount = uvCount != null ? uvCount : 0L;
    }
}
