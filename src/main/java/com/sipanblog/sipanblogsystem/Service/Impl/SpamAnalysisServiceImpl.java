package com.sipanblog.sipanblogsystem.Service.Impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sipanblog.sipanblogsystem.Entity.BlogCommentEntity;
import com.sipanblog.sipanblogsystem.Entity.BlogCommentReportEntity;
import com.sipanblog.sipanblogsystem.Entity.SysAuthIndexEntity;
import com.sipanblog.sipanblogsystem.Enum.CommentStatusEnum;
import com.sipanblog.sipanblogsystem.Mapper.BlogCommentMapper;
import com.sipanblog.sipanblogsystem.Mapper.BlogCommentReportMapper;
import com.sipanblog.sipanblogsystem.Mapper.SysAuthIndexMapper;
import com.sipanblog.sipanblogsystem.Service.SpamAnalysisService;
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
 * 垃圾评论分析服务实现类
 * 
 * 注意：所有垃圾评论的判断都统一使用风险评分系统
 * - 风险评分 >= 40：视为垃圾评论（中风险及以上）
 * - 风险评分 < 40：视为正常评论（低风险）
 * 
 * 风险评分基于四个维度：
 * 1. 文本风险（55%权重）：敏感词、广告特征、链接等（核心维度）
 * 2. 行为风险（15%权重）：用户历史被举报次数（降低权重防止恶意举报影响）
 * 3. 时间风险（20%权重）：发布时间是否在异常时段
 * 4. 社交风险（10%权重）：社交网络关联度（当前为固定值）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SpamAnalysisServiceImpl implements SpamAnalysisService {
    
    private final BlogCommentMapper blogCommentMapper;
    private final BlogCommentReportMapper blogCommentReportMapper;
    private final SysAuthIndexMapper sysAuthIndexMapper;
    private final com.sipanblog.sipanblogsystem.Service.SensitiveWordService sensitiveWordService;

    @Override
    public SpamDashboardVO getDashboardData(String dateRange) {
        SpamDashboardVO vo = new SpamDashboardVO();
        
        // 今日统计
        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        LocalDateTime endOfDay = startOfDay.plusDays(1);
        
        // 今日评论总数
        LambdaQueryWrapper<BlogCommentEntity> todayQuery = new LambdaQueryWrapper<>();
        todayQuery.ge(BlogCommentEntity::getCreateTime, startOfDay)
                 .lt(BlogCommentEntity::getCreateTime, endOfDay)
                 .eq(BlogCommentEntity::getDeleted, 0);
        List<BlogCommentEntity> todayComments = blogCommentMapper.selectList(todayQuery);
        Long todayCount = (long) todayComments.size();
        vo.setTodayCommentCount(todayCount);
        
        // 昨日评论总数（用于计算变化率）
        LocalDateTime startOfYesterday = startOfDay.minusDays(1);
        LambdaQueryWrapper<BlogCommentEntity> yesterdayQuery = new LambdaQueryWrapper<>();
        yesterdayQuery.ge(BlogCommentEntity::getCreateTime, startOfYesterday)
                     .lt(BlogCommentEntity::getCreateTime, startOfDay)
                     .eq(BlogCommentEntity::getDeleted, 0);
        List<BlogCommentEntity> yesterdayComments = blogCommentMapper.selectList(yesterdayQuery);
        Long yesterdayCount = (long) yesterdayComments.size();
        
        if (yesterdayCount > 0) {
            double changeRate = ((todayCount - yesterdayCount) * 100.0) / yesterdayCount;
            vo.setTodayCommentChangeRate(Math.round(changeRate * 10.0) / 10.0);
        } else {
            vo.setTodayCommentChangeRate(0.0);
        }
        
        // 今日垃圾评论数（使用风险评分系统：riskScore >= 40 视为垃圾评论）
        long spamCount = 0;
        for (BlogCommentEntity comment : todayComments) {
            double textRisk = calculateTextRisk(comment.getContent());
            double behaviorRisk = calculateBehaviorRisk(comment.getUserId());
            double timeRisk = calculateTimeRisk(comment.getCreateTime());
            double socialRisk = 20.0; // 简化社交风险
            double riskScore = calculateDynamicWeightedRisk(textRisk, behaviorRisk, timeRisk, socialRisk);
            if (riskScore >= 40) {
                spamCount++;
            }
        }
        vo.setTodaySpamCount(spamCount);
        
        // 垃圾率
        if (todayCount > 0) {
            double spamRate = (spamCount * 100.0) / todayCount;
            vo.setTodaySpamRate(Math.round(spamRate * 10.0) / 10.0);
        } else {
            vo.setTodaySpamRate(0.0);
        }
        
        // 待审核评论数
        LambdaQueryWrapper<BlogCommentEntity> pendingQuery = new LambdaQueryWrapper<>();
        pendingQuery.eq(BlogCommentEntity::getStatus, CommentStatusEnum.PENDING)
                   .eq(BlogCommentEntity::getDeleted, 0);
        Long pendingCount = blogCommentMapper.selectCount(pendingQuery);
        vo.setPendingReviewCount(pendingCount);
        
        // 待审核评论变化数（对比昨日）
        LambdaQueryWrapper<BlogCommentEntity> yesterdayPendingQuery = new LambdaQueryWrapper<>();
        yesterdayPendingQuery.eq(BlogCommentEntity::getStatus, CommentStatusEnum.PENDING)
                            .lt(BlogCommentEntity::getCreateTime, startOfDay)
                            .eq(BlogCommentEntity::getDeleted, 0);
        Long yesterdayPendingCount = blogCommentMapper.selectCount(yesterdayPendingQuery);
        vo.setPendingReviewChange(pendingCount - yesterdayPendingCount);
        
        // 垃圾率变化（今日垃圾率 - 昨日垃圾率）
        // 昨日垃圾评论数（使用风险评分系统）
        long yesterdaySpamCount = 0;
        for (BlogCommentEntity comment : yesterdayComments) {
            double textRisk = calculateTextRisk(comment.getContent());
            double behaviorRisk = calculateBehaviorRisk(comment.getUserId());
            double timeRisk = calculateTimeRisk(comment.getCreateTime());
            double socialRisk = 20.0; // 简化社交风险
            double riskScore = calculateDynamicWeightedRisk(textRisk, behaviorRisk, timeRisk, socialRisk);
            if (riskScore >= 40) {
                yesterdaySpamCount++;
            }
        }
        
        double yesterdaySpamRate = 0.0;
        if (yesterdayCount > 0) {
            yesterdaySpamRate = (yesterdaySpamCount * 100.0) / yesterdayCount;
        }
        
        double todaySpamRate = 0.0;
        if (todayCount > 0) {
            todaySpamRate = (spamCount * 100.0) / todayCount;
        }
        
        vo.setSpamRateChange(Math.round((todaySpamRate - yesterdaySpamRate) * 10.0) / 10.0);
        
        // 识别准确率计算
        // 准确率 = (举报成立且已处理的举报数) / (总举报数) * 100%
        // 这里使用举报审核的准确率作为识别准确率的参考
        LambdaQueryWrapper<BlogCommentReportEntity> totalReportQuery = new LambdaQueryWrapper<>();
        totalReportQuery.eq(BlogCommentReportEntity::getDeleted, 0)
                       .isNotNull(BlogCommentReportEntity::getAuditResult); // 已审核的举报
        Long totalAuditedReports = blogCommentReportMapper.selectCount(totalReportQuery);
        
        // 举报成立的举报数（auditResult = 1 表示举报成立）
        LambdaQueryWrapper<BlogCommentReportEntity> validReportQuery = new LambdaQueryWrapper<>();
        validReportQuery.eq(BlogCommentReportEntity::getDeleted, 0)
                       .eq(BlogCommentReportEntity::getAuditResult, 1); // 1-举报成立
        Long validReports = blogCommentReportMapper.selectCount(validReportQuery);
        
        double accuracyRate = 0.0;
        if (totalAuditedReports > 0) {
            accuracyRate = (validReports * 100.0) / totalAuditedReports;
            vo.setAccuracyRate(Math.round(accuracyRate * 10.0) / 10.0);
        } else {
            // 如果没有审核记录，使用默认值
            vo.setAccuracyRate(0.0);
        }
        
        // 准确率变化（对比上周同期的准确率）
        LocalDateTime startOfLastWeek = startOfDay.minusWeeks(1);
        
        // 上周已审核的举报数
        LambdaQueryWrapper<BlogCommentReportEntity> lastWeekTotalQuery = new LambdaQueryWrapper<>();
        lastWeekTotalQuery.ge(BlogCommentReportEntity::getCreateTime, startOfLastWeek)
                         .lt(BlogCommentReportEntity::getCreateTime, startOfDay)
                         .eq(BlogCommentReportEntity::getDeleted, 0)
                         .isNotNull(BlogCommentReportEntity::getAuditResult);
        Long lastWeekTotalAudited = blogCommentReportMapper.selectCount(lastWeekTotalQuery);
        
        // 上周举报成立的举报数
        LambdaQueryWrapper<BlogCommentReportEntity> lastWeekValidQuery = new LambdaQueryWrapper<>();
        lastWeekValidQuery.ge(BlogCommentReportEntity::getCreateTime, startOfLastWeek)
                         .lt(BlogCommentReportEntity::getCreateTime, startOfDay)
                         .eq(BlogCommentReportEntity::getDeleted, 0)
                         .eq(BlogCommentReportEntity::getAuditResult, 1);
        Long lastWeekValidReports = blogCommentReportMapper.selectCount(lastWeekValidQuery);
        
        double lastWeekAccuracy = 0.0;
        if (lastWeekTotalAudited > 0) {
            lastWeekAccuracy = (lastWeekValidReports * 100.0) / lastWeekTotalAudited;
        }
        
        vo.setAccuracyChange(Math.round((accuracyRate - lastWeekAccuracy) * 10.0) / 10.0);
        
        // 近7天统计
        List<DailyStatVO> last7DaysStats = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate date = LocalDate.now().minusDays(i);
            DailyStatVO dailyStat = new DailyStatVO();
            dailyStat.setDate(date.format(DateTimeFormatter.ofPattern("MM-dd")));
            
            LocalDateTime dayStart = date.atStartOfDay();
            LocalDateTime dayEnd = dayStart.plusDays(1);
            
            // 查询当天评论总数
            LambdaQueryWrapper<BlogCommentEntity> dayQuery = new LambdaQueryWrapper<>();
            dayQuery.ge(BlogCommentEntity::getCreateTime, dayStart)
                   .lt(BlogCommentEntity::getCreateTime, dayEnd)
                   .eq(BlogCommentEntity::getDeleted, 0);
            List<BlogCommentEntity> dayComments = blogCommentMapper.selectList(dayQuery);
            Long dayTotal = (long) dayComments.size();
            dailyStat.setTotalComments(dayTotal);
            
            // 查询当天垃圾评论数（使用风险评分系统：riskScore >= 40 视为垃圾评论）
            long daySpamCount = 0;
            for (BlogCommentEntity comment : dayComments) {
                double textRisk = calculateTextRisk(comment.getContent());
                double behaviorRisk = calculateBehaviorRisk(comment.getUserId());
                double timeRisk = calculateTimeRisk(comment.getCreateTime());
                double socialRisk = 20.0; // 简化社交风险
                double riskScore = calculateDynamicWeightedRisk(textRisk, behaviorRisk, timeRisk, socialRisk);
                if (riskScore >= 40) {
                    daySpamCount++;
                }
            }
            dailyStat.setSpamComments(daySpamCount);
            
            // 计算垃圾率
            if (dayTotal > 0) {
                double spamRate = (daySpamCount * 100.0) / dayTotal;
                dailyStat.setSpamRate(Math.round(spamRate * 10.0) / 10.0);
            } else {
                dailyStat.setSpamRate(0.0);
            }
            
            // 已审核评论数 = 总数 - 待审核数
            LambdaQueryWrapper<BlogCommentEntity> pendingDayQuery = new LambdaQueryWrapper<>();
            pendingDayQuery.ge(BlogCommentEntity::getCreateTime, dayStart)
                          .lt(BlogCommentEntity::getCreateTime, dayEnd)
                          .eq(BlogCommentEntity::getStatus, CommentStatusEnum.PENDING)
                          .eq(BlogCommentEntity::getDeleted, 0);
            Long dayPendingCount = blogCommentMapper.selectCount(pendingDayQuery);
            dailyStat.setReviewedCount(dayTotal - dayPendingCount);
            
            last7DaysStats.add(dailyStat);
        }
        vo.setLast7DaysStats(last7DaysStats);
        
        return vo;
    }

    @Override
    public Map<String, Object> getRiskTrend(String startDate, String endDate, String granularity) {
        Map<String, Object> result = new HashMap<>();
        
        List<String> dates = new ArrayList<>();
        List<Long> totalComments = new ArrayList<>();
        List<Double> spamRates = new ArrayList<>();
        
        LocalDate start = LocalDate.parse(startDate);
        LocalDate end = LocalDate.parse(endDate);
        
        // 遍历日期范围，查询每天的实际数据
        while (!start.isAfter(end)) {
            dates.add(start.format(DateTimeFormatter.ofPattern("MM-dd")));
            
            LocalDateTime dayStart = start.atStartOfDay();
            LocalDateTime dayEnd = dayStart.plusDays(1);
            
            // 查询当天评论总数
            LambdaQueryWrapper<BlogCommentEntity> dayQuery = new LambdaQueryWrapper<>();
            dayQuery.ge(BlogCommentEntity::getCreateTime, dayStart)
                   .lt(BlogCommentEntity::getCreateTime, dayEnd)
                   .eq(BlogCommentEntity::getDeleted, 0);
            List<BlogCommentEntity> dayComments = blogCommentMapper.selectList(dayQuery);
            Long dayTotal = (long) dayComments.size();
            totalComments.add(dayTotal);
            
            // 查询当天垃圾评论数（使用风险评分系统：riskScore >= 40 视为垃圾评论）
            long daySpamCount = 0;
            for (BlogCommentEntity comment : dayComments) {
                double textRisk = calculateTextRisk(comment.getContent());
                double behaviorRisk = calculateBehaviorRisk(comment.getUserId());
                double timeRisk = calculateTimeRisk(comment.getCreateTime());
                double socialRisk = 20.0; // 简化社交风险
                double riskScore = calculateDynamicWeightedRisk(textRisk, behaviorRisk, timeRisk, socialRisk);
                if (riskScore >= 40) {
                    daySpamCount++;
                }
            }
            
            // 计算垃圾率
            if (dayTotal > 0) {
                double spamRate = (daySpamCount * 100.0) / dayTotal;
                spamRates.add(Math.round(spamRate * 10.0) / 10.0);
            } else {
                spamRates.add(0.0);
            }
            
            start = start.plusDays(1);
        }
        
        result.put("dates", dates);
        result.put("totalComments", totalComments);
        result.put("spamRates", spamRates);
        
        return result;
    }

    @Override
    public List<UserRiskVO> getHighRiskUsers(Integer limit) {
        List<UserRiskVO> result = new ArrayList<>();
        
        // 查询所有有评论的用户ID
        LambdaQueryWrapper<BlogCommentEntity> commentQuery = new LambdaQueryWrapper<>();
        commentQuery.select(BlogCommentEntity::getUserId)
                   .groupBy(BlogCommentEntity::getUserId);
        List<BlogCommentEntity> comments = blogCommentMapper.selectList(commentQuery);
        
        // 统计每个用户的垃圾评论数（使用风险评分系统）
        Map<String, Long> userSpamCountMap = new HashMap<>();
        Map<String, Long> userTotalCommentMap = new HashMap<>();
        
        for (BlogCommentEntity comment : comments) {
            String userId = comment.getUserId();
            if (userId != null) {
                // 计算该评论的风险评分
                double textRisk = calculateTextRisk(comment.getContent());
                double behaviorRisk = calculateBehaviorRisk(userId);
                double timeRisk = calculateTimeRisk(comment.getCreateTime());
                double socialRisk = 20.0; // 简化社交风险
                double riskScore = calculateDynamicWeightedRisk(textRisk, behaviorRisk, timeRisk, socialRisk);
                
                // 统计总评论数
                userTotalCommentMap.merge(userId, 1L, Long::sum);
                
                // 如果风险评分 >= 40，视为垃圾评论
                if (riskScore >= 40) {
                    userSpamCountMap.merge(userId, 1L, Long::sum);
                }
            }
        }
        
        // 按垃圾评论数排序，取前limit个用户
        List<Map.Entry<String, Long>> sortedUsers = userSpamCountMap.entrySet().stream()
            .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
            .limit(limit)
            .collect(Collectors.toList());
        
        // 构建用户风险VO列表
        for (Map.Entry<String, Long> entry : sortedUsers) {
            String userId = entry.getKey();
            Long spamCount = entry.getValue();
            
            UserRiskVO userRisk = new UserRiskVO();
            userRisk.setUserId(userId);
            
            // 获取用户名
            SysAuthIndexEntity user = sysAuthIndexMapper.selectById(userId);
            userRisk.setUsername(user != null ? user.getUsername() : "未知用户");
            
            // 查询该用户的总评论数
            Long totalComments = userTotalCommentMap.getOrDefault(userId, 0L);
            userRisk.setTotalComments(totalComments);
            
            // 设置举报次数（保留用于展示，但不再作为主要判断依据）
            LambdaQueryWrapper<BlogCommentReportEntity> reportQuery = new LambdaQueryWrapper<>();
            reportQuery.eq(BlogCommentReportEntity::getCommentAuthorId, userId)
                     .eq(BlogCommentReportEntity::getDeleted, 0);
            Long reportCount = blogCommentReportMapper.selectCount(reportQuery);
            userRisk.setReportCount(reportCount);
            
            // 设置垃圾评论数
            userRisk.setSpamCount(spamCount);
            
            // 计算风险评分（基于垃圾率、举报次数等）
            double riskScore = calculateUserRiskScore(userId, reportCount, totalComments, spamCount);
            userRisk.setRiskScore(Math.round(riskScore * 10.0) / 10.0);
            
            result.add(userRisk);
        }
        
        return result;
    }
    
    /**
     * 计算用户风险评分
     */
    private double calculateUserRiskScore(String userId, Long reportCount, Long totalComments, Long spamCount) {
        if (totalComments == 0) {
            return 0;
        }
        
        // 举报率权重 40%
        double reportRate = (reportCount * 100.0) / totalComments;
        double reportScore = Math.min(reportRate * 2, 100); // 举报率每增加50%，得分增加100
        
        // 垃圾率权重 40%
        double spamRate = (spamCount * 100.0) / totalComments;
        double spamScore = Math.min(spamRate * 2, 100);
        
        // 绝对举报次数权重 20%
        double countScore = Math.min(reportCount * 5, 100);
        
        return reportScore * 0.4 + spamScore * 0.4 + countScore * 0.2;
    }

    @Override
    public List<WordStatVO> getSensitiveWords(Integer topN) {
        List<WordStatVO> result = new ArrayList<>();
        
        // 查询所有未删除的评论内容
        LambdaQueryWrapper<BlogCommentEntity> query = new LambdaQueryWrapper<>();
        query.select(BlogCommentEntity::getContent)
             .eq(BlogCommentEntity::getDeleted, 0);
        List<BlogCommentEntity> comments = blogCommentMapper.selectList(query);
        
        // 统计敏感词出现次数（使用模糊匹配）
        Map<String, Integer> wordCountMap = new HashMap<>();
        for (BlogCommentEntity comment : comments) {
            String content = comment.getContent();
            if (content != null && !content.isEmpty()) {
                // 使用模糊匹配检查敏感词，相似度阈值0.8
                Map<String, Double> matchedWords = sensitiveWordService.checkSensitiveWords(content, 0.8);
                for (String word : matchedWords.keySet()) {
                    wordCountMap.merge(word, 1, Integer::sum);
                }
            }
        }
        
        // 转换为VO列表并按出现次数排序
        for (Map.Entry<String, Integer> entry : wordCountMap.entrySet()) {
            WordStatVO wordStat = new WordStatVO();
            wordStat.setWord(entry.getKey());
            wordStat.setCount(entry.getValue());
            result.add(wordStat);
        }
        
        // 按出现次数降序排序
        result.sort((a, b) -> b.getCount() - a.getCount());
        
        // 只返回前topN个
        if (result.size() > topN) {
            result = result.subList(0, topN);
        }
        
        return result;
    }

    @Override
    public CommentAnalysisVO analyzeComment(String commentId) {
        BlogCommentEntity comment = blogCommentMapper.selectById(commentId);
        if (comment == null) {
            throw new RuntimeException("评论不存在");
        }
        
        CommentAnalysisVO vo = new CommentAnalysisVO();
        vo.setCommentId(commentId);
        vo.setContent(comment.getContent());
        // 处理 createTime 可能为空的情况
        if (comment.getCreateTime() != null) {
            vo.setCreateTime(comment.getCreateTime().toString());
        } else {
            vo.setCreateTime("未知时间");
        }
        
        // 获取用户名
        SysAuthIndexEntity user = sysAuthIndexMapper.selectById(comment.getUserId());
        vo.setUsername(user != null ? user.getUsername() : "未知用户");
        
        // 计算各维度风险评分
        double textRisk = calculateTextRisk(comment.getContent());
        double behaviorRisk = calculateBehaviorRisk(comment.getUserId());
        double timeRisk = calculateTimeRisk(comment.getCreateTime());
        double socialRisk = 20.0; // 简化：固定值，后续可接入IP关联度、互动模式等实际数据
        
        // 动态权重分配：如果某项为0，不参与计算，将其权重分配给其他项
        double totalRisk = calculateDynamicWeightedRisk(textRisk, behaviorRisk, timeRisk, socialRisk);
        vo.setTotalRiskScore(Math.round(totalRisk * 10.0) / 10.0);
        
        // 设置各维度风险
        vo.setTextRisk(createRiskDimension(textRisk));
        vo.setBehaviorRisk(createRiskDimension(behaviorRisk));
        vo.setTimeRisk(createRiskDimension(timeRisk));
        vo.setSocialRisk(createRiskDimension(socialRisk));
        
        // 建议操作（三段式：建议通过/审核员判断/建议不通过）
        if (totalRisk >= 70) {
            vo.setSuggestedAction("REJECT"); // 建议不通过（高风险）
        } else if (totalRisk >= 40) {
            vo.setSuggestedAction("REVIEW"); // 审核员酌情判断（中风险）
        } else {
            vo.setSuggestedAction("PASS"); // 建议通过（低风险）
        }
        
        // 风险因素
        List<String> riskFactors = new ArrayList<>();
        if (textRisk > 0) riskFactors.add("包含敏感词汇或广告特征");
        if (behaviorRisk > 0) riskFactors.add("用户历史行为异常");
        if (timeRisk > 0) riskFactors.add("发布时间异常");
        if (socialRisk > 0) riskFactors.add("社交网络风险");
        vo.setRiskFactors(riskFactors);
        
        return vo;
    }

    @Override
    public HeatmapVO getHeatmapData(String startDate, String endDate) {
        HeatmapVO vo = new HeatmapVO();
        
        // 查询指定时间范围内的所有评论
        LocalDateTime start = LocalDate.parse(startDate).atStartOfDay();
        LocalDateTime end = LocalDate.parse(endDate).atTime(23, 59, 59);
        
        LambdaQueryWrapper<BlogCommentEntity> query = new LambdaQueryWrapper<>();
        query.ge(BlogCommentEntity::getCreateTime, start)
             .le(BlogCommentEntity::getCreateTime, end)
             .eq(BlogCommentEntity::getDeleted, 0);
        List<BlogCommentEntity> comments = blogCommentMapper.selectList(query);
        
        // 统计每个时间段（星期几×小时）的垃圾评论密度（使用风险评分系统）
        // data格式: [hour, dayOfWeek, density]
        // dayOfWeek: 0=周日, 1=周一, ..., 6=周六
        Map<String, Integer> heatmapData = new HashMap<>();
        
        for (BlogCommentEntity comment : comments) {
            LocalDateTime createTime = comment.getCreateTime();
            
            // 如果创建时间为空，跳过该评论
            if (createTime == null) {
                continue;
            }
            
            int hour = createTime.getHour();
            int dayOfWeek = createTime.getDayOfWeek().getValue(); // 1=周一, 7=周日
            
            // 转换为ECharts格式：0=周日, 1=周一, ..., 6=周六
            int echartsDay = (dayOfWeek % 7);
            
            // 计算该评论的风险评分
            double textRisk = calculateTextRisk(comment.getContent());
            double behaviorRisk = calculateBehaviorRisk(comment.getUserId());
            double timeRisk = calculateTimeRisk(comment.getCreateTime());
            double socialRisk = 20.0; // 简化社交风险
            double riskScore = calculateDynamicWeightedRisk(textRisk, behaviorRisk, timeRisk, socialRisk);
            
            // 如果风险评分 >= 40，视为垃圾评论，计入密度
            if (riskScore >= 40) {
                String key = hour + "_" + echartsDay;
                heatmapData.merge(key, 1, Integer::sum);
            }
        }
        
        // 转换为ECharts需要的格式
        List<List<Object>> data = new ArrayList<>();
        int maxDensity = 0;
        
        for (int hour = 0; hour < 24; hour++) {
            for (int day = 0; day < 7; day++) {
                String key = hour + "_" + day;
                int density = heatmapData.getOrDefault(key, 0);
                
                List<Object> point = new ArrayList<>();
                point.add(hour);
                point.add(day);
                point.add(density);
                data.add(point);
                
                if (density > maxDensity) {
                    maxDensity = density;
                }
            }
        }
        
        vo.setData(data);
        vo.setMin("0");
        vo.setMax(String.valueOf(maxDensity));
        
        return vo;
    }

    @Override
    public Map<String, Object> getTypeDistribution(String startDate, String endDate) {
        Map<String, Object> result = new HashMap<>();
        
        // 查询指定时间范围内的所有评论
        LocalDateTime start = LocalDate.parse(startDate).atStartOfDay();
        LocalDateTime end = LocalDate.parse(endDate).atTime(23, 59, 59);
        
        LambdaQueryWrapper<BlogCommentEntity> query = new LambdaQueryWrapper<>();
        query.ge(BlogCommentEntity::getCreateTime, start)
             .le(BlogCommentEntity::getCreateTime, end)
             .eq(BlogCommentEntity::getDeleted, 0);
        List<BlogCommentEntity> comments = blogCommentMapper.selectList(query);
        
        // 根据风险评分系统的风险因素分类统计垃圾评论
        Map<String, Integer> typeCountMap = new HashMap<>();
        for (BlogCommentEntity comment : comments) {
            // 计算风险评分
            double textRisk = calculateTextRisk(comment.getContent());
            double behaviorRisk = calculateBehaviorRisk(comment.getUserId());
            double timeRisk = calculateTimeRisk(comment.getCreateTime());
            double socialRisk = 20.0; // 简化社交风险
            double riskScore = calculateDynamicWeightedRisk(textRisk, behaviorRisk, timeRisk, socialRisk);
            
            // 只统计垃圾评论（riskScore >= 40）
            if (riskScore >= 40) {
                // 根据主要风险因素分类
                String category = categorizeByRiskFactor(textRisk, behaviorRisk, timeRisk, socialRisk);
                typeCountMap.merge(category, 1, Integer::sum);
            }
        }
        
        // 转换为ECharts饼图需要的格式
        List<Map<String, Object>> types = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : typeCountMap.entrySet()) {
            Map<String, Object> type = new HashMap<>();
            type.put("name", entry.getKey());
            type.put("value", entry.getValue());
            types.add(type);
        }
        
        // 如果没有数据，返回默认分类
        if (types.isEmpty()) {
            String[] defaultTypes = {"广告推广", "恶意灌水", "违规内容", "其他"};
            for (String typeName : defaultTypes) {
                Map<String, Object> type = new HashMap<>();
                type.put("name", typeName);
                type.put("value", 0);
                types.add(type);
            }
        }
        
        result.put("types", types);
        return result;
    }
    
    /**
     * 根据风险因素分类垃圾评论
     */
    private String categorizeByRiskFactor(double textRisk, double behaviorRisk, double timeRisk, double socialRisk) {
        // 找出最高的风险维度
        double maxRisk = Math.max(Math.max(textRisk, behaviorRisk), Math.max(timeRisk, socialRisk));
        
        if (maxRisk == 0) {
            return "其他";
        }
        
        // 根据最高风险维度分类
        if (textRisk == maxRisk && textRisk > 0) {
            return "广告推广"; // 文本风险主要是广告、敏感词等
        } else if (behaviorRisk == maxRisk && behaviorRisk > 0) {
            return "恶意灌水"; // 行为风险主要是用户历史行为异常
        } else if (timeRisk == maxRisk && timeRisk > 0) {
            return "违规内容"; // 时间风险可能是异常时段发布
        } else if (socialRisk == maxRisk && socialRisk > 0) {
            return "其他";
        }
        
        return "其他";
    }
    
    /**
     * 根据举报原因分类（已废弃，保留用于兼容）
     */
    @Deprecated
    private String categorizeReportReason(String reason) {
        if (reason == null || reason.isEmpty()) {
            return "其他";
        }
        
        String lowerReason = reason.toLowerCase();
        
        // 广告类
        if (lowerReason.contains("广告") || lowerReason.contains("推广") || 
            lowerReason.contains("营销") || lowerReason.contains("宣传")) {
            return "广告推广";
        }
        
        // 灌水类
        if (lowerReason.contains("灌水") || lowerReason.contains("无意义") || 
            lowerReason.contains("重复") || lowerReason.contains("刷屏")) {
            return "恶意灌水";
        }
        
        // 违规内容
        if (lowerReason.contains("违规") || lowerReason.contains("违法") || 
            lowerReason.contains("色情") || lowerReason.contains("暴力") ||
            lowerReason.contains("政治")) {
            return "违规内容";
        }
        
        // 人身攻击
        if (lowerReason.contains("骂人") || lowerReason.contains("攻击") || 
            lowerReason.contains("侮辱") || lowerReason.contains("诽谤")) {
            return "人身攻击";
        }
        
        return "其他";
    }

    @Override
    public Map<String, Object> getRealtimeComments(Integer pageNum, Integer pageSize, String riskLevel) {
        Map<String, Object> result = new HashMap<>();
        
        LambdaQueryWrapper<BlogCommentEntity> query = new LambdaQueryWrapper<>();
        query.eq(BlogCommentEntity::getDeleted, 0)
             .orderByDesc(BlogCommentEntity::getCreateTime);
        
        Page<BlogCommentEntity> page = new Page<>(pageNum, pageSize);
        Page<BlogCommentEntity> commentPage = blogCommentMapper.selectPage(page, query);
        
        List<Map<String, Object>> records = new ArrayList<>();
        for (BlogCommentEntity comment : commentPage.getRecords()) {
            Map<String, Object> record = new HashMap<>();
            record.put("id", comment.getId());
            record.put("content", comment.getContent());
            
            // 获取用户名
            SysAuthIndexEntity user = sysAuthIndexMapper.selectById(comment.getUserId());
            record.put("username", user != null ? user.getUsername() : "未知用户");
            
            // 计算实际风险评分（使用动态权重分配）
            double textRisk = calculateTextRisk(comment.getContent());
            double behaviorRisk = calculateBehaviorRisk(comment.getUserId());
            double timeRisk = calculateTimeRisk(comment.getCreateTime());
            double socialRisk = 20.0; // 简化社交风险
            
            double riskScore = calculateDynamicWeightedRisk(textRisk, behaviorRisk, timeRisk, socialRisk);
            record.put("riskScore", Math.round(riskScore));
            
            // 确定风险等级和建议操作（三段式：建议通过/审核员判断/建议不通过）
            if (riskScore >= 70) {
                record.put("riskLevel", "HIGH");
                record.put("suggestedAction", "REJECT"); // 建议不通过
            } else if (riskScore >= 40) {
                record.put("riskLevel", "MEDIUM");
                record.put("suggestedAction", "REVIEW"); // 审核员酌情判断
            } else {
                record.put("riskLevel", "LOW");
                record.put("suggestedAction", "PASS"); // 建议通过
            }
            
            // 处理 createTime 可能为空的情况
            if (comment.getCreateTime() != null) {
                record.put("createTime", comment.getCreateTime().toString());
            } else {
                record.put("createTime", "未知时间");
            }
            records.add(record);
        }
        
        // 如果指定了风险等级过滤
        if (riskLevel != null && !riskLevel.isEmpty()) {
            records = records.stream()
                .filter(r -> riskLevel.equals(r.get("riskLevel")))
                .collect(Collectors.toList());
        }
        
        result.put("records", records);
        result.put("total", commentPage.getTotal());
        
        return result;
    }
    
    // 私有辅助方法
    
    private double calculateTextRisk(String content) {
        if (content == null || content.isEmpty()) {
            return 0;
        }
        
        double risk = 0;
        
        // 使用模糊匹配检测敏感词
        Map<String, Double> matchedWords = sensitiveWordService.checkSensitiveWords(content, 0.8);
        for (Map.Entry<String, Double> entry : matchedWords.entrySet()) {
            // 根据相似度调整风险分值
            double similarity = entry.getValue();
            risk += 25 * similarity; // 提高基础分值从20到25
        }
        
        // 广告引流特征检测
        // 检测"私信"、"加我"、"联系"、"加V"等引流词汇
        String[] adPatterns = {
            "私信", "加我", "联系我", "联系方式",
            "威信", "薇信", "微姓", "V信", "加V", "加微信", "加微",
            "扣扣", "Q Q", "企鹅号",
            "QQ", "VX", "vx", "Wx", "WX", "weixin", "WeChat",
            "电话", "手机号", "电话号码",
            "群", "入群", "加群", "粉丝群",
            "购买", "下单", "链接购买"
        };
        for (String pattern : adPatterns) {
            if (content.toLowerCase().contains(pattern.toLowerCase())) {
                risk += 35; // 广告引流特征高风险
                break; // 只加一次
            }
        }
        
        // 链接检测
        if (content.contains("http://") || content.contains("https://")) {
            risk += 30;
        }
        
        // 检测是否包含数字（可能是联系方式）
        if (content.matches(".*\\d{5,}.*")) {
            risk += 20; // 包含5位以上数字，可能是联系方式
        }
        
        return Math.min(risk, 100);
    }
    
    private double calculateBehaviorRisk(String userId) {
        // 查询该用户的举报次数
        LambdaQueryWrapper<BlogCommentReportEntity> query = new LambdaQueryWrapper<>();
        query.eq(BlogCommentReportEntity::getCommentAuthorId, userId)
             .eq(BlogCommentReportEntity::getDeleted, 0);
        Long reportCount = blogCommentReportMapper.selectCount(query);
        
        return Math.min(reportCount * 15, 100);
    }
    
    private double calculateTimeRisk(LocalDateTime createTime) {
        // 如果创建时间为空，返回默认风险值
        if (createTime == null) {
            return 20.0; // 默认低风险
        }
        
        int hour = createTime.getHour();
        // 凌晨0-5点为异常时段（考虑程序员加班需求，降低风险分值）
        if (hour >= 0 && hour < 5) {
            return 40.0;
        }
        return 20.0;
    }
    
    /**
     * 计算动态加权风险评分
     * 如果某项为0，不参与计算，将其权重分配给其他非零项
     */
    private double calculateDynamicWeightedRisk(double textRisk, double behaviorRisk, double timeRisk, double socialRisk) {
        // 原始权重配置 - 文本风险55%，行为风险15%，时间风险20%，社交风险10%
        double textWeight = 0.55;
        double behaviorWeight = 0.15;
        double timeWeight = 0.2;
        double socialWeight = 0.1;
        
        // 计算有效维度的总权重
        double effectiveWeightSum = 0;
        if (textRisk > 0) effectiveWeightSum += textWeight;
        if (behaviorRisk > 0) effectiveWeightSum += behaviorWeight;
        if (timeRisk > 0) effectiveWeightSum += timeWeight;
        if (socialRisk > 0) effectiveWeightSum += socialWeight;
        
        // 如果所有维度都是0，直接返回0
        if (effectiveWeightSum == 0) {
            return 0;
        }
        
        // 动态调整权重并计算总分
        double totalRisk = 0;
        if (textRisk > 0) {
            double adjustedWeight = textWeight / effectiveWeightSum;
            totalRisk += textRisk * adjustedWeight;
        }
        if (behaviorRisk > 0) {
            double adjustedWeight = behaviorWeight / effectiveWeightSum;
            totalRisk += behaviorRisk * adjustedWeight;
        }
        if (timeRisk > 0) {
            double adjustedWeight = timeWeight / effectiveWeightSum;
            totalRisk += timeRisk * adjustedWeight;
        }
        if (socialRisk > 0) {
            double adjustedWeight = socialWeight / effectiveWeightSum;
            totalRisk += socialRisk * adjustedWeight;
        }
        
        return totalRisk;
    }
    
    private RiskDimensionVO createRiskDimension(double score) {
        RiskDimensionVO dimension = new RiskDimensionVO();
        dimension.setScore(score);
        
        if (score >= 80) {
            dimension.setLevel("CRITICAL");
        } else if (score >= 60) {
            dimension.setLevel("HIGH");
        } else if (score >= 40) {
            dimension.setLevel("MEDIUM");
        } else {
            dimension.setLevel("LOW");
        }
        
        dimension.setFactors(new ArrayList<>());
        return dimension;
    }
}
