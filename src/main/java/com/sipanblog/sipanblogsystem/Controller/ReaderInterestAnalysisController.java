package com.sipanblog.sipanblogsystem.Controller;

import com.sipanblog.sipanblogsystem.DTO.ResponseDTO;
import com.sipanblog.sipanblogsystem.Service.ReaderInterestAnalysisService;
import com.sipanblog.sipanblogsystem.VO.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 读者兴趣分析控制器
 */
@RestController
@RequestMapping("/api/admin/reader-interest")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class ReaderInterestAnalysisController {
    
    private final ReaderInterestAnalysisService readerInterestAnalysisService;
    
    /**
     * 获取标签热度趋势
     */
    @GetMapping("/tag-heat-trend")
    public ResponseDTO<List<InterestTrendVO>> getTagHeatTrend(
            @RequestParam String startDate,
            @RequestParam String endDate,
            @RequestParam(required = false, defaultValue = "10") Integer topN) {
        List<InterestTrendVO> data = readerInterestAnalysisService.getTagHeatTrend(startDate, endDate, topN);
        return ResponseDTO.success(data);
    }
    
    /**
     * 获取用户兴趣迁移数据（桑基图）
     */
    @GetMapping("/migration")
    public ResponseDTO<List<InterestMigrationVO>> getInterestMigration(
            @RequestParam String period1Start,
            @RequestParam String period1End,
            @RequestParam String period2Start,
            @RequestParam String period2End,
            @RequestParam(required = false, defaultValue = "5") Integer minUserCount) {
        List<InterestMigrationVO> data = readerInterestAnalysisService.getInterestMigration(
            period1Start, period1End, period2Start, period2End, minUserCount);
        return ResponseDTO.success(data);
    }
    
    /**
     * 获取标签相关性矩阵（热力图）
     */
    @GetMapping("/correlation")
    public ResponseDTO<List<TagCorrelationVO>> getTagCorrelation(
            @RequestParam String startDate,
            @RequestParam String endDate,
            @RequestParam(required = false, defaultValue = "15") Integer topN) {
        List<TagCorrelationVO> data = readerInterestAnalysisService.getTagCorrelationMatrix(startDate, endDate, topN);
        return ResponseDTO.success(data);
    }
    
    /**
     * 获取用户兴趣多样性指数
     */
    @GetMapping("/diversity")
    public ResponseDTO<InterestDiversityVO> getInterestDiversity(
            @RequestParam String startDate,
            @RequestParam String endDate) {
        InterestDiversityVO data = readerInterestAnalysisService.getInterestDiversityIndex(startDate, endDate);
        return ResponseDTO.success(data);
    }
}
