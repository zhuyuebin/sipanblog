package com.sipanblog.sipanblogsystem.Controller;

import com.sipanblog.sipanblogsystem.DTO.ResponseDTO;
import com.sipanblog.sipanblogsystem.Service.SpamAnalysisService;
import com.sipanblog.sipanblogsystem.VO.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 垃圾评论分析控制器
 */
@RestController
@RequestMapping("/api/admin/spam-analysis")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class SpamAnalysisController {
    
    private final SpamAnalysisService spamAnalysisService;
    
    /**
     * 获取Dashboard概览数据
     */
    @GetMapping("/dashboard")
    public ResponseDTO<SpamDashboardVO> getDashboardData(
            @RequestParam(required = false) String dateRange) {
        SpamDashboardVO data = spamAnalysisService.getDashboardData(dateRange);
        return ResponseDTO.success(data);
    }
    
    /**
     * 获取风险趋势数据
     */
    @GetMapping("/trend")
    public ResponseDTO<Map<String, Object>> getRiskTrend(
            @RequestParam String startDate,
            @RequestParam String endDate,
            @RequestParam(required = false, defaultValue = "day") String granularity) {
        Map<String, Object> data = spamAnalysisService.getRiskTrend(startDate, endDate, granularity);
        return ResponseDTO.success(data);
    }
    
    /**
     * 获取高风险用户列表
     */
    @GetMapping("/high-risk-users")
    public ResponseDTO<List<UserRiskVO>> getHighRiskUsers(
            @RequestParam(required = false, defaultValue = "10") Integer limit) {
        List<UserRiskVO> data = spamAnalysisService.getHighRiskUsers(limit);
        return ResponseDTO.success(data);
    }
    
    /**
     * 获取敏感词统计
     */
    @GetMapping("/sensitive-words")
    public ResponseDTO<List<WordStatVO>> getSensitiveWords(
            @RequestParam(required = false, defaultValue = "50") Integer topN) {
        List<WordStatVO> data = spamAnalysisService.getSensitiveWords(topN);
        return ResponseDTO.success(data);
    }
    
    /**
     * 获取单条评论详细风险分析
     */
    @GetMapping("/comment/{commentId}/analysis")
    public ResponseDTO<CommentAnalysisVO> getCommentAnalysis(
            @PathVariable String commentId) {
        CommentAnalysisVO data = spamAnalysisService.analyzeComment(commentId);
        return ResponseDTO.success(data);
    }
    
    /**
     * 获取热力图数据
     */
    @GetMapping("/heatmap")
    public ResponseDTO<HeatmapVO> getSpamHeatmap(
            @RequestParam String startDate,
            @RequestParam String endDate) {
        HeatmapVO data = spamAnalysisService.getHeatmapData(startDate, endDate);
        return ResponseDTO.success(data);
    }
    
    /**
     * 获取垃圾评论类型分布
     */
    @GetMapping("/type-distribution")
    public ResponseDTO<Map<String, Object>> getTypeDistribution(
            @RequestParam String startDate,
            @RequestParam String endDate) {
        Map<String, Object> data = spamAnalysisService.getTypeDistribution(startDate, endDate);
        return ResponseDTO.success(data);
    }
    
    /**
     * 获取实时评论分析列表
     */
    @GetMapping("/realtime-comments")
    public ResponseDTO<Map<String, Object>> getRealtimeComments(
            @RequestParam(required = false, defaultValue = "1") Integer pageNum,
            @RequestParam(required = false, defaultValue = "20") Integer pageSize,
            @RequestParam(required = false) String riskLevel) {
        Map<String, Object> data = spamAnalysisService.getRealtimeComments(pageNum, pageSize, riskLevel);
        return ResponseDTO.success(data);
    }
}
