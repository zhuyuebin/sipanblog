package com.sipanblog.sipanblogsystem.Controller;

import com.sipanblog.sipanblogsystem.DTO.CategoryStatisticsDTO;
import com.sipanblog.sipanblogsystem.DTO.DashboardStatisticsDTO;
import com.sipanblog.sipanblogsystem.DTO.PvTrendDTO;
import com.sipanblog.sipanblogsystem.DTO.ResponseDTO;
import com.sipanblog.sipanblogsystem.Service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 仪表盘 Controller
 */
@RestController
@RequestMapping("/api/admin/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    /**
     * 获取统计数据
     */
    @GetMapping("/statistics")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public ResponseDTO<DashboardStatisticsDTO> getStatistics() {
        DashboardStatisticsDTO statistics = dashboardService.getStatistics();
        return ResponseDTO.success(statistics);
    }

    /**
     * 获取 PV 趋势
     */
    @GetMapping("/pv-trend")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public ResponseDTO<List<PvTrendDTO>> getPvTrend() {
        List<PvTrendDTO> trend = dashboardService.getPvTrend();
        return ResponseDTO.success(trend);
    }

    /**
     * 获取分类统计
     */
    @GetMapping("/category-statistics")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public ResponseDTO<List<CategoryStatisticsDTO>> getCategoryStatistics() {
        List<CategoryStatisticsDTO> statistics = dashboardService.getCategoryStatistics();
        return ResponseDTO.success(statistics);
    }

    /**
     * 获取最新动态
     */
    @GetMapping("/activities")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public ResponseDTO<List<String>> getRecentActivities() {
        List<String> activities = dashboardService.getRecentActivities();
        return ResponseDTO.success(activities);
    }
}
