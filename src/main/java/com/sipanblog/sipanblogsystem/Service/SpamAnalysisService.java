package com.sipanblog.sipanblogsystem.Service;

import com.sipanblog.sipanblogsystem.VO.*;

import java.util.List;
import java.util.Map;

/**
 * 垃圾评论分析服务接口
 */
public interface SpamAnalysisService {
    
    /**
     * 获取Dashboard概览数据
     */
    SpamDashboardVO getDashboardData(String dateRange);
    
    /**
     * 获取风险趋势数据
     */
    Map<String, Object> getRiskTrend(String startDate, String endDate, String granularity);
    
    /**
     * 获取高风险用户列表
     */
    List<UserRiskVO> getHighRiskUsers(Integer limit);
    
    /**
     * 获取敏感词统计
     */
    List<WordStatVO> getSensitiveWords(Integer topN);
    
    /**
     * 获取单条评论详细风险分析
     */
    CommentAnalysisVO analyzeComment(String commentId);
    
    /**
     * 获取热力图数据
     */
    HeatmapVO getHeatmapData(String startDate, String endDate);
    
    /**
     * 获取垃圾评论类型分布
     */
    Map<String, Object> getTypeDistribution(String startDate, String endDate);
    
    /**
     * 获取实时评论分析列表
     */
    Map<String, Object> getRealtimeComments(Integer pageNum, Integer pageSize, String riskLevel);
}
