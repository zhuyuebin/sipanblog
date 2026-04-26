package com.sipanblog.sipanblogsystem.Service.Impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sipanblog.sipanblogsystem.DTO.CategoryStatisticsDTO;
import com.sipanblog.sipanblogsystem.DTO.DashboardStatisticsDTO;
import com.sipanblog.sipanblogsystem.DTO.PvTrendDTO;
import com.sipanblog.sipanblogsystem.Entity.*;
import com.sipanblog.sipanblogsystem.Enum.AuditResultEnum;
import com.sipanblog.sipanblogsystem.Enum.BizTypeEnum;
import com.sipanblog.sipanblogsystem.Enum.CertificationStatusEnum;
import com.sipanblog.sipanblogsystem.Enum.CommentStatusEnum;
import com.sipanblog.sipanblogsystem.Enum.PostStatusEnum;
import com.sipanblog.sipanblogsystem.Enum.ReportStatusEnum;
import com.sipanblog.sipanblogsystem.Enum.UserTypeEnum;
import com.sipanblog.sipanblogsystem.Mapper.*;
import com.sipanblog.sipanblogsystem.Service.DashboardService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 仪表盘 Service 实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private final SysAuthIndexMapper sysAuthIndexMapper;
    private final BlogPostMapper blogPostMapper;
    private final BlogCommentMapper blogCommentMapper;
    private final UsrRealnameMapper usrRealnameMapper;
    private final BlogTagMapper blogTagMapper;
    private final BlogPostTagRelMapper blogPostTagRelMapper;
    private final BlogCommentReportMapper blogCommentReportMapper;
    private final BlogAccessLogMapper blogAccessLogMapper;
    private final SysResourceMapper sysResourceMapper;
    private final BlogLikeRecordMapper blogLikeRecordMapper;

    @Override
    public DashboardStatisticsDTO getStatistics() {
        DashboardStatisticsDTO statistics = new DashboardStatisticsDTO();

        // 统计用户总数（包含所有未删除的用户）
        LambdaQueryWrapper<SysAuthIndexEntity> userQuery = new LambdaQueryWrapper<>();
        userQuery.eq(SysAuthIndexEntity::getDeleted, 0);
        Long userCount = sysAuthIndexMapper.selectCount(userQuery);
        statistics.setUserCount(userCount);

        // 统计文章总数
        LambdaQueryWrapper<BlogPostEntity> postQuery = new LambdaQueryWrapper<>();
        postQuery.eq(BlogPostEntity::getDeleted, 0);
        Long postCount = blogPostMapper.selectCount(postQuery);
        statistics.setPostCount(postCount);

        // 统计评论总数
        LambdaQueryWrapper<BlogCommentEntity> commentQuery = new LambdaQueryWrapper<>();
        commentQuery.eq(BlogCommentEntity::getDeleted, 0);
        Long commentCount = blogCommentMapper.selectCount(commentQuery);
        statistics.setCommentCount(commentCount);

        // 统计今日 PV（从访问日志表中统计今天的访问次数）
        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        LocalDateTime endOfDay = startOfDay.plusDays(1);
        Long todayPv = blogAccessLogMapper.countPvByDateRange(startOfDay, endOfDay);
        statistics.setTodayPv(todayPv != null ? todayPv : 0L);
        
        // 统计今日 UV（从访问日志表中统计今天的独立访客数）
        Long todayUv = blogAccessLogMapper.countUvByDateRange(startOfDay, endOfDay);
        statistics.setTodayUv(todayUv != null ? todayUv : 0L);

        // 统计待审核文章数
        LambdaQueryWrapper<BlogPostEntity> pendingPostQuery = new LambdaQueryWrapper<>();
        pendingPostQuery.eq(BlogPostEntity::getStatus, PostStatusEnum.DRAFT)
                       .eq(BlogPostEntity::getDeleted, 0);
        Long pendingPostCount = blogPostMapper.selectCount(pendingPostQuery);
        statistics.setPendingPostCount(pendingPostCount);

        // 统计待审核评论数
        LambdaQueryWrapper<BlogCommentEntity> pendingCommentQuery = new LambdaQueryWrapper<>();
        pendingCommentQuery.eq(BlogCommentEntity::getStatus, CommentStatusEnum.PENDING) // 0-待审核
                          .eq(BlogCommentEntity::getDeleted, 0);
        Long pendingCommentCount = blogCommentMapper.selectCount(pendingCommentQuery);
        statistics.setPendingCommentCount(pendingCommentCount);

        // 统计待审核实名认证数
        LambdaQueryWrapper<UsrRealnameEntity> pendingRealnameQuery = new LambdaQueryWrapper<>();
        pendingRealnameQuery.eq(UsrRealnameEntity::getCertificationStatus, CertificationStatusEnum.PENDING); // 0-待审核
        Long pendingRealnameCount = usrRealnameMapper.selectCount(pendingRealnameQuery);
        statistics.setPendingRealnameCount(pendingRealnameCount);
        
        // 统计待审核举报数
        LambdaQueryWrapper<BlogCommentReportEntity> pendingReportQuery = new LambdaQueryWrapper<>();
        pendingReportQuery.eq(BlogCommentReportEntity::getStatus, ReportStatusEnum.PENDING) // 0-待审核
                         .eq(BlogCommentReportEntity::getDeleted, 0);
        Long pendingReportCount = blogCommentReportMapper.selectCount(pendingReportQuery);
        statistics.setPendingReportCount(pendingReportCount);
        
        // 统计图片资源总数（只统计图片类型的资源）
        LambdaQueryWrapper<SysResourceEntity> imageQuery = new LambdaQueryWrapper<>();
        imageQuery.like(SysResourceEntity::getFileType, "image")
                 .eq(SysResourceEntity::getDeleted, 0);
        Long imageCount = sysResourceMapper.selectCount(imageQuery);
        statistics.setImageCount(imageCount != null ? imageCount : 0L);
        
        // 统计图片总占用空间（MB）
        List<SysResourceEntity> allImages = sysResourceMapper.selectList(imageQuery);
        if (allImages != null && !allImages.isEmpty()) {
            long totalSizeBytes = allImages.stream()
                    .mapToLong(img -> img.getFileSize() != null ? img.getFileSize() : 0)
                    .sum();
            double totalSizeMB = totalSizeBytes / 1024.0 / 1024.0;
            statistics.setImageSizeMB(Math.round(totalSizeMB * 100.0) / 100.0); // 保留两位小数
        }
        
        // 统计附件资源总数（bizType=4，博文附件）
        LambdaQueryWrapper<SysResourceEntity> attachmentQuery = new LambdaQueryWrapper<>();
        attachmentQuery.eq(SysResourceEntity::getBizType, BizTypeEnum.BLOG_POST_FILE)
                      .eq(SysResourceEntity::getDeleted, 0);
        Long attachmentCount = sysResourceMapper.selectCount(attachmentQuery);
        statistics.setAttachmentCount(attachmentCount != null ? attachmentCount : 0L);
        
        // 统计附件总占用空间（MB）
        List<SysResourceEntity> allAttachments = sysResourceMapper.selectList(attachmentQuery);
        if (allAttachments != null && !allAttachments.isEmpty()) {
            long totalSizeBytes = allAttachments.stream()
                    .mapToLong(att -> att.getFileSize() != null ? att.getFileSize() : 0)
                    .sum();
            double totalSizeMB = totalSizeBytes / 1024.0 / 1024.0;
            statistics.setAttachmentSizeMB(Math.round(totalSizeMB * 100.0) / 100.0); // 保留两位小数
        }
        
        // 统计今日点赞数
        Long todayLikeCount = blogLikeRecordMapper.countLikesByDateRange(startOfDay, endOfDay);
        statistics.setTodayLikeCount(todayLikeCount != null ? todayLikeCount : 0L);

        return statistics;
    }

    @Override
    public List<PvTrendDTO> getPvTrend() {
        List<PvTrendDTO> result = new ArrayList<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM-dd");

        // 获取最近 7 天的日期范围
        LocalDate endDateExclusive = LocalDate.now().plusDays(1); // 包含今天
        LocalDate startDate = endDateExclusive.minusDays(7);
        
        // 从访问日志表中获取每日统计数据
        LocalDateTime startDateTime = startDate.atStartOfDay();
        LocalDateTime endDateTime = endDateExclusive.atStartOfDay();
        
        List<Map<String, Object>> dailyStats = blogAccessLogMapper.getDailyStats(startDateTime, endDateTime);
        
        // 构建结果，确保包含最近 7 天的数据（即使某天没有访问）
        for (int i = 6; i >= 0; i--) {
            LocalDate date = LocalDate.now().minusDays(i);
            String dateStr = date.format(formatter);
            String fullDateStr = date.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            
            // 查找这一天的统计数据
            long pvCount = 0;
            long uvCount = 0;
            
            for (Map<String, Object> stat : dailyStats) {
                String statDate = (String) stat.get("date");
                if (statDate.equals(fullDateStr)) {
                    pvCount = ((Number) stat.get("pv_count")).longValue();
                    uvCount = ((Number) stat.get("uv_count")).longValue();
                    break;
                }
            }
            
            result.add(new PvTrendDTO(dateStr, pvCount, uvCount));
        }

        return result;
    }

    @Override
    public List<CategoryStatisticsDTO> getCategoryStatistics() {
        // 统计每个标签的文章数量（仅统计已发布且未删除的文章）
        List<CategoryStatisticsDTO> result = new ArrayList<>();
        
        // 查询所有标签
        List<BlogTagEntity> tags = blogTagMapper.selectList(null);
        
        if (tags == null || tags.isEmpty()) {
            return result;
        }
        
        for (BlogTagEntity tag : tags) {
            // 统计该标签下的文章数量（通过关联表 + 文章表联查）
            // 只统计已发布（status=2）且未删除的文章
            LambdaQueryWrapper<BlogPostTagRelEntity> relQuery = new LambdaQueryWrapper<>();
            relQuery.eq(BlogPostTagRelEntity::getTagId, tag.getId());
            
            // 获取该标签下所有关联记录
            List<BlogPostTagRelEntity> relList = blogPostTagRelMapper.selectList(relQuery);
            
            if (relList == null || relList.isEmpty()) {
                continue;
            }
            
            // 统计这些关联中对应的文章是已发布状态的数量
            long count = 0;
            for (BlogPostTagRelEntity rel : relList) {
                BlogPostEntity post = blogPostMapper.selectById(rel.getPostId());
                if (post != null 
                    && post.getDeleted() == 0 
                    && post.getStatus() == PostStatusEnum.PUBLISHED) { // 只统计已发布的文章
                    count++;
                }
            }
            
            if (count > 0) {
                result.add(new CategoryStatisticsDTO(tag.getTagName(), count));
            }
        }

        // 按数量降序排序，最多取前 5 个
        return result.stream()
                .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                .limit(5)
                .collect(Collectors.toList());
    }

    @Override
    public List<String> getRecentActivities() {
        List<String> activities = new ArrayList<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        // 获取最新的 5 个用户注册
        LambdaQueryWrapper<SysAuthIndexEntity> userQuery = new LambdaQueryWrapper<>();
        userQuery.orderByDesc(SysAuthIndexEntity::getCreateTime);
        List<SysAuthIndexEntity> recentUsers = sysAuthIndexMapper.selectPage(
            new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(1, 5), 
            userQuery
        ).getRecords();
        
        if (recentUsers != null) {
            for (SysAuthIndexEntity user : recentUsers) {
                if (user != null && user.getCreateTime() != null) {
                    String time = user.getCreateTime().format(formatter);
                    activities.add(String.format("新用户注册：%s - %s", 
                        user.getUsername() != null ? user.getUsername() : "匿名用户", time));
                }
            }
        }

        // 获取最新的 5 篇文章发布
        LambdaQueryWrapper<BlogPostEntity> postQuery = new LambdaQueryWrapper<>();
        postQuery.eq(BlogPostEntity::getDeleted, 0)
                .orderByDesc(BlogPostEntity::getCreateTime);
        List<BlogPostEntity> recentPosts = blogPostMapper.selectPage(
            new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(1, 5),
            postQuery
        ).getRecords();
        
        if (recentPosts != null) {
            for (BlogPostEntity post : recentPosts) {
                if (post != null && post.getCreateTime() != null) {
                    String time = post.getCreateTime().format(formatter);
                    activities.add(String.format("新文章发布：《%s》 - %s", 
                        post.getTitle() != null ? post.getTitle() : "无标题", time));
                }
            }
        }

        // 获取最新的 5 条实名认证
        LambdaQueryWrapper<UsrRealnameEntity> realnameQuery = new LambdaQueryWrapper<>();
        realnameQuery.orderByDesc(UsrRealnameEntity::getCreateTime);
        List<UsrRealnameEntity> recentRealnames = usrRealnameMapper.selectPage(
            new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(1, 5),
            realnameQuery
        ).getRecords();
        
        if (recentRealnames != null) {
            for (UsrRealnameEntity realname : recentRealnames) {
                if (realname != null && realname.getCreateTime() != null) {
                    String time = realname.getCreateTime().format(formatter);
                    String status = realname.getCertificationStatus() == CertificationStatusEnum.PENDING ? "待审核" : 
                                   realname.getCertificationStatus() == CertificationStatusEnum.APPROVED ? "已通过" : "已拒绝";
                    activities.add(String.format("实名认证%s：%s - %s", 
                        status, realname.getRealName() != null ? realname.getRealName() : "未知用户", time));
                }
            }
        }

        // 合并所有活动，按时间排序，取最新的 10 条
        return activities.stream()
                .sorted((a, b) -> b.compareTo(a))
                .limit(10)
                .collect(Collectors.toList());
    }
}
