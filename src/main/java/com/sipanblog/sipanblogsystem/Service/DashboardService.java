package com.sipanblog.sipanblogsystem.Service;

import com.sipanblog.sipanblogsystem.DTO.CategoryStatisticsDTO;
import com.sipanblog.sipanblogsystem.DTO.DashboardStatisticsDTO;
import com.sipanblog.sipanblogsystem.DTO.PvTrendDTO;

import java.util.List;

/**
 * 仪表盘 Service
 */
public interface DashboardService {

    /**
     * 获取统计数据
     * @return 统计数据
     */
    DashboardStatisticsDTO getStatistics();

    /**
     * 获取最近 7 日 PV 趋势
     * @return PV 趋势列表
     */
    List<PvTrendDTO> getPvTrend();

    /**
     * 获取文章分类统计
     * @return 分类统计列表
     */
    List<CategoryStatisticsDTO> getCategoryStatistics();

    /**
     * 获取最新动态
     * @return 动态列表
     */
    List<String> getRecentActivities();
}
