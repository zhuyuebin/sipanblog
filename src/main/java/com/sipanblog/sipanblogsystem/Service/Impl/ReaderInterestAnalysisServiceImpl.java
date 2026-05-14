package com.sipanblog.sipanblogsystem.Service.Impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sipanblog.sipanblogsystem.Entity.BlogAccessLogEntity;
import com.sipanblog.sipanblogsystem.Entity.BlogPostEntity;
import com.sipanblog.sipanblogsystem.Entity.BlogTagEntity;
import com.sipanblog.sipanblogsystem.Mapper.BlogAccessLogMapper;
import com.sipanblog.sipanblogsystem.Mapper.BlogPostMapper;
import com.sipanblog.sipanblogsystem.Mapper.BlogPostTagRelMapper;
import com.sipanblog.sipanblogsystem.Mapper.BlogTagMapper;
import com.sipanblog.sipanblogsystem.Service.ReaderInterestAnalysisService;
import com.sipanblog.sipanblogsystem.VO.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 读者兴趣分析服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReaderInterestAnalysisServiceImpl implements ReaderInterestAnalysisService {
    
    private final BlogAccessLogMapper blogAccessLogMapper;
    private final BlogPostMapper blogPostMapper;
    private final BlogPostTagRelMapper blogPostTagRelMapper;
    private final BlogTagMapper blogTagMapper;
    
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    
    @Override
    public List<InterestTrendVO> getTagHeatTrend(String startDate, String endDate, Integer topN) {
        log.info("获取标签热度趋势: {} to {}, topN={}", startDate, endDate, topN);
        
        if (topN == null || topN <= 0) {
            topN = 10;
        }
        
        LocalDateTime start = LocalDateTime.parse(startDate + " 00:00:00", 
            java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        LocalDateTime end = LocalDateTime.parse(endDate + " 23:59:59", 
            java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        
        // 1. 先查询这段时间内最热门的topN个标签
        List<Map<String, Object>> topTags = blogAccessLogMapper.selectTopTagsByPeriod(start, end, topN);
        
        if (topTags.isEmpty()) {
            return new ArrayList<>();
        }
        
        // 2. 为每个热门标签生成趋势数据
        List<InterestTrendVO> result = new ArrayList<>();
        
        for (Map<String, Object> tagInfo : topTags) {
            String tagId = (String) tagInfo.get("tag_id");
            String tagName = (String) tagInfo.get("tag_name");
            
            InterestTrendVO trendVO = new InterestTrendVO();
            trendVO.setTagId(tagId);
            trendVO.setTagName(tagName);
            
            // 3. 按天统计该标签的PV和UV
            List<Map<String, Object>> dailyStats = blogAccessLogMapper.selectDailyStatsByTag(
                tagId, start, end);
            
            List<String> dates = new ArrayList<>();
            List<Long> pvList = new ArrayList<>();
            List<Long> uvList = new ArrayList<>();
            
            for (Map<String, Object> stat : dailyStats) {
                dates.add((String) stat.get("access_date"));
                pvList.add(((Number) stat.get("pv")).longValue());
                uvList.add(((Number) stat.get("uv")).longValue());
            }
            
            trendVO.setDates(dates);
            trendVO.setPvList(pvList);
            trendVO.setUvList(uvList);
            
            result.add(trendVO);
        }
        
        return result;
    }
    
    @Override
    public List<InterestMigrationVO> getInterestMigration(String period1Start, String period1End,
                                                           String period2Start, String period2End,
                                                           Integer minUserCount) {
        log.info("获取兴趣迁移数据: {}-{} -> {}-{}", period1Start, period1End, period2Start, period2End);
        
        if (minUserCount == null || minUserCount <= 0) {
            minUserCount = 5; // 默认最小用户数为5
        }
        
        LocalDateTime p1Start = LocalDateTime.parse(period1Start + " 00:00:00", 
            java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        LocalDateTime p1End = LocalDateTime.parse(period1End + " 23:59:59", 
            java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        LocalDateTime p2Start = LocalDateTime.parse(period2Start + " 00:00:00", 
            java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        LocalDateTime p2End = LocalDateTime.parse(period2End + " 23:59:59", 
            java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        
        // 查询用户在两个时间段的标签访问情况
        List<Map<String, Object>> migrationData = blogAccessLogMapper.selectInterestMigration(
            p1Start, p1End, p2Start, p2End, minUserCount);
        
        List<InterestMigrationVO> result = new ArrayList<>();
        
        for (Map<String, Object> data : migrationData) {
            InterestMigrationVO vo = new InterestMigrationVO();
            vo.setSourceTag((String) data.get("source_tag"));
            vo.setTargetTag((String) data.get("target_tag"));
            vo.setUserCount(((Number) data.get("migration_count")).longValue());
            result.add(vo);
        }
        
        return result;
    }
    
    @Override
    public List<TagCorrelationVO> getTagCorrelationMatrix(String startDate, String endDate, Integer topN) {
        log.info("获取标签相关性矩阵: {} to {}, topN={}", startDate, endDate, topN);
        
        if (topN == null || topN <= 0) {
            topN = 15;
        }
        
        LocalDateTime start = LocalDateTime.parse(startDate + " 00:00:00", 
            java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        LocalDateTime end = LocalDateTime.parse(endDate + " 23:59:59", 
            java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        
        // 1. 获取Top N热门标签
        List<Map<String, Object>> topTags = blogAccessLogMapper.selectTopTagsByPeriod(start, end, topN);
        
        if (topTags.isEmpty()) {
            return new ArrayList<>();
        }
        
        List<String> topTagIds = topTags.stream()
            .map(tag -> (String) tag.get("tag_id"))
            .collect(Collectors.toList());
        
        // 2. 计算标签间的共现关系
        List<Map<String, Object>> correlationData = blogAccessLogMapper.selectTagCorrelation(
            topTagIds, start, end);
        
        List<TagCorrelationVO> result = new ArrayList<>();
        
        for (Map<String, Object> data : correlationData) {
            TagCorrelationVO vo = new TagCorrelationVO();
            vo.setTag1((String) data.get("tag1_name"));
            vo.setTag2((String) data.get("tag2_name"));
            vo.setCoOccurrenceCount(((Number) data.get("co_occurrence_count")).longValue());
            
            // 计算相关系数（简化版：共现用户数 / 总用户数的平方根）
            Long totalUsers = ((Number) data.get("total_users")).longValue();
            if (totalUsers > 0) {
                double correlation = ((Number) data.get("co_occurrence_count")).doubleValue() 
                    / Math.sqrt(totalUsers * totalUsers);
                vo.setCorrelationScore(Math.round(correlation * 100.0) / 100.0);
            } else {
                vo.setCorrelationScore(0.0);
            }
            
            result.add(vo);
        }
        
        return result;
    }
    
    @Override
    public InterestDiversityVO getInterestDiversityIndex(String startDate, String endDate) {
        log.info("获取兴趣多样性指数: {} to {}", startDate, endDate);
        
        LocalDateTime start = LocalDateTime.parse(startDate + " 00:00:00", 
            java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        LocalDateTime end = LocalDateTime.parse(endDate + " 23:59:59", 
            java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        
        // 按天统计多样性数据
        List<Map<String, Object>> dailyDiversity = blogAccessLogMapper.selectDailyDiversity(start, end);
        
        InterestDiversityVO vo = new InterestDiversityVO();
        List<String> dates = new ArrayList<>();
        List<Double> avgTagCountList = new ArrayList<>();
        List<Double> diversityIndexList = new ArrayList<>();
        List<Long> totalUsersList = new ArrayList<>();
        
        for (Map<String, Object> data : dailyDiversity) {
            dates.add((String) data.get("access_date"));
            avgTagCountList.add(((Number) data.get("avg_tag_count")).doubleValue());
            diversityIndexList.add(((Number) data.get("diversity_index")).doubleValue());
            totalUsersList.add(((Number) data.get("total_users")).longValue());
        }
        
        vo.setDates(dates);
        vo.setAvgTagCountList(avgTagCountList);
        vo.setDiversityIndexList(diversityIndexList);
        vo.setTotalUsersList(totalUsersList);
        
        return vo;
    }
}
