package com.sipanblog.sipanblogsystem.Service.Impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sipanblog.sipanblogsystem.Entity.BlogCommentEntity;
import com.sipanblog.sipanblogsystem.Entity.BlogCommentReportEntity;
import com.sipanblog.sipanblogsystem.Entity.SysAuthIndexEntity;
import com.sipanblog.sipanblogsystem.Enum.AuditResultEnum;
import com.sipanblog.sipanblogsystem.Enum.CommentStatusEnum;
import com.sipanblog.sipanblogsystem.Enum.ReportStatusEnum;
import com.sipanblog.sipanblogsystem.Mapper.BlogCommentMapper;
import com.sipanblog.sipanblogsystem.Mapper.BlogCommentReportMapper;
import com.sipanblog.sipanblogsystem.Mapper.SysAuthIndexMapper;
import com.sipanblog.sipanblogsystem.Service.BlogCommentReportService;
import com.sipanblog.sipanblogsystem.Service.NotificationService;
import com.sipanblog.sipanblogsystem.Utils.UuidUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 博客评论举报服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BlogCommentReportServiceImpl implements BlogCommentReportService {

    private final BlogCommentReportMapper blogCommentReportMapper;
    private final BlogCommentMapper blogCommentMapper;
    private final SysAuthIndexMapper sysAuthIndexMapper;
    private final NotificationService notificationService;

    @Override
    public Page<BlogCommentReportEntity> listReports(Integer pageNum, Integer pageSize, Integer status, Integer auditResult) {
        LambdaQueryWrapper<BlogCommentReportEntity> wrapper = new LambdaQueryWrapper<>();
        
        // 按状态查询
        if (status != null) {
            wrapper.eq(BlogCommentReportEntity::getStatus, status);
        }
        
        // 按审核结果查询
        if (auditResult != null) {
            wrapper.eq(BlogCommentReportEntity::getAuditResult, auditResult);
        }
        
        // 只查询未删除的记录
        wrapper.eq(BlogCommentReportEntity::getDeleted, 0);
        
        // 按创建时间倒序排列
        wrapper.orderByDesc(BlogCommentReportEntity::getCreateTime);
        
        Page<BlogCommentReportEntity> page = new Page<>(pageNum, pageSize);
        return blogCommentReportMapper.selectPage(page, wrapper);
    }

    @Override
    public Map<String, Object> listReportsWithDetails(Integer pageNum, Integer pageSize, Integer status, Integer auditResult) {
        // 先查询举报列表
        Page<BlogCommentReportEntity> reportPage = listReports(pageNum, pageSize, status, auditResult);
        
        // 转换为包含详细信息的 Map 列表
        List<Map<String, Object>> reportList = reportPage.getRecords().stream()
                .map(this::reportToMap)
                .collect(Collectors.toList());
        
        // 构建返回结果
        Map<String, Object> result = new HashMap<>();
        result.put("records", reportList);
        result.put("total", reportPage.getTotal());
        result.put("size", reportPage.getSize());
        result.put("current", reportPage.getCurrent());
        
        return result;
    }

    /**
     * 将举报实体转换为 Map(包含详细信息)
     */
    private Map<String, Object> reportToMap(BlogCommentReportEntity report) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", report.getId());
        map.put("commentId", report.getCommentId());
        map.put("reporterId", report.getReporterId());
        map.put("commentAuthorId", report.getCommentAuthorId());
        map.put("reason", report.getReason());
        map.put("status", report.getStatus() != null ? report.getStatus().getValue() : null);
        map.put("auditResult", report.getAuditResult() != null ? report.getAuditResult().getValue() : null);
        map.put("auditorId", report.getAuditorId());
        map.put("auditTime", report.getAuditTime());
        map.put("auditRemark", report.getAuditRemark());
        map.put("createTime", report.getCreateTime());
        
        // 获取评论内容
        try {
            BlogCommentEntity comment = blogCommentMapper.selectById(report.getCommentId());
            if (comment != null) {
                map.put("commentContent", comment.getContent());
                map.put("commentStatus", comment.getStatus() != null ? comment.getStatus().getValue() : null);
            } else {
                map.put("commentContent", "评论已删除");
                map.put("commentStatus", null);
            }
        } catch (Exception e) {
            log.warn("获取评论内容失败：{}", report.getCommentId(), e);
            map.put("commentContent", "未知评论");
            map.put("commentStatus", null);
        }
        
        // 获取举报人用户名
        try {
            SysAuthIndexEntity reporter = sysAuthIndexMapper.selectById(report.getReporterId());
            if (reporter != null) {
                map.put("reporterUsername", reporter.getUsername());
            } else {
                map.put("reporterUsername", "未知用户");
            }
        } catch (Exception e) {
            log.warn("获取举报人信息失败：{}", report.getReporterId(), e);
            map.put("reporterUsername", "未知用户");
        }
        
        // 获取被举报评论作者的用户名
        try {
            SysAuthIndexEntity author = sysAuthIndexMapper.selectById(report.getCommentAuthorId());
            if (author != null) {
                map.put("commentAuthorUsername", author.getUsername());
            } else {
                map.put("commentAuthorUsername", "未知用户");
            }
        } catch (Exception e) {
            log.warn("获取被举报评论作者信息失败：{}", report.getCommentAuthorId(), e);
            map.put("commentAuthorUsername", "未知用户");
        }
        
        return map;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reportComment(String commentId, String reason) {
        BlogCommentEntity comment = blogCommentMapper.selectById(commentId);
        if (comment == null) {
            throw new RuntimeException("评论不存在");
        }

        // 获取当前登录用户 ID
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String reporterId;
        if (authentication == null || !authentication.isAuthenticated()) {
            reporterId = "anonymous";
        } else {
            User principal = (User) authentication.getPrincipal();
            reporterId = principal.getPassword();
        }
        
        // 检查是否已经举报过
        LambdaQueryWrapper<BlogCommentReportEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BlogCommentReportEntity::getCommentId, commentId)
                   .eq(BlogCommentReportEntity::getReporterId, reporterId)
                   .eq(BlogCommentReportEntity::getStatus, ReportStatusEnum.PENDING.getValue());
        Long existingReportCount = blogCommentReportMapper.selectCount(queryWrapper);
        if (existingReportCount > 0) {
            throw new RuntimeException("您已经举报过该评论，请勿重复举报");
        }
        
        // 创建举报记录
        BlogCommentReportEntity report = new BlogCommentReportEntity();
        report.setId(UuidUtil.generate());
        report.setCommentId(commentId);
        report.setReporterId(reporterId);
        report.setCommentAuthorId(comment.getUserId());
        report.setReason(reason != null ? reason : "无");
        report.setStatus(ReportStatusEnum.PENDING);
        report.setAuditResult(AuditResultEnum.PENDING);
        report.setDeleted(0);
        
        blogCommentReportMapper.insert(report);
        
        // 发送通知给所有管理员
        try {
            notifyAdmins(reporterId, commentId, comment.getContent(), reason);
        } catch (Exception e) {
            log.error("发送举报通知失败", e);
        }
        
        // 如果被举报次数达到一定数量，自动隐藏评论
        long totalReportCount = getTotalReportCount(commentId);
        if (totalReportCount >= 3) {
            comment.setStatus(CommentStatusEnum.HIDDEN);
            blogCommentMapper.updateById(comment);
            log.info("评论 {} 被举报次数达到 {} 次，已自动隐藏", commentId, totalReportCount);
        }

        log.info("用户 {} 举报评论：{}, 原因：{}", reporterId, commentId, reason);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void auditReport(String reportId, Integer auditResult, String remark, String auditorId) {
        BlogCommentReportEntity report = blogCommentReportMapper.selectById(reportId);
        if (report == null) {
            throw new RuntimeException("举报记录不存在");
        }
        
        if (report.getStatus() == ReportStatusEnum.PROCESSED) {
            throw new RuntimeException("该举报已处理过，无需重复审核");
        }
        
        // 更新举报记录
        report.setStatus(ReportStatusEnum.PROCESSED);
        report.setAuditResult(AuditResultEnum.fromValue(auditResult));
        report.setAuditorId(auditorId);
        report.setAuditTime(LocalDateTime.now());
        report.setAuditRemark(remark);
        
        blogCommentReportMapper.updateById(report);
        
        // 根据审核结果处理评论
        BlogCommentEntity comment = blogCommentMapper.selectById(report.getCommentId());
        if (comment != null) {
            if (auditResult == AuditResultEnum.ESTABLISHED.getValue()) {
                // 举报成立，隐藏评论
                comment.setStatus(CommentStatusEnum.HIDDEN);
                blogCommentMapper.updateById(comment);
                
                // 发送通知给评论作者
                sendNoticeToCommentAuthor(report.getCommentAuthorId(), report.getCommentId(), true, remark);
            } else {
                // 举报不成立，如果评论之前被隐藏了，恢复显示
                if (comment.getStatus() == CommentStatusEnum.HIDDEN) {
                    long activeReportCount = getActiveReportCount(report.getCommentId());
                    if (activeReportCount == 0) {
                        comment.setStatus(CommentStatusEnum.SHOW);
                        blogCommentMapper.updateById(comment);
                    }
                }
                
                // 发送通知给评论作者
                sendNoticeToCommentAuthor(report.getCommentAuthorId(), report.getCommentId(), false, remark);
            }
        }
        
        // 发送通知给举报人
        sendNoticeToReporter(report.getReporterId(), report.getCommentId(), auditResult, remark);
        
        log.info("管理员 {} 审核举报：{}, 结果：{}, 备注：{}", auditorId, reportId, auditResult, remark);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchAuditReports(List<String> reportIds, Integer auditResult, String auditorId) {
        for (String reportId : reportIds) {
            try {
                auditReport(reportId, auditResult, "批量审核", auditorId);
            } catch (Exception e) {
                log.error("批量审核举报失败：{}", reportId, e);
            }
        }
    }

    @Override
    public Long getPendingReportCount() {
        LambdaQueryWrapper<BlogCommentReportEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BlogCommentReportEntity::getStatus, ReportStatusEnum.PENDING.getValue())
               .eq(BlogCommentReportEntity::getDeleted, 0);
        return blogCommentReportMapper.selectCount(wrapper);
    }

    /**
     * 获取评论的总举报次数
     */
    private long getTotalReportCount(String commentId) {
        LambdaQueryWrapper<BlogCommentReportEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BlogCommentReportEntity::getCommentId, commentId)
               .eq(BlogCommentReportEntity::getDeleted, 0);
        return blogCommentReportMapper.selectCount(wrapper);
    }

    /**
     * 获取评论的有效举报次数 (待审核或已成立的举报)
     */
    private long getActiveReportCount(String commentId) {
        LambdaQueryWrapper<BlogCommentReportEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BlogCommentReportEntity::getCommentId, commentId)
               .in(BlogCommentReportEntity::getStatus, 
                   ReportStatusEnum.PENDING.getValue(), 
                   ReportStatusEnum.PROCESSED.getValue())
               .eq(BlogCommentReportEntity::getAuditResult, AuditResultEnum.ESTABLISHED.getValue())
               .eq(BlogCommentReportEntity::getDeleted, 0);
        return blogCommentReportMapper.selectCount(wrapper);
    }

    /**
     * 通知所有管理员有评论被举报
     */
    private void notifyAdmins(String reporterId, String commentId, String commentContent, String reason) {
        // 获取所有管理员 ID
        LambdaQueryWrapper<SysAuthIndexEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysAuthIndexEntity::getUserType, 3); // 管理员类型为 3
        List<SysAuthIndexEntity> adminList = sysAuthIndexMapper.selectList(queryWrapper);
        
        for (SysAuthIndexEntity admin : adminList) {
            notificationService.sendSystemNotification(
                admin.getId(),
                "评论举报通知",
                String.format("用户 %s 举报了一条评论：\"%s\"，原因：%s", 
                    reporterId, commentContent.length() > 20 ? commentContent.substring(0, 20) + "..." : commentContent, 
                    reason != null ? reason : "未说明")
            );
        }
    }

    /**
     * 发送通知给举报人
     */
    private void sendNoticeToReporter(String reporterId, String commentId, Integer auditResult, String remark) {
        if ("anonymous".equals(reporterId)) {
            return; // 匿名用户不发送通知
        }
        
        String title = auditResult == AuditResultEnum.ESTABLISHED.getValue() 
            ? "举报处理结果通知" 
            : "举报处理结果通知";
        
        String content = auditResult == AuditResultEnum.ESTABLISHED.getValue()
            ? String.format("您举报的评论 (ID: %s) 经审核举报成立，管理员已对该评论进行处理。感谢您的监督！", commentId)
            : String.format("您举报的评论 (ID: %s) 经审核举报不成立，该评论保留展示。%s", commentId, remark != null ? "备注：" + remark : "");
        
        notificationService.sendSystemNotification(reporterId, title, content);
    }

    /**
     * 发送通知给被举报评论的作者
     */
    private void sendNoticeToCommentAuthor(String authorId, String commentId, boolean established, String remark) {
        if (authorId == null) {
            return;
        }
        
        String title = established ? "违规评论处理通知" : "评论审核结果通知";
        String content = established
            ? String.format("您的评论 (ID: %s) 因被举报且审核成立，已被管理员隐藏。原因：%s", commentId, remark != null ? remark : "内容违规")
            : String.format("您的评论 (ID: %s) 被用户举报，经审核举报不成立，评论正常展示。", commentId);
        
        notificationService.sendSystemNotification(authorId, title, content);
    }
}
